package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BarcodeContentType
import com.example.data.model.ScanItem
import com.example.data.model.ScanSource
import com.example.ui.HistorySortOrder
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    allScans: List<ScanItem>,
    filteredScans: List<ScanItem>,
    searchQuery: String,
    selectedFilter: BarcodeContentType?,
    favoritesOnly: Boolean,
    generatedOnly: Boolean,
    sortOrder: HistorySortOrder,
    isCloudSynced: Boolean = true,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (BarcodeContentType?) -> Unit,
    onToggleFavoritesOnly: (Boolean) -> Unit,
    onToggleGeneratedOnly: (Boolean) -> Unit,
    onChangeSortOrder: (HistorySortOrder) -> Unit,
    onOpenRecord: (ScanItem) -> Unit,
    onToggleFavorite: (ScanItem) -> Unit,
    onDeleteScans: (List<String>) -> Unit,
    onClearAll: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    val selectionMode by remember { derivedStateOf { selectedIds.isNotEmpty() } }
    var showSortMenu by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    val generatedCount by remember(allScans) {
        derivedStateOf { allScans.count { it.source == ScanSource.GENERATED.name } }
    }
    val favoriteCount by remember(allScans) {
        derivedStateOf { allScans.count { it.isFavorite } }
    }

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
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))

            // Top Title + Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        selectionMode -> "المحدد (${selectedIds.size})"
                        isCloudSynced -> "السجل السحابي الكامل"
                        else -> "السجل والرموز المحفوظة"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectionMode) {
                        IconButton(
                            onClick = {
                                onDeleteScans(selectedIds.toList())
                                selectedIds = emptySet()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف المحدد", tint = CoralRed)
                        }
                        IconButton(
                            onClick = { selectedIds = emptySet() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "إلغاء التحديد", tint = Color.White)
                        }
                    } else {
                        Box {
                            IconButton(
                                onClick = { showSortMenu = true },
                                modifier = Modifier.size(48.dp).testTag("history_sort_button")
                            ) {
                                Icon(Icons.Rounded.Sort, contentDescription = "ترتيب", tint = SkyCyan)
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                containerColor = Color(0xFF0E1D33)
                            ) {
                                HistorySortOrder.entries.forEach { order ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                order.label,
                                                color = if (order == sortOrder) SkyCyan else Color.White
                                            )
                                        },
                                        onClick = {
                                            onChangeSortOrder(order)
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        Box {
                            IconButton(
                                onClick = { showExportMenu = true },
                                modifier = Modifier.size(48.dp).testTag("history_export_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = "تصدير", tint = ElectricTeal)
                            }
                            DropdownMenu(
                                expanded = showExportMenu,
                                onDismissRequest = { showExportMenu = false },
                                containerColor = Color(0xFF0E1D33)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("تصدير كملف CSV", color = Color.White) },
                                    onClick = {
                                        showExportMenu = false
                                        onExportCsv()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("تصدير كملف JSON", color = Color.White) },
                                    onClick = {
                                        showExportMenu = false
                                        onExportJson()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("استيراد نسخة JSON", color = SkyCyan) },
                                    onClick = {
                                        showExportMenu = false
                                        onImportJson()
                                    }
                                )
                                if (allScans.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("مسح السجل بالكامل", color = CoralRed) },
                                        onClick = {
                                            showExportMenu = false
                                            showClearDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Stats Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatGlassBox("الإجمالي", allScans.size.toString(), SkyCyan, Modifier.weight(1f))
                StatGlassBox("المُنشأة", generatedCount.toString(), ElectricTeal, Modifier.weight(1f))
                StatGlassBox("المفضلة", favoriteCount.toString(), AmberGlow, Modifier.weight(1f))
            }

            Spacer(Modifier.height(10.dp))

            // Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("ابحث في السجل أو الرموز المُنشأة أو الملاحظات...", color = TextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = SkyCyan) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح البحث", tint = TextMuted)
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("history_search_input"),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SkyCyan,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                    focusedContainerColor = Color(0xFF0E1F36).copy(alpha = 0.55f),
                    unfocusedContainerColor = Color(0xFF0E1F36).copy(alpha = 0.45f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            Spacer(Modifier.height(10.dp))

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassPill(
                    text = "الكل",
                    selected = selectedFilter == null && !favoritesOnly && !generatedOnly,
                    onClick = {
                        onToggleFavoritesOnly(false)
                        onToggleGeneratedOnly(false)
                        onSelectFilter(null)
                    }
                )
                LiquidGlassPill(
                    text = "المُنشأة",
                    icon = Icons.Rounded.QrCode2,
                    selected = generatedOnly,
                    accentColor = ElectricTeal,
                    onClick = { onToggleGeneratedOnly(!generatedOnly) }
                )
                LiquidGlassPill(
                    text = "المفضلة",
                    icon = Icons.Rounded.Star,
                    selected = favoritesOnly,
                    accentColor = AmberGlow,
                    onClick = { onToggleFavoritesOnly(!favoritesOnly) }
                )
                listOf(
                    BarcodeContentType.URL,
                    BarcodeContentType.WIFI,
                    BarcodeContentType.PRODUCT,
                    BarcodeContentType.CONTACT,
                    BarcodeContentType.PHONE,
                    BarcodeContentType.TEXT
                ).forEach { type ->
                    LiquidGlassPill(
                        text = type.arabicLabel,
                        selected = selectedFilter == type,
                        accentColor = type.accentColor,
                        onClick = {
                            onSelectFilter(if (selectedFilter == type) null else type)
                        }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (filteredScans.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(26.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = SkyCyan,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = when {
                                    allScans.isEmpty() && isCloudSynced -> "السجل السحابي فارغ حالياً"
                                    allScans.isEmpty() -> "السجل فارغ حالياً"
                                    else -> "لا توجد نتائج مطابقة"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = when {
                                    allScans.isEmpty() && isCloudSynced ->
                                        "أي باركود أو رمز QR تقوم بمسحه أو إنشائه يُحفظ تلقائياً في حسابك على Google ويبقى حتى بعد حذف التطبيق."
                                    allScans.isEmpty() ->
                                        "أي باركود أو رمز QR تقوم بمسحه أو إنشائه يُحفظ هنا، ويمكنك تصدير أو استيراد نسخة JSON في أي وقت."
                                    else ->
                                        "جرّب تغيير كلمة البحث أو إزالة الفلاتر لعرض جميع المسوحات والرموز."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = filteredScans,
                        key = { it.id.ifBlank { "${it.rawValue}_${it.timestamp}" } }
                    ) { record ->
                        val isSelected = selectedIds.contains(record.id)
                        HistoryRecordCard(
                            record = record,
                            selectionMode = selectionMode,
                            isSelected = isSelected,
                            onClick = {
                                if (selectionMode) {
                                    selectedIds = if (isSelected) selectedIds - record.id else selectedIds + record.id
                                } else {
                                    onOpenRecord(record)
                                }
                            },
                            onLongClick = {
                                if (record.id.isNotBlank()) {
                                    selectedIds = if (isSelected) selectedIds - record.id else selectedIds + record.id
                                }
                            },
                            onToggleFavorite = { onToggleFavorite(record) }
                        )
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = Color(0xFF0E1D33),
            titleContentColor = Color.White,
            textContentColor = TextSecondary,
            title = { Text("مسح السجل بالكامل", fontWeight = FontWeight.Bold) },
            text = { Text("هل أنت متأكد من حذف جميع العناصر المحفوظة من حسابك السحابي؟ لا يمكن التراجع عن هذا الإجراء.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAll()
                    }
                ) {
                    Text("حذف الكل", color = CoralRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("إلغاء", color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun StatGlassBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryRecordCard(
    record: ScanItem,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val type = record.parsedContentType()
    val timeText = remember(record.timestamp) {
        SimpleDateFormat("MM/dd • hh:mm a", Locale("ar")).format(Date(record.timestamp))
    }

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("history_item_${record.id}"),
        shape = RoundedCornerShape(22.dp),
        accentBorder = if (isSelected) SkyCyan else type.accentColor.copy(alpha = 0.45f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                    contentDescription = "تحديد",
                    tint = if (isSelected) SkyCyan else TextMuted,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(10.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(type.accentColor.copy(alpha = 0.16f))
                        .border(1.dp, type.accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForType(type),
                        contentDescription = type.arabicLabel,
                        tint = type.accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.displayValue,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${type.arabicLabel} • ${record.formatLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = type.accentColor
                    )
                    if (record.scanCount > 1) {
                        Text(
                            text = "×${record.scanCount}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ElectricTeal
                        )
                    }
                }
                AnimatedVisibility(visible = record.note.isNotBlank()) {
                    Text(
                        text = "ملاحظة: ${record.note}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Text(
                    text = "$timeText • ${record.parsedSource().arabicLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (record.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = "تفضيل",
                    tint = if (record.isFavorite) AmberGlow else TextMuted
                )
            }
        }
    }
}

private fun iconForType(type: BarcodeContentType): ImageVector = when (type) {
    BarcodeContentType.URL -> Icons.Rounded.Link
    BarcodeContentType.WIFI -> Icons.Rounded.Wifi
    BarcodeContentType.CONTACT -> Icons.Rounded.Person
    BarcodeContentType.PHONE -> Icons.Rounded.Phone
    BarcodeContentType.PRODUCT -> Icons.Rounded.ShoppingBag
    BarcodeContentType.TEXT -> Icons.Rounded.Notes
    else -> Icons.Rounded.QrCode2
}
