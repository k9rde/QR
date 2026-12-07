package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudScanDto(
    @DocumentId
    val id: String = "",
    val ownerId: String = "",
    val rawValue: String = "",
    val displayValue: String = "",
    val formatCode: Int = 256,
    val formatLabel: String = "QR Code",
    val contentType: String = BarcodeContentType.TEXT.name,
    val source: String = ScanSource.CAMERA.name,
    val favorite: Boolean = false,
    val note: String = "",
    val scanCount: Int = 1,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
)

data class ScanItem(
    val id: String,
    val rawValue: String,
    val displayValue: String,
    val formatCode: Int,
    val formatLabel: String,
    val contentType: String,
    val source: String,
    val timestamp: Long,
    val isFavorite: Boolean = false,
    val note: String = "",
    val scanCount: Int = 1,
    val isPendingSync: Boolean = false
) {
    fun parsedContentType(): BarcodeContentType = BarcodeContentType.fromName(contentType)
    fun parsedSource(): ScanSource = ScanSource.fromName(source)
}

fun CloudScanDto.toScanItem(isPendingSync: Boolean = false): ScanItem {
    val millis = updatedAt?.toDate()?.time
        ?: createdAt?.toDate()?.time
        ?: System.currentTimeMillis()
    return ScanItem(
        id = id,
        rawValue = rawValue,
        displayValue = displayValue.ifBlank { rawValue },
        formatCode = formatCode,
        formatLabel = formatLabel.ifBlank { "QR Code" },
        contentType = contentType,
        source = source,
        timestamp = millis,
        isFavorite = favorite,
        note = note,
        scanCount = scanCount.coerceAtLeast(1),
        isPendingSync = isPendingSync
    )
}
