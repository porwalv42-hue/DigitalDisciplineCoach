package com.digitaldiscipline.coach.domain.usecase

import com.digitaldiscipline.coach.core.time.ClockProvider
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.ProtectionPermissionState
import com.digitaldiscipline.coach.domain.model.ProtectionStatus
import com.digitaldiscipline.coach.domain.model.SafeguardReadiness
import com.digitaldiscipline.coach.domain.repository.ProtectionRepository
import com.digitaldiscipline.coach.domain.repository.ProtectionSystemInspector
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ProtectionUseCasesTest {

    @Test
    fun `enable and sync use cases persist capabilities and update readiness`() = runTest {
        val repo = InMemoryProtectionRepository()
        val inspector = MutableInspector(
            ProtectionPermissionState(
                isDeviceAdminActive = true,
                isAccessibilityServiceEnabled = false,
            ),
        )
        val clock = FixedClock(1_732_800_000_000L)

        val enable = EnableProtectionUseCase(repo, inspector, clock)
        val sync = SyncProtectionCapabilitiesUseCase(repo, inspector, clock)

        val enabledDashboard = enable()
        assertTrue(enabledDashboard.status.isProtectionEnabled)
        assertTrue(enabledDashboard.status.isDeviceAdminActive)
        assertEquals(SafeguardReadiness.SETUP_REQUIRED, enabledDashboard.readiness)

        // User activates Accessibility, Overlay, and Notifications in Android Settings
        inspector.current = ProtectionPermissionState(
            isDeviceAdminActive = true,
            isAccessibilityServiceEnabled = true,
            isOverlayPermissionGranted = true,
            isNotificationPermissionGranted = true,
            isBatteryOptimizationIgnored = false,
        )

        val synced = sync()
        assertTrue(synced.status.isAccessibilityServiceEnabled)
        assertEquals(SafeguardReadiness.FULLY_PROTECTED, synced.readiness)
    }

    private class MutableInspector(var current: ProtectionPermissionState) : ProtectionSystemInspector {
        override fun inspectPermissions(): ProtectionPermissionState = current
    }

    private class FixedClock(private val millis: Long) : ClockProvider {
        override fun zoneId(): ZoneId = ZoneId.of("UTC")
        override fun now(): ZonedDateTime = ZonedDateTime.of(2026, 11, 28, 12, 0, 0, 0, zoneId())
        override fun today(): LocalDate = now().toLocalDate()
        override fun currentTimeMillis(): Long = millis
    }

    private class InMemoryProtectionRepository : ProtectionRepository {
        private val statusFlow = MutableStateFlow(ProtectionStatus())
        override fun observeProtectionStatus(): Flow<ProtectionStatus> = statusFlow
        override suspend fun getProtectionStatus(): ProtectionStatus = statusFlow.value
        override suspend fun setProtectionEnabled(enabled: Boolean, timestampEpochMillis: Long) {
            statusFlow.value = statusFlow.value.copy(
                isProtectionEnabled = enabled,
                enabledAtEpochMillis = if (enabled) timestampEpochMillis else statusFlow.value.enabledAtEpochMillis,
                updatedAtEpochMillis = timestampEpochMillis,
            )
        }
        override suspend fun updateDeviceCapabilities(
            isDeviceAdminActive: Boolean,
            isAccessibilityServiceEnabled: Boolean,
            isVpnProtectionEnabled: Boolean,
            timestampEpochMillis: Long,
        ) {
            statusFlow.value = statusFlow.value.copy(
                isDeviceAdminActive = isDeviceAdminActive,
                isAccessibilityServiceEnabled = isAccessibilityServiceEnabled,
                isVpnProtectionEnabled = isVpnProtectionEnabled,
                updatedAtEpochMillis = timestampEpochMillis,
            )
        }
        override fun observeDisableHistory(): Flow<List<DisableHistoryRecord>> = MutableStateFlow(emptyList())
        override suspend fun getDisableHistoryCount(): Int = 0
        override suspend fun recordDisableEvent(record: DisableHistoryRecord): Long = 1L
        override suspend fun pruneDisableHistoryOlderThan(cutoffEpochMillis: Long): Int = 0
        override suspend fun clearDisableHistory() {}
    }
}
