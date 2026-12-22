package org.esncy.omnia.library.camera

/**
 * Barcode and 2D symbologies supported by [CameraScanViewModel].
 */
enum class BarcodeFormat {
    CODE_128,
    QR_CODE,
    AZTEC,
    EAN_13,
    EAN_8,
    PDF417;

    companion object {
        /** Default format set covering standard 1D codes and 2D passes/QR codes. */
        val Default: Set<BarcodeFormat> = setOf(CODE_128, QR_CODE, AZTEC)
    }
}
