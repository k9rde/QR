package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ReleaseManifest
import com.example.data.model.UpdateUiState
import com.example.data.repository.AppReleaseConfig
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.IceBlue
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.BarcodeActionHelper
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveUpdateModal(
    state: UpdateUiState,
    onDismiss: () -> Unit,
    onStartDownload: (ReleaseManifest) -> Unit,
    onCancelDownload: () -> Unit,
    onRetryCheck: () -> Unit
) {
    if (state is UpdateUiState.Hidden) return

    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (state !is UpdateUiState.Downloading) onDismiss()
                }
            )
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(28.dp),
            accentBorder = SkyCyan,
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header Banner Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_scanner_hero_1796662076537),
                        contentDescription = "تحديث التطبيق",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x66050B16),
                                        Color(0xE6050B16)
                                    )
                                )
                            )
                    )

                    if (state !is UpdateUiState.Downloading) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "إغلاق",
                                tint = Color.White
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_barqscan_logo_1796662076394),
                            contentDescription = "أيقونة التطبيق",
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, SkyCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            val statusText = when (state) {
                                is UpdateUiState.Checking -> "جاري التحقق من التحديثات..."
                                is UpdateUiState.Available -> "يتوفر تحديث جديد للتطبيق"
                                is UpdateUiState.Downloading -> "جاري تنزيل التحديث..."
                                is UpdateUiState.ReadyToInstall -> "اكتمل التنزيل وجاهز للتثبيت"
                                is UpdateUiState.UpToDate -> "التطبيق محدث إلى آخر إصدار"
                                is UpdateUiState.Error -> "تعذر التحقق من التحديث"
                                UpdateUiState.Hidden -> ""
                            }
                            val currentVer = when (state) {
                                is UpdateUiState.Available -> state.currentVersion
                                is UpdateUiState.Downloading -> state.currentVersion
                                is UpdateUiState.ReadyToInstall -> state.currentVersion
                                is UpdateUiState.UpToDate -> state.currentVersion
                                is UpdateUiState.Error -> state.currentVersion
                                else -> "1.0.0"
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "الإصدار المثبت حالياً: v$currentVer",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IceBlue
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                when (state) {
                    is UpdateUiState.Checking -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = SkyCyan,
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 3.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "جاري الاتصال بخادم التحديثات...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary
                            )
                        }
                    }

                    is UpdateUiState.UpToDate -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(EmeraldGlow.copy(alpha = 0.14f))
                                .border(1.dp, EmeraldGlow.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldGlow,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "أنت تستخدم أحدث إصدار مستقر من قارئ الباركود (v${state.currentVersion}).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    BarcodeActionHelper.openUrl(context, AppReleaseConfig.DOWNLOAD_PAGE_URL)
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SkyCyan)
                            ) {
                                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("صفحة الإصدار")
                            }
                            LiquidGlassPrimaryButton(
                                text = "حسناً",
                                modifier = Modifier.weight(1f),
                                onClick = onDismiss
                            )
                        }
                    }

                    is UpdateUiState.Error -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(CoralRed.copy(alpha = 0.14f))
                                .border(1.dp, CoralRed.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = CoralRed,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    BarcodeActionHelper.openUrl(context, AppReleaseConfig.DOWNLOAD_PAGE_URL)
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SkyCyan)
                            ) {
                                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("فتح الموقع")
                            }
                            LiquidGlassPrimaryButton(
                                text = "إعادة المحاولة",
                                icon = Icons.Rounded.Refresh,
                                modifier = Modifier.weight(1f),
                                onClick = onRetryCheck
                            )
                        }
                    }

                    is UpdateUiState.Available,
                    is UpdateUiState.Downloading,
                    is UpdateUiState.ReadyToInstall -> {
                        val manifest = when (state) {
                            is UpdateUiState.Available -> state.manifest
                            is UpdateUiState.Downloading -> state.manifest
                            is UpdateUiState.ReadyToInstall -> state.manifest
                            else -> error("Unreachable")
                        }
                        val currentVersion = when (state) {
                            is UpdateUiState.Available -> state.currentVersion
                            is UpdateUiState.Downloading -> state.currentVersion
                            is UpdateUiState.ReadyToInstall -> state.currentVersion
                            else -> "1.0.0"
                        }

                        // Metadata Chips Row
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiquidGlassPill(text = manifest.releaseDate)
                            LiquidGlassPill(text = String.format(Locale.US, "%.1f MB", manifest.sizeMb))
                            LiquidGlassPill(
                                text = "v$currentVersion ← v${manifest.version}",
                                selected = true
                            )
                        }

                        if (state is UpdateUiState.Downloading) {
                            Spacer(Modifier.height(16.dp))
                            val animatedProgress by animateFloatAsState(
                                targetValue = state.progressPercent / 100f,
                                animationSpec = tween(durationMillis = 120),
                                label = "dlProgress"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "جاري تنزيل التحديث...",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SkyCyan
                                )
                                Text(
                                    text = "${state.progressPercent}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                                        .height(10.dp)
                                        .clip(CircleShape)
                                        .background(Brush.horizontalGradient(listOf(SkyCyan, ElectricTeal)))
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "تم تنزيل %.1f MB | الحجم الكلي: %.1f MB",
                                    state.downloadedMb,
                                    state.totalMb
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }

                        if (manifest.changelog.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = "ما تم إضافته أو تحديثه",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                manifest.changelog.forEach { line ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = ElectricTeal,
                                            modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = line,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        when (state) {
                            is UpdateUiState.Downloading -> {
                                OutlinedButton(
                                    onClick = onCancelDownload,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("cancel_update_download_button"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralRed)
                                ) {
                                    Text("إلغاء التنزيل", fontWeight = FontWeight.Bold)
                                }
                            }

                            is UpdateUiState.Available -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onDismiss,
                                        modifier = Modifier.weight(0.9f).height(52.dp),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                                    ) {
                                        Text("لاحقاً")
                                    }
                                    LiquidGlassPrimaryButton(
                                        text = "تنزيل التحديث",
                                        icon = Icons.Rounded.CloudDownload,
                                        modifier = Modifier.weight(1.3f).testTag("start_update_download_button"),
                                        onClick = { onStartDownload(manifest) }
                                    )
                                }
                            }

                            is UpdateUiState.ReadyToInstall -> {
                                LiquidGlassPrimaryButton(
                                    text = "فتح صفحة التحميل الرسمية",
                                    icon = Icons.Rounded.SystemUpdate,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        BarcodeActionHelper.openUrl(context, manifest.pageUrl)
                                    }
                                )
                            }

                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}
