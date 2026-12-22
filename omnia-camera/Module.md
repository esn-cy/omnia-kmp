# Module omnia-camera

Cross-platform live camera preview, permission handling, and MLKit barcode/QR scanning.

- **Formats:** Configurable `BarcodeFormat` set (`CODE_128`, `QR_CODE`, `AZTEC`, `EAN_13`, `EAN_8`,
  `PDF417`).
- **Scanning:** `CameraPermissionHandler`, `CameraScanViewModel` (torch control + MLKit analysis),
  and `CameraScanner` (CameraX `PreviewView` on Android, AVFoundation `UIKitView` on iOS).
