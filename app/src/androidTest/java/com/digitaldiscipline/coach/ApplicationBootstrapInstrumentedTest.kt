package com.digitaldiscipline.coach

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ApplicationBootstrapInstrumentedTest {

    @Test
    fun useAppContextMatchesBuildConfigAndApplicationClass() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(BuildConfig.APPLICATION_ID, appContext.packageName)
        assertTrue(appContext.applicationContext is DigitalDisciplineApplication)
    }
}
