package org.esncy.omnia.library.firebase

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OmniaFirebaseUnitTest {
    @Test
    fun firebaseWebConfigDefaultsAndEquality() {
        val minimal = FirebaseWebConfig(
            apiKey = "key-1",
            authDomain = "app.firebaseapp.com",
            projectId = "omnia-proj",
            appId = "1:123:web:abc",
        )
        assertEquals("key-1", minimal.apiKey)
        assertEquals("app.firebaseapp.com", minimal.authDomain)
        assertEquals("omnia-proj", minimal.projectId)
        assertEquals("1:123:web:abc", minimal.appId)
        assertNull(minimal.storageBucket)
        assertNull(minimal.messagingSenderId)
        assertNull(minimal.measurementId)

        val full = minimal.copy(
            storageBucket = "omnia-proj.appspot.com",
            messagingSenderId = "123456",
            measurementId = "G-TEST123",
        )
        assertEquals("omnia-proj.appspot.com", full.storageBucket)
        assertEquals("123456", full.messagingSenderId)
        assertEquals("G-TEST123", full.measurementId)
    }
}
