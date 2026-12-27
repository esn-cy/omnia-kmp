package org.esncy.omnia.library.firebase

import android.os.Bundle
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.crashlytics.crashlytics
import com.google.firebase.perf.FirebasePerformance
import com.google.firebase.perf.metrics.Trace
import com.google.firebase.perf.performance
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AndroidFirebaseTest {
    private lateinit var mockAnalytics: FirebaseAnalytics
    private lateinit var mockCrashlytics: FirebaseCrashlytics
    private lateinit var mockPerformance: FirebasePerformance
    private lateinit var mockTrace: Trace

    @BeforeTest
    fun setUp() {
        mockAnalytics = mockk(relaxed = true)
        mockCrashlytics = mockk(relaxed = true)
        mockPerformance = mockk(relaxed = true)
        mockTrace = mockk(relaxed = true)

        mockkStatic("com.google.firebase.analytics.AnalyticsKt")
        mockkStatic("com.google.firebase.crashlytics.FirebaseCrashlyticsKt")
        mockkStatic("com.google.firebase.perf.PerformanceKt")

        every { Firebase.analytics } returns mockAnalytics
        every { Firebase.crashlytics } returns mockCrashlytics
        every { Firebase.performance } returns mockPerformance
        every { mockPerformance.newTrace(any()) } returns mockTrace
    }

    @AfterTest
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun initializeAndPerformanceTraceAndMeasureDelegateToFirebase() {
        OmniaFirebase.initialize()
        OmniaFirebase.setPerformanceCollectionEnabled(true)
        verify { mockPerformance.isPerformanceCollectionEnabled = true }

        val trace = OmniaFirebase.newTrace("sync_job")
        trace.start()
        trace.putMetric("items", 10L)
        trace.incrementMetric("items")
        trace.incrementMetric("items", 5L)
        trace.putAttribute("env", "prod")
        trace.removeAttribute("env")
        trace.stop()

        verify {
            mockPerformance.newTrace("sync_job")
            mockTrace.start()
            mockTrace.putMetric("items", 10L)
            mockTrace.incrementMetric("items", 1L)
            mockTrace.incrementMetric("items", 5L)
            mockTrace.putAttribute("env", "prod")
            mockTrace.removeAttribute("env")
            mockTrace.stop()
        }

        val value = OmniaFirebase.measure("calc") { t ->
            t.putAttribute("k", "v")
            99
        }
        assertEquals(99, value)

        assertFailsWith<IllegalStateException> {
            OmniaFirebase.measure("failing_trace") {
                throw IllegalStateException("fail")
            }
        }
        // start & stop called 3 times total (manual + calc + failing_trace)
        verify(exactly = 3) { mockTrace.start() }
        verify(exactly = 3) { mockTrace.stop() }
    }

    @Test
    fun analyticsEventsScreenViewsUserIDAndPropertiesDelegateCorrectly() {
        val bundleSlot = slot<Bundle>()
        every { mockAnalytics.logEvent(any(), capture(bundleSlot)) } just runs

        val customObj = object {
            override fun toString(): String = "custom-val"
        }
        OmniaFirebase.logEvent(
            name = "checkout",
            params = mapOf(
                "str" to "abc",
                "int" to 7,
                "long" to 8L,
                "double" to 1.5,
                "float" to 2.5f,
                "bool" to true,
                "other" to customObj,
            ),
        )
        assertEquals("abc", bundleSlot.captured.getString("str"))
        assertEquals(7L, bundleSlot.captured.getLong("int"))
        assertEquals(8L, bundleSlot.captured.getLong("long"))
        assertEquals(1.5, bundleSlot.captured.getDouble("double"))
        assertEquals(2.5, bundleSlot.captured.getDouble("float"))
        assertEquals(true, bundleSlot.captured.getBoolean("bool"))
        assertEquals("custom-val", bundleSlot.captured.getString("other"))

        OmniaFirebase.logEvent("app_open")
        assertTrue(bundleSlot.captured.isEmpty)

        OmniaFirebase.logScreenView("HomeScreen", "HomeActivity")
        assertEquals("HomeScreen", bundleSlot.captured.getString("screen_name"))
        assertEquals("HomeActivity", bundleSlot.captured.getString("screen_class"))

        OmniaFirebase.logScreenView("SettingsScreen")
        assertEquals("SettingsScreen", bundleSlot.captured.getString("screen_name"))
        assertNull(bundleSlot.captured.getString("screen_class"))

        OmniaFirebase.setUserId("user-42")
        OmniaFirebase.setUserId(null)
        OmniaFirebase.setUserProperty("role", "volunteer")
        OmniaFirebase.setAnalyticsCollectionEnabled(false)

        verify {
            mockAnalytics.setUserId("user-42")
            mockCrashlytics.setUserId("user-42")
            mockAnalytics.setUserId(null)
            mockCrashlytics.setUserId("")
            mockAnalytics.setUserProperty("role", "volunteer")
            mockAnalytics.setAnalyticsCollectionEnabled(false)
        }
    }

    @Test
    fun crashlyticsLoggingExceptionsAndAllCustomKeyOverloadsDelegateCorrectly() {
        val ex = RuntimeException("boom")
        OmniaFirebase.recordException(ex)
        OmniaFirebase.log("step 1")
        OmniaFirebase.setCustomKey("s", "v")
        OmniaFirebase.setCustomKey("b", true)
        OmniaFirebase.setCustomKey("i", 1)
        OmniaFirebase.setCustomKey("l", 2L)
        OmniaFirebase.setCustomKey("d", 3.14)
        OmniaFirebase.setCrashlyticsCollectionEnabled(true)

        verify {
            mockCrashlytics.recordException(ex)
            mockCrashlytics.log("step 1")
            mockCrashlytics.setCustomKey("s", "v")
            mockCrashlytics.setCustomKey("b", true)
            mockCrashlytics.setCustomKey("i", 1)
            mockCrashlytics.setCustomKey("l", 2L)
            mockCrashlytics.setCustomKey("d", 3.14)
            mockCrashlytics.isCrashlyticsCollectionEnabled = true
        }
    }
}
