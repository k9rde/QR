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
import com.example.data.model.ScanRecordEntity
import com.example.data.model.ScanSource
import com.example.data.model.UpdateUiState
import com.example.data.repository.ScanRepository
import com.example.data.repository.UpdateRepository
import com.example.util.BarcodeActionHelper
import com.example.util.ScanFeedbackHelper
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HistorySortOrder(val label: String) {
    NEWEST("الأحدث"),
    OLDEST("الأقدم"),
    FAVORITES_FIRST("المفضلة أولاً")
}

class BarqScanViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val scanRepository = ScanRepository(database.scanDao())
    private val settingsStore = SettingsDataStore(application)
    private val updateRepository = UpdateRepository(application)
    private val feedbackHelper = ScanFeedbackHelper(application)

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val allScans: StateFlow<List<ScanRecordEntity>> = scanRepository.allScans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // History filter & search state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow<BarcodeContentType?>(null)
    val selectedFilter: StateFlow<BarcodeContentType?> = _selectedFilter.asStateFlow()

    private val _favoritesOnly = MutableStateFlow(false)
    val favoritesOnly: StateFlow<Boolean> = _favoritesOnly.asStateFlow()

    private val _sortOrder = MutableStateFlow(HistorySortOrder.NEWEST)
    val sortOrder: StateFlow<HistorySortOrder> = _sortOrder.asStateFlow()

    val filteredScans: StateFlow<List<ScanRecordEntity>> = combine(
        allScans,
        _searchQuery,
        _selectedFilter,
        _favoritesOnly,
        _sortOrder
    ) { list, query, filter, favOnly, sort ->
        val q = query.trim().lowercase()
        val filtered = list.filter { item ->
            val matchesQuery = q.isEmpty() ||
                item.rawValue.lowercase().contains(q) ||
                item.displayValue.lowercase().contains(q) ||
                item.note.lowercase().contains(q) ||
                item.formatLabel.lowercase().contains(q)
            val matchesFilter = filter == null || item.contentType == filter.name
            val matchesFav = !favOnly || item.isFavorite
            matchesQuery && matchesFilter && matchesFav
        }
        when (sort) {
            HistorySortOrder.NEWEST -> filtered.sortedByDescending { it.timestamp }
            HistorySortOrder.OLDEST -> filtered.sortedBy { it.timestamp }
            HistorySortOrder.FAVORITES_FIRST -> filtered.sortedWith(
                compareByDescending<ScanRecordEntity> { it.isFavorite }.thenByDescending { it.timestamp }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active detail modal
    private val _activeRecord = MutableStateFlow<ScanRecordEntity?>(null)
    val activeRecord: StateFlow<ScanRecordEntity?> = _activeRecord.asStateFlow()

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

    fun saveGeneratedCode(rawContent: String, formatCode: Int, formatLabel: String) {
        if (!settings.value.saveGeneratedToHistory) return
        val parsed = BarcodePayloadParser.parseRaw(rawContent, formatCode, formatLabel)
        viewModelScope.launch {
            scanRepository.recordScan(parsed, ScanSource.GENERATED, preventDuplicates = true)
            emitMessage("تم حفظ الباركود المُنشأ في السجل")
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
                scanRepository.recordScan(
                    parsed = parsed,
                    source = source,
                    preventDuplicates = currentSettings.preventDuplicates
                )
            } else {
                ScanRecordEntity(
                    id = 0L,
                    rawValue = parsed.rawValue,
                    displayValue = parsed.displayValue,
                    formatCode = parsed.formatCode,
                    formatLabel = parsed.formatLabel,
                    contentType = parsed.contentType.name,
                    source = source.name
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

    fun openRecordDetails(record: ScanRecordEntity) {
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

    fun toggleFavorite(record: ScanRecordEntity) {
        viewModelScope.launch {
            if (record.id > 0L) {
                scanRepository.toggleFavorite(record.id, record.isFavorite)
            }
            if (_activeRecord.value?.id == record.id) {
                _activeRecord.value = _activeRecord.value?.copy(isFavorite = !record.isFavorite)
            }
        }
    }

    fun updateNote(id: Long, note: String) {
        viewModelScope.launch {
            if (id > 0L) {
                scanRepository.updateNote(id, note)
                if (_activeRecord.value?.id == id) {
                    _activeRecord.value = _activeRecord.value?.copy(note = note.trim())
                }
            }
        }
    }

    fun deleteScan(id: Long) {
        viewModelScope.launch {
            scanRepository.deleteById(id)
            emitMessage("تم حذف العنصر من السجل")
        }
    }

    fun deleteScans(ids: List<Long>) {
        viewModelScope.launch {
            scanRepository.deleteByIds(ids)
            emitMessage("تم حذف ${ids.size} عناصر من السجل")
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            scanRepository.clearAll()
            emitMessage("تم مسح السجل بالكامل")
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
            val content = if (asJson) scanRepository.exportJson() else scanRepository.exportCsv()
            val filename = if (asJson) "barqscan_history.json" else "barqscan_history.csv"
            val mime = if (asJson) "application/json" else "text/csv"
            BarcodeActionHelper.shareTextFile(getApplication(), filename, mime, content)
        }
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
