package org.esncy.omnia.library.core.platform

import kotlinx.coroutines.flow.Flow

/**
 * Typed key for reading and writing values of type [T] in a [PreferencesStore].
 *
 * @param name Unique storage key name.
 */
sealed class PreferenceKey<T>(val name: String)

/** [PreferenceKey] for [String] values. */
class StringKey(name: String) : PreferenceKey<String>(name)

/** [PreferenceKey] for [Int] values. */
class IntKey(name: String) : PreferenceKey<Int>(name)

/** [PreferenceKey] for [Boolean] values. */
class BooleanKey(name: String) : PreferenceKey<Boolean>(name)

/** [PreferenceKey] for `Set<String>` values. */
class StringSetKey(name: String) : PreferenceKey<Set<String>>(name)

/** Creates a [StringKey] for [name]. */
fun stringPreferenceKey(name: String): StringKey = StringKey(name)

/** Creates an [IntKey] for [name]. */
fun intPreferenceKey(name: String): IntKey = IntKey(name)

/** Creates a [BooleanKey] for [name]. */
fun booleanPreferenceKey(name: String): BooleanKey = BooleanKey(name)

/** Creates a [StringSetKey] for [name]. */
fun stringSetPreferenceKey(name: String): StringSetKey = StringSetKey(name)

/**
 * Immutable snapshot of values stored in a [PreferencesStore].
 */
interface PreferencesSnapshot {
    /** Returns the stored value for [key], or `null` if unset or unreadable. */
    operator fun <T> get(key: PreferenceKey<T>): T?
}

/**
 * Mutable editor passed to [PreferencesStore.edit].
 */
interface MutablePreferences {
    /** Sets [key] to [value]. */
    operator fun <T> set(key: PreferenceKey<T>, value: T)

    /** Removes any stored value for [key]. */
    fun <T> remove(key: PreferenceKey<T>)
}

/**
 * Cross-platform reactive key-value preferences store.
 *
 * Backed by AndroidX DataStore on Android/iOS and browser `localStorage` on `wasmJs`.
 */
interface PreferencesStore {
    /** Reactive stream emitting a new [PreferencesSnapshot] whenever stored values change. */
    val data: Flow<PreferencesSnapshot>

    /** Atomically applies mutations to the store via [block]. */
    suspend fun edit(block: (MutablePreferences) -> Unit)
}

/**
 * Creates a platform-backed [PreferencesStore] scoped to [name].
 *
 * On Android, `ContextProvider.init(context)` must be called (typically in `Application.onCreate`)
 * before invoking this function. On iOS, the backing file is stored in `NSDocumentDirectory`.
 * On `wasmJs`, keys are stored in `localStorage` prefixed with `"$name:"`.
 *
 * @param name Preferences file name (mobile) or storage namespace (web).
 */
expect fun createPreferencesStore(name: String): PreferencesStore
