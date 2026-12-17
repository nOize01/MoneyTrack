package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TransactionType
import com.example.ui.DonutSlice
import com.example.ui.MoneyTrackUiState
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.MoneyTrackBlue
import com.example.util.Formatters
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

private enum class ChartMode(val label: String) {
    OVERVIEW("Masuk vs Keluar"),
    EXPENSE_CATEGORY("Kategori Keluar"),
    INCOME_CATEGORY("Kategori Masuk"),
}

@Composable
fun ChartScreen(
    state: MoneyTrackUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var chartMode by remember { mutableStateOf(ChartMode.OVERVIEW) }
    var selectedSliceId by remember(state.selectedYear, state.selectedMonth, chartMode) {
        mutableStateOf<String?>(null)
    }

    val monthlyTransactions = remember(state.allTransactions, state.selectedYear, state.selectedMonth) {
        state.allTransactions.filter {
            Formatters.isInMonth(it.timestamp, state.selectedYear, state.selectedMonth)
        }
    }

    val slices = remember(monthlyTransactions, chartMode) {
        when (chartMode) {
            ChartMode.OVERVIEW -> {
                val income = monthlyTransactions.filter { it.type == TransactionType.INCOME }
                val expense = monthlyTransactions.filter { it.type == TransactionType.EXPENSE }
                val incomeSum = income.sumOf { it.amount }
                val expenseSum = expense.sumOf { it.amount }
                val total = (incomeSum + expenseSum).coerceAtLeast(1L)
                buildList {
                    if (incomeSum > 0L) {
                        add(
                            DonutSlice(
                                id = "INCOME",
                                label = "Pemasukan",
                                amount = incomeSum,
                                percentage = (incomeSum.toFloat() / total) * 100f,
                                colorHex = IncomeEmerald,
                                transactionCount = income.size,
                            ),
                        )
                    }
                    if (expenseSum > 0L) {
                        add(
                            DonutSlice(
                                id = "EXPENSE",
                                label = "Pengeluaran",
                                amount = expenseSum,
                                percentage = (expenseSum.toFloat() / total) * 100f,
                                colorHex = ExpenseCoral,
                                transactionCount = expense.size,
                            ),
                        )
                    }
                }
            }
            ChartMode.EXPENSE_CATEGORY -> {
                val expenses = monthlyTransactions.filter { it.type == TransactionType.EXPENSE }
                val total = expenses.sumOf { it.amount }.coerceAtLeast(1L)
                expenses.groupBy { it.category }
                    .map { (cat, list) ->
                        val sum = list.sumOf { it.amount }
                        DonutSlice(
                            id = cat.name,
                            label = cat.label,
                            amount = sum,
                            percentage = (sum.toFloat() / total) * 100f,
                            colorHex = cat.color,
                            transactionCount = list.size,
                        )
                    }
                    .sortedByDescending { it.amount }
            }
            ChartMode.INCOME_CATEGORY -> {
                val incomes = monthlyTransactions.filter { it.type == TransactionType.INCOME }
                val total = incomes.sumOf { it.amount }.coerceAtLeast(1L)
                incomes.groupBy { it.category }
                    .map { (cat, list) ->
                        val sum = list.sumOf { it.amount }
                        DonutSlice(
                            id = cat.name,
                            label = cat.label,
                            amount = sum,
                            percentage = (sum.toFloat() / total) * 100f,
                            colorHex = cat.color,
                            transactionCount = list.size,
                        )
                    }
                    .sortedByDescending { it.amount }
            }
        }
    }

    val selectedSlice = slices.firstOrNull { it.id == selectedSliceId }
    val monthNet = state.chartIncomeTotal - state.chartExpenseTotal

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header + Month Navigator
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Grafik Bulanan",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Ketuk bagian donat untuk detail",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        ) {
                            IconButton(
                                onClick = onPreviousMonth,
                                modifier = Modifier.testTag("chart_prev_month"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Bulan Sebelumnya",
                                )
                            }
                            AnimatedContent(
                                targetState = Formatters.formatMonthYear(state.selectedYear, state.selectedMonth),
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "chart_month_label",
                            ) { monthLabel ->
                                Text(
                                    text = monthLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MoneyTrackBlue,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            }
                            IconButton(
                                onClick = onNextMonth,
                                modifier = Modifier.testTag("chart_next_month"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Bulan Berikutnya",
                                )
                            }
                        }
                    }
                }
            }

            // Monthly Summary Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MonthlyStatTile(
                        label = "Pemasukan",
                        amount = state.chartIncomeTotal,
                        color = IncomeEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    MonthlyStatTile(
                        label = "Pengeluaran",
                        amount = state.chartExpenseTotal,
                        color = ExpenseCoral,
                        modifier = Modifier.weight(1f),
                    )
                    MonthlyStatTile(
                        label = "Selisih",
                        amount = monthNet,
                        color = MoneyTrackBlue,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Mode Toggle
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ChartMode.entries.forEach { mode ->
                        val active = chartMode == mode
                        Surface(
                            onClick = { chartMode = mode },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MoneyTrackBlue else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("chart_mode_${mode.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Donut Chart Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (slices.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PieChart,
                                    contentDescription = null,
                                    tint = MoneyTrackBlue,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            Text(
                                text = "Belum Ada Data Grafik",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Belum ada transaksi ${chartMode.label.lowercase()} pada bulan ${Formatters.formatMonthYear(state.selectedYear, state.selectedMonth)}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            InteractiveDonutChart(
                                slices = slices,
                                selectedSliceId = selectedSliceId,
                                centerTitle = selectedSlice?.label ?: when (chartMode) {
                                    ChartMode.OVERVIEW -> "Total Aktivitas"
                                    ChartMode.EXPENSE_CATEGORY -> "Total Keluar"
                                    ChartMode.INCOME_CATEGORY -> "Total Masuk"
                                },
                                centerAmount = selectedSlice?.amount ?: slices.sumOf { it.amount },
                                centerSubtitle = selectedSlice?.let {
                                    String.format("%.1f%% • %d transaksi", it.percentage, it.transactionCount)
                                } ?: "${monthlyTransactions.size} transaksi bulan ini",
                                onSliceTap = { tappedId ->
                                    selectedSliceId = if (selectedSliceId == tappedId) null else tappedId
                                },
                            )

                            if (selectedSlice != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = selectedSlice.colorHex.copy(alpha = 0.12f),
                                ) {
                                    Text(
                                        text = "${selectedSlice.label}: ${Formatters.formatRupiah(selectedSlice.amount)} (${String.format("%.1f%%", selectedSlice.percentage)})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = selectedSlice.colorHex,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Legend List
            if (slices.isNotEmpty()) {
                item {
                    Text(
                        text = "Rincian Proporsi",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                items(slices, key = { it.id }) { slice ->
                    val isSelected = selectedSliceId == slice.id
                    Card(
                        onClick = {
                            selectedSliceId = if (isSelected) null else slice.id
                        },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) slice.colorHex.copy(alpha = 0.10f)
                            else MaterialTheme.colorScheme.surface,
                        ),
                        border = if (isSelected) BorderStroke(1.5.dp, slice.colorHex) else null,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(slice.colorHex),
                                    )
                                    Column {
                                        Text(
                                            text = slice.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${slice.transactionCount} transaksi",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = Formatters.formatRupiah(slice.amount),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = String.format("%.1f%%", slice.percentage),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = slice.colorHex,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { (slice.percentage / 100f).coerceIn(0f, 1f) },
                                color = slice.colorHex,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun MonthlyStatTile(
    label: String,
    amount: Long,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = Formatters.formatCompactRupiah(amount),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InteractiveDonutChart(
    slices: List<DonutSlice>,
    selectedSliceId: String?,
    centerTitle: String,
    centerAmount: Long,
    centerSubtitle: String,
    onSliceTap: (String) -> Unit,
) {
    val totalAmount = slices.sumOf { it.amount }.coerceAtLeast(1L)
    val sweepProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 650),
        label = "donut_sweep_anim",
    )

    // Precompute start & sweep angles for hit-testing
    val sliceAngles = remember(slices) {
        var currentStart = -90f
        slices.map { slice ->
            val sweep = (slice.amount.toFloat() / totalAmount.toFloat()) * 360f
            val triple = Triple(slice, currentStart, sweep)
            currentStart += sweep
            triple
        }
    }

    val strokeRatios = sliceAngles.map { (slice, _, _) ->
        val isSelected = slice.id == selectedSliceId
        animateFloatAsState(
            targetValue = if (isSelected) 1.26f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "slice_pop_${slice.id}",
        ).value
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Box(
        modifier = Modifier
            .size(240.dp)
            .testTag("interactive_donut_chart"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(sliceAngles) {
                    detectTapGestures { offset ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val dx = offset.x - center.x
                        val dy = offset.y - center.y
                        val dist = hypot(dx, dy)
                        val outerRadius = minOf(size.width, size.height) / 2f
                        val innerRadius = outerRadius * 0.48f
                        if (dist in innerRadius..outerRadius) {
                            var angle = (atan2(dy, dx) * (180.0 / PI)).toFloat()
                            if (angle < -90f) angle += 360f
                            val normalizedAngle = (angle + 90f + 360f) % 360f
                            var acc = 0f
                            for ((slice, _, sweep) in sliceAngles) {
                                if (normalizedAngle >= acc && normalizedAngle <= acc + sweep) {
                                    onSliceTap(slice.id)
                                    break
                                }
                                acc += sweep
                            }
                        }
                    }
                },
        ) {
            val baseStrokeWidth = size.minDimension * 0.165f
            val inset = baseStrokeWidth * 0.8f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Subtle background ring
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = baseStrokeWidth),
            )

            val gapDegrees = if (sliceAngles.size > 1) 2.5f else 0f
            sliceAngles.forEachIndexed { index, (slice, startAngle, rawSweep) ->
                val adjustedSweep = ((rawSweep - gapDegrees) * sweepProgress).coerceAtLeast(1f)
                val isSelected = selectedSliceId == slice.id
                val dimOthers = selectedSliceId != null && !isSelected
                val sliceColor = if (dimOthers) slice.colorHex.copy(alpha = 0.35f) else slice.colorHex
                val strokeWidth = baseStrokeWidth * strokeRatios[index]

                drawArc(
                    color = sliceColor,
                    startAngle = startAngle + gapDegrees / 2f,
                    sweepAngle = adjustedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                )
            }
        }

        // Center Donut Readout
        Column(
            modifier = Modifier
                .size(132.dp)
                .clip(CircleShape)
                .clickable(enabled = selectedSliceId != null) {
                    selectedSliceId?.let(onSliceTap)
                }
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = centerTitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = Formatters.formatCompactRupiah(centerAmount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MoneyTrackBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
