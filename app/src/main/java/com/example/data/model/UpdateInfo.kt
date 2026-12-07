package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ReleaseManifest(
    val version: String,
    val versionCode: Int,
    val releaseDate: String,
    val sizeMb: Double,
    val apkUrl: String,
    val pageUrl: String,
    val changelog: List<String> = emptyList()
)

sealed class UpdateUiState {
    data object Hidden : UpdateUiState()
    data object Checking : UpdateUiState()
    data class UpToDate(val currentVersion: String, val manifest: ReleaseManifest?) : UpdateUiState()
    data class Available(val currentVersion: String, val manifest: ReleaseManifest) : UpdateUiState()
    data class Downloading(
        val currentVersion: String,
        val manifest: ReleaseManifest,
        val progressPercent: Int,
        val downloadedMb: Double,
        val totalMb: Double
    ) : UpdateUiState()
    data class ReadyToInstall(
        val currentVersion: String,
        val manifest: ReleaseManifest,
        val downloadedFilePath: String
    ) : UpdateUiState()
    data class Error(val currentVersion: String, val message: String) : UpdateUiState()
}
