package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class GeneratorFormat(
    val displayName: String,
    val zxingFormat: BarcodeFormat,
    val mlkitFormat: Int,
    val isSquare: Boolean
) {
    QR_CODE("QR Code", BarcodeFormat.QR_CODE, Barcode.FORMAT_QR_CODE, true),
    CODE_128("Code 128", BarcodeFormat.CODE_128, Barcode.FORMAT_CODE_128, false),
    EAN_13("EAN-13", BarcodeFormat.EAN_13, Barcode.FORMAT_EAN_13, false),
    EAN_8("EAN-8", BarcodeFormat.EAN_8, Barcode.FORMAT_EAN_8, false),
    UPC_A("UPC-A", BarcodeFormat.UPC_A, Barcode.FORMAT_UPC_A, false),
    CODE_39("Code 39", BarcodeFormat.CODE_39, Barcode.FORMAT_CODE_39, false),
    ITF("ITF", BarcodeFormat.ITF, Barcode.FORMAT_ITF, false),
    PDF_417("PDF417", BarcodeFormat.PDF_417, Barcode.FORMAT_PDF417, false),
    AZTEC("Aztec", BarcodeFormat.AZTEC, Barcode.FORMAT_AZTEC, true),
    DATA_MATRIX("Data Matrix", BarcodeFormat.DATA_MATRIX, Barcode.FORMAT_DATA_MATRIX, true)
}

object BarcodeImageGenerator {

    fun zxingFormatFromMlKit(mlkitFormat: Int): BarcodeFormat = when (mlkitFormat) {
        Barcode.FORMAT_QR_CODE -> BarcodeFormat.QR_CODE
        Barcode.FORMAT_AZTEC -> BarcodeFormat.AZTEC
        Barcode.FORMAT_CODABAR -> BarcodeFormat.CODABAR
        Barcode.FORMAT_CODE_39 -> BarcodeFormat.CODE_39
        Barcode.FORMAT_CODE_93 -> BarcodeFormat.CODE_93
        Barcode.FORMAT_CODE_128 -> BarcodeFormat.CODE_128
        Barcode.FORMAT_DATA_MATRIX -> BarcodeFormat.DATA_MATRIX
        Barcode.FORMAT_EAN_8 -> BarcodeFormat.EAN_8
        Barcode.FORMAT_EAN_13 -> BarcodeFormat.EAN_13
        Barcode.FORMAT_ITF -> BarcodeFormat.ITF
        Barcode.FORMAT_PDF417 -> BarcodeFormat.PDF_417
        Barcode.FORMAT_UPC_A -> BarcodeFormat.UPC_A
        Barcode.FORMAT_UPC_E -> BarcodeFormat.UPC_E
        else -> BarcodeFormat.QR_CODE
    }

    suspend fun generateBitmap(
        content: String,
        format: BarcodeFormat,
        foregroundColor: Int = Color.BLACK,
        backgroundColor: Int = Color.WHITE,
        width: Int = 640,
        height: Int = 640
    ): Result<Bitmap> = withContext(Dispatchers.Default) {
        runCatching {
            require(content.isNotBlank()) { "المحتوى فارغ" }
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 2,
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M
            )
            val isSquare = format == BarcodeFormat.QR_CODE ||
                format == BarcodeFormat.AZTEC ||
                format == BarcodeFormat.DATA_MATRIX
            val targetWidth = width
            val targetHeight = if (isSquare) width else (height / 2).coerceAtLeast(240)

            val matrix = MultiFormatWriter().encode(
                content,
                format,
                targetWidth,
                targetHeight,
                hints
            )
            val w = matrix.width
            val h = matrix.height
            val pixels = IntArray(w * h)
            for (y in 0 until h) {
                val offset = y * w
                for (x in 0 until w) {
                    pixels[offset + x] = if (matrix.get(x, y)) foregroundColor else backgroundColor
                }
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, w, 0, 0, w, h)
            }
        }
    }

    suspend fun shareBitmap(context: Context, bitmap: Bitmap, title: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, "barcodes").apply { mkdirs() }
                val file = File(dir, "barqscan_${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                val uri: Uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, title)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(intent, "مشاركة الباركود").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
        }

    suspend fun writeBitmapToUri(context: Context, bitmap: Bitmap, uri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: error("تعذر فتح مسار الحفظ")
                Unit
            }
        }
}
