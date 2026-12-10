package com.example.fyp.ui.components

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.tasks.await

/** What a room QR holds. Other QR readers open it as a link; the app reads the code from it. */
fun roomQrPayload(code: String) = "sunlithome://room/$code"

/** Room code from a scanned QR (our link, or a bare code). Null when it is not a room code. */
fun roomCodeFrom(raw: String?): String? {
    val text = raw?.trim().orEmpty()
    val code = text.substringAfter("sunlithome://room/", text).substringBefore('?').trim()
    return code.takeIf { it.length in 6..20 && it.all(Char::isLetterOrDigit) }
}

/** QR modules as a bitmap, one pixel per module times [scale], with a white [margin] in modules. */
fun qrBitmap(text: String, scale: Int = 1, margin: Int = 0): Bitmap {
    val m = QRCodeWriter().encode(
        text, BarcodeFormat.QR_CODE, 0, 0,
        mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.CHARACTER_SET to "UTF-8")
    )
    val side = (m.width + margin * 2) * scale
    val px = IntArray(side * side) { 0xFFFFFFFF.toInt() }
    for (x in 0 until m.width) for (y in 0 until m.height) if (m[x, y]) {
        for (dx in 0 until scale) for (dy in 0 until scale) px[((y + margin) * scale + dy) * side + (x + margin) * scale + dx] = 0xFF161514.toInt()
    }
    return Bitmap.createBitmap(px, side, side, Bitmap.Config.ARGB_8888)
}

/** Black-on-white QR of any text, sharp at any size. */
@Composable
fun QrImage(text: String, description: String, modifier: Modifier = Modifier, size: Dp = 220.dp) {
    val bitmap = remember(text) { qrBitmap(text).asImageBitmap() }
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(androidx.compose.ui.graphics.Color.White).padding(16.dp)) {
        // Nearest-neighbour scaling keeps the modules crisp.
        Image(bitmap, description, Modifier.size(size), filterQuality = FilterQuality.None)
    }
}

/** Black-on-white QR of the room code. */
@Composable
fun RoomQr(code: String, modifier: Modifier = Modifier, size: Dp = 220.dp) =
    QrImage(roomQrPayload(code), "Mã QR phòng $code", modifier, size)

/**
 * Saves a QR to Pictures/SunlitHome so a banking app can open it from the gallery
 * (you cannot scan your own screen). No permission is needed from Android 10.
 */
fun Context.saveQrImage(text: String, fileName: String): Boolean {
    val bmp = runCatching { qrBitmap(text, scale = 24, margin = 4) }.getOrNull() ?: return false
    // Some phones and emulators cannot create Pictures/; fall back to DCIM, then Download.
    for (folder in listOf("Pictures/SunlitHome", "DCIM/SunlitHome", "Download")) {
        val saved = runCatching {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, folder)
            }
            val uri = contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
            contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: false
        }.getOrDefault(false)
        if (saved) return true
    }
    return false
}

/**
 * Opens Google's QR scanner (part of Play services, no camera permission needed) and
 * returns the room code, or null when cancelled or not a room QR.
 */
suspend fun Context.scanRoomCode(): String? {
    val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
    val result = GmsBarcodeScanning.getClient(this, options).startScan().await()
    return roomCodeFrom(result.rawValue)
}
