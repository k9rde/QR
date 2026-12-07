package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class BarcodeContentType(
    val arabicLabel: String,
    val accentHex: Long
) {
    URL("رابط موقع", 0xFF38BDF8),
    WIFI("شبكة واي فاي", 0xFF2DD4BF),
    CONTACT("جهة اتصال", 0xFFA78BFA),
    PHONE("رقم هاتف", 0xFF34D399),
    EMAIL("بريد إلكتروني", 0xFFF472B6),
    SMS("رسالة نصية", 0xFFFBBF24),
    GEO("موقع جغرافي", 0xFFFB7185),
    EVENT("حدث تقويم", 0xFF818CF8),
    PRODUCT("باركود منتج", 0xFF22D3EE),
    TEXT("نص", 0xFF94A3B8);

    val accentColor: Color
        get() = Color(accentHex)

    companion object {
        fun fromName(name: String): BarcodeContentType =
            entries.firstOrNull { it.name == name } ?: TEXT
    }
}

enum class ScanSource(val arabicLabel: String) {
    CAMERA("الكاميرا"),
    GALLERY("المعرض"),
    MANUAL("إدخال يدوي"),
    GENERATED("تم إنشاؤه");

    companion object {
        fun fromName(name: String): ScanSource =
            entries.firstOrNull { it.name == name } ?: CAMERA
    }
}
