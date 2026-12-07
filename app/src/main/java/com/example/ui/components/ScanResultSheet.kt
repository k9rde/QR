package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BarcodePayloadParser
import com.example.data.model.ParsedPayload
import com.example.data.model.ScanItem
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.BarcodeActionHelper
import com.example.util.BarcodeImageGenerator
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScanResultModal(
    record: ScanItem,
    onDismiss: () -> Unit,
    onToggleFavorite: (ScanItem) -> Unit,
    onSaveNote: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val parsed = remember(record.rawValue, record.formatCode) {
        BarcodePayloadParser.parseRaw(record.rawValue, record.formatCode, record.formatLabel)
    }
    var noteDraft by remember(record.id, record.note) { mutableStateOf(record.note) }
    var previewBitmap by remember(record.rawValue, record.formatCode) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(record.rawValue, record.formatCode) {
        val targetFormat = BarcodeImageGenerator.zxingFormatFromMlKit(record.formatCode)
        previewBitmap = BarcodeImageGenerator.generateBitmap(
            content = record.rawValue,
            format = targetFormat,
            width = 480,
            height = 360
        ).getOrElse {
            BarcodeImageGenerator.generateBitmap(
                content = record.rawValue,
                format = com.google.zxing.BarcodeFormat.QR_CODE,
                width = 480,
                height = 480
            ).getOrNull()
        }
    }

    val dateFormatted = remember(record.timestamp) {
        SimpleDateFormat("yyyy/MM/dd - hh:mm a", Locale("ar")).format(Date(record.timestamp))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            accentBorder = parsed.contentType.accentColor,
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LiquidGlassPill(
                            text = parsed.contentType.arabicLabel,
                            selected = true,
                            accentColor = parsed.contentType.accentColor
                        )
                        Spacer(Modifier.width(8.dp))
                        LiquidGlassPill(text = record.formatLabel)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onToggleFavorite(record) },
                            modifier = Modifier.size(48.dp).testTag("result_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (record.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "مفضلة",
                                tint = if (record.isFavorite) AmberGlow else TextMuted
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp).testTag("result_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "إغلاق",
                                tint = Color.White
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Rendered Barcode Preview
                previewBitmap?.let { bmp ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "صورة الباركود",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // Metadata strip
                Text(
                    text = "$dateFormatted • المصدر: ${record.parsedSource().arabicLabel} • مرات المسح: ${record.scanCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                Spacer(Modifier.height(10.dp))

                // Structured Details Card
                StructuredPayloadSection(
                    payload = parsed.payload,
                    rawValue = record.rawValue,
                    onCopy = { label, text ->
                        BarcodeActionHelper.copyToClipboard(context, label, text)
                        onShowMessage("تم نسخ $label")
                    }
                )

                Spacer(Modifier.height(14.dp))

                // Quick Smart Actions
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (val p = parsed.payload) {
                        is ParsedPayload.Url -> {
                            ActionChipButton("فتح الرابط", Icons.Rounded.OpenInBrowser, SkyCyan) {
                                BarcodeActionHelper.openUrl(context, p.url)
                            }
                        }
                        is ParsedPayload.Wifi -> {
                            ActionChipButton("إعدادات الواي فاي", Icons.Rounded.Wifi, ElectricTeal) {
                                BarcodeActionHelper.openWifiSettings(context)
                            }
                            if (p.password.isNotBlank()) {
                                ActionChipButton("نسخ كلمة السر", Icons.Rounded.ContentCopy, SkyCyan) {
                                    BarcodeActionHelper.copyToClipboard(context, "كلمة سر الواي فاي", p.password)
                                    onShowMessage("تم نسخ كلمة السر")
                                }
                            }
                        }
                        is ParsedPayload.Contact -> {
                            ActionChipButton("حفظ جهة الاتصال", Icons.Rounded.PersonAdd, SkyCyan) {
                                BarcodeActionHelper.insertContact(context, p)
                            }
                            if (p.phone.isNotBlank()) {
                                ActionChipButton("اتصال", Icons.Rounded.Call, ElectricTeal) {
                                    BarcodeActionHelper.dialPhone(context, p.phone)
                                }
                            }
                        }
                        is ParsedPayload.Phone -> {
                            ActionChipButton("اتصال", Icons.Rounded.Call, ElectricTeal) {
                                BarcodeActionHelper.dialPhone(context, p.number)
                            }
                        }
                        is ParsedPayload.Sms -> {
                            ActionChipButton("إرسال رسالة", Icons.Rounded.Sms, AmberGlow) {
                                BarcodeActionHelper.sendSms(context, p.phoneNumber, p.message)
                            }
                        }
                        is ParsedPayload.Email -> {
                            ActionChipButton("إرسال بريد", Icons.Rounded.Email, SkyCyan) {
                                BarcodeActionHelper.sendEmail(context, p.address, p.subject, p.body)
                            }
                        }
                        is ParsedPayload.Geo -> {
                            ActionChipButton("فتح في الخرائط", Icons.Rounded.Map, ElectricTeal) {
                                BarcodeActionHelper.openMap(context, p.latitude, p.longitude, p.label)
                            }
                        }
                        is ParsedPayload.Product -> {
                            ActionChipButton("بحث عن المنتج", Icons.Rounded.Search, SkyCyan) {
                                BarcodeActionHelper.searchOnWeb(context, p.code)
                            }
                        }
                        else -> {
                            ActionChipButton("بحث في الويب", Icons.Rounded.Search, SkyCyan) {
                                BarcodeActionHelper.searchOnWeb(context, record.rawValue)
                            }
                        }
                    }

                    ActionChipButton("نسخ النص", Icons.Rounded.ContentCopy, Color.White) {
                        BarcodeActionHelper.copyToClipboard(context, "الباركود", record.rawValue)
                        onShowMessage("تم النسخ إلى الحافظة")
                    }

                    ActionChipButton("مشاركة النص", Icons.Rounded.Share, Color.White) {
                        BarcodeActionHelper.shareText(context, record.rawValue)
                    }

                    previewBitmap?.let { bmp ->
                        ActionChipButton("مشاركة الصورة", Icons.Rounded.Image, ElectricTeal) {
                            scope.launch {
                                BarcodeImageGenerator.shareBitmap(context, bmp, record.displayValue)
                            }
                        }
                    }
                }

                if (record.id.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))

                    // Custom Note Input
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        label = { Text("ملاحظة أو تسمية خاصة (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("result_note_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SkyCyan,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = SkyCyan,
                            unfocusedLabelColor = TextMuted
                        ),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    onSaveNote(record.id, noteDraft)
                                    onShowMessage("تم حفظ الملاحظة")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "حفظ الملاحظة",
                                    tint = ElectricTeal
                                )
                            }
                        }
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (record.id.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                onDelete(record.id)
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralRed)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("حذف من السجل")
                        }
                    }
                    LiquidGlassPrimaryButton(
                        text = "تم",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (record.id.isNotBlank() && noteDraft.trim() != record.note.trim()) {
                                onSaveNote(record.id, noteDraft)
                            }
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StructuredPayloadSection(
    payload: ParsedPayload,
    rawValue: String,
    onCopy: (String, String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        when (payload) {
            is ParsedPayload.Wifi -> {
                var showPass by remember { mutableStateOf(false) }
                DetailRow("اسم الشبكة", payload.ssid)
                DetailRow("التشفير", payload.encryption)
                if (payload.password.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("كلمة المرور", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = if (showPass) payload.password else "•".repeat(payload.password.length.coerceAtLeast(6)),
                                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = Color.White
                            )
                        }
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                imageVector = if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "إظهار كلمة المرور",
                                tint = SkyCyan
                            )
                        }
                    }
                }
            }

            is ParsedPayload.Contact -> {
                DetailRow("الاسم", payload.name)
                if (payload.phone.isNotBlank()) DetailRow("الهاتف", payload.phone, mono = true)
                if (payload.email.isNotBlank()) DetailRow("البريد", payload.email, mono = true)
                if (payload.organization.isNotBlank()) DetailRow("المؤسسة", payload.organization)
                if (payload.address.isNotBlank()) DetailRow("العنوان", payload.address)
            }

            is ParsedPayload.Email -> {
                DetailRow("البريد", payload.address, mono = true)
                if (payload.subject.isNotBlank()) DetailRow("الموضوع", payload.subject)
                if (payload.body.isNotBlank()) DetailRow("النص", payload.body)
            }

            is ParsedPayload.Sms -> {
                DetailRow("الرقم", payload.phoneNumber, mono = true)
                if (payload.message.isNotBlank()) DetailRow("الرسالة", payload.message)
            }

            is ParsedPayload.Geo -> {
                DetailRow("الإحداثيات", "${payload.latitude}, ${payload.longitude}", mono = true)
            }

            is ParsedPayload.CalendarEvent -> {
                DetailRow("الحدث", payload.summary)
                if (payload.location.isNotBlank()) DetailRow("المكان", payload.location)
                if (payload.start.isNotBlank()) DetailRow("البداية", payload.start, mono = true)
            }

            else -> {
                Text(
                    text = rawValue,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = if (payload is ParsedPayload.Url || payload is ParsedPayload.Product || payload is ParsedPayload.Phone) {
                            JetBrainsMonoFontFamily
                        } else {
                            MaterialTheme.typography.bodyLarge.fontFamily
                        }
                    ),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, mono: Boolean = false) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(
            text = value,
            style = if (mono) {
                MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily)
            } else {
                MaterialTheme.typography.bodyLarge
            },
            color = Color.White,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActionChipButton(
    text: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    LiquidGlassPill(
        text = text,
        icon = icon,
        selected = true,
        accentColor = tint,
        onClick = onClick
    )
}
