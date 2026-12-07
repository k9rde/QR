package com.example.data.model

import com.google.mlkit.vision.barcode.common.Barcode

sealed class ParsedPayload {
    data class Url(val url: String, val title: String = "") : ParsedPayload()
    data class Wifi(
        val ssid: String,
        val password: String,
        val encryption: String,
        val isHidden: Boolean = false
    ) : ParsedPayload()

    data class Contact(
        val name: String,
        val phone: String = "",
        val email: String = "",
        val organization: String = "",
        val address: String = ""
    ) : ParsedPayload()

    data class Phone(val number: String) : ParsedPayload()
    data class Email(val address: String, val subject: String = "", val body: String = "") : ParsedPayload()
    data class Sms(val phoneNumber: String, val message: String = "") : ParsedPayload()
    data class Geo(val latitude: Double, val longitude: Double, val label: String = "") : ParsedPayload()
    data class CalendarEvent(
        val summary: String,
        val location: String = "",
        val start: String = "",
        val end: String = ""
    ) : ParsedPayload()

    data class Product(val code: String, val standard: String) : ParsedPayload()
    data class PlainText(val text: String) : ParsedPayload()
}

data class ParsedBarcodeResult(
    val rawValue: String,
    val displayValue: String,
    val formatCode: Int,
    val formatLabel: String,
    val contentType: BarcodeContentType,
    val payload: ParsedPayload
)

object BarcodePayloadParser {

    fun formatLabelFromMlKit(format: Int): String = when (format) {
        Barcode.FORMAT_QR_CODE -> "QR Code"
        Barcode.FORMAT_AZTEC -> "Aztec"
        Barcode.FORMAT_CODABAR -> "Codabar"
        Barcode.FORMAT_CODE_39 -> "Code 39"
        Barcode.FORMAT_CODE_93 -> "Code 93"
        Barcode.FORMAT_CODE_128 -> "Code 128"
        Barcode.FORMAT_DATA_MATRIX -> "Data Matrix"
        Barcode.FORMAT_EAN_8 -> "EAN-8"
        Barcode.FORMAT_EAN_13 -> "EAN-13"
        Barcode.FORMAT_ITF -> "ITF"
        Barcode.FORMAT_PDF417 -> "PDF417"
        Barcode.FORMAT_UPC_A -> "UPC-A"
        Barcode.FORMAT_UPC_E -> "UPC-E"
        else -> "Barcode"
    }

    fun parseFromMlKit(barcode: Barcode): ParsedBarcodeResult {
        val raw = barcode.rawValue ?: barcode.displayValue.orEmpty()
        val formatLabel = formatLabelFromMlKit(barcode.format)
        return parseRaw(raw = raw, formatCode = barcode.format, formatLabel = formatLabel)
    }

    fun parseRaw(
        raw: String,
        formatCode: Int = Barcode.FORMAT_QR_CODE,
        formatLabel: String = formatLabelFromMlKit(formatCode)
    ): ParsedBarcodeResult {
        val trimmed = raw.trim()

        // 1. Wi-Fi
        if (trimmed.startsWith("WIFI:", ignoreCase = true)) {
            val ssid = extractWifiField(trimmed, "S")
            val password = extractWifiField(trimmed, "P")
            val type = extractWifiField(trimmed, "T").ifBlank { "WPA" }
            val hidden = extractWifiField(trimmed, "H").equals("true", ignoreCase = true)
            val display = if (ssid.isNotBlank()) "Wi-Fi: $ssid" else trimmed
            return ParsedBarcodeResult(
                rawValue = trimmed,
                displayValue = display,
                formatCode = formatCode,
                formatLabel = formatLabel,
                contentType = BarcodeContentType.WIFI,
                payload = ParsedPayload.Wifi(ssid, password, type, hidden)
            )
        }

        // 2. URL
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("www.", ignoreCase = true)
        ) {
            val normalizedUrl = if (trimmed.startsWith("www.", ignoreCase = true)) "https://$trimmed" else trimmed
            return ParsedBarcodeResult(
                rawValue = trimmed,
                displayValue = normalizedUrl,
                formatCode = formatCode,
                formatLabel = formatLabel,
                contentType = BarcodeContentType.URL,
                payload = ParsedPayload.Url(normalizedUrl)
            )
        }

        // 3. vCard / MeCard
        if (trimmed.startsWith("BEGIN:VCARD", ignoreCase = true)) {
            val name = extractVCardLine(trimmed, "FN") ?: extractVCardLine(trimmed, "N") ?: "جهة اتصال"
            val phone = extractVCardLine(trimmed, "TEL").orEmpty()
            val email = extractVCardLine(trimmed, "EMAIL").orEmpty()
            val org = extractVCardLine(trimmed, "ORG").orEmpty()
            val adr = extractVCardLine(trimmed, "ADR").orEmpty().replace(";", " ").trim()
            return ParsedBarcodeResult(
                rawValue = trimmed,
                displayValue = name,
                formatCode = formatCode,
                formatLabel = formatLabel,
                contentType = BarcodeContentType.CONTACT,
                payload = ParsedPayload.Contact(name, phone, email, org, adr)
            )
        }

        if (trimmed.startsWith("MECARD:", ignoreCase = true)) {
            val name = extractMeCardField(trimmed, "N").ifBlank { "جهة اتصال" }
            val phone = extractMeCardField(trimmed, "TEL")
            val email = extractMeCardField(trimmed, "EMAIL")
            val org = extractMeCardField(trimmed, "ORG")
            val adr = extractMeCardField(trimmed, "ADR")
            return ParsedBarcodeResult(
                rawValue = trimmed,
                displayValue = name,
                formatCode = formatCode,
                formatLabel = formatLabel,
                contentType = BarcodeContentType.CONTACT,
                payload = ParsedPayload.Contact(name, phone, email, org, adr)
            )
        }

        // 4. Calendar Event
        if (trimmed.startsWith("BEGIN:VEVENT", ignoreCase = true)) {
            val summary = extractVCardLine(trimmed, "SUMMARY") ?: "حدث تقويم"
            val location = extractVCardLine(trimmed, "LOCATION").orEmpty()
            val start = extractVCardLine(trimmed, "DTSTART").orEmpty()
            val end = extractVCardLine(trimmed, "DTEND").orEmpty()
            return ParsedBarcodeResult(
                rawValue = trimmed,
                displayValue = summary,
                formatCode = formatCode,
                formatLabel = formatLabel,
                contentType = BarcodeContentType.EVENT,
                payload = ParsedPayload.CalendarEvent(summary, location, start, end)
            )
        }

        // 5. Phone
        if (trimmed.startsWith("tel:", ignoreCase = true)) {
            val number = trimmed.substringAfter(":").trim()
            return ParsedBarcodeResult(
                rawValue = trimmed,
                displayValue = number,
                formatCode = formatCode,
                formatLabel = formatLabel,
                contentType = BarcodeContentType.PHONE,
                payload = ParsedPayload.Phone(number)
            )
        }

        // 6. SMS
        if (trimmed.startsWith("smsto:", ignoreCase = true) || trimmed.startsWith("sms:", ignoreCase = true)) {
            val rest = trimmed.substringAfter(":")
            val parts = rest.split(":", limit = 2)
            val phone = parts.getOrNull(0).orEmpty().trim()
            val body = parts.getOrNull(1).orEmpty().trim()
            return ParsedBarcodeResult(
                rawValue = trimmed,
                displayValue = if (phone.isNotBlank()) "SMS: $phone" else trimmed,
                formatCode = formatCode,
                formatLabel = formatLabel,
                contentType = BarcodeContentType.SMS,
                payload = ParsedPayload.Sms(phone, body)
            )
        }

        // 7. Email
        if (trimmed.startsWith("mailto:", ignoreCase = true)) {
            val withoutScheme = trimmed.substringAfter(":")
            val address = withoutScheme.substringBefore("?").trim()
            val query = withoutScheme.substringAfter("?", "")
            val subject = queryParam(query, "subject")
            val body = queryParam(query, "body")
            return ParsedBarcodeResult(
                rawValue = trimmed,
                displayValue = address.ifBlank { trimmed },
                formatCode = formatCode,
                formatLabel = formatLabel,
                contentType = BarcodeContentType.EMAIL,
                payload = ParsedPayload.Email(address, subject, body)
            )
        }

        if (trimmed.startsWith("MATMSG:", ignoreCase = true)) {
            val address = extractMeCardField(trimmed, "TO")
            val subject = extractMeCardField(trimmed, "SUB")
            val body = extractMeCardField(trimmed, "BODY")
            return ParsedBarcodeResult(
                rawValue = trimmed,
                displayValue = address.ifBlank { trimmed },
                formatCode = formatCode,
                formatLabel = formatLabel,
                contentType = BarcodeContentType.EMAIL,
                payload = ParsedPayload.Email(address, subject, body)
            )
        }

        // 8. Geo
        if (trimmed.startsWith("geo:", ignoreCase = true)) {
            val coordsPart = trimmed.substringAfter(":").substringBefore("?")
            val parts = coordsPart.split(",")
            val lat = parts.getOrNull(0)?.toDoubleOrNull() ?: 0.0
            val lng = parts.getOrNull(1)?.toDoubleOrNull() ?: 0.0
            return ParsedBarcodeResult(
                rawValue = trimmed,
                displayValue = "$lat, $lng",
                formatCode = formatCode,
                formatLabel = formatLabel,
                contentType = BarcodeContentType.GEO,
                payload = ParsedPayload.Geo(lat, lng)
            )
        }

        // 9. Product 1D Barcodes
        val isProductFormat = formatCode in setOf(
            Barcode.FORMAT_EAN_13,
            Barcode.FORMAT_EAN_8,
            Barcode.FORMAT_UPC_A,
            Barcode.FORMAT_UPC_E
        ) || (trimmed.length in listOf(8, 12, 13) && trimmed.all { it.isDigit() })

        if (isProductFormat) {
            return ParsedBarcodeResult(
                rawValue = trimmed,
                displayValue = trimmed,
                formatCode = formatCode,
                formatLabel = if (formatLabel == "QR Code" && trimmed.all { it.isDigit() }) "EAN/UPC" else formatLabel,
                contentType = BarcodeContentType.PRODUCT,
                payload = ParsedPayload.Product(trimmed, formatLabel)
            )
        }

        // 10. Plain Text
        return ParsedBarcodeResult(
            rawValue = trimmed,
            displayValue = trimmed,
            formatCode = formatCode,
            formatLabel = formatLabel,
            contentType = BarcodeContentType.TEXT,
            payload = ParsedPayload.PlainText(trimmed)
        )
    }

    private fun extractWifiField(raw: String, key: String): String {
        val regex = Regex("""(?:^|[;:])$key:((?:\\.|[^;])*)""")
        val match = regex.find(raw) ?: return ""
        return match.groupValues[1]
            .replace("\\;", ";")
            .replace("\\:", ":")
            .replace("\\\\", "\\")
            .trim()
    }

    private fun extractVCardLine(raw: String, prefix: String): String? {
        val lines = raw.lines()
        for (line in lines) {
            val upper = line.uppercase()
            if (upper.startsWith("$prefix:") || upper.startsWith("$prefix;")) {
                return line.substringAfter(":").trim()
            }
        }
        return null
    }

    private fun extractMeCardField(raw: String, key: String): String {
        val regex = Regex("""(?:^|[;:])$key:([^;]*)""", RegexOption.IGNORE_CASE)
        return regex.find(raw)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    private fun queryParam(query: String, key: String): String {
        if (query.isBlank()) return ""
        return query.split("&")
            .firstOrNull { it.startsWith("$key=", ignoreCase = true) }
            ?.substringAfter("=")
            ?.let { java.net.URLDecoder.decode(it, "UTF-8") }
            .orEmpty()
    }
}
