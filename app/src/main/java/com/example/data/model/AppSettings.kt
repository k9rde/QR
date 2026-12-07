package com.example.data.model

data class AppSettings(
    val glassOpacity: Float = 0.24f,
    val glassBlurEnabled: Boolean = true,
    val highContrastGlass: Boolean = false,
    val reducedMotion: Boolean = false,
    val beepOnScan: Boolean = true,
    val vibrateOnScan: Boolean = true,
    val autoSaveHistory: Boolean = true,
    val preventDuplicates: Boolean = true,
    val autoCopyToClipboard: Boolean = false,
    val autoOpenUrls: Boolean = false,
    val batchScanDefault: Boolean = false,
    val saveGeneratedToHistory: Boolean = true,
    val autoCheckUpdates: Boolean = true,
    val useFrontCamera: Boolean = false
)
