package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.BarcodeContentType
import com.example.data.model.CloudScanDto
import com.example.data.model.ParsedBarcodeResult
import com.example.data.model.ScanItem
import com.example.data.model.ScanRecordEntity
import com.example.data.model.ScanSource
import com.example.data.model.toScanItem
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class FirestoreScanRepository(
    context: Context,
    private val uid: String
) {
    private val db: FirebaseFirestore =
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))

    private val userDocRef = db.collection("users").document(uid)
    private val scansCollection = userDocRef.collection("scans")

    val allScans: Flow<List<ScanItem>> = scansCollection
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .snapshots(MetadataChanges.INCLUDE)
        .map { snapshot ->
            snapshot.documents.mapNotNull { doc ->
                doc.toObject(
                    CloudScanDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.toScanItem(isPendingSync = doc.metadata.hasPendingWrites())
            }
        }
        .catch { e ->
            if (e is Exception) {
                handleFirestoreError(e, OperationType.LIST, "users/$uid/scans")
            }
            emit(emptyList())
        }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/$uid"
        return try {
            val snap = userDocRef.get().await()
            val name = (user.displayName ?: "").take(120)
            val email = (user.email ?: "").take(200)
            if (!snap.exists()) {
                userDocRef.set(
                    mapOf(
                        "uid" to uid,
                        "displayName" to name,
                        "email" to email,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userDocRef.update(
                    mapOf(
                        "displayName" to name,
                        "email" to email,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordScan(
        parsed: ParsedBarcodeResult,
        source: ScanSource,
        preventDuplicates: Boolean,
        currentList: List<ScanItem>
    ): Result<ScanItem> {
        val safeRaw = parsed.rawValue.take(10000)
        val safeDisplay = parsed.displayValue.ifBlank { safeRaw }.take(10000)
        val safeFormatLabel = parsed.formatLabel.ifBlank { "QR Code" }.take(64)
        val safeType = parsed.contentType.name
        val safeSource = source.name

        val docId = if (preventDuplicates) {
            deterministicScanId(safeRaw, parsed.formatCode)
        } else {
            UUID.randomUUID().toString()
        }
        val path = "users/$uid/scans/$docId"
        val docRef = scansCollection.document(docId)

        return try {
            val existingLocal = if (preventDuplicates) {
                currentList.firstOrNull { it.id == docId }
                    ?: currentList.firstOrNull {
                        it.rawValue == safeRaw && it.formatCode == parsed.formatCode
                    }
            } else null

            val existingSnap = if (preventDuplicates && existingLocal == null) {
                docRef.get().await()
            } else null

            if (existingLocal != null) {
                val targetRef = scansCollection.document(existingLocal.id)
                val newCount = (existingLocal.scanCount + 1).coerceAtMost(1_000_000)
                targetRef.update(
                    mapOf(
                        "displayValue" to safeDisplay,
                        "contentType" to safeType,
                        "source" to safeSource,
                        "scanCount" to newCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(
                    existingLocal.copy(
                        displayValue = safeDisplay,
                        contentType = safeType,
                        source = safeSource,
                        scanCount = newCount,
                        timestamp = System.currentTimeMillis()
                    )
                )
            } else if (existingSnap != null && existingSnap.exists()) {
                val prev = existingSnap.toObject(
                    CloudScanDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val newCount = ((prev?.scanCount ?: 1) + 1).coerceAtMost(1_000_000)
                docRef.update(
                    mapOf(
                        "displayValue" to safeDisplay,
                        "contentType" to safeType,
                        "source" to safeSource,
                        "scanCount" to newCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(
                    ScanItem(
                        id = docId,
                        rawValue = safeRaw,
                        displayValue = safeDisplay,
                        formatCode = parsed.formatCode,
                        formatLabel = safeFormatLabel,
                        contentType = safeType,
                        source = safeSource,
                        timestamp = System.currentTimeMillis(),
                        isFavorite = prev?.favorite ?: false,
                        note = prev?.note ?: "",
                        scanCount = newCount
                    )
                )
            } else {
                docRef.set(
                    mapOf(
                        "ownerId" to uid,
                        "rawValue" to safeRaw,
                        "displayValue" to safeDisplay,
                        "formatCode" to parsed.formatCode,
                        "formatLabel" to safeFormatLabel,
                        "contentType" to safeType,
                        "source" to safeSource,
                        "favorite" to false,
                        "note" to "",
                        "scanCount" to 1,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(
                    ScanItem(
                        id = docId,
                        rawValue = safeRaw,
                        displayValue = safeDisplay,
                        formatCode = parsed.formatCode,
                        formatLabel = safeFormatLabel,
                        contentType = safeType,
                        source = safeSource,
                        timestamp = System.currentTimeMillis(),
                        isFavorite = false,
                        note = "",
                        scanCount = 1
                    )
                )
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun migrateLegacyLocalScans(legacyRecords: List<ScanRecordEntity>): Result<Int> {
        if (legacyRecords.isEmpty()) return Result.success(0)
        return try {
            var migrated = 0
            for (record in legacyRecords) {
                val safeRaw = record.rawValue.take(10000)
                if (safeRaw.isBlank()) continue
                val docId = deterministicScanId(safeRaw, record.formatCode)
                val docRef = scansCollection.document(docId)
                val existing = docRef.get().await()
                if (!existing.exists()) {
                    val safeType = BarcodeContentType.fromName(record.contentType).name
                    val safeSource = ScanSource.fromName(record.source).name
                    docRef.set(
                        mapOf(
                            "ownerId" to uid,
                            "rawValue" to safeRaw,
                            "displayValue" to record.displayValue.ifBlank { safeRaw }.take(10000),
                            "formatCode" to record.formatCode,
                            "formatLabel" to record.formatLabel.ifBlank { "QR Code" }.take(64),
                            "contentType" to safeType,
                            "source" to safeSource,
                            "favorite" to record.isFavorite,
                            "note" to record.note.take(1000),
                            "scanCount" to record.scanCount.coerceIn(1, 1_000_000),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    migrated++
                }
            }
            Result.success(migrated)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/scans")
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(id: String, currentFavorite: Boolean): Result<Unit> {
        val path = "users/$uid/scans/$id"
        return try {
            scansCollection.document(id).update(
                mapOf(
                    "favorite" to !currentFavorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNote(id: String, note: String): Result<Unit> {
        val path = "users/$uid/scans/$id"
        return try {
            scansCollection.document(id).update(
                mapOf(
                    "note" to note.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteById(id: String): Result<Unit> {
        val path = "users/$uid/scans/$id"
        return try {
            scansCollection.document(id).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteByIds(ids: List<String>): Result<Unit> {
        if (ids.isEmpty()) return Result.success(Unit)
        return try {
            ids.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    batch.delete(scansCollection.document(id))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/scans")
            Result.failure(e)
        }
    }

    suspend fun clearAll(ids: List<String>): Result<Unit> = deleteByIds(ids)

    fun exportCsv(records: List<ScanItem>): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("id,timestamp,format,type,source,favorite,scanCount,displayValue,rawValue,note")
        for (r in records) {
            val dateStr = sdf.format(Date(r.timestamp))
            sb.appendLine(
                listOf(
                    escapeCsv(r.id),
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

    fun exportJson(records: List<ScanItem>): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        val items = records.joinToString(",\n") { r ->
            """
            |  {
            |    "id": "${escapeJson(r.id)}",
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

    private fun deterministicScanId(rawValue: String, formatCode: Int): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$formatCode::$rawValue".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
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
