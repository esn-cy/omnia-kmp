package org.esncy.omnia.library.camera

import kotlin.test.Test
import kotlin.test.assertEquals

class BarcodeFormatTest {
    @Test
    fun barcodeFormatContainsAllExpectedSymbologies() {
        assertEquals(
            setOf(
                BarcodeFormat.CODE_128,
                BarcodeFormat.QR_CODE,
                BarcodeFormat.AZTEC,
                BarcodeFormat.EAN_13,
                BarcodeFormat.EAN_8,
                BarcodeFormat.PDF417,
            ),
            BarcodeFormat.entries.toSet(),
        )
    }

    @Test
    fun defaultFormatsIncludeCode128QRCodeAndAztec() {
        assertEquals(
            setOf(BarcodeFormat.CODE_128, BarcodeFormat.QR_CODE, BarcodeFormat.AZTEC),
            BarcodeFormat.Default,
        )
        assertEquals(3, BarcodeFormat.Default.size)
    }
}
