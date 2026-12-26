package org.esncy.omnia.library.core.platform

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okio.Path.Companion.toPath
import androidx.datastore.preferences.core.MutablePreferences as AndroidxMutablePreferences

actual fun createPreferencesStore(name: String): PreferencesStore =
    MobilePreferencesStore(name)

internal class MobilePreferencesStore(
    name: String,
) : PreferencesStore {
    private val dataStore: DataStore<Preferences> = createPreferencesDataStore(name)

    override val data: Flow<PreferencesSnapshot> = dataStore.data.map { prefs ->
        MobilePreferencesSnapshot(prefs)
    }

    override suspend fun edit(block: (MutablePreferences) -> Unit) {
        dataStore.edit { mutablePrefs ->
            block(MobileMutablePreferences(mutablePrefs))
        }
    }
}

private class MobilePreferencesSnapshot(
    private val prefs: Preferences,
) : PreferencesSnapshot {
    @Suppress("UNCHECKED_CAST")
    override fun <T> get(key: PreferenceKey<T>): T? = when (key) {
        is StringKey -> prefs[stringPreferencesKey(key.name)] as T?
        is IntKey -> prefs[intPreferencesKey(key.name)] as T?
        is BooleanKey -> prefs[booleanPreferencesKey(key.name)] as T?
        is StringSetKey -> prefs[stringSetPreferencesKey(key.name)] as T?
    }
}

private class MobileMutablePreferences(
    private val prefs: AndroidxMutablePreferences,
) : MutablePreferences {
    @Suppress("UNCHECKED_CAST")
    override fun <T> set(key: PreferenceKey<T>, value: T) {
        when (key) {
            is StringKey -> prefs[stringPreferencesKey(key.name)] = value as String
            is IntKey -> prefs[intPreferencesKey(key.name)] = value as Int
            is BooleanKey -> prefs[booleanPreferencesKey(key.name)] = value as Boolean
            is StringSetKey -> prefs[stringSetPreferencesKey(key.name)] = value as Set<String>
        }
    }

    override fun <T> remove(key: PreferenceKey<T>) {
        when (key) {
            is StringKey -> prefs.remove(stringPreferencesKey(key.name))
            is IntKey -> prefs.remove(intPreferencesKey(key.name))
            is BooleanKey -> prefs.remove(booleanPreferencesKey(key.name))
            is StringSetKey -> prefs.remove(stringSetPreferencesKey(key.name))
        }
    }
}

internal expect fun createPreferencesDataStore(fileName: String): DataStore<Preferences>

internal fun createPreferencesDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = { producePath().toPath() }
    )
