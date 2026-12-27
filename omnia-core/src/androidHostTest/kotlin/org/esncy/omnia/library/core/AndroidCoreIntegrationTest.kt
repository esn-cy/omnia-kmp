package org.esncy.omnia.library.core

import android.app.Activity
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.testing.FakeAppUpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.esncy.omnia.library.core.network.createPublicHttpClient
import org.esncy.omnia.library.core.platform.ContextProvider
import org.esncy.omnia.library.core.platform.booleanPreferenceKey
import org.esncy.omnia.library.core.platform.createPreferencesStore
import org.esncy.omnia.library.core.platform.intPreferenceKey
import org.esncy.omnia.library.core.platform.stringPreferenceKey
import org.esncy.omnia.library.core.platform.stringSetPreferenceKey
import org.esncy.omnia.library.core.updates.UpdateChecker
import org.esncy.omnia.library.core.updates.UpdateResult
import org.esncy.omnia.library.core.updates.UpdateUIState
import org.esncy.omnia.library.core.updates.UpdateViewModel
import org.esncy.omnia.library.core.updates.appUpdateManagerFactory
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AndroidCoreIntegrationTest {
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        appUpdateManagerFactory = AppUpdateManagerFactory::create
        Dispatchers.resetMain()
    }

    private fun resetContextProvider() {
        val field = ContextProvider::class.java.getDeclaredField("appContext")
        field.isAccessible = true
        field.set(ContextProvider, null)
    }

    @Test
    fun contextProviderThrowsBeforeInitAndStoresApplicationContext() {
        resetContextProvider()
        assertFailsWith<IllegalStateException> { ContextProvider.get() }

        val appContext = ApplicationProvider.getApplicationContext<Context>()
        ContextProvider.init(appContext)
        assertSame(appContext.applicationContext, ContextProvider.get())
    }

    @Test
    fun defaultPublicHTTPClientUsesAndroidEngine() {
        val client = createPublicHttpClient()
        assertNotNull(client())
        client().close()
    }

    @Test
    fun androidPreferencesStorePersistsUpdatesAndRemovesAllKeyTypes() = runTest {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        ContextProvider.init(appContext)

        val store = createPreferencesStore("test_prefs_${System.nanoTime()}.preferences_pb")
        val nameKey = stringPreferenceKey("name")
        val countKey = intPreferenceKey("count")
        val flagKey = booleanPreferenceKey("flag")
        val tagsKey = stringSetPreferenceKey("tags")

        val initial = store.data.first()
        assertNull(initial[nameKey])
        assertNull(initial[countKey])
        assertNull(initial[flagKey])
        assertNull(initial[tagsKey])

        store.edit { prefs ->
            prefs[nameKey] = "Andy"
            prefs[countKey] = 42
            prefs[flagKey] = true
            prefs[tagsKey] = setOf("admin", "volunteer")
        }

        val afterWrite = store.data.first()
        assertEquals("Andy", afterWrite[nameKey])
        assertEquals(42, afterWrite[countKey])
        assertEquals(true, afterWrite[flagKey])
        assertEquals(setOf("admin", "volunteer"), afterWrite[tagsKey])

        store.edit { prefs ->
            prefs[nameKey] = "Updated"
            prefs.remove(countKey)
            prefs.remove(flagKey)
            prefs.remove(tagsKey)
        }

        val afterRemove = store.data.first()
        assertEquals("Updated", afterRemove[nameKey])
        assertNull(afterRemove[countKey])
        assertNull(afterRemove[flagKey])
        assertNull(afterRemove[tagsKey])
    }

    @Test
    fun updateViewModelAndCheckerHandleAvailableUpdateAndStartFlow() = runTest(testDispatcher) {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        ContextProvider.init(appContext)

        val fakeManager = FakeAppUpdateManager(appContext).apply {
            setUpdateAvailable(200)
        }
        appUpdateManagerFactory = { fakeManager }

        val vm = UpdateViewModel()
        vm.checkForUpdate()
        // Duplicate call while Loading should be ignored
        assertEquals(UpdateUIState.Loading, vm.state.value)
        vm.checkForUpdate()

        advanceUntilIdle()
        val success = assertIs<UpdateUIState.Success>(vm.state.value)
        assertTrue(success.result.isUpdateAvailable)
        assertNotNull(success.result.updateInfo)

        // Start update flow with a Robolectric Activity
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        vm.startUpdateFlow(activity)

        // Edge cases on UpdateChecker.startUpdateFlow: null context or wrong updateInfo type
        val checker = UpdateChecker()
        checker.startUpdateFlow(success.result, context = null)
        checker.startUpdateFlow(
            UpdateResult(isUpdateAvailable = true, updateInfo = "wrong-type"),
            context = activity
        )
    }

    @Test
    fun updateViewModelHandlesNoUpdateAndErrors() = runTest(testDispatcher) {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        ContextProvider.init(appContext)

        val fakeManager = FakeAppUpdateManager(appContext).apply {
            setUpdateNotAvailable()
        }
        appUpdateManagerFactory = { fakeManager }

        val vm = UpdateViewModel()
        vm.checkForUpdate(appContext)
        advanceUntilIdle()

        val success = assertIs<UpdateUIState.Success>(vm.state.value)
        assertFalse(success.result.isUpdateAvailable)
        // startUpdateFlow does nothing when no update is available
        vm.startUpdateFlow(null)

        // Error with message
        appUpdateManagerFactory = { throw RuntimeException("Play Store unavailable") }
        vm.checkForUpdate(appContext)
        advanceUntilIdle()
        val errorWithMsg = assertIs<UpdateUIState.Error>(vm.state.value)
        assertEquals("Play Store unavailable", errorWithMsg.message)

        // Error with null message falls back to default copy
        appUpdateManagerFactory = { throw RuntimeException() }
        vm.checkForUpdate(appContext)
        advanceUntilIdle()
        val errorDefault = assertIs<UpdateUIState.Error>(vm.state.value)
        assertEquals("An error occurred while checking for updates.", errorDefault.message)
    }
}
