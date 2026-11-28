package com.digitaldiscipline.coach.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.digitaldiscipline.coach.data.local.db.dao.DetectedContentEventDao
import com.digitaldiscipline.coach.data.local.db.dao.DisableHistoryDao
import com.digitaldiscipline.coach.data.local.db.dao.ProtectionStateDao
import com.digitaldiscipline.coach.data.local.db.dao.QuoteDao
import com.digitaldiscipline.coach.data.local.db.dao.StreakDao
import com.digitaldiscipline.coach.data.local.db.entity.DetectedContentEventEntity
import com.digitaldiscipline.coach.data.local.db.entity.DisableHistoryEntity
import com.digitaldiscipline.coach.data.local.db.entity.ProtectionStateEntity
import com.digitaldiscipline.coach.data.local.db.entity.QuoteEntity
import com.digitaldiscipline.coach.data.local.db.entity.StreakEntity
import com.digitaldiscipline.coach.data.local.preferences.UserPreferencesDataSource
import com.digitaldiscipline.coach.domain.model.DetectedContentEvent
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.model.DisableHistoryRecord
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import com.digitaldiscipline.coach.domain.model.StreakData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class PersistenceRepositoriesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `streak repository preserves longest streak on reset and enforces non-negative counts`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = StreakRepositoryImpl(FakeStreakDao(), dispatcher)

        repository.saveStreakData(
            StreakData(
                currentStreakDays = 12,
                longestStreakDays = 5,
                streakStartDate = LocalDate.of(2026, 11, 16),
                lastEvaluatedDate = LocalDate.of(2026, 11, 28),
                updatedAtEpochMillis = 100L,
            ),
        )
        val saved = repository.getStreakData()
        assertEquals(12, saved.currentStreakDays)
        assertEquals(12, saved.longestStreakDays)

        val relapseDate = LocalDate.of(2026, 11, 28)
        repository.resetCurrentStreak(relapseDate = relapseDate, updatedAtEpochMillis = 200L)

        val reset = repository.getStreakData()
        assertEquals(0, reset.currentStreakDays)
        assertEquals(12, reset.longestStreakDays)
        assertEquals(relapseDate, reset.lastRelapseDate)
    }

    @Test
    fun `protection repository mirrors enabled flag to DataStore and records disable history`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val preferencesFile = File(tempFolder.newFolder(), "protection_repo.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { preferencesFile },
        )
        val prefsDataSource = UserPreferencesDataSource(dataStore)
        val repository = ProtectionRepositoryImpl(
            protectionStateDao = FakeProtectionStateDao(),
            disableHistoryDao = FakeDisableHistoryDao(),
            userPreferencesDataSource = prefsDataSource,
            ioDispatcher = dispatcher,
        )

        repository.setProtectionEnabled(enabled = true, timestampEpochMillis = 500L)
        assertTrue(repository.getProtectionStatus().isProtectionEnabled)
        assertTrue(prefsDataSource.getPreferences().isProtectionEnabled)

        repository.recordDisableEvent(
            DisableHistoryRecord(
                disabledAtEpochMillis = 900L,
                disabledLocalDate = LocalDate.of(2026, 11, 25),
                dayOfWeek = DayOfWeek.WEDNESDAY,
                localTimeIso = "14:15:00",
                wasWithinAllowedWindow = true,
                completedMotivationalSteps = 3,
                previousStreakDays = 9,
            ),
        )
        repository.setProtectionEnabled(enabled = false, timestampEpochMillis = 900L)

        assertFalse(repository.getProtectionStatus().isProtectionEnabled)
        assertFalse(prefsDataSource.getPreferences().isProtectionEnabled)
        assertEquals(1, repository.getDisableHistoryCount())
        assertEquals(1, repository.pruneDisableHistoryOlderThan(cutoffEpochMillis = 1_000L))
        assertEquals(0, repository.getDisableHistoryCount())
    }

    @Test
    fun `detected event repository sanitizes raw URLs to hostnames and supports pruning`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = DetectedEventRepositoryImpl(FakeDetectedContentEventDao(), dispatcher)

        repository.recordDetectedEvent(
            DetectedContentEvent(
                detectedAtEpochMillis = 1_000L,
                detectedLocalDate = LocalDate.of(2026, 11, 28),
                matchedDomain = "https://www.Blocked-Site.example/watch?v=secret123#top",
                source = DetectionSource.ACCESSIBILITY,
                interventionShown = true,
            ),
        )

        val recent = repository.observeRecentEvents(limit = 10).first()
        assertEquals(1, recent.size)
        assertEquals("blocked-site.example", recent.first().matchedDomain)

        val pruned = repository.pruneEventsOlderThan(cutoffEpochMillis = 2_000L)
        assertEquals(1, pruned)
        assertEquals(0, repository.getEventCount())
    }

    @Test
    fun `quote repository seeds without duplicating existing texts`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = QuoteRepositoryImpl(FakeQuoteDao(), dispatcher)

        val seed = listOf(
            Quote(text = "Calm mind, steady choices.", category = QuoteCategory.MENTAL_PEACE),
            Quote(text = "Respect your future self.", category = QuoteCategory.SELF_RESPECT),
        )
        repository.seedQuotesIfAbsent(seed)
        repository.seedQuotesIfAbsent(seed)

        assertEquals(2, repository.getQuoteCount())
        assertEquals(1, repository.observeQuotesByCategory(QuoteCategory.SELF_RESPECT).first().size)
    }

    private class FakeStreakDao : StreakDao {
        private val state = MutableStateFlow<StreakEntity?>(null)
        override fun observeStreak(id: Int): Flow<StreakEntity?> = state
        override suspend fun getStreak(id: Int): StreakEntity? = state.value
        override suspend fun upsert(entity: StreakEntity) { state.value = entity }
        override suspend fun deleteAll() { state.value = null }
    }

    private class FakeProtectionStateDao : ProtectionStateDao {
        private val state = MutableStateFlow<ProtectionStateEntity?>(null)
        override fun observeProtectionState(id: Int): Flow<ProtectionStateEntity?> = state
        override suspend fun getProtectionState(id: Int): ProtectionStateEntity? = state.value
        override suspend fun upsert(entity: ProtectionStateEntity) { state.value = entity }
        override suspend fun deleteAll() { state.value = null }
    }

    private class FakeDisableHistoryDao : DisableHistoryDao {
        private var nextId = 1L
        private val records = MutableStateFlow<List<DisableHistoryEntity>>(emptyList())
        override fun observeAllDescending(): Flow<List<DisableHistoryEntity>> =
            records.map { list -> list.sortedByDescending { it.disabledAtEpochMillis } }
        override suspend fun getCount(): Int = records.value.size
        override suspend fun insert(entity: DisableHistoryEntity): Long {
            val id = nextId++
            records.value = records.value + entity.copy(id = id)
            return id
        }
        override suspend fun deleteOlderThan(cutoffEpochMillis: Long): Int {
            val before = records.value.size
            records.value = records.value.filterNot { it.disabledAtEpochMillis < cutoffEpochMillis }
            return before - records.value.size
        }
        override suspend fun deleteAll() { records.value = emptyList() }
    }

    private class FakeDetectedContentEventDao : DetectedContentEventDao {
        private var nextId = 1L
        private val events = MutableStateFlow<List<DetectedContentEventEntity>>(emptyList())
        override fun observeRecent(limit: Int): Flow<List<DetectedContentEventEntity>> =
            events.map { list -> list.sortedByDescending { it.detectedAtEpochMillis }.take(limit) }
        override suspend fun getCount(): Int = events.value.size
        override suspend fun insert(entity: DetectedContentEventEntity): Long {
            val id = nextId++
            events.value = events.value + entity.copy(id = id)
            return id
        }
        override suspend fun deleteOlderThan(cutoffEpochMillis: Long): Int {
            val before = events.value.size
            events.value = events.value.filterNot { it.detectedAtEpochMillis < cutoffEpochMillis }
            return before - events.value.size
        }
        override suspend fun deleteAll() { events.value = emptyList() }
    }

    private class FakeQuoteDao : QuoteDao {
        private var nextId = 1L
        private val quotes = MutableStateFlow<List<QuoteEntity>>(emptyList())
        override fun observeAll(): Flow<List<QuoteEntity>> = quotes
        override fun observeByCategory(category: QuoteCategory): Flow<List<QuoteEntity>> =
            quotes.map { list -> list.filter { it.category == category } }
        override suspend fun getAll(): List<QuoteEntity> = quotes.value
        override suspend fun getByCategory(category: QuoteCategory): List<QuoteEntity> =
            quotes.value.filter { it.category == category }
        override suspend fun getCount(): Int = quotes.value.size
        override suspend fun getRandomQuote(): QuoteEntity? = quotes.value.firstOrNull()
        override suspend fun getRandomQuoteByCategory(category: QuoteCategory): QuoteEntity? =
            quotes.value.firstOrNull { it.category == category }
        override suspend fun insertAllIgnoreConflicts(quotes: List<QuoteEntity>) {
            val existingTexts = this.quotes.value.mapTo(mutableSetOf()) { it.text }
            val additions = quotes.filter { it.text !in existingTexts }.map { it.copy(id = nextId++) }
            this.quotes.value = this.quotes.value + additions
        }
        override suspend fun upsertAll(quotes: List<QuoteEntity>) {
            insertAllIgnoreConflicts(quotes)
        }
        override suspend fun markShown(quoteId: Long, shownAtEpochMillis: Long) {
            quotes.value = quotes.value.map {
                if (it.id == quoteId) it.copy(lastShownAtEpochMillis = shownAtEpochMillis) else it
            }
        }
        override suspend fun deleteCustomQuotes() {
            quotes.value = quotes.value.filterNot { it.isCustom }
        }
        override suspend fun deleteAll() { quotes.value = emptyList() }
    }
}
