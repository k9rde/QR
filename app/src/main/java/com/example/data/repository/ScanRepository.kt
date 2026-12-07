package com.example.data.repository

import com.example.data.local.ScanDao
import com.example.data.model.ParsedBarcodeResult
import com.example.data.model.ScanRecordEntity
import com.example.data.model.ScanSource
import kotlinx.coroutines.flow.Flow

class ScanRepository(private val scanDao: ScanDao) {

    val allScans: Flow<List<ScanRecordEntity>> = scanDao.observeAllScans()

    suspend fun recordScan(
        parsed: ParsedBarcodeResult,
        source: ScanSource,
        preventDuplicates: Boolean
    ): ScanRecordEntity {
        val now = System.currentTimeMillis()
        if (preventDuplicates) {
            val existing = scanDao.findLatestByRawAndFormat(parsed.rawValue, parsed.formatCode)
            if (existing != null) {
                val updated = existing.copy(
                    timestamp = now,
                    scanCount = existing.scanCount + 1,
                    displayValue = parsed.displayValue,
                    contentType = parsed.contentType.name
                )
                scanDao.updateScan(updated)
                return updated
            }
        }

        val entity = ScanRecordEntity(
            rawValue = parsed.rawValue,
            displayValue = parsed.displayValue,
            formatCode = parsed.formatCode,
            formatLabel = parsed.formatLabel,
            contentType = parsed.contentType.name,
            source = source.name,
            timestamp = now,
            isFavorite = false,
            note = "",
            scanCount = 1
        )
        val insertedId = scanDao.insertScan(entity)
        return entity.copy(id = insertedId)
    }

    suspend fun toggleFavorite(id: Long, currentFavorite: Boolean) {
        scanDao.setFavorite(id, !currentFavorite)
    }

    suspend fun updateNote(id: Long, note: String) {
        scanDao.updateNote(id, note.trim())
    }

    suspend fun deleteById(id: Long) {
        scanDao.deleteById(id)
    }

    suspend fun deleteByIds(ids: List<Long>) {
        if (ids.isNotEmpty()) scanDao.deleteByIds(ids)
    }

    suspend fun clearAll() {
        scanDao.clearAll()
    }
}
