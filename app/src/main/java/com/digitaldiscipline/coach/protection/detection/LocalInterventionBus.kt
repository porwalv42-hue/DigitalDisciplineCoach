package com.digitaldiscipline.coach.protection.detection

import com.digitaldiscipline.coach.domain.detection.InterventionTrigger
import com.digitaldiscipline.coach.domain.detection.TriggeredIntervention
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.CopyOnWriteArraySet
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Callback interface allowing Prompt 09's full-screen calm intervention launcher
 * to attach directly to detected content events without coupling Prompt 08 to overlay UI.
 */
fun interface InterventionListener {
    fun onInterventionTriggered(intervention: TriggeredIntervention)
}

/**
 * Local in-process event bus implementing [InterventionTrigger].
 *
 * Publishes every confirmed intervention to reactive Kotlin flows ([interventions] and
 * [latestIntervention]) as well as any registered synchronous [InterventionListener]s.
 */
@Singleton
class LocalInterventionBus @Inject constructor() : InterventionTrigger {

    private val _interventions = MutableSharedFlow<TriggeredIntervention>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val interventions: SharedFlow<TriggeredIntervention> = _interventions.asSharedFlow()

    private val _latestIntervention = MutableStateFlow<TriggeredIntervention?>(null)
    val latestIntervention: StateFlow<TriggeredIntervention?> = _latestIntervention.asStateFlow()

    private val listeners = CopyOnWriteArraySet<InterventionListener>()

    override fun onContentDetected(intervention: TriggeredIntervention) {
        _latestIntervention.value = intervention
        _interventions.tryEmit(intervention)
        listeners.forEach { listener ->
            runCatching { listener.onInterventionTriggered(intervention) }
        }
    }

    fun registerListener(listener: InterventionListener) {
        listeners.add(listener)
    }

    fun unregisterListener(listener: InterventionListener) {
        listeners.remove(listener)
    }

    fun clearLatestIntervention() {
        _latestIntervention.value = null
    }
}
