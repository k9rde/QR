package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextMuted
import com.example.util.BarcodeImageGenerator
import com.example.util.GeneratorFormat
import kotlinx.coroutines.launch

enum class GeneratorTemplate(val label: String, val icon: ImageVector) {
    TEXT("نص", Icons.Rounded.TextFields),
    URL("رابط", Icons.Rounded.Link),
    WIFI("واي فاي", Icons.Rounded.Wifi),
    PHONE("هاتف", Icons.Rounded.Phone),
    EMAIL("إيميل", Icons.Rounded.Email),
    SMS("رسالة", Icons.Rounded.Sms),
    CONTACT("جهة اتصال", Icons.Rounded.Person),
    GEO("موقع", Icons.Rounded.Map),
    BARCODE("باركود 1D/2D", Icons.Rounded.ViewWeek)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeneratorScreen(
    onSaveToHistory: (rawContent: String, mlkitFormat: Int, formatLabel: String, silent: Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTemplate by remember { mutableStateOf(GeneratorTemplate.TEXT) }
    var selectedFormat by remember { mutableStateOf(GeneratorFormat.QR_CODE) }

    // Fields
    var textValue by remember { mutableStateOf("") }
    var wifiSsid by remember { mutableStateOf("") }
    var wifiPass by remember { mutableStateOf("") }
    var wifiEnc by remember { mutableStateOf("WPA") }
    var phoneNum by remember { mutableStateOf("") }
    var emailAddr by remember { mutableStateOf("") }
    var emailSubj by remember { mutableStateOf("") }
    var emailBody by remember { mutableStateOf("") }
    var smsBody by remember { mutableStateOf("") }
    var contactName by remember { mutableStateOf("") }
    var contactOrg by remember { mutableStateOf("") }
    var geoLat by remember { mutableStateOf("33.3152") }
    var geoLng by remember { mutableStateOf("44.3661") }

    val colorPresets = remember {
        listOf(
            Color(0xFF000000),
            Color(0xFF0369A1),
            Color(0xFF0F766E),
            Color(0xFF6D28D9),
            Color(0xFFBE123C)
        )
    }
    var selectedFgColor by remember { mutableIntStateOf(colorPresets.first().toArgb()) }

    val encodedPayload = remember(
        selectedTemplate, textValue, wifiSsid, wifiPass, wifiEnc,
        phoneNum, emailAddr, emailSubj, emailBody, smsBody,
        contactName, contactOrg, geoLat, geoLng
    ) {
        when (selectedTemplate) {
            GeneratorTemplate.TEXT -> textValue.trim()
            GeneratorTemplate.URL -> {
                val u = textValue.trim()
                if (u.isNotBlank() && !u.startsWith("http://", true) && !u.startsWith("https://", true)) {
                    "https://$u"
                } else u
            }
            GeneratorTemplate.WIFI -> {
                if (wifiSsid.isBlank()) "" else "WIFI:T:$wifiEnc;S:${wifiSsid.trim()};P:${wifiPass};;"
            }
            GeneratorTemplate.PHONE -> if (phoneNum.isBlank()) "" else "tel:${phoneNum.trim()}"
            GeneratorTemplate.EMAIL -> {
                if (emailAddr.isBlank()) "" else {
                    val s = android.net.Uri.encode(emailSubj.trim())
                    val b = android.net.Uri.encode(emailBody.trim())
                    "mailto:${emailAddr.trim()}?subject=$s&body=$b"
                }
            }
            GeneratorTemplate.SMS -> if (phoneNum.isBlank()) "" else "smsto:${phoneNum.trim()}:${smsBody.trim()}"
            GeneratorTemplate.CONTACT -> {
                if (contactName.isBlank()) "" else buildString {
                    appendLine("BEGIN:VCARD")
                    appendLine("VERSION:3.0")
                    appendLine("FN:${contactName.trim()}")
                    if (phoneNum.isNotBlank()) appendLine("TEL:${phoneNum.trim()}")
                    if (emailAddr.isNotBlank()) appendLine("EMAIL:${emailAddr.trim()}")
                    if (contactOrg.isNotBlank()) appendLine("ORG:${contactOrg.trim()}")
                    append("END:VCARD")
                }
            }
            GeneratorTemplate.GEO -> if (geoLat.isBlank() || geoLng.isBlank()) "" else "geo:${geoLat.trim()},${geoLng.trim()}"
            GeneratorTemplate.BARCODE -> textValue.trim()
        }
    }

    val activeFormat = if (selectedTemplate == GeneratorTemplate.BARCODE) {
        selectedFormat
    } else {
        GeneratorFormat.QR_CODE
    }

    var generatedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var generationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(encodedPayload, activeFormat, selectedFgColor) {
        if (encodedPayload.isBlank()) {
            generatedBitmap = null
            generationError = null
        } else {
            val res = BarcodeImageGenerator.generateBitmap(
                content = encodedPayload,
                format = activeFormat.zxingFormat,
                foregroundColor = selectedFgColor
            )
            res.onSuccess {
                generatedBitmap = it
                generationError = null
            }.onFailure { err ->
                generatedBitmap = null
                generationError = "صيغة ${activeFormat.displayName} غير صالحة للمدخل الحالي (${err.localizedMessage ?: "تحقق من الطول والأرقام"})"
            }
        }
    }

    val savePngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
        onResult = { uri ->
            val bmp = generatedBitmap
            if (uri != null && bmp != null) {
                scope.launch {
                    BarcodeImageGenerator.writeBitmapToUri(context, bmp, uri)
                        .onSuccess { onShowMessage("تم حفظ صورة الباركود بنجاح") }
                        .onFailure { onShowMessage("تعذر حفظ الصورة") }
                }
            }
        }
    )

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "صانع الباركود و QR",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            // Template Picker
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GeneratorTemplate.entries.forEach { tpl ->
                    LiquidGlassPill(
                        text = tpl.label,
                        icon = tpl.icon,
                        selected = selectedTemplate == tpl,
                        onClick = {
                            selectedTemplate = tpl
                            if (tpl == GeneratorTemplate.BARCODE && selectedFormat == GeneratorFormat.QR_CODE) {
                                selectedFormat = GeneratorFormat.CODE_128
                            }
                        }
                    )
                }
            }

            // Input Card
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (selectedTemplate) {
                        GeneratorTemplate.TEXT,
                        GeneratorTemplate.URL -> {
                            GenField(
                                value = textValue,
                                onValueChange = { textValue = it },
                                label = if (selectedTemplate == GeneratorTemplate.URL) "رابط الموقع" else "النص المراد تحويله",
                                testTag = "generator_primary_input"
                            )
                        }

                        GeneratorTemplate.WIFI -> {
                            GenField(wifiSsid, { wifiSsid = it }, "اسم الشبكة (SSID)", "generator_wifi_ssid")
                            GenField(wifiPass, { wifiPass = it }, "كلمة المرور", "generator_wifi_pass")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("WPA", "WEP", "nopass").forEach { enc ->
                                    LiquidGlassPill(
                                        text = if (enc == "nopass") "مفتوحة" else enc,
                                        selected = wifiEnc == enc,
                                        onClick = { wifiEnc = enc }
                                    )
                                }
                            }
                        }

                        GeneratorTemplate.PHONE -> {
                            GenField(phoneNum, { phoneNum = it }, "رقم الهاتف", "generator_phone_input")
                        }

                        GeneratorTemplate.EMAIL -> {
                            GenField(emailAddr, { emailAddr = it }, "البريد الإلكتروني")
                            GenField(emailSubj, { emailSubj = it }, "الموضوع")
                            GenField(emailBody, { emailBody = it }, "نص الرسالة")
                        }

                        GeneratorTemplate.SMS -> {
                            GenField(phoneNum, { phoneNum = it }, "رقم المستلم")
                            GenField(smsBody, { smsBody = it }, "نص الرسالة")
                        }

                        GeneratorTemplate.CONTACT -> {
                            GenField(contactName, { contactName = it }, "الاسم الكامل")
                            GenField(phoneNum, { phoneNum = it }, "رقم الهاتف")
                            GenField(emailAddr, { emailAddr = it }, "البريد الإلكتروني")
                            GenField(contactOrg, { contactOrg = it }, "الشركة / الجهة")
                        }

                        GeneratorTemplate.GEO -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GenField(geoLat, { geoLat = it }, "خط العرض", modifier = Modifier.weight(1f))
                                GenField(geoLng, { geoLng = it }, "خط الطول", modifier = Modifier.weight(1f))
                            }
                        }

                        GeneratorTemplate.BARCODE -> {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GeneratorFormat.entries.forEach { fmt ->
                                    LiquidGlassPill(
                                        text = fmt.displayName,
                                        selected = selectedFormat == fmt,
                                        accentColor = ElectricTeal,
                                        onClick = { selectedFormat = fmt }
                                    )
                                }
                            }
                            GenField(
                                value = textValue,
                                onValueChange = { textValue = it },
                                label = "القيمة (${selectedFormat.displayName})",
                                testTag = "generator_barcode_value"
                            )
                        }
                    }

                    // Color Presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("لون الرمز:", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            colorPresets.forEach { c ->
                                val argb = c.toArgb()
                                val selected = selectedFgColor == argb
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { selectedFgColor = argb }
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .drawBehind {
                                                if (selected) {
                                                    drawCircle(
                                                        color = SkyCyan.copy(alpha = 0.45f),
                                                        radius = size.maxDimension * 0.72f
                                                    )
                                                }
                                            }
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) SkyCyan else Color.White.copy(alpha = 0.4f),
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live Preview Card
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = SkyCyan,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (generatedBitmap != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White)
                                .padding(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = generatedBitmap!!.asImageBitmap(),
                                contentDescription = "الباركود المُنشأ",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (activeFormat.isSquare) 210.dp else 140.dp)
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onSaveToHistory(encodedPayload, activeFormat.mlkitFormat, activeFormat.displayName, false)
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("generator_save_history_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricTeal)
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("للسجل", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    onSaveToHistory(encodedPayload, activeFormat.mlkitFormat, activeFormat.displayName, true)
                                    savePngLauncher.launch("QR_${System.currentTimeMillis()}.png")
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SkyCyan)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("حفظ PNG", maxLines = 1)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LiquidGlassPrimaryButton(
                            text = "مشاركة الصورة",
                            icon = Icons.Rounded.Share,
                            modifier = Modifier.fillMaxWidth().testTag("generator_share_button"),
                            onClick = {
                                onSaveToHistory(encodedPayload, activeFormat.mlkitFormat, activeFormat.displayName, true)
                                scope.launch {
                                    generatedBitmap?.let { bmp ->
                                        BarcodeImageGenerator.shareBitmap(context, bmp, encodedPayload)
                                    }
                                }
                            }
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = if (generationError != null) CoralRed else TextMuted,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = generationError ?: "أدخل البيانات أعلاه لمعاينة الباركود مباشرة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (generationError != null) CoralRed else TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    testTag: String = "",
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = if (testTag.isNotEmpty()) modifier.testTag(testTag) else modifier,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SkyCyan,
            unfocusedBorderColor = Color.White.copy(alpha = 0.20f),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedLabelColor = SkyCyan,
            unfocusedLabelColor = TextMuted
        )
    )
}
