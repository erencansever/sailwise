package dev.erencansever.sailwise.ui.components

import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Test

class QrCodeTest {

    /** Renders a BitMatrix as an image with a quiet zone, the way the screen does. */
    private class MatrixSource(private val matrix: com.google.zxing.common.BitMatrix, private val scale: Int = 4, private val margin: Int = 4) :
        LuminanceSource((matrix.width + 2 * margin) * scale, (matrix.height + 2 * margin) * scale) {
        override fun getRow(y: Int, row: ByteArray?): ByteArray = ByteArray(width) { x -> pixel(x, y) }
        override fun getMatrix(): ByteArray = ByteArray(width * height) { i -> pixel(i % width, i / width) }
        private fun pixel(x: Int, y: Int): Byte {
            val mx = x / scale - margin
            val my = y / scale - margin
            val dark = mx in 0 until matrix.width && my in 0 until matrix.height && matrix[mx, my]
            return if (dark) 0 else 255.toByte()
        }
    }

    @Test
    fun `boarding pass payload survives an encode and decode round trip, including Turkish letters`() {
        val payload = "SAILWISE|1|SLW-7K3Q9P|ist-bur-20261220-0730|Çağrı Şengül"

        val decoded = QRCodeReader().decode(
            BinaryBitmap(HybridBinarizer(MatrixSource(encodeQr(payload)))),
            mapOf(DecodeHintType.CHARACTER_SET to "UTF-8"),
        )

        assertEquals(payload, decoded.text)
    }
}
