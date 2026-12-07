package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.GoogleAuthManager
import com.example.data.model.AppSettings
import com.example.data.model.UpdateUiState
import com.example.ui.BarqScanViewModel
import com.example.ui.components.LiquidGlassBottomBar
import com.example.ui.components.LiquidGlassCanvas
import com.example.ui.components.LiveUpdateModal
import com.example.ui.components.NavTabItem
import com.example.ui.components.ScanResultModal
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GeneratorScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BarqScanTheme
import com.example.ui.theme.SkyCyan
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private fun isFirebaseInitialized(context: Context): Boolean {
    return runCatching {
        FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
    }.getOrDefault(false)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val app = this@MainActivity.application
            val scope = rememberCoroutineScope()

            val firebaseReady = remember { isFirebaseInitialized(context) }
            var currentUser by remember {
                mutableStateOf(
                    if (firebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null
                )
            }
            var guestMode by rememberSaveable { mutableStateOf(false) }
            var authLoading by remember { mutableStateOf(false) }
            var authError by remember { mutableStateOf<String?>(null) }

            if (firebaseReady) {
                DisposableEffect(Unit) {
                    val authInstance = runCatching { Firebase.auth }.getOrNull()
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                        if (auth.currentUser != null) {
                            guestMode = false
                            authLoading = false
                            authError = null
                        }
                    }
                    authInstance?.addAuthStateListener(listener)
                    onDispose { authInstance?.removeAuthStateListener(listener) }
                }

                LaunchedEffect(Unit) {
                    val existing = runCatching { Firebase.auth.currentUser }.getOrNull()
                    if (existing == null && !guestMode) {
                        authLoading = true
                        GoogleAuthManager.attemptAutoSignIn(context)
                        authLoading = false
                    }
                }
            }

            val user = currentUser
            // When Firebase is configured, show Google Sign-In (with Guest local-only option below).
            // When Firebase config is absent, enter local Room mode directly.
            val allowMainApp = !firebaseReady || user != null || guestMode

            if (!allowMainApp) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    BarqScanTheme(settings = AppSettings()) {
                        LiquidGlassCanvas {
                            AuthScreen(
                                firebaseReady = firebaseReady,
                                isLoading = authLoading,
                                errorMessage = authError,
                                onSignInClick = {
                                    scope.launch {
                                        authLoading = true
                                        authError = null
                                        val res = GoogleAuthManager.signInWithGoogle(context)
                                        authLoading = false
                                        res.onFailure { err ->
                                            authError = err.message
                                        }
                                    }
                                },
                                onContinueAsGuest = {
                                    authError = null
                                    guestMode = true
                                }
                            )
                        }
                    }
                }
            } else {
                val scopeKey = user?.uid ?: "local_offline"
                key(scopeKey) {
                    val viewModel: BarqScanViewModel = viewModel(
                        key = scopeKey,
                        factory = viewModelFactory {
                            initializer {
                                BarqScanViewModel(app, user)
                            }
                        }
                    )
                    BarqScanRoot(
                        viewModel = viewModel,
                        user = user,
                        firebaseReady = firebaseReady,
                        onSignInWithGoogle = {
                            scope.launch {
                                val res = GoogleAuthManager.signInWithGoogle(context)
                                res.onSuccess {
                                    guestMode = false
                                }.onFailure { err ->
                                    err.message?.let { viewModel.emitMessage(it) }
                                }
                            }
                        },
                        onSignOut = {
                            if (firebaseReady) {
                                scope.launch {
                                    GoogleAuthManager.signOut(context)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

private const val ROUTE_SCANNER = "scanner"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_GENERATOR = "generator"
private const val ROUTE_SETTINGS = "settings"

@Composable
fun BarqScanRoot(
    viewModel: BarqScanViewModel,
    user: FirebaseUser?,
    firebaseReady: Boolean,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allScans by viewModel.allScans.collectAsStateWithLifecycle()
    val filteredScans by viewModel.filteredScans.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val favoritesOnly by viewModel.favoritesOnly.collectAsStateWithLifecycle()
    val generatedOnly by viewModel.generatedOnly.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val activeRecord by viewModel.activeRecord.collectAsStateWithLifecycle()
    val batchSessionCount by viewModel.batchSessionCount.collectAsStateWithLifecycle()
    val lastBatchBanner by viewModel.lastBatchBanner.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()

    var currentRoute by rememberSaveable { mutableStateOf(ROUTE_SCANNER) }
    val snackbarHostState = remember { SnackbarHostState() }
    val jsonImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importHistoryFromUri(uri)
        }
    }
    val launchJsonImport = {
        jsonImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back handler on secondary tabs returns cleanly to Scanner
    BackHandler(enabled = currentRoute != ROUTE_SCANNER && activeRecord == null && updateState is UpdateUiState.Hidden) {
        currentRoute = ROUTE_SCANNER
    }

    BackHandler(enabled = activeRecord != null) {
        viewModel.dismissRecordDetails()
    }

    val navItems = remember(allScans.size) {
        listOf(
            NavTabItem(
                route = ROUTE_SCANNER,
                label = "الماسح",
                selectedIcon = Icons.Rounded.QrCodeScanner,
                unselectedIcon = Icons.Outlined.QrCodeScanner,
                testTag = "nav_scanner"
            ),
            NavTabItem(
                route = ROUTE_HISTORY,
                label = "السجل",
                selectedIcon = Icons.Rounded.History,
                unselectedIcon = Icons.Outlined.History,
                testTag = "nav_history",
                badgeCount = allScans.size
            ),
            NavTabItem(
                route = ROUTE_GENERATOR,
                label = "إنشاء",
                selectedIcon = Icons.Rounded.QrCode2,
                unselectedIcon = Icons.Outlined.QrCode2,
                testTag = "nav_generator"
            ),
            NavTabItem(
                route = ROUTE_SETTINGS,
                label = "الإعدادات",
                selectedIcon = Icons.Rounded.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_settings"
            )
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BarqScanTheme(settings = settings) {
            LiquidGlassCanvas {
                Box(modifier = Modifier.fillMaxSize()) {
                    Crossfade(
                        targetState = currentRoute,
                        animationSpec = tween(durationMillis = if (settings.reducedMotion) 0 else 180),
                        label = "tabCrossfade"
                    ) { route ->
                        when (route) {
                            ROUTE_SCANNER -> ScannerScreen(
                                settings = settings,
                                batchSessionCount = batchSessionCount,
                                lastBatchBanner = lastBatchBanner,
                                onBarcodeDetected = viewModel::onBarcodeDetectedFromCamera,
                                onPickGalleryUri = viewModel::scanFromGalleryUri,
                                onSubmitManualCode = viewModel::submitManualCode,
                                onResetBatch = viewModel::resetBatchSession,
                                onGoToHistory = { currentRoute = ROUTE_HISTORY }
                            )

                            ROUTE_HISTORY -> HistoryScreen(
                                allScans = allScans,
                                filteredScans = filteredScans,
                                searchQuery = searchQuery,
                                selectedFilter = selectedFilter,
                                favoritesOnly = favoritesOnly,
                                generatedOnly = generatedOnly,
                                sortOrder = sortOrder,
                                isCloudSynced = viewModel.isCloudSynced,
                                onSearchChange = viewModel::setSearchQuery,
                                onSelectFilter = viewModel::setSelectedFilter,
                                onToggleFavoritesOnly = viewModel::setFavoritesOnly,
                                onToggleGeneratedOnly = viewModel::setGeneratedOnly,
                                onChangeSortOrder = viewModel::setSortOrder,
                                onOpenRecord = viewModel::openRecordDetails,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDeleteScans = viewModel::deleteScans,
                                onClearAll = viewModel::clearAllHistory,
                                onExportCsv = { viewModel.exportHistory(asJson = false) },
                                onExportJson = { viewModel.exportHistory(asJson = true) },
                                onImportJson = launchJsonImport
                            )

                            ROUTE_GENERATOR -> GeneratorScreen(
                                onSaveToHistory = viewModel::saveGeneratedCode,
                                onShowMessage = viewModel::emitMessage
                            )

                            ROUTE_SETTINGS -> SettingsScreen(
                                settings = settings,
                                totalScansCount = allScans.size,
                                isCloudSynced = viewModel.isCloudSynced,
                                firebaseReady = firebaseReady,
                                userName = user?.displayName ?: "",
                                userEmail = user?.email ?: "",
                                onSignInWithGoogle = onSignInWithGoogle,
                                onSignOut = onSignOut,
                                onGlassOpacityChange = viewModel::updateGlassOpacity,
                                onBooleanSettingChange = viewModel::updateSettingBoolean,
                                onCheckUpdates = viewModel::checkForUpdates,
                                onExportCsv = { viewModel.exportHistory(asJson = false) },
                                onExportJson = { viewModel.exportHistory(asJson = true) },
                                onImportJson = launchJsonImport,
                                onClearHistory = viewModel::clearAllHistory,
                                onResetSettings = viewModel::resetSettings
                            )
                        }
                    }

                    // Floating Liquid Glass Navigation Bar
                    LiquidGlassBottomBar(
                        items = navItems,
                        currentRoute = currentRoute,
                        onSelect = { currentRoute = it },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )

                    // Global Snackbar Host
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 68.dp, start = 16.dp, end = 16.dp)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(16.dp),
                            containerColor = Color(0xFF0E223D),
                            contentColor = Color.White,
                            actionColor = SkyCyan
                        )
                    }

                    // Active Scan Result Detail Modal
                    activeRecord?.let { record ->
                        ScanResultModal(
                            record = record,
                            onDismiss = viewModel::dismissRecordDetails,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onSaveNote = viewModel::updateNote,
                            onDelete = viewModel::deleteScan,
                            onShowMessage = viewModel::emitMessage
                        )
                    }

                    // In-App Live Update Modal
                    LiveUpdateModal(
                        state = updateState,
                        onDismiss = viewModel::dismissUpdateModal,
                        onStartDownload = viewModel::startUpdateDownload,
                        onCancelDownload = viewModel::cancelUpdateDownload,
                        onRetryCheck = viewModel::checkForUpdates
                    )
                }
            }
        }
    }
}
