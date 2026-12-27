package org.esncy.omnia.library.core

import kotlinx.browser.localStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.esncy.omnia.library.core.platform.booleanPreferenceKey
import org.esncy.omnia.library.core.platform.createPreferencesStore
import org.esncy.omnia.library.core.platform.intPreferenceKey
import org.esncy.omnia.library.core.platform.stringPreferenceKey
import org.esncy.omnia.library.core.platform.stringSetPreferenceKey
import org.esncy.omnia.library.core.updates.UpdateChecker
import org.esncy.omnia.library.core.updates.UpdateResult
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class WASMCoreIntegrationTest {
    @BeforeTest
    fun clearStorage() {
        localStorage.clear()
    }

    @Test
    fun webPreferencesStoreRoundTripsAllKeyTypesAndIsolatesNamespaces() = runTest {
        val storeA = createPreferencesStore("nsA")
        val storeB = createPreferencesStore("nsB")

        val strKey = stringPreferenceKey("token")
        val intKey = intPreferenceKey("retries")
        val boolKey = booleanPreferenceKey("enabled")
        val setKey = stringSetPreferenceKey("perms")

        storeA.edit { prefs ->
            prefs[strKey] = "abc"
            prefs[intKey] = 3
            prefs[boolKey] = true
            prefs[setKey] = setOf("read", "write")
        }

        val snapA = storeA.data.first()
        assertEquals("abc", snapA[strKey])
        assertEquals(3, snapA[intKey])
        assertEquals(true, snapA[boolKey])
        assertEquals(setOf("read", "write"), snapA[setKey])

        // Namespace isolation
        val snapB = storeB.data.first()
        assertNull(snapB[strKey])

        // Reloading a new store instance with the same name reads persisted localStorage values
        val reloaded = createPreferencesStore("nsA")
        val snapReloaded = reloaded.data.first()
        assertEquals("abc", snapReloaded[strKey])
        assertEquals(3, snapReloaded[intKey])
        assertEquals(true, snapReloaded[boolKey])
        assertEquals(setOf("read", "write"), snapReloaded[setKey])

        // Removing deletes from snapshot and localStorage
        storeA.edit { prefs ->
            prefs.remove(strKey)
            prefs.remove(intKey)
        }
        val afterRemove = storeA.data.first()
        assertNull(afterRemove[strKey])
        assertNull(afterRemove[intKey])
        assertNull(localStorage.getItem("nsA:token"))
    }

    @Test
    fun webPreferencesStoreHandlesMalformedStoredValuesGracefully() = runTest {
        localStorage.setItem("corrupt:count", "not-an-int")
        localStorage.setItem("corrupt:flag", "not-a-bool")
        localStorage.setItem("corrupt:tags", "{broken json")

        val store = createPreferencesStore("corrupt")
        val snap = store.data.first()

        assertNull(snap[intPreferenceKey("count")])
        assertNull(snap[booleanPreferenceKey("flag")])
        assertNull(snap[stringSetPreferenceKey("tags")])
    }

    @Test
    fun wasmUpdateCheckerAlwaysReportsNoUpdate() = runTest {
        val checker = UpdateChecker()
        val result = checker.checkForUpdate(null)
        assertEquals(UpdateResult(isUpdateAvailable = false), result)
        assertFalse(result.isUpdateAvailable)
        checker.startUpdateFlow(result, null)
    }
}
