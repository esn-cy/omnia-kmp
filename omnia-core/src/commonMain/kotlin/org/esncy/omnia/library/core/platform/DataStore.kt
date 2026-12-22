package org.esncy.omnia.library.core.platform

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath

/**
 * Creates a platform-backed Preferences [DataStore] stored under [fileName].
 *
 * On Android, `ContextProvider.init(context)` must be called (typically in `Application.onCreate`)
 * before invoking this function.
 *
 * @param fileName Preferences file name.
 */
expect fun createPreferencesDataStore(fileName: String): DataStore<Preferences>

internal fun createPreferencesDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = { producePath().toPath() }
    )
