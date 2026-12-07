package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.model.AppSettings
import com.example.data.model.BarcodeContentType
import com.example.data.model.BarcodePayloadParser
import com.example.data.model.ParsedBarcodeResult
import com.example.data.model.ReleaseManifest
import com.example.data.model.ScanItem
import com.example.data.model.ScanRecordEntity
import com.example.data.model.ScanSource
import com.example.data.model.UpdateUiState
import com.example.data.remote.FirestoreScanRepository
import com.example.data.repository.ScanRepository
import com.example.data.repository.UpdateRepository
import com.example.util.BarcodeActionHelper
import com.example.util.ScanFeedbackHelper
import com.google.firebase.auth.FirebaseUser
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class HistorySortOrder(val label: String) {
    NEWEST("الأحدث"),
    OLDEST("الأقدم"),
    FAVORITES_FIRST("المفضلة أولاً")
}

class BarqScanViewModel(
    application: Application,
    private val user: FirebaseUser?
) : AndroidViewModel(application) {

    private val legacyDatabase = AppDatabase.getInstance(application)
    private val localRepository = ScanRepository(legacyDatabase.scanDao())
    private val cloudRepository: FirestoreScanRepository? = user?.let {
        runCatching { FirestoreScanRepository(application, it.uid) }.getOrNull()
    }
    private val settingsStore = SettingsDataStore(application)
    private val updateRepository = UpdateRepository(application)
    private val feedbackHelper = ScanFeedbackHelper(application)

    val isCloudSynced: Boolean
        get() = cloudRepository != null

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val allScans: StateFlow<List<ScanItem>> = (
        cloudRepository?.allScans
            ?: localRepository.allScans.map { list -> list.map { it.toLocalScanItem() } }
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // History filter & search state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow<BarcodeContentType?>(null)
    val selectedFilter: StateFlow<BarcodeContentType?> = _selectedFilter.asStateFlow()

    private val _favoritesOnly = MutableStateFlow(false)
    val favoritesOnly: StateFlow<Boolean> = _favoritesOnly.asStateFlow()

    private val _generatedOnly = MutableStateFlow(false)
    val generatedOnly: StateFlow<Boolean> = _generatedOnly.asStateFlow()

    private val _sortOrder = MutableStateFlow(HistorySortOrder.NEWEST)
    val sortOrder: StateFlow<HistorySortOrder> = _sortOrder.asStateFlow()

    val filteredScans: StateFlow<List<ScanItem>> = combine(
        allScans,
        _searchQuery,
        _selectedFilter,
        _favoritesOnly,
        _generatedOnly,
        _sortOrder
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val list = values[0] as List<ScanItem>
        val query = values[1] as String
        val filter = values[2] as BarcodeContentType?
        val favOnly = values[3] as Boolean
        val genOnly = values[4] as Boolean
        val sort = values[5] as HistorySortOrder

        val q = query.trim().lowercase()
        val filtered = list.filter { item ->
            val matchesQuery = q.isEmpty() ||
                item.rawValue.lowercase().contains(q) ||
                item.displayValue.lowercase().contains(q) ||
                item.note.lowercase().contains(q) ||
                item.formatLabel.lowercase().contains(q)
            val matchesFilter = filter == null || item.contentType == filter.name
            val matchesFav = !favOnly || item.isFavorite
            val matchesGenerated = !genOnly || item.source == ScanSource.GENERATED.name
            matchesQuery && matchesFilter && matchesFav && matchesGenerated
        }
        when (sort) {
            HistorySortOrder.NEWEST -> filtered.sortedByDescending { it.timestamp }
            HistorySortOrder.OLDEST -> filtered.sortedBy { it.timestamp }
            HistorySortOrder.FAVORITES_FIRST -> filtered.sortedWith(
                compareByDescending<ScanItem> { it.isFavorite }.thenByDescending { it.timestamp }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active detail modal
    private val _activeRecord = MutableStateFlow<ScanItem?>(null)
    val activeRecord: StateFlow<ScanItem?> = _activeRecord.asStateFlow()

    // Batch mode counter for scanner
    private val _batchSessionCount = MutableStateFlow(0)
    val batchSessionCount: StateFlow<Int> = _batchSessionCount.asStateFlow()

    private val _lastBatchBanner = MutableStateFlow<String?>(null)
    val lastBatchBanner: StateFlow<String?> = _lastBatchBanner.asStateFlow()

    // Live Update modal state
    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Hidden)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var downloadJob: Job? = null
    private var lastScannedRaw: String? = null
    private var lastScannedTime: Long = 0L

    init {
        if (user != null && cloudRepository != null) {
            viewModelScope.launch {
                cloudRepository.ensureUserProfile(user)
                migrateLegacyLocalRecords()
            }
        }
        viewModelScope.launch {
            val initialSettings = settingsStore.settingsFlow.first()
            if (initialSettings.autoCheckUpdates) {
                updateRepository.fetchLatestManifest().onSuccess { manifest ->
                    if (manifest.versionCode > BuildConfig.VERSION_CODE) {
                        _updateState.value = UpdateUiState.Available(BuildConfig.VERSION_NAME, manifest)
                    }
                }
            }
        }
    }

    private suspend fun migrateLegacyLocalRecords() {
        val cloud = cloudRepository ?: return
        runCatching {
            val dao = legacyDatabase.scanDao()
            val localRows = dao.getAllScansSnapshot()
            if (localRows.isNotEmpty()) {
                cloud.migrateLegacyLocalScans(localRows).onSuccess { count ->
                    dao.clearAll()
                    if (count > 0) {
                        emitMessage("تمت مزامنة $count عنصر محفوظ لحسابك السحابي")
                    }
                }
            }
        }
    }

    fun onBarcodeDetectedFromCamera(barcode: Barcode, isBatchMode: Boolean) {
        val raw = barcode.rawValue ?: barcode.displayValue ?: return
        if (raw.isBlank()) return

        val now = System.currentTimeMillis()
        if (raw == lastScannedRaw && (now - lastScannedTime) < 1800L) {
            return
        }
        if (!isBatchMode && _activeRecord.value != null) {
            return
        }
        lastScannedRaw = raw
        lastScannedTime = now

        val parsed = BarcodePayloadParser.parseFromMlKit(barcode)
        handleParsedResult(parsed = parsed, source = ScanSource.CAMERA, isBatchMode = isBatchMode)
    }

    fun scanFromGalleryUri(uri: Uri) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            runCatching {
                val image = InputImage.fromFilePath(ctx, uri)
                val options = BarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                    .build()
                val scanner = BarcodeScanning.getClient(options)
                scanner.process(image)
                    .addOnSuccessListener { barcodes ->
                        val first = barcodes.firstOrNull()
                        if (first != null && !(first.rawValue ?: first.displayValue).isNullOrBlank()) {
                            val parsed = BarcodePayloadParser.parseFromMlKit(first)
                            handleParsedResult(parsed, ScanSource.GALLERY, isBatchMode = false)
                        } else {
                            emitMessage("لم يتم العثور على باركود أو رمز QR واضح في الصورة")
                        }
                    }
                    .addOnFailureListener {
                        emitMessage("تعذر تحليل الصورة المختارة")
                    }
            }.onFailure {
                emitMessage("تعذر فتح الصورة المختارة")
            }
        }
    }

    fun submitManualCode(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            emitMessage("يرجى إدخال نص أو رقم الباركود")
            return
        }
        val parsed = BarcodePayloadParser.parseRaw(trimmed)
        handleParsedResult(parsed, ScanSource.MANUAL, isBatchMode = false)
    }

    fun saveGeneratedCode(
        rawContent: String,
        formatCode: Int,
        formatLabel: String,
        silent: Boolean = false
    ) {
        if (!settings.value.saveGeneratedToHistory) return
        if (rawContent.isBlank()) return
        val parsed = BarcodePayloadParser.parseRaw(rawContent, formatCode, formatLabel)
        viewModelScope.launch {
            val cloud = cloudRepository
            if (cloud != null) {
                cloud.recordScan(
                    parsed = parsed,
                    source = ScanSource.GENERATED,
                    preventDuplicates = true,
                    currentList = allScans.value
                ).onSuccess {
                    if (!silent) emitMessage("تم حفظ الباركود المُنشأ في حسابك السحابي")
                }.onFailure {
                    if (!silent) emitMessage("تعذر مزامنة الباركود المُنشأ حالياً")
                }
            } else {
                localRepository.recordScan(parsed, ScanSource.GENERATED, preventDuplicates = true)
                if (!silent) emitMessage("تم حفظ الباركود المُنشأ في السجل المحلي")
            }
        }
    }

    private fun handleParsedResult(
        parsed: ParsedBarcodeResult,
        source: ScanSource,
        isBatchMode: Boolean
    ) {
        val currentSettings = settings.value
        feedbackHelper.triggerFeedback(
            beep = currentSettings.beepOnScan,
            vibrate = currentSettings.vibrateOnScan
        )

        val ctx = getApplication<Application>()
        if (currentSettings.autoCopyToClipboard) {
            BarcodeActionHelper.copyToClipboard(ctx, "الباركود", parsed.rawValue)
        }

        viewModelScope.launch {
            val savedRecord = if (currentSettings.autoSaveHistory) {
                val cloud = cloudRepository
                if (cloud != null) {
                    cloud.recordScan(
                        parsed = parsed,
                        source = source,
                        preventDuplicates = currentSettings.preventDuplicates,
                        currentList = allScans.value
                    ).getOrElse {
                        emitMessage("تمت القراءة محلياً، تعذر الحفظ السحابي")
                        ScanItem(
                            id = "",
                            rawValue = parsed.rawValue,
                            displayValue = parsed.displayValue,
                            formatCode = parsed.formatCode,
                            formatLabel = parsed.formatLabel,
                            contentType = parsed.contentType.name,
                            source = source.name,
                            timestamp = System.currentTimeMillis()
                        )
                    }
                } else {
                    localRepository.recordScan(
                        parsed = parsed,
                        source = source,
                        preventDuplicates = currentSettings.preventDuplicates
                    ).toLocalScanItem()
                }
            } else {
                ScanItem(
                    id = "",
                    rawValue = parsed.rawValue,
                    displayValue = parsed.displayValue,
                    formatCode = parsed.formatCode,
                    formatLabel = parsed.formatLabel,
                    contentType = parsed.contentType.name,
                    source = source.name,
                    timestamp = System.currentTimeMillis()
                )
            }

            if (isBatchMode) {
                _batchSessionCount.value += 1
                _lastBatchBanner.value = "${parsed.formatLabel}: ${parsed.displayValue}"
            } else {
                _activeRecord.value = savedRecord
            }

            if (currentSettings.autoOpenUrls && parsed.contentType == BarcodeContentType.URL) {
                BarcodeActionHelper.openUrl(ctx, parsed.displayValue)
            }
        }
    }

    fun openRecordDetails(record: ScanItem) {
        _activeRecord.value = record
    }

    fun dismissRecordDetails() {
        _activeRecord.value = null
        lastScannedTime = System.currentTimeMillis()
    }

    fun resetBatchSession() {
        _batchSessionCount.value = 0
        _lastBatchBanner.value = null
    }

    fun toggleFavorite(record: ScanItem) {
        viewModelScope.launch {
            val cloud = cloudRepository
            if (record.id.isNotBlank()) {
                if (cloud != null) {
                    cloud.toggleFavorite(record.id, record.isFavorite)
                        .onFailure { emitMessage("تعذر تحديث المفضلة") }
                } else {
                    record.id.toLongOrNull()?.let { localId ->
                        localRepository.toggleFavorite(localId, record.isFavorite)
                    }
                }
            }
            if (_activeRecord.value?.id == record.id) {
                _activeRecord.value = _activeRecord.value?.copy(isFavorite = !record.isFavorite)
            }
        }
    }

    fun updateNote(id: String, note: String) {
        viewModelScope.launch {
            if (id.isNotBlank()) {
                val cloud = cloudRepository
                if (cloud != null) {
                    cloud.updateNote(id, note)
                        .onSuccess {
                            if (_activeRecord.value?.id == id) {
                                _activeRecord.value = _activeRecord.value?.copy(note = note.trim())
                            }
                        }
                        .onFailure { emitMessage("تعذر حفظ الملاحظة") }
                } else {
                    id.toLongOrNull()?.let { localId ->
                        localRepository.updateNote(localId, note)
                        if (_activeRecord.value?.id == id) {
                            _activeRecord.value = _activeRecord.value?.copy(note = note.trim())
                        }
                    }
                }
            }
        }
    }

    fun deleteScan(id: String) {
        if (id.isBlank()) return
        viewModelScope.launch {
            val cloud = cloudRepository
            if (cloud != null) {
                cloud.deleteById(id)
                    .onSuccess { emitMessage("تم حذف العنصر من السجل") }
                    .onFailure { emitMessage("تعذر حذف العنصر") }
            } else {
                id.toLongOrNull()?.let { localRepository.deleteById(it) }
                emitMessage("تم حذف العنصر من السجل")
            }
        }
    }

    fun deleteScans(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val cloud = cloudRepository
            if (cloud != null) {
                cloud.deleteByIds(ids)
                    .onSuccess { emitMessage("تم حذف ${ids.size} عناصر من السجل") }
                    .onFailure { emitMessage("تعذر حذف العناصر المحددة") }
            } else {
                val longIds = ids.mapNotNull { it.toLongOrNull() }
                localRepository.deleteByIds(longIds)
                emitMessage("تم حذف ${longIds.size} عناصر من السجل")
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            val cloud = cloudRepository
            if (cloud != null) {
                val ids = allScans.value.mapNotNull { it.id.takeIf { id -> id.isNotBlank() } }
                cloud.clearAll(ids)
                    .onSuccess { emitMessage("تم مسح السجل السحابي بالكامل") }
                    .onFailure { emitMessage("تعذر مسح السجل بالكامل") }
            } else {
                localRepository.clearAll()
                emitMessage("تم مسح السجل المحلي بالكامل")
            }
        }
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setSelectedFilter(type: BarcodeContentType?) {
        _selectedFilter.value = type
    }

    fun setFavoritesOnly(favOnly: Boolean) {
        _favoritesOnly.value = favOnly
    }

    fun setGeneratedOnly(genOnly: Boolean) {
        _generatedOnly.value = genOnly
    }

    fun setSortOrder(order: HistorySortOrder) {
        _sortOrder.value = order
    }

    fun exportHistory(asJson: Boolean) {
        viewModelScope.launch {
            val records = allScans.value
            if (records.isEmpty()) {
                emitMessage("السجل فارغ، لا توجد بيانات للتصدير")
                return@launch
            }
            val content = if (cloudRepository != null) {
                if (asJson) cloudRepository.exportJson(records) else cloudRepository.exportCsv(records)
            } else {
                if (asJson) localRepository.exportJson() else localRepository.exportCsv()
            }
            val filename = if (asJson) "barqscan_history.json" else "barqscan_history.csv"
            val mime = if (asJson) "application/json" else "text/csv"
            BarcodeActionHelper.shareTextFile(getApplication(), filename, mime, content)
        }
    }

    fun importHistoryFromUri(uri: Uri) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            runCatching {
                val rawText = ctx.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: throw IllegalStateException("تعذر قراءة الملف")

                val jsonArray = org.json.JSONArray(rawText)
                val parsedEntities = mutableListOf<ScanRecordEntity>()
                val now = System.currentTimeMillis()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.optJSONObject(i) ?: continue
                    val rawValue = obj.optString("rawValue", "").trim()
                    if (rawValue.isBlank()) continue
                    val formatLabel = obj.optString("format", "QR Code").ifBlank { "QR Code" }
                    val formatCode = formatCodeFromLabel(formatLabel)
                    val parsed = BarcodePayloadParser.parseRaw(
                        raw = rawValue,
                        formatCode = formatCode,
                        formatLabel = formatLabel
                    )
                    val sourceName = ScanSource.fromName(obj.optString("source", ScanSource.MANUAL.name)).name
                    val isFavorite = obj.optBoolean("isFavorite", false)
                    val note = obj.optString("note", "")
                    val scanCount = obj.optInt("scanCount", 1).coerceIn(1, 1_000_000)

                    parsedEntities += ScanRecordEntity(
                        rawValue = parsed.rawValue,
                        displayValue = parsed.displayValue,
                        formatCode = parsed.formatCode,
                        formatLabel = parsed.formatLabel,
                        contentType = parsed.contentType.name,
                        source = sourceName,
                        timestamp = now,
                        isFavorite = isFavorite,
                        note = note,
                        scanCount = scanCount
                    )
                }

                if (parsedEntities.isEmpty()) {
                    emitMessage("لم يتم العثور على عناصر صالحة للاستيراد")
                    return@launch
                }

                val cloud = cloudRepository
                if (cloud != null) {
                    cloud.migrateLegacyLocalScans(parsedEntities)
                        .onSuccess { count ->
                            if (count > 0) {
                                emitMessage("تم استيراد $count عنصر بنجاح")
                            } else {
                                emitMessage("جميع العناصر موجودة مسبقاً في السجل")
                            }
                        }
                        .onFailure {
                            emitMessage("تعذر حفظ العناصر المستوردة في السحابة")
                        }
                } else {
                    val count = localRepository.importRecords(parsedEntities)
                    if (count > 0) {
                        emitMessage("تم استيراد $count عنصر بنجاح")
                    } else {
                        emitMessage("جميع العناصر موجودة مسبقاً في السجل")
                    }
                }
            }.onFailure {
                emitMessage("تعذر قراءة ملف النسخة الاحتياطية JSON")
            }
        }
    }

    private fun formatCodeFromLabel(label: String): Int = when (label.trim()) {
        "QR Code" -> Barcode.FORMAT_QR_CODE
        "Aztec" -> Barcode.FORMAT_AZTEC
        "Codabar" -> Barcode.FORMAT_CODABAR
        "Code 39" -> Barcode.FORMAT_CODE_39
        "Code 93" -> Barcode.FORMAT_CODE_93
        "Code 128" -> Barcode.FORMAT_CODE_128
        "Data Matrix" -> Barcode.FORMAT_DATA_MATRIX
        "EAN-8" -> Barcode.FORMAT_EAN_8
        "EAN-13" -> Barcode.FORMAT_EAN_13
        "ITF" -> Barcode.FORMAT_ITF
        "PDF417" -> Barcode.FORMAT_PDF417
        "UPC-A" -> Barcode.FORMAT_UPC_A
        "UPC-E" -> Barcode.FORMAT_UPC_E
        else -> Barcode.FORMAT_QR_CODE
    }

    fun updateGlassOpacity(value: Float) {
        viewModelScope.launch { settingsStore.updateGlassOpacity(value) }
    }

    fun updateSettingBoolean(key: String, value: Boolean) {
        viewModelScope.launch { settingsStore.updateBoolean(key, value) }
    }

    fun resetSettings() {
        viewModelScope.launch {
            settingsStore.resetDefaults()
            emitMessage("تمت استعادة الإعدادات الافتراضية")
        }
    }

    // Live Update Flow
    fun checkForUpdates() {
        _updateState.value = UpdateUiState.Checking
        viewModelScope.launch {
            val result = updateRepository.fetchLatestManifest()
            val currentVer = BuildConfig.VERSION_NAME
            val currentCode = BuildConfig.VERSION_CODE
            result.onSuccess { manifest ->
                if (manifest.versionCode > currentCode) {
                    _updateState.value = UpdateUiState.Available(currentVer, manifest)
                } else {
                    _updateState.value = UpdateUiState.UpToDate(currentVer, manifest)
                }
            }.onFailure { err ->
                _updateState.value = UpdateUiState.Error(
                    currentVersion = currentVer,
                    message = "تعذر الاتصال بخادم التحديثات (${err.localizedMessage ?: "خطأ شبكة"})."
                )
            }
        }
    }

    fun startUpdateDownload(manifest: ReleaseManifest) {
        downloadJob?.cancel()
        val currentVer = BuildConfig.VERSION_NAME
        _updateState.value = UpdateUiState.Downloading(
            currentVersion = currentVer,
            manifest = manifest,
            progressPercent = 0,
            downloadedMb = 0.0,
            totalMb = manifest.sizeMb
        )
        downloadJob = viewModelScope.launch {
            val res = updateRepository.downloadApkWithProgress(
                apkUrl = manifest.apkUrl,
                expectedSizeMb = manifest.sizeMb
            ) { pct, dlMb, totalMb ->
                _updateState.value = UpdateUiState.Downloading(
                    currentVersion = currentVer,
                    manifest = manifest,
                    progressPercent = pct,
                    downloadedMb = dlMb,
                    totalMb = totalMb
                )
            }
            res.onSuccess { file ->
                _updateState.value = UpdateUiState.ReadyToInstall(
                    currentVersion = currentVer,
                    manifest = manifest,
                    downloadedFilePath = file.absolutePath
                )
            }.onFailure { err ->
                _updateState.value = UpdateUiState.Error(
                    currentVersion = currentVer,
                    message = err.localizedMessage ?: "فشل تنزيل التحديث"
                )
            }
        }
    }

    fun cancelUpdateDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _updateState.value = UpdateUiState.Hidden
    }

    fun dismissUpdateModal() {
        if (_updateState.value !is UpdateUiState.Downloading) {
            _updateState.value = UpdateUiState.Hidden
        }
    }

    fun emitMessage(msg: String) {
        _toastEvents.tryEmit(msg)
    }

    override fun onCleared() {
        super.onCleared()
        feedbackHelper.release()
    }
}

private fun ScanRecordEntity.toLocalScanItem(): ScanItem = ScanItem(
    id = id.toString(),
    rawValue = rawValue,
    displayValue = displayValue,
    formatCode = formatCode,
    formatLabel = formatLabel,
    contentType = contentType,
    source = source,
    timestamp = timestamp,
    isFavorite = isFavorite,
    note = note,
    scanCount = scanCount
)
