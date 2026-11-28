package com.digitaldiscipline.coach.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/**
 * Central configuration and top-level delegate for Preferences DataStore.
 *
 * Keeping the `preferencesDataStore` property delegate as a top-level singleton
 * ensures only one active DataStore instance accesses the preferences file per process.
 */
object PreferencesConfig {
    const val DATASTORE_NAME: String = "digital_discipline_preferences"
}

val Context.digitalDisciplineDataStore: DataStore<Preferences> by preferencesDataStore(
    name = PreferencesConfig.DATASTORE_NAME,
)
