package org.esncy.omnia.library.core.platform

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

internal actual fun createPreferencesDataStore(fileName: String): DataStore<Preferences> {
    val context = ContextProvider.get()
    return createPreferencesDataStore(
        producePath = { context.filesDir.resolve(fileName).absolutePath }
    )
}
