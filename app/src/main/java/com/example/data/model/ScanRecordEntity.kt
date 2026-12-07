package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val rawValue: String,
    val displayValue: String,
    val formatCode: Int,
    val formatLabel: String,
    val contentType: String,
    val source: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val note: String = "",
    val scanCount: Int = 1
) {
    fun parsedContentType(): BarcodeContentType = BarcodeContentType.fromName(contentType)
    fun parsedSource(): ScanSource = ScanSource.fromName(source)
}
