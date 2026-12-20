package dev.erencansever.sailwise.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** Encodes [content] as a QR matrix (no quiet zone: the caller adds padding). Pure JVM, unit-testable. */
fun encodeQr(content: String): BitMatrix = QRCodeWriter().encode(
    content,
    BarcodeFormat.QR_CODE,
    0,
    0,
    mapOf(
        EncodeHintType.MARGIN to 0,
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, // survives a scratched or creased screen protector
        EncodeHintType.CHARACTER_SET to "UTF-8", // passenger names can contain ç, ş, ğ...
    ),
)

/** Draws the QR code as vector rectangles: sharp at any size, no bitmap to allocate. */
@Composable
fun QrCode(content: String, modifier: Modifier = Modifier, color: Color = Color.Black) {
    val matrix = remember(content) { encodeQr(content) }
    Canvas(modifier) {
        val cell = size.minDimension / matrix.width
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix[x, y]) {
                    drawRect(color, topLeft = Offset(x * cell, y * cell), size = Size(cell + 0.5f, cell + 0.5f))
                }
            }
        }
    }
}
