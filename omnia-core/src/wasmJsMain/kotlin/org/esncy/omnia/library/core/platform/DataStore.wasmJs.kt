package org.esncy.omnia.library.core.platform

import kotlinx.browser.localStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.esncy.omnia.library.core.network.omniaJson

actual fun createPreferencesStore(name: String): PreferencesStore =
    WebPreferencesStore(name)

internal class WebPreferencesStore(
    name: String,
) : PreferencesStore {
    private val prefix = "$name:"
    private val entries = MutableStateFlow(readInitialEntries())

    override val data: Flow<PreferencesSnapshot> = entries.map { map ->
        WebPreferencesSnapshot(map)
    }

    override suspend fun edit(block: (MutablePreferences) -> Unit) {
        val updated = entries.value.toMutableMap()
        block(WebMutablePreferences(prefix, updated))
        entries.value = updated.toMap()
    }

    private fun readInitialEntries(): Map<String, String> {
        val result = mutableMapOf<String, String>()
        for (i in 0 until localStorage.length) {
            val fullKey = localStorage.key(i) ?: continue
            if (fullKey.startsWith(prefix)) {
                val value = localStorage.getItem(fullKey)
                if (value != null) {
                    result[fullKey.removePrefix(prefix)] = value
                }
            }
        }
        return result
    }
}

private class WebPreferencesSnapshot(
    private val map: Map<String, String>,
) : PreferencesSnapshot {
    @Suppress("UNCHECKED_CAST")
    override fun <T> get(key: PreferenceKey<T>): T? {
        val raw = map[key.name] ?: return null
        return when (key) {
            is StringKey -> raw as T?
            is IntKey -> raw.toIntOrNull() as T?
            is BooleanKey -> raw.toBooleanStrictOrNull() as T?
            is StringSetKey -> runCatching {
                omniaJson.decodeFromString<Set<String>>(raw)
            }.getOrNull() as T?
        }
    }
}

private class WebMutablePreferences(
    private val prefix: String,
    private val map: MutableMap<String, String>,
) : MutablePreferences {
    @Suppress("UNCHECKED_CAST")
    override fun <T> set(key: PreferenceKey<T>, value: T) {
        val encoded = when (key) {
            is StringKey -> value as String
            is IntKey -> (value as Int).toString()
            is BooleanKey -> (value as Boolean).toString()
            is StringSetKey -> omniaJson.encodeToString(value as Set<String>)
        }
        map[key.name] = encoded
        localStorage.setItem(prefix + key.name, encoded)
    }

    override fun <T> remove(key: PreferenceKey<T>) {
        map.remove(key.name)
        localStorage.removeItem(prefix + key.name)
    }
}
