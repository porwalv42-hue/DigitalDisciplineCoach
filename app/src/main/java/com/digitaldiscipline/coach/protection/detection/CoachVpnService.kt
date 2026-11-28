package com.digitaldiscipline.coach.protection.detection

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import com.digitaldiscipline.coach.core.common.ApplicationScope
import com.digitaldiscipline.coach.core.common.IoDispatcher
import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.detection.DetectionCandidate
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.usecase.EvaluateDetectedContentUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import javax.inject.Inject

/**
 * Runtime lifecycle state of the local on-device [CoachVpnService] foundation.
 */
enum class VpnServiceState {
    STOPPED,
    STARTING,
    ACTIVE,
    PERMISSION_REQUIRED,
    REVOKED,
}

/**
 * Extension point for processing raw packets read from the local Android TUN interface.
 *
 * Future network-level implementations (e.g., full DNS-sinkhole responder or TLS SNI
 * analyzer) can implement this contract without modifying [CoachVpnService] lifecycle plumbing.
 */
fun interface VpnPacketHandler {
    suspend fun onPacketReceived(packet: ByteArray, length: Int)
}

/**
 * Local-only Android [VpnService] integration foundation for DNS-level content detection.
 *
 * Privacy & platform guarantees:
 * - Guarded by `android.permission.BIND_VPN_SERVICE` and `android:exported="false"`.
 * - Does NOT require root access and does NOT request `android.permission.INTERNET`
 *   in the local-only detection foundation.
 * - Routes only a dedicated local DNS-inspection address (`10.215.173.2/32`) through
 *   the TUN interface while excluding the Coach app itself, inspecting DNS queries
 *   via [DnsPacketInspector] and delegating matches to [EvaluateDetectedContentUseCase].
 */
@AndroidEntryPoint
class CoachVpnService : VpnService() {

    @Inject
    lateinit var evaluateDetectedContentUseCase: EvaluateDetectedContentUseCase

    @Inject
    lateinit var protectionRepository: ProtectionRepository

    @Inject
    lateinit var clockProvider: ClockProvider

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    private var serviceScope: CoroutineScope? = null
    private var tunnelInterface: ParcelFileDescriptor? = null
    private var readerJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return when (intent?.action) {
            ACTION_STOP_VPN -> {
                stopLocalTunnel(VpnServiceState.STOPPED)
                stopSelf()
                START_NOT_STICKY
            }
            ACTION_START_VPN, null -> {
                startLocalTunnel()
                START_STICKY
            }
            else -> START_NOT_STICKY
        }
    }

    override fun onRevoke() {
        stopLocalTunnel(VpnServiceState.REVOKED)
        super.onRevoke()
    }

    override fun onDestroy() {
        stopLocalTunnel(VpnServiceState.STOPPED)
        serviceScope?.cancel()
        serviceScope = null
        super.onDestroy()
    }

    private fun startLocalTunnel() {
        if (tunnelInterface != null) return

        _vpnState.value = VpnServiceState.STARTING
        val builder = Builder()
            .setSession(SESSION_NAME)
            .setMtu(DEFAULT_MTU)
            .addAddress(LOCAL_TUN_ADDRESS, 32)
            .addDnsServer(LOCAL_DNS_ADDRESS)
            .addRoute(LOCAL_DNS_ADDRESS, 32)

        runCatching { builder.addDisallowedApplication(packageName) }

        val established = runCatching { builder.establish() }.getOrNull()
        if (established == null) {
            _isVpnRunning.value = false
            _vpnState.value = VpnServiceState.PERMISSION_REQUIRED
            stopSelf()
            return
        }

        tunnelInterface = established
        _isVpnRunning.value = true
        _vpnState.value = VpnServiceState.ACTIVE

        val scope = serviceScope ?: CoroutineScope(SupervisorJob() + ioDispatcher).also {
            serviceScope = it
        }
        syncVpnStatus(active = true)

        val packetHandler = customPacketHandler ?: VpnPacketHandler { packet, length ->
            val domain = DnsPacketInspector.extractQueriedDomain(packet, length) ?: return@VpnPacketHandler
            evaluateDetectedContentUseCase(
                DetectionCandidate(
                    rawUrlOrHost = domain,
                    source = DetectionSource.VPN,
                    observedAtEpochMillis = clockProvider.currentTimeMillis(),
                ),
            )
        }

        readerJob?.cancel()
        readerJob = scope.launch {
            readPacketsLoop(established, packetHandler)
        }
    }

    private suspend fun readPacketsLoop(
        descriptor: ParcelFileDescriptor,
        packetHandler: VpnPacketHandler,
    ) {
        val buffer = ByteArray(DEFAULT_MTU)
        runCatching {
            FileInputStream(descriptor.fileDescriptor).use { input ->
                while (serviceScope?.isActive == true) {
                    val bytesRead = input.read(buffer)
                    if (bytesRead <= 0) break
                    packetHandler.onPacketReceived(buffer, bytesRead)
                }
            }
        }
    }

    private fun stopLocalTunnel(targetState: VpnServiceState) {
        readerJob?.cancel()
        readerJob = null
        runCatching { tunnelInterface?.close() }
        tunnelInterface = null

        _isVpnRunning.value = false
        _vpnState.value = targetState
        syncVpnStatus(active = false)
    }

    private fun syncVpnStatus(active: Boolean) {
        if (!::applicationScope.isInitialized || !::protectionRepository.isInitialized) return
        applicationScope.launch {
            runCatching {
                val existing = protectionRepository.getProtectionStatus()
                protectionRepository.updateDeviceCapabilities(
                    isDeviceAdminActive = existing.isDeviceAdminActive,
                    isAccessibilityServiceEnabled = existing.isAccessibilityServiceEnabled,
                    isVpnProtectionEnabled = active,
                    timestampEpochMillis = clockProvider.currentTimeMillis(),
                )
            }
        }
    }

    companion object {
        const val ACTION_START_VPN: String = "com.digitaldiscipline.coach.action.START_LOCAL_VPN"
        const val ACTION_STOP_VPN: String = "com.digitaldiscipline.coach.action.STOP_LOCAL_VPN"

        private const val SESSION_NAME: String = "DigitalDisciplineLocalDnsFilter"
        private const val LOCAL_TUN_ADDRESS: String = "10.215.173.1"
        private const val LOCAL_DNS_ADDRESS: String = "10.215.173.2"
        private const val DEFAULT_MTU: Int = 1500

        private val _isVpnRunning = MutableStateFlow(false)
        val isVpnRunning: StateFlow<Boolean> = _isVpnRunning.asStateFlow()

        private val _vpnState = MutableStateFlow(VpnServiceState.STOPPED)
        val vpnState: StateFlow<VpnServiceState> = _vpnState.asStateFlow()

        @Volatile
        private var customPacketHandler: VpnPacketHandler? = null

        /**
         * Extension point allowing advanced builds to override the default DNS-query
         * packet inspector with a custom local packet handler.
         */
        fun setCustomPacketHandler(handler: VpnPacketHandler?) {
            customPacketHandler = handler
        }

        /**
         * Returns the system VPN consent [Intent] when consent is still required, or `null`
         * if user consent has already been granted.
         */
        fun prepareConsentIntent(context: Context): Intent? =
            runCatching { prepare(context.applicationContext) }.getOrNull()

        fun createStartIntent(context: Context): Intent =
            Intent(context.applicationContext, CoachVpnService::class.java).apply {
                action = ACTION_START_VPN
            }

        fun createStopIntent(context: Context): Intent =
            Intent(context.applicationContext, CoachVpnService::class.java).apply {
                action = ACTION_STOP_VPN
            }
    }
}
