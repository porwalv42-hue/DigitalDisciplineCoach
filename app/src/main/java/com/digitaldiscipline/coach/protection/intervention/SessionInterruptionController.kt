package com.digitaldiscipline.coach.protection.intervention

import android.content.Context
import android.content.Intent
import com.digitaldiscipline.coach.presentation.MainActivity
import com.digitaldiscipline.coach.protection.accessibility.CoachAccessibilityService
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates safe, non-root browsing session interruption and Home screen routing
 * when adult content is detected or when the user closes the full-screen intervention.
 */
@Singleton
class SessionInterruptionController @Inject constructor() {

    /**
     * Interrupts the foreground browsing session via [CoachAccessibilityService] global
     * actions when connected.
     */
    fun interruptBrowsingSession(): Boolean =
        CoachAccessibilityService.interruptBrowsingSession()

    /**
     * Interrupts any active browsing session and navigates cleanly to the device Home screen.
     */
    fun returnToDeviceHome(context: Context) {
        CoachAccessibilityService.interruptBrowsingSession()
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(homeIntent) }
    }

    /**
     * Interrupts any active browsing session and opens Digital Discipline Coach's Home screen.
     */
    fun openCoachHome(context: Context) {
        CoachAccessibilityService.interruptBrowsingSession()
        val coachIntent = Intent(context.applicationContext, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        }
        runCatching { context.startActivity(coachIntent) }
    }
}
