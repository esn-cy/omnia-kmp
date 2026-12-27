package org.esncy.omnia.library.firebase

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WASMFirebaseTest {
    @Test
    fun allOmniaFirebaseAPIsAreSafeNoOpsBeforeInitialization() {
        OmniaFirebase.initialize(webConfig = null)
        OmniaFirebase.setPerformanceCollectionEnabled(true)
        OmniaFirebase.setAnalyticsCollectionEnabled(true)
        OmniaFirebase.setCrashlyticsCollectionEnabled(true)

        OmniaFirebase.logEvent(
            name = "test_event",
            params = mapOf(
                "str" to "hello",
                "int" to 1,
                "long" to 2L,
                "double" to 3.5,
                "float" to 4.5f,
                "bool" to true,
            ),
        )
        OmniaFirebase.logScreenView("HomeScreen", "HomeActivity")
        OmniaFirebase.logScreenView("SettingsScreen")
        OmniaFirebase.setUserId("user-42")
        OmniaFirebase.setUserId(null)
        OmniaFirebase.setUserProperty("role", "volunteer")
        OmniaFirebase.setUserProperty("role", null)

        OmniaFirebase.log("breadcrumb")
        OmniaFirebase.setCustomKey("k_str", "v")
        OmniaFirebase.setCustomKey("k_bool", true)
        OmniaFirebase.setCustomKey("k_int", 10)
        OmniaFirebase.setCustomKey("k_long", 20L)
        OmniaFirebase.setCustomKey("k_double", 3.14)
        OmniaFirebase.recordException(IllegalStateException("non-fatal test"))
    }

    @Test
    fun traceAndMeasureReturnValueAndPropagateExceptions() {
        val trace = OmniaFirebase.newTrace("manual_trace")
        trace.start()
        trace.putMetric("items", 5L)
        trace.incrementMetric("items")
        trace.incrementMetric("items", 3L)
        trace.putAttribute("env", "test")
        trace.removeAttribute("env")
        trace.stop()

        val computed = OmniaFirebase.measure("compute_trace") { t ->
            t.putAttribute("step", "ok")
            t.incrementMetric("count")
            42
        }
        assertEquals(42, computed)

        val ex = assertFailsWith<IllegalArgumentException> {
            OmniaFirebase.measure("failing_trace") {
                throw IllegalArgumentException("boom")
            }
        }
        assertEquals("boom", ex.message)
    }
}
