package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.ui.DateFilterPreset
import com.example.ui.MoneyTrackUiState
import com.example.ui.theme.CashAmber
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.MoneyTrackBlue
import com.example.ui.theme.TransferBlue
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    state: MoneyTrackUiState,
    onDatePresetChange: (DateFilterPreset) -> Unit,
    onCustomDateRangeChange: (Long?, Long?) -> Unit,
    onCategoryChange: (TransactionCategory?) -> Unit,
    onTypeChange: (TransactionType?) -> Unit,
    onPaymentMethodChange: (PaymentMethod?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onResetFilters: () -> Unit,
    onExportCsv: () -> String,
    onTransactionClick: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showDateRangeDialog by remember { mutableStateOf(false) }
    val filter = state.reportFilter

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 800.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header + Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Laporan Transaksi",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${state.filteredTransactions.size} data ditemukan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onResetFilters,
                            modifier = Modifier.testTag("report_reset_filters"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterListOff,
                                contentDescription = "Reset Filter",
                            )
                        }
                        IconButton(
                            onClick = {
                                val csv = onExportCsv()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "Laporan MoneyTrack")
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                }
                                context.startActivity(
                                    Intent.createChooser(intent, "Bagikan Laporan CSV"),
                                )
                            },
                            modifier = Modifier.testTag("report_export_csv"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.IosShare,
                                contentDescription = "Ekspor CSV",
                                tint = MoneyTrackBlue,
                            )
                        }
                    }
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = filter.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Cari keterangan, kategori, atau catatan...") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = "Cari")
                    },
                    trailingIcon = {
                        if (filter.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(imageVector = Icons.Rounded.Close, contentDescription = "Hapus")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_search_input"),
                )
            }

            // Date Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Filter Tanggal",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DateFilterPreset.entries.forEach { preset ->
                            val selected = filter.datePreset == preset
                            val chipLabel = if (preset == DateFilterPreset.CUSTOM &&
                                filter.customStartMillis != null &&
                                filter.customEndMillis != null
                            ) {
                                "${Formatters.formatShortDate(filter.customStartMillis)} - ${Formatters.formatShortDate(filter.customEndMillis)}"
                            } else {
                                preset.label
                            }

                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (preset == DateFilterPreset.CUSTOM) {
                                        showDateRangeDialog = true
                                    } else {
                                        onDatePresetChange(preset)
                                    }
                                },
                                label = { Text(chipLabel) },
                                leadingIcon = if (preset == DateFilterPreset.CUSTOM) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MoneyTrackBlue.copy(alpha = 0.18f),
                                    selectedLabelColor = MoneyTrackBlue,
                                    selectedLeadingIconColor = MoneyTrackBlue,
                                ),
                                modifier = Modifier.testTag("report_date_${preset.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            // Category & Type/Method Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Filter Kategori & Metode",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = filter.selectedCategory == null,
                            onClick = { onCategoryChange(null) },
                            label = { Text("Semua Kategori") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MoneyTrackBlue.copy(alpha = 0.18f),
                                selectedLabelColor = MoneyTrackBlue,
                            ),
                        )
                        TransactionCategory.entries.forEach { cat ->
                            val selected = filter.selectedCategory == cat
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onCategoryChange(if (selected) null else cat)
                                },
                                label = { Text(cat.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = cat.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = cat.color.copy(alpha = 0.18f),
                                    selectedLeadingIconColor = cat.color,
                                ),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TransactionType.entries.forEach { type ->
                            val selected = filter.selectedType == type
                            FilterChip(
                                selected = selected,
                                onClick = { onTypeChange(if (selected) null else type) },
                                label = { Text(type.label) },
                            )
                        }
                        PaymentMethod.entries.forEach { method ->
                            val selected = filter.selectedPaymentMethod == method
                            FilterChip(
                                selected = selected,
                                onClick = { onPaymentMethodChange(if (selected) null else method) },
                                label = { Text(method.label) },
                            )
                        }
                    }
                }
            }

            // Summary Totals Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Total Masuk",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = Formatters.formatCompactRupiah(state.filteredIncomeTotal),
                                style = MaterialTheme.typography.titleSmall,
                                color = IncomeEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "Total Keluar",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = Formatters.formatCompactRupiah(state.filteredExpenseTotal),
                                style = MaterialTheme.typography.titleSmall,
                                color = ExpenseCoral,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End,
                        ) {
                            val net = state.filteredIncomeTotal - state.filteredExpenseTotal
                            Text(
                                text = "Selisih",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = Formatters.formatCompactRupiah(net),
                                style = MaterialTheme.typography.titleSmall,
                                color = MoneyTrackBlue,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // Transaction Table Header
            if (state.filteredTransactions.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TableChart,
                                contentDescription = null,
                                tint = MoneyTrackBlue,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = "Tabel Laporan Kosong",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Tidak ada transaksi yang cocok dengan filter tanggal atau kategori yang dipilih.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                        color = MoneyTrackBlue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_table_header"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Tanggal",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(0.22f),
                            )
                            Text(
                                text = "Transaksi",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(0.38f),
                            )
                            Text(
                                text = "Metode",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(0.18f),
                            )
                            Text(
                                text = "Nominal",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.22f),
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = state.filteredTransactions,
                    key = { _, tx -> tx.id },
                ) { index, tx ->
                    val isLast = index == state.filteredTransactions.lastIndex
                    val rowBg = if (index % 2 == 0) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }
                    val isIncome = tx.type == TransactionType.INCOME
                    val methodColor = if (tx.paymentMethod == PaymentMethod.CASH) CashAmber else TransferBlue

                    Surface(
                        color = rowBg,
                        shape = if (isLast) RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                        else RoundedCornerShape(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onTransactionClick(tx) }
                            .testTag("report_row_${tx.id}"),
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = Formatters.formatShortDate(tx.timestamp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.weight(0.22f),
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(0.38f)
                                        .padding(end = 4.dp),
                                ) {
                                    Text(
                                        text = tx.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = tx.category.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tx.category.color,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Box(
                                    modifier = Modifier.weight(0.18f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(methodColor.copy(alpha = 0.14f))
                                            .padding(horizontal = 6.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            text = tx.paymentMethod.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = methodColor,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Text(
                                    text = Formatters.formatCompactRupiah(
                                        if (isIncome) tx.amount else -tx.amount,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isIncome) IncomeEmerald else ExpenseCoral,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    modifier = Modifier.weight(0.22f),
                                )
                            }
                            if (!isLast) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    thickness = 0.5.dp,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showDateRangeDialog) {
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = filter.customStartMillis,
            initialSelectedEndDateMillis = filter.customEndMillis,
        )
        DatePickerDialog(
            onDismissRequest = { showDateRangeDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCustomDateRangeChange(
                            rangeState.selectedStartDateMillis,
                            rangeState.selectedEndDateMillis,
                        )
                        showDateRangeDialog = false
                    },
                    enabled = rangeState.selectedStartDateMillis != null && rangeState.selectedEndDateMillis != null,
                ) {
                    Text("Terapkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangeDialog = false }) {
                    Text("Batal")
                }
            },
        ) {
            DateRangePicker(
                state = rangeState,
                modifier = Modifier.height(420.dp),
            )
        }
    }
}
