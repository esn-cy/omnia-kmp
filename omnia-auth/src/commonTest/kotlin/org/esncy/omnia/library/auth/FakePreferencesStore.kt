package org.esncy.omnia.library.auth

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import org.esncy.omnia.library.core.platform.MutablePreferences
import org.esncy.omnia.library.core.platform.PreferenceKey
import org.esncy.omnia.library.core.platform.PreferencesSnapshot
import org.esncy.omnia.library.core.platform.PreferencesStore

internal class FakePreferencesStore(
    initial: Map<String, Any> = emptyMap(),
    private val readFailure: Throwable? = null,
    private val editFailure: Throwable? = null,
) : PreferencesStore {
    private val backing = MutableStateFlow(initial)

    override val data: Flow<PreferencesSnapshot> = if (readFailure != null) {
        flow { throw readFailure }
    } else {
        backing.map { map -> MapSnapshot(map) }
    }

    override suspend fun edit(block: (MutablePreferences) -> Unit) {
        if (editFailure != null) throw editFailure
        val copy = backing.value.toMutableMap()
        block(MapMutablePreferences(copy))
        backing.value = copy.toMap()
    }

    private class MapSnapshot(private val map: Map<String, Any>) : PreferencesSnapshot {
        @Suppress("UNCHECKED_CAST")
        override fun <T> get(key: PreferenceKey<T>): T? = map[key.name] as? T
    }

    private class MapMutablePreferences(private val map: MutableMap<String, Any>) :
        MutablePreferences {
        override fun <T> set(key: PreferenceKey<T>, value: T) {
            if (value == null) {
                map.remove(key.name)
            } else {
                map[key.name] = value
            }
        }

        override fun <T> remove(key: PreferenceKey<T>) {
            map.remove(key.name)
        }
    }
}
