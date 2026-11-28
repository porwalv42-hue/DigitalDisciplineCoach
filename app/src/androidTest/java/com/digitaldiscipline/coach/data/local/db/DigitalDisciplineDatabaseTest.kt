package com.digitaldiscipline.coach.data.local.db

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.digitaldiscipline.coach.data.local.db.entity.DetectedContentEventEntity
import com.digitaldiscipline.coach.data.local.db.entity.DisableHistoryEntity
import com.digitaldiscipline.coach.data.local.db.entity.ProtectionStateEntity
import com.digitaldiscipline.coach.data.local.db.entity.QuoteEntity
import com.digitaldiscipline.coach.data.local.db.entity.StreakEntity
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DigitalDisciplineDatabaseTest {

    private lateinit var database: DigitalDisciplineDatabase

    @Before
    fun createDatabase() {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            DigitalDisciplineDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun quotesDaoSupportsUniqueSeedingCategoryFilteringAndRandomSelection() = runBlocking {
        val dao = database.quoteDao()
        val quotes = listOf(
            QuoteEntity(text = "Steady habits build calm strength.", category = QuoteCategory.DISCIPLINE),
            QuoteEntity(text = "Protect your peace each morning.", category = QuoteCategory.MENTAL_PEACE),
        )
        dao.insertAllIgnoreConflicts(quotes)
        dao.insertAllIgnoreConflicts(quotes)

        assertEquals(2, dao.getCount())
        assertEquals(1, dao.observeByCategory(QuoteCategory.DISCIPLINE).first().size)
        assertNotNull(dao.getRandomQuote())
        assertEquals(QuoteCategory.MENTAL_PEACE, dao.getRandomQuoteByCategory(QuoteCategory.MENTAL_PEACE)?.category)
    }

    @Test
    fun streakProtectionDisableHistoryAndDetectedEventsPersistLocally() = runBlocking {
        val today = LocalDate.of(2026, 11, 28)

        database.streakDao().upsert(
            StreakEntity(
                currentStreakDays = 7,
                longestStreakDays = 14,
                streakStartDate = today.minusDays(7),
                lastEvaluatedDate = today,
                updatedAtEpochMillis = 1_000L,
            ),
        )
        val streak = database.streakDao().getStreak(StreakEntity.SINGLETON_ID)
        assertEquals(7, streak?.currentStreakDays)
        assertEquals(14, streak?.longestStreakDays)

        database.protectionStateDao().upsert(
            ProtectionStateEntity(
                isProtectionEnabled = true,
                enabledAtEpochMillis = 2_000L,
                updatedAtEpochMillis = 2_000L,
            ),
        )
        assertTrue(database.protectionStateDao().getProtectionState(ProtectionStateEntity.SINGLETON_ID)?.isProtectionEnabled == true)

        database.disableHistoryDao().insert(
            DisableHistoryEntity(
                disabledAtEpochMillis = 3_000L,
                disabledLocalDate = LocalDate.of(2026, 11, 25),
                dayOfWeek = DayOfWeek.WEDNESDAY,
                localTimeIso = "11:00:00",
                wasWithinAllowedWindow = true,
                completedMotivationalSteps = 3,
                previousStreakDays = 7,
            ),
        )
        assertEquals(1, database.disableHistoryDao().getCount())

        database.detectedContentEventDao().insert(
            DetectedContentEventEntity(
                detectedAtEpochMillis = 4_000L,
                detectedLocalDate = today,
                matchedDomain = "example.invalid",
                source = DetectionSource.VPN,
                interventionShown = true,
            ),
        )
        assertEquals(1, database.detectedContentEventDao().getCount())
    }
}
