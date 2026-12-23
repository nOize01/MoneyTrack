package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.MoneyTrackBlueNavy
import com.example.util.Formatters
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class AnalysisCategoryRow(
    val category: TransactionCategory,
    val amount: Long,
    val percentage: Float,
    val transactionCount: Int,
)

data class SpendingHabitsStats(
    val peakDayLabel: String,
    val avgTransaction: Long,
    val consistencyScore: Int,
    val variabilityScore: Int,
    val weekdayPercent: Int,
    val weekendPercent: Int,
)

data class FinancialHealthResult(
    val score: Int,
    val label: String,
    val savingsRatePercent: Int,
    val consistencyScore: Int,
    val budgetUsedPercent: Int,
    val hasIncome: Boolean,
    val hasBudget: Boolean,
)

fun computeSpendingHabits(transactions: List<TransactionEntity>): SpendingHabitsStats {
    if (transactions.isEmpty()) {
        return SpendingHabitsStats(
            peakDayLabel = "-",
            avgTransaction = 0L,
            consistencyScore = 0,
            variabilityScore = 0,
            weekdayPercent = 0,
            weekendPercent = 0,
        )
    }

    val total = transactions.sumOf { it.amount }.coerceAtLeast(1L)
    val avg = total / transactions.size

    val cal = Calendar.getInstance()
    val byDayOfWeek = mutableMapOf<Int, Long>()
    var weekdayTotal = 0L
    var weekendTotal = 0L

    for (tx in transactions) {
        cal.timeInMillis = tx.timestamp
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        byDayOfWeek[dow] = (byDayOfWeek[dow] ?: 0L) + tx.amount
        if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) {
            weekendTotal += tx.amount
        } else {
            weekdayTotal += tx.amount
        }
    }

    val peakDow = byDayOfWeek.maxByOrNull { it.value }?.key
    val peakDayLabel = when (peakDow) {
        Calendar.MONDAY -> "Senin"
        Calendar.TUESDAY -> "Selasa"
        Calendar.WEDNESDAY -> "Rabu"
        Calendar.THURSDAY -> "Kamis"
        Calendar.FRIDAY -> "Jumat"
        Calendar.SATURDAY -> "Sabtu"
        Calendar.SUNDAY -> "Minggu"
        else -> "-"
    }

    val variability = if (transactions.size <= 1) {
        0
    } else {
        val mean = total.toDouble() / transactions.size.toDouble()
        val variance = transactions.sumOf { tx ->
            val diff = tx.amount.toDouble() - mean
            diff * diff
        } / transactions.size.toDouble()
        val stdDev = sqrt(variance)
        ((stdDev / mean.coerceAtLeast(1.0)) * 100.0).roundToInt().coerceIn(0, 100)
    }

    val consistency = (100 - variability).coerceIn(0, 100)
    val weekdayPct = ((weekdayTotal.toDouble() / total.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
    val weekendPct = (100 - weekdayPct).coerceIn(0, 100)

    return SpendingHabitsStats(
        peakDayLabel = peakDayLabel,
        avgTransaction = avg,
        consistencyScore = consistency,
        variabilityScore = variability,
        weekdayPercent = weekdayPct,
        weekendPercent = weekendPct,
    )
}

fun computeFinancialHealth(
    income: Long,
    expense: Long,
    monthlyBudget: Long,
    expenseTransactions: List<TransactionEntity>,
): FinancialHealthResult {
    val habits = computeSpendingHabits(expenseTransactions)
    val hasIncome = income > 0L
    val hasBudget = monthlyBudget > 0L

    if (income == 0L && expense == 0L) {
        return FinancialHealthResult(
            score = 0,
            label = "Belum ada data",
            savingsRatePercent = 0,
            consistencyScore = 0,
            budgetUsedPercent = 0,
            hasIncome = false,
            hasBudget = hasBudget,
        )
    }

    val savingsRate = if (hasIncome) {
        (((income - expense).toDouble() / income.toDouble()) * 100.0).roundToInt().coerceIn(-100, 100)
    } else {
        0
    }
    val savingsComponent = if (hasIncome) {
        when {
            savingsRate >= 30 -> 45
            savingsRate >= 20 -> 38
            savingsRate >= 10 -> 30
            savingsRate >= 0 -> 22
            else -> 10
        }
    } else {
        // No income logged yet: neutral-low baseline so spending consistency & budget still inform the score
        14
    }

    val budgetUsedPercent = if (hasBudget) {
        ((expense.toDouble() / monthlyBudget.toDouble()) * 100.0).roundToInt().coerceAtLeast(0)
    } else {
        0
    }
    val budgetComponent = if (hasBudget) {
        when {
            budgetUsedPercent <= 70 -> 30
            budgetUsedPercent <= 90 -> 24
            budgetUsedPercent <= 100 -> 18
            budgetUsedPercent <= 120 -> 10
            else -> 4
        }
    } else {
        15
    }

    val consistencyComponent = if (expenseTransactions.isNotEmpty()) {
        (habits.consistencyScore * 25 / 100).coerceIn(0, 25)
    } else {
        15
    }

    val totalScore = (savingsComponent + budgetComponent + consistencyComponent).coerceIn(0, 100)
    val label = when {
        totalScore >= 80 -> "Sangat Sehat"
        totalScore >= 60 -> "Cukup Sehat"
        totalScore >= 40 -> "Perlu Perhatian"
        else -> "Waspada"
    }

    return FinancialHealthResult(
        score = totalScore,
        label = label,
        savingsRatePercent = savingsRate,
        consistencyScore = habits.consistencyScore,
        budgetUsedPercent = budgetUsedPercent,
        hasIncome = hasIncome,
        hasBudget = hasBudget,
    )
}

/**
 * Adds the Ringkasan detail rows, real-data Insights, and persistent Catatan Evaluasi card
 * inside the draggable bottom sheet LazyColumn.
 */
fun LazyListScope.ringkasanDetailItems(
    sectionTitle: String,
    periodLabel: String,
    periodKey: String,
    totalTxCount: Int,
    incomeCount: Int,
    expenseCount: Int,
    monthIncome: Long,
    monthExpense: Long,
    monthlyBudget: Long,
    expenseTransactions: List<TransactionEntity>,
    topExpenseCategory: AnalysisCategoryRow?,
    habits: SpendingHabitsStats,
    health: FinancialHealthResult,
    hideAmounts: Boolean,
    savedNote: String,
    onSaveNote: (String, String) -> Unit,
    displayMoney: (Long) -> String,
    showHealthDetail: Boolean,
    onToggleHealthDetail: () -> Unit,
) {
    // Header: Ringkasan Desember   |   2 transaksi
    item(key = "ringkasan_header") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "$totalTxCount transaksi",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    // 3 Metric Rows (Pemasukan, Pengeluaran, Kesehatan keuangan)
    item(key = "ringkasan_metrics") {
        val avgExpense = if (expenseCount > 0) monthExpense / expenseCount else 0L
        Column(modifier = Modifier.fillMaxWidth()) {
            SummaryMetricRow(
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                title = "Pemasukan",
                subtitle = "$incomeCount transaksi",
                valueText = if (hideAmounts) "+Rp ••••••" else "+${Formatters.formatRupiah(monthIncome)}",
                valueColor = IncomeEmerald,
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                modifier = Modifier.padding(start = 58.dp),
            )
            SummaryMetricRow(
                icon = Icons.Rounded.ReceiptLong,
                title = "Pengeluaran",
                subtitle = if (expenseCount > 0) {
                    "Rata-rata ${displayMoney(avgExpense)}"
                } else {
                    "0 transaksi"
                },
                valueText = displayMoney(monthExpense),
                valueColor = MaterialTheme.colorScheme.onSurface,
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                modifier = Modifier.padding(start = 58.dp),
            )
            Surface(
                onClick = onToggleHealthDetail,
                color = Color.Transparent,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("summary_health_row"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonitorHeart,
                            contentDescription = "Kesehatan keuangan",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kesehatan keuangan",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Skor • ${health.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = "${health.score}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                health.score >= 75 -> IncomeEmerald
                                health.score >= 45 -> MaterialTheme.colorScheme.onSurface
                                else -> ExpenseCoral
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            AnimatedVisibility(
                visible = showHealthDetail,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Rincian Skor Kesehatan (${health.score}/100)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        HealthBreakdownRow(
                            label = "Rasio tabungan",
                            value = if (health.hasIncome) "${health.savingsRatePercent}% dari pemasukan" else "Belum ada pemasukan",
                        )
                        HealthBreakdownRow(
                            label = "Pemakaian anggaran",
                            value = if (health.hasBudget) "${health.budgetUsedPercent}% dari ${displayMoney(monthlyBudget)}" else "Anggaran belum diatur",
                        )
                        HealthBreakdownRow(
                            label = "Konsistensi pengeluaran",
                            value = if (expenseTransactions.isNotEmpty()) "${health.consistencyScore}/100" else "-",
                        )
                    }
                }
            }
        }
    }

    // Insight Section (derived strictly from real user data)
    item(key = "ringkasan_insights") {
        val insights = buildRealInsights(
            topCategory = topExpenseCategory,
            expenseCount = expenseCount,
            income = monthIncome,
            expense = monthExpense,
            monthlyBudget = monthlyBudget,
            habits = habits,
            displayMoney = displayMoney,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Insight",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "dari datamu",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (insights.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Catat transaksi pertama di periode ini untuk melihat analisis otomatis dari datamu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                insights.forEach { (title, description) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                ) {
                                    append("$title ")
                                }
                                withStyle(
                                    SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant),
                                ) {
                                    append(description)
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }

    // Catatan Evaluasi Card (persisted per period in DataStore)
    item(key = "ringkasan_eval_note_$periodKey") {
        EvaluationNoteCard(
            periodLabel = periodLabel,
            periodKey = periodKey,
            savedNote = savedNote,
            onSaveNote = onSaveNote,
        )
    }
}

/**
 * Adds the Analisis detail section matching the reference layout:
 * Per kategori + dismissible tip banner + Pengeluaran/Pemasukan Terbesar + Kebiasaan Belanja grid.
 */
fun LazyListScope.analisisDetailItems(
    selectedFlowType: TransactionType,
    categoryBreakdown: List<AnalysisCategoryRow>,
    filteredTransactions: List<TransactionEntity>,
    monthlyBudget: Long,
    selectedSliceId: String?,
    showTipBanner: Boolean,
    showAllTopTx: Boolean,
    habits: SpendingHabitsStats,
    isCustomRange: Boolean,
    hideAmounts: Boolean,
    displayMoney: (Long) -> String,
    onOpenAnggaranTab: () -> Unit,
    onDismissTipBanner: () -> Unit,
    onToggleShowAllTopTx: () -> Unit,
    onSelectCategory: (String) -> Unit,
) {
    val isExpense = selectedFlowType == TransactionType.EXPENSE
    val flowTotal = filteredTransactions.sumOf { it.amount }.coerceAtLeast(1L)

    // Header: Per kategori + Atur kategori pill
    item(key = "analisis_per_kategori_header") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Per kategori",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
                onClick = onOpenAnggaranTab,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("analysis_manage_categories_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Atur kategori",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }

    // Dismissible dark tip banner with lime "Buka" button and X button
    if (showTipBanner) {
        item(key = "analisis_tip_banner") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF101314),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("analysis_budget_tip_banner"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Atur limit dan pantau anggaran setiap bulan langsung di tab Anggaran.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = onOpenAnggaranTab,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChartHeroAccent,
                            contentColor = MoneyTrackBlueNavy,
                        ),
                        shape = RoundedCornerShape(50),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 16.dp,
                            vertical = 0.dp,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("analysis_open_budget_button"),
                    ) {
                        Text(
                            text = "Buka",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(
                        onClick = onDismissTipBanner,
                        modifier = Modifier.testTag("analysis_dismiss_tip_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup pemberitahuan",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    // Category Breakdown Rows
    if (categoryBreakdown.isEmpty()) {
        item(key = "analisis_empty_categories") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (isCustomRange) {
                            "Belum ada ${selectedFlowType.label.lowercase()} di tanggal ini"
                        } else {
                            "Belum ada ${selectedFlowType.label.lowercase()} di bulan ini"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Gunakan tombol + untuk mencatat transaksi harianmu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    } else {
        items(categoryBreakdown, key = { "analisis_cat_${it.category.name}" }) { row ->
            val isHighlighted = selectedSliceId == row.category.name
            val shareText = String.format(Locale.forLanguageTag("id-ID"), "%.0f%%", row.percentage)
            val subtitle = when {
                isExpense && monthlyBudget > 0L -> {
                    val budgetPct = ((row.amount.toFloat() / monthlyBudget.toFloat()) * 100f).roundToInt()
                    "$shareText dari pengeluaran · $budgetPct% dari anggaran"
                }
                isExpense -> "$shareText dari pengeluaran · tanpa limit"
                else -> "$shareText dari pemasukan · ${row.transactionCount} transaksi"
            }
            val barColor = if (isHighlighted) {
                row.category.color
            } else if (isExpense) {
                MaterialTheme.colorScheme.onSurface
            } else {
                IncomeEmerald
            }

            Surface(
                onClick = { onSelectCategory(row.category.name) },
                shape = RoundedCornerShape(16.dp),
                color = if (isHighlighted) {
                    row.category.color.copy(alpha = 0.09f)
                } else {
                    Color.Transparent
                },
                border = if (isHighlighted) BorderStroke(1.dp, row.category.color) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("analysis_category_${row.category.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(row.category.color.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = row.category.icon,
                            contentDescription = row.category.label,
                            tint = row.category.color,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = row.category.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = displayMoney(row.amount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (row.percentage / 100f).coerceIn(0f, 1f) },
                            color = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }

    // Pengeluaran / Pemasukan Terbesar Section
    if (filteredTransactions.isNotEmpty()) {
        val sortedTop = filteredTransactions.sortedByDescending { it.amount }
        val visibleTop = if (showAllTopTx) sortedTop else sortedTop.take(5)

        item(key = "analisis_top_tx_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isExpense) "Pengeluaran Terbesar" else "Pemasukan Terbesar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (sortedTop.size > 5) {
                    TextButton(
                        onClick = onToggleShowAllTopTx,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("analysis_toggle_all_tx"),
                    ) {
                        Text(
                            text = if (showAllTopTx) "Ringkas" else "Lihat Semua",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

        items(visibleTop, key = { "analisis_top_tx_${it.id}_${it.timestamp}" }) { tx ->
            val sharePct = (tx.amount.toFloat() / flowTotal.toFloat()) * 100f
            val shareStr = String.format(Locale.forLanguageTag("id-ID"), "%.1f%%", sharePct)
            val dateStr = Formatters.formatShortDate(tx.timestamp)
            val prefix = if (isExpense) "-" else "+"
            val amtText = if (hideAmounts) "${prefix}Rp ••••••" else "$prefix${Formatters.formatRupiah(tx.amount)}"

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(tx.category.color.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = tx.category.icon,
                        contentDescription = tx.category.label,
                        tint = tx.category.color,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tx.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${tx.category.label} · $shareStr · $dateStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = amtText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isExpense) MaterialTheme.colorScheme.onSurface else IncomeEmerald,
                )
            }
        }

        // Kebiasaan Belanja / Pola Pemasukan 2x2 Grid
        item(key = "analisis_habits_section") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (isExpense) "Kebiasaan Belanja" else "Pola Pemasukan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                // Full-width peak day card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (isExpense) "Hari Puncak Belanja" else "Hari Puncak Pemasukan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.onSurface,
                        ) {
                            Text(
                                text = habits.peakDayLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                // Row 1: Rata-rata Transaksi | Skor Konsistensi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HabitMetricCard(
                        label = "Rata-rata Transaksi",
                        value = displayMoney(habits.avgTransaction),
                        progress = null,
                        modifier = Modifier.weight(1f),
                    )
                    HabitMetricCard(
                        label = "Skor Konsistensi",
                        value = "${habits.consistencyScore}/100",
                        progress = habits.consistencyScore / 100f,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Row 2: Variabilitas | Hari kerja vs akhir pekan
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HabitMetricCard(
                        label = "Variabilitas",
                        value = "${habits.variabilityScore}/100",
                        progress = null,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Hari kerja vs akhir pekan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Kerja ${habits.weekdayPercent}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${habits.weekendPercent}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { habits.weekdayPercent / 100f },
                                color = MaterialTheme.colorScheme.onSurface,
                                trackColor = MaterialTheme.colorScheme.outlineVariant,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    valueText: String,
    valueColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(21.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun HealthBreakdownRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun HabitMetricCard(
    label: String,
    value: String,
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = MaterialTheme.colorScheme.onSurface,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )
            }
        }
    }
}

@Composable
private fun EvaluationNoteCard(
    periodLabel: String,
    periodKey: String,
    savedNote: String,
    onSaveNote: (String, String) -> Unit,
) {
    var draft by remember(periodKey) { mutableStateOf(savedNote) }
    var lastSavedSnapshot by remember(periodKey) { mutableStateOf(savedNote) }

    LaunchedEffect(savedNote, periodKey) {
        if (draft == lastSavedSnapshot && savedNote != lastSavedSnapshot) {
            draft = savedNote
            lastSavedSnapshot = savedNote
        }
    }

    LaunchedEffect(draft, periodKey) {
        if (draft != lastSavedSnapshot) {
            delay(550L)
            onSaveNote(periodKey, draft)
            lastSavedSnapshot = draft
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .testTag("summary_evaluation_note_card"),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "Catatan Evaluasi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = periodLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "Catat kejadian yang menjelaskan angka bulan ini, biar kamu tidak lupa saat membandingkannya nanti.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 1000) draft = it },
                placeholder = {
                    Text(
                        text = "Contoh: bulan ini Idul Fitri, pengeluaran hadiah jadi sangat tinggi.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                shape = RoundedCornerShape(16.dp),
                minLines = 3,
                maxLines = 6,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("summary_evaluation_note_input"),
            )

            if (draft != lastSavedSnapshot) {
                Text(
                    text = "Menyimpan catatan...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (draft.isNotBlank()) {
                Text(
                    text = "Catatan tersimpan otomatis",
                    style = MaterialTheme.typography.labelSmall,
                    color = IncomeEmerald,
                )
            }
        }
    }
}

private fun buildRealInsights(
    topCategory: AnalysisCategoryRow?,
    expenseCount: Int,
    income: Long,
    expense: Long,
    monthlyBudget: Long,
    habits: SpendingHabitsStats,
    displayMoney: (Long) -> String,
): List<Pair<String, String>> {
    val result = mutableListOf<Pair<String, String>>()

    if (topCategory != null) {
        val pct = topCategory.percentage.roundToInt()
        result.add(
            "Kategori Pengeluaran Teratas" to
                "${topCategory.category.label} menyumbang $pct% dari pengeluaranmu periode ini.",
        )
    }

    if (expenseCount >= 1) {
        when {
            habits.consistencyScore >= 70 -> result.add(
                "Pengeluaran Konsisten" to
                    "Pola pengeluaranmu stabil. Ini tanda disiplin keuangan yang baik!",
            )
            habits.consistencyScore >= 40 -> result.add(
                "Pengeluaran Cukup Stabil" to
                    "Ada sedikit fluktuasi nominal antar transaksi pada periode ini.",
            )
            else -> result.add(
                "Pengeluaran Bervariasi" to
                    "Nominal transaksimu cukup beragam. Pantau transaksi terbesar agar anggaran tetap aman.",
            )
        }
    }

    if (monthlyBudget > 0L && expense > 0L) {
        val remaining = monthlyBudget - expense
        if (remaining >= 0L) {
            result.add(
                "Anggaran Terkendali" to
                    "Kamu masih memiliki sisa anggaran ${displayMoney(remaining)} untuk periode ini.",
            )
        } else {
            result.add(
                "Melebihi Anggaran" to
                    "Pengeluaran melewati batas anggaran sebesar ${displayMoney(-remaining)}.",
            )
        }
    } else if (income > 0L && expense > 0L) {
        val net = income - expense
        if (net >= 0L) {
            result.add(
                "Arus Kas Surplus" to
                    "Pemasukan lebih besar ${displayMoney(net)} dibanding pengeluaranmu.",
            )
        } else {
            result.add(
                "Arus Kas Defisit" to
                    "Pengeluaran lebih besar ${displayMoney(-net)} dari pemasukan periode ini.",
            )
        }
    }

    return result
}
