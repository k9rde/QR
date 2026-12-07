package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AppSettings
import com.example.ui.components.DeveloperContactCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush

@Composable
fun SettingsScreen(
    settings: AppSettings,
    totalScansCount: Int,
    isCloudSynced: Boolean,
    firebaseReady: Boolean = false,
    userName: String,
    userEmail: String,
    onSignInWithGoogle: () -> Unit = {},
    onSignOut: () -> Unit,
    onGlassOpacityChange: (Float) -> Unit,
    onBooleanSettingChange: (String, Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onClearHistory: () -> Unit,
    onResetSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showClearConfirm by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "الإعدادات الشاملة",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            // 0. Google Account & Cloud Sync
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = if (isCloudSynced) ElectricTeal else SkyCyan,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val initial = if (isCloudSynced) {
                            userName.trim().firstOrNull()?.uppercase()
                                ?: userEmail.trim().firstOrNull()?.uppercase()
                                ?: "G"
                        } else {
                            "L"
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(SkyCyan.copy(alpha = 0.35f), ElectricTeal.copy(alpha = 0.35f))
                                    )
                                )
                                .border(
                                    1.dp,
                                    (if (isCloudSynced) ElectricTeal else SkyCyan).copy(alpha = 0.6f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    isCloudSynced -> userName.ifBlank { "حساب Google" }
                                    firebaseReady -> "وضع الضيف (بدون حساب)"
                                    else -> "الوضع المحلي (بدون سحابة)"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (isCloudSynced && userEmail.isNotBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            } else if (!isCloudSynced) {
                                Text(
                                    text = if (firebaseReady) {
                                        "سجّل الدخول بحساب Google لمزامنة رموزك وسجلك سحابياً"
                                    } else {
                                        "لتفعيل المزامنة السحابية عبر Google: أضف GOOGLE_SERVICES_JSON لأسرار GitHub أو حمّل APK من AI Studio"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = if (isCloudSynced) ElectricTeal else SkyCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isCloudSynced) {
                                        "المزامنة السحابية مفعّلة • $totalScansCount عنصر محفوظ"
                                    } else {
                                        "محفوظ محلياً على الجهاز • $totalScansCount عنصر"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCloudSynced) ElectricTeal else SkyCyan
                                )
                            }
                        }
                    }

                    if (isCloudSynced) {
                        OutlinedButton(
                            onClick = { showSignOutConfirm = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralRed)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("تسجيل الخروج من Google")
                        }
                    } else if (firebaseReady) {
                        LiquidGlassPrimaryButton(
                            text = "تسجيل الدخول بحساب Google",
                            icon = Icons.Rounded.Login,
                            modifier = Modifier.fillMaxWidth().testTag("settings_google_sign_in_button"),
                            onClick = onSignInWithGoogle
                        )
                    }
                }
            }

            // 1. Updates & Version Control
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = SkyCyan,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = SkyCyan)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "التحديثات والإصدار",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "الإصدار الحالي: v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SkyCyan
                            )
                        }
                    }

                    LiquidGlassPrimaryButton(
                        text = "التحقق من التحديثات",
                        icon = Icons.Rounded.SystemUpdate,
                        modifier = Modifier.fillMaxWidth().testTag("check_updates_button"),
                        onClick = onCheckUpdates
                    )

                    SettingSwitchRow(
                        title = "التحقق التلقائي من التحديثات",
                        subtitle = "فحص التوفر عند فتح التطبيق",
                        checked = settings.autoCheckUpdates,
                        onCheckedChange = { onBooleanSettingChange("auto_check_updates", it) }
                    )
                }
            }

            // 2. Liquid Glass & Appearance Control
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ElectricTeal)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "الزجاج السائل والشفافية",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "درجة شفافية البطاقات",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${(settings.glassOpacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SkyCyan
                        )
                    }

                    Slider(
                        value = settings.glassOpacity,
                        onValueChange = onGlassOpacityChange,
                        valueRange = 0.10f..0.85f,
                        modifier = Modifier.fillMaxWidth().testTag("glass_opacity_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = SkyCyan,
                            activeTrackColor = SkyCyan,
                            inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassPill(
                            text = "شفاف جداً",
                            selected = settings.glassOpacity < 0.20f,
                            modifier = Modifier.weight(1f),
                            onClick = { onGlassOpacityChange(0.14f) }
                        )
                        LiquidGlassPill(
                            text = "متوازن",
                            selected = settings.glassOpacity in 0.20f..0.42f,
                            modifier = Modifier.weight(1f),
                            onClick = { onGlassOpacityChange(0.26f) }
                        )
                        LiquidGlassPill(
                            text = "داكن واضح",
                            selected = settings.glassOpacity > 0.42f,
                            modifier = Modifier.weight(1f),
                            onClick = { onGlassOpacityChange(0.58f) }
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                    SettingSwitchRow(
                        title = "توهج وعمق الخلفية",
                        subtitle = "إضاءة زجاجية محيطية عالية السلاسة 120Hz",
                        checked = settings.glassBlurEnabled,
                        onCheckedChange = { onBooleanSettingChange("glass_blur", it) }
                    )
                    SettingSwitchRow(
                        title = "تباين زجاجي عالٍ",
                        subtitle = "رفع وضوح البطاقات في الإضاءة القوية",
                        checked = settings.highContrastGlass,
                        onCheckedChange = { onBooleanSettingChange("high_contrast_glass", it) }
                    )
                    SettingSwitchRow(
                        title = "تقليل الحركة",
                        subtitle = "تثبيت شعاع الليزر وتقليل تأثيرات التكبير",
                        checked = settings.reducedMotion,
                        onCheckedChange = { onBooleanSettingChange("reduced_motion", it) }
                    )
                }
            }

            // 3. Scanner & History Behavior
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = SkyCyan)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "إعدادات الماسح والسجل",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    SettingSwitchRow(
                        title = "الحفظ التلقائي في السجل",
                        subtitle = "حفظ كل باركود تم مسحه مباشرة",
                        checked = settings.autoSaveHistory,
                        onCheckedChange = { onBooleanSettingChange("auto_save_history", it) }
                    )
                    SettingSwitchRow(
                        title = "منع تكرار العناصر ودمج العداد",
                        subtitle = "تحديث التاريخ وزيادة العداد عند إعادة مسح نفس الكود",
                        checked = settings.preventDuplicates,
                        onCheckedChange = { onBooleanSettingChange("prevent_duplicates", it) }
                    )
                    SettingSwitchRow(
                        title = "حفظ الرموز المُنشأة في السجل",
                        subtitle = "إضافة الباركودات المصنوعة للسجل عند حفظها",
                        checked = settings.saveGeneratedToHistory,
                        onCheckedChange = { onBooleanSettingChange("save_generated", it) }
                    )
                    SettingSwitchRow(
                        title = "صوت التنبيه عند المسح",
                        subtitle = "إصدار نغمة خفيفة فور قراءة الرمز",
                        checked = settings.beepOnScan,
                        onCheckedChange = { onBooleanSettingChange("beep_on_scan", it) }
                    )
                    SettingSwitchRow(
                        title = "الاهتزاز عند المسح",
                        subtitle = "استجابة لمسية فورية",
                        checked = settings.vibrateOnScan,
                        onCheckedChange = { onBooleanSettingChange("vibrate_on_scan", it) }
                    )
                    SettingSwitchRow(
                        title = "نسخ النتيجة تلقائياً للحافظة",
                        subtitle = "نسخ المحتوى بمجرد قراءته",
                        checked = settings.autoCopyToClipboard,
                        onCheckedChange = { onBooleanSettingChange("auto_copy", it) }
                    )
                    SettingSwitchRow(
                        title = "فتح الروابط تلقائياً",
                        subtitle = "فتح مواقع الويب فور مسح رمز URL",
                        checked = settings.autoOpenUrls,
                        onCheckedChange = { onBooleanSettingChange("auto_open_urls", it) }
                    )
                    SettingSwitchRow(
                        title = "بدء التشغيل بوضع المسح المتواصل",
                        subtitle = "مسح أكثر من باركود متتالٍ دون توقف",
                        checked = settings.batchScanDefault,
                        onCheckedChange = { onBooleanSettingChange("batch_scan_default", it) }
                    )
                    SettingSwitchRow(
                        title = "الكاميرا الأمامية افتراضياً",
                        subtitle = "استخدام عدسة السيلفي عند فتح الماسح",
                        checked = settings.useFrontCamera,
                        onCheckedChange = { onBooleanSettingChange("use_front_camera", it) }
                    )
                }
            }

            // 4. Data & Backup
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "إدارة البيانات والنسخ الاحتياطي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "العناصر المحفوظة حالياً: $totalScansCount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportCsv,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SkyCyan)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تصدير CSV")
                        }
                        OutlinedButton(
                            onClick = onExportJson,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricTeal)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تصدير JSON")
                        }
                    }

                    OutlinedButton(
                        onClick = onImportJson,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("import_json_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SkyCyan)
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("استيراد نسخة احتياطية (JSON)")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onResetSettings,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ضبط المصنع")
                        }
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralRed)
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("مسح السجل")
                        }
                    }
                }
            }

            // 5. Developer Contact Card at the Very Bottom
            DeveloperContactCard()
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = Color(0xFF0E1D33),
            titleContentColor = Color.White,
            textContentColor = TextSecondary,
            title = { Text("تأكيد مسح السجل", fontWeight = FontWeight.Bold) },
            text = { Text("سيتم حذف جميع الباركودات المحفوظة نهائياً. هل تريد المتابعة؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearHistory()
                    }
                ) {
                    Text("نعم، امسح السجل", color = CoralRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("إلغاء", color = TextMuted)
                }
            }
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            containerColor = Color(0xFF0E1D33),
            titleContentColor = Color.White,
            textContentColor = TextSecondary,
            title = { Text("تسجيل الخروج", fontWeight = FontWeight.Bold) },
            text = { Text("تبقى جميع رموز QR والسجل محفوظة في حسابك السحابي ويمكنك استعادتها بمجرد تسجيل الدخول مرة أخرى. هل تريد تسجيل الخروج؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    }
                ) {
                    Text("نعم، تسجيل الخروج", color = CoralRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) {
                    Text("إلغاء", color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SkyCyan,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = Color.White.copy(alpha = 0.12f)
            )
        )
    }
}
