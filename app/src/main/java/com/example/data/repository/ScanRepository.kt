package com.example.data.repository

import com.example.data.local.ScanDao
import com.example.data.model.ParsedBarcodeResult
import com.example.data.model.ScanRecordEntity
import com.example.data.model.ScanSource
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    suspend fun importRecords(items: List<ScanRecordEntity>): Int {
        var imported = 0
        for (item in items) {
            if (item.rawValue.isBlank()) continue
            val existing = scanDao.findLatestByRawAndFormat(item.rawValue, item.formatCode)
            if (existing == null) {
                scanDao.insertScan(item.copy(id = 0))
                imported++
            }
        }
        return imported
    }

    suspend fun exportCsv(): String {
        val records = scanDao.getAllScansSnapshot()
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("id,timestamp,format,type,source,favorite,scanCount,displayValue,rawValue,note")
        for (r in records) {
            val dateStr = sdf.format(Date(r.timestamp))
            sb.appendLine(
                listOf(
                    r.id.toString(),
                    escapeCsv(dateStr),
                    escapeCsv(r.formatLabel),
                    escapeCsv(r.parsedContentType().arabicLabel),
                    escapeCsv(r.parsedSource().arabicLabel),
                    r.isFavorite.toString(),
                    r.scanCount.toString(),
                    escapeCsv(r.displayValue),
                    escapeCsv(r.rawValue),
                    escapeCsv(r.note)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    suspend fun exportJson(): String {
        val records = scanDao.getAllScansSnapshot()
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        val items = records.joinToString(",\n") { r ->
            """
            |  {
            |    "id": ${r.id},
            |    "date": "${escapeJson(sdf.format(Date(r.timestamp)))}",
            |    "format": "${escapeJson(r.formatLabel)}",
            |    "contentType": "${escapeJson(r.contentType)}",
            |    "source": "${escapeJson(r.source)}",
            |    "isFavorite": ${r.isFavorite},
            |    "scanCount": ${r.scanCount},
            |    "displayValue": "${escapeJson(r.displayValue)}",
            |    "rawValue": "${escapeJson(r.rawValue)}",
            |    "note": "${escapeJson(r.note)}"
            |  }
            """.trimMargin()
        }
        return "[\n$items\n]"
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun escapeJson(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
}
