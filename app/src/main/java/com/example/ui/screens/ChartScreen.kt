package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.example.data.local.TransactionEntity
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.ui.DonutSlice
import com.example.ui.MoneyTrackUiState
import com.example.ui.components.AnalysisCategoryRow
import com.example.ui.components.ChartHeroAccent
import com.example.ui.components.HeroInteractiveDonutChart
import com.example.ui.components.MonthlyBudgetDialog
import com.example.ui.components.SemiCircularGauge
import com.example.ui.components.analisisDetailItems
import com.example.ui.components.computeFinancialHealth
import com.example.ui.components.computeSpendingHabits
import com.example.ui.components.ringkasanDetailItems
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.MoneyTrackBlue
import com.example.ui.theme.MoneyTrackBlueNavy
import com.example.util.Formatters
import java.util.Locale

private enum class ChartHeroTab(val label: String) {
    RINGKASAN("Ringkasan"),
    ANALISIS("Analisis"),
    ANGGARAN("Anggaran"),
}

private data class CategoryBreakdownRow(
    val category: TransactionCategory,
    val amount: Long,
    val percentage: Float,
    val transactionCount: Int,
)

@Composable
fun ChartScreen(
    state: MoneyTrackUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onResetToCurrentMonth: () -> Unit = {},
    onUpdateBudget: (Long) -> Unit = {},
    onSaveEvaluationNote: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    var activeTab by remember { mutableStateOf(ChartHeroTab.ANGGARAN) }
    var selectedFlowType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var hideAmounts by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showDateRangePicker by remember { mutableStateOf(false) }
    var showAnalysisTipBanner by remember { mutableStateOf(true) }
    var showAllAnalysisTopTx by remember { mutableStateOf(false) }
    var showHealthDetail by remember { mutableStateOf(false) }
    var customStartMillis by remember { mutableStateOf<Long?>(null) }
    var customEndMillis by remember { mutableStateOf<Long?>(null) }
    val isCustomRange = customStartMillis != null && customEndMillis != null
    var selectedSliceId by remember(
        state.selectedYear,
        state.selectedMonth,
        customStartMillis,
        customEndMillis,
        activeTab,
        selectedFlowType,
    ) {
        mutableStateOf<String?>(null)
    }

    val periodTransactions = remember(
        state.allTransactions,
        state.selectedYear,
        state.selectedMonth,
        customStartMillis,
        customEndMillis,
    ) {
        val start = customStartMillis
        val end = customEndMillis
        if (start != null && end != null) {
            state.allTransactions.filter { Formatters.isInDateRange(it.timestamp, start, end) }
        } else {
            state.allTransactions.filter {
                Formatters.isInMonth(it.timestamp, state.selectedYear, state.selectedMonth)
            }
        }
    }

    val filteredTransactions = remember(periodTransactions, selectedFlowType) {
        periodTransactions.filter { it.type == selectedFlowType }
    }

    val categoryBreakdown = remember(filteredTransactions) {
        val total = filteredTransactions.sumOf { it.amount }.coerceAtLeast(1L)
        filteredTransactions.groupBy { it.category }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                CategoryBreakdownRow(
                    category = cat,
                    amount = sum,
                    percentage = (sum.toFloat() / total) * 100f,
                    transactionCount = list.size,
                )
            }
            .sortedByDescending { it.amount }
    }

    val donutSlices = remember(periodTransactions, selectedFlowType, categoryBreakdown) {
        categoryBreakdown.map { row ->
            DonutSlice(
                id = row.category.name,
                label = row.category.label,
                amount = row.amount,
                percentage = row.percentage,
                colorHex = row.category.color,
                transactionCount = row.transactionCount,
            )
        }
    }

    val selectedSlice = donutSlices.firstOrNull { it.id == selectedSliceId }

    val periodIncome = remember(periodTransactions) {
        periodTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    }
    val periodExpense = remember(periodTransactions) {
        periodTransactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    }
    val monthIncome = if (isCustomRange) periodIncome else state.chartIncomeTotal
    val monthExpense = if (isCustomRange) periodExpense else state.chartExpenseTotal
    val monthNet = monthIncome - monthExpense
    val monthlyBudget = state.settings.monthlyBudget.coerceAtLeast(0L)
    val remainingBudget = monthlyBudget - monthExpense
    val budgetUsedRatio = if (monthlyBudget > 0L) (monthExpense.toFloat() / monthlyBudget.toFloat()) else 0f
    val budgetUsedPercent = (budgetUsedRatio * 100f).roundToInt()
    val remainingDays = if (isCustomRange) {
        Formatters.inclusiveDaysBetween(customStartMillis!!, customEndMillis!!)
    } else {
        Formatters.remainingDaysInMonth(state.selectedYear, state.selectedMonth)
    }
    val elapsedDays = if (isCustomRange) {
        Formatters.inclusiveDaysBetween(customStartMillis!!, customEndMillis!!)
    } else {
        Formatters.elapsedDaysInMonth(state.selectedYear, state.selectedMonth)
    }
    val safePerDay = if (remainingBudget > 0L) remainingBudget / remainingDays else 0L
    val periodExpenseTransactions = remember(periodTransactions) {
        periodTransactions.filter { it.type == TransactionType.EXPENSE }
    }
    val periodIncomeCount = remember(periodTransactions) {
        periodTransactions.count { it.type == TransactionType.INCOME }
    }
    val expenseBreakdownForSummary = remember(periodExpenseTransactions) {
        val total = periodExpenseTransactions.sumOf { it.amount }.coerceAtLeast(1L)
        periodExpenseTransactions.groupBy { it.category }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                AnalysisCategoryRow(
                    category = cat,
                    amount = sum,
                    percentage = (sum.toFloat() / total) * 100f,
                    transactionCount = list.size,
                )
            }
            .sortedByDescending { it.amount }
    }
    val analysisCategoryRows = remember(categoryBreakdown) {
        categoryBreakdown.map { row ->
            AnalysisCategoryRow(
                category = row.category,
                amount = row.amount,
                percentage = row.percentage,
                transactionCount = row.transactionCount,
            )
        }
    }
    val expenseHabits = remember(periodExpenseTransactions) {
        computeSpendingHabits(periodExpenseTransactions)
    }
    val filteredHabits = remember(filteredTransactions) {
        computeSpendingHabits(filteredTransactions)
    }
    val financialHealth = remember(monthIncome, monthExpense, monthlyBudget, periodExpenseTransactions) {
        computeFinancialHealth(
            income = monthIncome,
            expense = monthExpense,
            monthlyBudget = monthlyBudget,
            expenseTransactions = periodExpenseTransactions,
        )
    }
    val evalPeriodKey = if (isCustomRange) {
        "range_${customStartMillis}_${customEndMillis}"
    } else {
        "${state.selectedYear}_${state.selectedMonth + 1}"
    }
    val summarySectionTitle = if (isCustomRange) {
        if (Formatters.isSameDay(customStartMillis!!, customEndMillis!!)) "Ringkasan Harian"
        else "Ringkasan Rentang"
    } else {
        "Ringkasan ${Formatters.formatMonthYear(state.selectedYear, state.selectedMonth).substringBefore(" ")}"
    }
    val periodHeaderTitle = if (isCustomRange) {
        if (Formatters.isSameDay(customStartMillis!!, customEndMillis!!)) "Tanggal Dipilih"
        else "Rentang Tanggal"
    } else {
        Formatters.formatMonthYear(state.selectedYear, state.selectedMonth)
    }
    val periodHeaderSubtitle = if (isCustomRange) {
        Formatters.formatDateRangeSubtitle(customStartMillis!!, customEndMillis!!)
    } else {
        Formatters.formatMonthDateRange(state.selectedYear, state.selectedMonth)
    }

    fun displayMoney(amount: Long): String {
        return if (hideAmounts) "Rp ••••••" else Formatters.formatRupiah(amount)
    }

    fun displayCompactMoney(amount: Long): String {
        return if (hideAmounts) "Rp •••" else Formatters.formatCompactRupiah(amount)
    }

    val heroGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0A1926),
            Color(0xFF10283E),
            Color(0xFF12304A),
        ),
    )

    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val defaultMinOffsetPx = with(density) { 112.dp.toPx() }
    val defaultMaxOffsetPx = with(density) { 420.dp.toPx() }
    var minOffsetPx by remember { mutableFloatStateOf(defaultMinOffsetPx) }
    var maxOffsetPx by remember { mutableFloatStateOf(defaultMaxOffsetPx) }
    val sheetOffsetPx = remember { Animatable(defaultMaxOffsetPx) }
    var sheetInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(maxOffsetPx, minOffsetPx) {
        if (!sheetInitialized) {
            sheetOffsetPx.snapTo(maxOffsetPx)
            sheetInitialized = true
        } else {
            val clamped = sheetOffsetPx.value.coerceIn(minOffsetPx, maxOffsetPx)
            if (clamped != sheetOffsetPx.value) {
                sheetOffsetPx.snapTo(clamped)
            }
        }
    }

    fun snapSheet(expand: Boolean) {
        scope.launch {
            sheetOffsetPx.animateTo(
                targetValue = if (expand) minOffsetPx else maxOffsetPx,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                // Dragging UP -> expand sheet over chart before scrolling inner list
                if (delta < 0f && sheetOffsetPx.value > minOffsetPx) {
                    val newOffset = (sheetOffsetPx.value + delta).coerceIn(minOffsetPx, maxOffsetPx)
                    val consumedY = newOffset - sheetOffsetPx.value
                    scope.launch { sheetOffsetPx.snapTo(newOffset) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val delta = available.y
                // Dragging DOWN while list is at top -> collapse sheet back down
                if (delta > 0f && sheetOffsetPx.value < maxOffsetPx) {
                    val newOffset = (sheetOffsetPx.value + delta).coerceIn(minOffsetPx, maxOffsetPx)
                    val consumedY = newOffset - sheetOffsetPx.value
                    scope.launch { sheetOffsetPx.snapTo(newOffset) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val current = sheetOffsetPx.value
                if (current > minOffsetPx && current < maxOffsetPx) {
                    val shouldExpand = when {
                        available.y < -400f -> true
                        available.y > 400f -> false
                        else -> (current - minOffsetPx) < (maxOffsetPx - minOffsetPx) * 0.5f
                    }
                    snapSheet(shouldExpand)
                    return Velocity(0f, available.y)
                }
                return Velocity.Zero
            }
        }
    }

    val draggableState = rememberDraggableState { delta ->
        val newOffset = (sheetOffsetPx.value + delta).coerceIn(minOffsetPx, maxOffsetPx)
        scope.launch { sheetOffsetPx.snapTo(newOffset) }
    }

    val collapseProgress = remember(sheetOffsetPx.value, minOffsetPx, maxOffsetPx) {
        val span = (maxOffsetPx - minOffsetPx).coerceAtLeast(1f)
        ((maxOffsetPx - sheetOffsetPx.value) / span).coerceIn(0f, 1f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(heroGradient),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .clipToBounds(),
        ) {
            // Top Dark Hero Area (fixed behind draggable sheet)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .onGloballyPositioned { coords ->
                        val measured = coords.size.height.toFloat()
                        if (measured > minOffsetPx + 80f) {
                            maxOffsetPx = measured
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Brand Avatar + Title + 3 Translucent Circular Action Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ChartHeroAccent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = state.settings.userName.firstOrNull()?.uppercase() ?: "A",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MoneyTrackBlueNavy,
                            )
                        }
                        Text(
                            text = "Grafik",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeroCircleActionButton(
                            icon = Icons.Rounded.CalendarToday,
                            contentDescription = "Pilih Tanggal atau Rentang",
                            active = isCustomRange,
                            onClick = { showDateRangePicker = true },
                            modifier = Modifier.testTag("chart_open_calendar"),
                        )
                        HeroCircleActionButton(
                            icon = if (hideAmounts) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (hideAmounts) "Tampilkan Nominal" else "Sembunyikan Nominal",
                            active = hideAmounts,
                            onClick = { hideAmounts = !hideAmounts },
                            modifier = Modifier.testTag("chart_toggle_visibility"),
                        )
                        HeroCircleActionButton(
                            icon = Icons.Rounded.Tune,
                            contentDescription = "Atur Anggaran",
                            onClick = { showBudgetDialog = true },
                            modifier = Modifier.testTag("chart_open_budget"),
                        )
                    }
                }

                // Underlined Hero Tabs: Ringkasan | Analisis | Anggaran
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            // Keep header + tabs visible when sheet is dragged all the way up
                            val yInParent = with(density) { 10.dp.toPx() + 48.dp.toPx() + 10.dp.toPx() }
                            val desiredMin = yInParent + coords.size.height.toFloat() + with(density) { 6.dp.toPx() }
                            if (desiredMin > 0f) {
                                minOffsetPx = desiredMin
                            }
                        },
                ) {
                    ChartHeroTab.entries.forEach { tab ->
                        val isSelected = activeTab == tab
                        val textColor by animateColorAsState(
                            targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.58f),
                            label = "hero_tab_text_${tab.name}",
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { activeTab = tab }
                                .testTag("chart_tab_${tab.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = textColor,
                                maxLines = 1,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .background(if (isSelected) ChartHeroAccent else Color.Transparent),
                            )
                        }
                    }
                }

                // Month Navigator Row (<  Desember 2026 / 1 Des - 31 Des  >)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .graphicsLayer { alpha = 1f - (collapseProgress * 0.85f) },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HeroCircleActionButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Bulan Sebelumnya",
                        onClick = {
                            if (isCustomRange) {
                                customStartMillis = null
                                customEndMillis = null
                            }
                            onPreviousMonth()
                        },
                        modifier = Modifier.testTag("chart_prev_month"),
                    )

                    AnimatedContent(
                        targetState = periodHeaderTitle to periodHeaderSubtitle,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "chart_month_label",
                    ) { (monthTitle, rangeSubtitle) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showDateRangePicker = true }
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = monthTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = rangeSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCustomRange) ChartHeroAccent else Color.White.copy(alpha = 0.65f),
                            )
                        }
                    }

                    HeroCircleActionButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Bulan Berikutnya",
                        onClick = {
                            if (isCustomRange) {
                                customStartMillis = null
                                customEndMillis = null
                            }
                            onNextMonth()
                        },
                        modifier = Modifier.testTag("chart_next_month"),
                    )
                }

                // Dynamic Hero Visualization (Gauge or Donut) + 3-Column Metrics
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "chart_hero_body",
                    modifier = Modifier.graphicsLayer {
                        alpha = 1f - (collapseProgress * 0.9f)
                    },
                ) { tab ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when (tab) {
                            ChartHeroTab.ANGGARAN -> {
                                val overBudget = monthlyBudget > 0L && monthExpense > monthlyBudget
                                val gaugeAccent = if (overBudget) Color(0xFFFF828D) else ChartHeroAccent
                                SemiCircularGauge(
                                    progress = if (monthlyBudget > 0L) budgetUsedRatio.coerceIn(0f, 1f) else 0f,
                                    topLabel = if (overBudget) "Melebihi anggaran" else "Sisa anggaran",
                                    mainValueText = displayMoney(remainingBudget),
                                    bottomLabel = if (monthlyBudget > 0L) "$budgetUsedPercent% terpakai" else "Belum ada batas",
                                    accentColor = gaugeAccent,
                                    mainValueColor = if (overBudget) Color(0xFFFFD6D9) else Color.White,
                                )

                                HeroThreeStatRow(
                                    leftLabel = "Terpakai",
                                    leftValue = displayMoney(monthExpense),
                                    centerLabel = "Total",
                                    centerValue = displayMoney(monthlyBudget),
                                    rightLabel = "Aman per hari",
                                    rightValue = displayMoney(safePerDay),
                                )
                            }

                            ChartHeroTab.RINGKASAN -> {
                                val spendRatio = if (monthIncome > 0L) {
                                    (monthExpense.toFloat() / monthIncome.toFloat()).coerceIn(0f, 1f)
                                } else if (monthExpense > 0L) 1f else 0f
                                val spendPercent = (spendRatio * 100f).roundToInt()
                                val deficit = monthNet < 0L
                                SemiCircularGauge(
                                    progress = spendRatio,
                                    topLabel = if (deficit) {
                                        if (isCustomRange) "Defisit periode ini" else "Defisit bulan ini"
                                    } else {
                                        "Arus kas bersih"
                                    },
                                    mainValueText = displayMoney(monthNet),
                                    bottomLabel = if (monthIncome > 0L) "$spendPercent% dari pemasukan" else "${periodTransactions.size} transaksi tercatat",
                                    accentColor = if (deficit) Color(0xFFFF828D) else Color(0xFF47C794),
                                    mainValueColor = if (deficit) Color(0xFFFFD6D9) else Color.White,
                                )

                                HeroThreeStatRow(
                                    leftLabel = "Pemasukan",
                                    leftValue = displayMoney(monthIncome),
                                    centerLabel = "Pengeluaran",
                                    centerValue = displayMoney(monthExpense),
                                    rightLabel = "Selisih",
                                    rightValue = displayMoney(monthNet),
                                )
                            }

                            ChartHeroTab.ANALISIS -> {
                                if (donutSlices.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(176.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PieChart,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.55f),
                                            modifier = Modifier.size(44.dp),
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Belum ada data ${selectedFlowType.label.lowercase()}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White.copy(alpha = 0.85f),
                                        )
                                        Text(
                                            text = "Catat transaksi untuk melihat grafik donat",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.58f),
                                        )
                                    }
                                } else {
                                    HeroInteractiveDonutChart(
                                        slices = donutSlices,
                                        selectedSliceId = selectedSliceId,
                                        centerTitle = selectedSlice?.label ?: "Total ${selectedFlowType.label}",
                                        centerAmountText = displayCompactMoney(
                                            selectedSlice?.amount ?: donutSlices.sumOf { it.amount },
                                        ),
                                        centerSubtitle = selectedSlice?.let {
                                            String.format(Locale.forLanguageTag("id-ID"), "%.1f%% • %d tx", it.percentage, it.transactionCount)
                                        } ?: "${filteredTransactions.size} transaksi",
                                        onSliceTap = { tappedId ->
                                            selectedSliceId = if (selectedSliceId == tappedId) null else tappedId
                                        },
                                    )
                                }

                                HeroThreeStatRow(
                                    leftLabel = "Pemasukan",
                                    leftValue = displayCompactMoney(monthIncome),
                                    centerLabel = "Pengeluaran",
                                    centerValue = displayCompactMoney(monthExpense),
                                    rightLabel = "Selisih",
                                    rightValue = displayCompactMoney(monthNet),
                                )
                            }
                        }
                    }
                }
            }

            // Draggable & Expandable Rounded Bottom Sheet Overlay (covers graph when pulled up)
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(0, sheetOffsetPx.value.roundToInt()) }
                    .nestedScroll(nestedScrollConnection)
                    .testTag("chart_draggable_sheet"),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 10.dp,
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Dedicated Drag Handle Header (drag or tap to expand/collapse over the chart)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .draggable(
                                orientation = Orientation.Vertical,
                                state = draggableState,
                                onDragStopped = { velocity ->
                                    val shouldExpand = when {
                                        velocity < -300f -> true
                                        velocity > 300f -> false
                                        else -> (sheetOffsetPx.value - minOffsetPx) < (maxOffsetPx - minOffsetPx) * 0.5f
                                    }
                                    snapSheet(shouldExpand)
                                },
                            )
                            .clickable {
                                val currentlyExpanded = (sheetOffsetPx.value - minOffsetPx) < (maxOffsetPx - minOffsetPx) * 0.5f
                                snapSheet(!currentlyExpanded)
                            }
                            .padding(top = 12.dp, bottom = 10.dp)
                            .testTag("chart_sheet_drag_handle"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(4.5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.outlineVariant),
                        )
                    }

                    val bottomPadDp = with(density) { minOffsetPx.toDp() } + 16.dp
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 2.dp,
                            bottom = bottomPadDp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {

                    // Segmented Toggle: Pengeluaran | Pemasukan + Action Button (Analisis & Anggaran tabs)
                    if (activeTab != ChartHeroTab.RINGKASAN) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(28.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .padding(4.dp),
                                ) {
                                    listOf(
                                        TransactionType.EXPENSE,
                                        TransactionType.INCOME,
                                    ).forEach { type ->
                                        val selected = selectedFlowType == type
                                        val pillBg by animateColorAsState(
                                            targetValue = if (selected) MoneyTrackBlueNavy else Color.Transparent,
                                            label = "flow_pill_bg_${type.name}",
                                        )
                                        val pillText by animateColorAsState(
                                            targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            label = "flow_pill_text_${type.name}",
                                        )
                                        Surface(
                                            onClick = { selectedFlowType = type },
                                            shape = RoundedCornerShape(24.dp),
                                            color = pillBg,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("chart_flow_${type.name.lowercase()}"),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = type.label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = pillText,
                                                )
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    onClick = { showBudgetDialog = true },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = "Ubah Anggaran Bulanan",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    when (activeTab) {
                        ChartHeroTab.RINGKASAN -> {
                            ringkasanDetailItems(
                                sectionTitle = summarySectionTitle,
                                periodLabel = if (isCustomRange) periodHeaderSubtitle else periodHeaderTitle,
                                periodKey = evalPeriodKey,
                                totalTxCount = periodTransactions.size,
                                incomeCount = periodIncomeCount,
                                expenseCount = periodExpenseTransactions.size,
                                monthIncome = monthIncome,
                                monthExpense = monthExpense,
                                monthlyBudget = monthlyBudget,
                                expenseTransactions = periodExpenseTransactions,
                                topExpenseCategory = expenseBreakdownForSummary.firstOrNull(),
                                habits = expenseHabits,
                                health = financialHealth,
                                hideAmounts = hideAmounts,
                                savedNote = state.evaluationNotes[evalPeriodKey].orEmpty(),
                                onSaveNote = onSaveEvaluationNote,
                                displayMoney = ::displayMoney,
                                showHealthDetail = showHealthDetail,
                                onToggleHealthDetail = { showHealthDetail = !showHealthDetail },
                            )
                        }

                        ChartHeroTab.ANALISIS -> {
                            analisisDetailItems(
                                selectedFlowType = selectedFlowType,
                                categoryBreakdown = analysisCategoryRows,
                                filteredTransactions = filteredTransactions,
                                monthlyBudget = monthlyBudget,
                                selectedSliceId = selectedSliceId,
                                showTipBanner = showAnalysisTipBanner,
                                showAllTopTx = showAllAnalysisTopTx,
                                habits = filteredHabits,
                                isCustomRange = isCustomRange,
                                hideAmounts = hideAmounts,
                                displayMoney = ::displayMoney,
                                onOpenAnggaranTab = { activeTab = ChartHeroTab.ANGGARAN },
                                onDismissTipBanner = { showAnalysisTipBanner = false },
                                onToggleShowAllTopTx = { showAllAnalysisTopTx = !showAllAnalysisTopTx },
                                onSelectCategory = { catName ->
                                    selectedSliceId = if (selectedSliceId == catName) null else catName
                                },
                            )
                        }

                        ChartHeroTab.ANGGARAN -> {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = if (monthlyBudget > 0L) "Kelola batas anggaranmu" else "Belum tahu batas yang pas?",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = if (monthlyBudget > 0L) {
                                                "Saran alokasi 50/30/20 dari ${displayCompactMoney(monthlyBudget)}: Kebutuhan ${displayCompactMoney(monthlyBudget * 50 / 100)}, Keinginan ${displayCompactMoney(monthlyBudget * 30 / 100)}, Tabungan ${displayCompactMoney(monthlyBudget * 20 / 100)}."
                                            } else {
                                                "Atur batas bulanan supaya sisa anggaran dan batas aman harian otomatis terpantau."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Button(
                                            onClick = { showBudgetDialog = true },
                                            shape = RoundedCornerShape(24.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MoneyTrackBlueNavy,
                                                contentColor = Color.White,
                                            ),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("chart_setup_budget_button"),
                                        ) {
                                            Text(
                                                text = "Susun anggaran",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "Realisasi ${selectedFlowType.label.lowercase()} bulanan",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }

                            if (categoryBreakdown.isEmpty()) {
                                item {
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
                                items(categoryBreakdown, key = { it.category.name }) { row ->
                                    val barColor = if (selectedFlowType == TransactionType.EXPENSE) {
                                        row.category.color
                                    } else {
                                        IncomeEmerald
                                    }
                                    CategoryProgressItem(
                                        row = row,
                                        barColor = barColor,
                                        displayAmount = if (monthlyBudget > 0L && selectedFlowType == TransactionType.EXPENSE) {
                                            displayCompactMoney(row.amount)
                                        } else {
                                            displayMoney(row.amount)
                                        },
                                        referenceTotalText = if (monthlyBudget > 0L && selectedFlowType == TransactionType.EXPENSE) {
                                            displayCompactMoney(monthlyBudget)
                                        } else null,
                                        progressFraction = if (monthlyBudget > 0L && selectedFlowType == TransactionType.EXPENSE) {
                                            (row.amount.toFloat() / monthlyBudget.toFloat()).coerceIn(0f, 1f)
                                        } else {
                                            (row.percentage / 100f).coerceIn(0f, 1f)
                                        },
                                        isHighlighted = false,
                                        onClick = { showBudgetDialog = true },
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(14.dp)) }
                }
                }
            }
        }
    }

    if (showBudgetDialog) {
        MonthlyBudgetDialog(
            currentBudget = monthlyBudget,
            onDismiss = { showBudgetDialog = false },
            onSave = onUpdateBudget,
        )
    }

    if (showDateRangePicker) {
        ChartDateRangePickerDialog(
            initialStartLocalMillis = customStartMillis,
            initialEndLocalMillis = customEndMillis,
            onDismiss = { showDateRangePicker = false },
            onResetToCurrentMonth = {
                customStartMillis = null
                customEndMillis = null
                onResetToCurrentMonth()
                showDateRangePicker = false
            },
            onApply = { startLocal, endLocal ->
                customStartMillis = startLocal
                customEndMillis = endLocal
                showDateRangePicker = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChartDateRangePickerDialog(
    initialStartLocalMillis: Long?,
    initialEndLocalMillis: Long?,
    onDismiss: () -> Unit,
    onResetToCurrentMonth: () -> Unit,
    onApply: (startLocalMillis: Long, endLocalMillis: Long) -> Unit,
) {
    val pickerState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialStartLocalMillis,
        initialSelectedEndDateMillis = initialEndLocalMillis,
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = pickerState.selectedStartDateMillis != null,
                onClick = {
                    val startUtc = pickerState.selectedStartDateMillis ?: return@TextButton
                    val endUtc = pickerState.selectedEndDateMillis ?: startUtc
                    onApply(
                        Formatters.utcPickerMillisToLocalDayStart(startUtc),
                        Formatters.utcPickerMillisToLocalDayEnd(endUtc),
                    )
                },
                modifier = Modifier.testTag("chart_calendar_apply"),
            ) {
                Text("Terapkan")
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = onResetToCurrentMonth,
                    modifier = Modifier.testTag("chart_calendar_reset_month"),
                ) {
                    Text("Bulan Ini")
                }
                TextButton(onClick = onDismiss) {
                    Text("Batal")
                }
            }
        },
    ) {
        DateRangePicker(
            state = pickerState,
            title = {
                Text(
                    text = "Pilih Tanggal atau Rentang",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp),
                )
            },
            headline = {
                val s = pickerState.selectedStartDateMillis
                val e = pickerState.selectedEndDateMillis
                val label = when {
                    s != null && e != null -> Formatters.formatDateRangeSubtitle(
                        Formatters.utcPickerMillisToLocalDayStart(s),
                        Formatters.utcPickerMillisToLocalDayEnd(e),
                    )
                    s != null -> Formatters.formatFullDate(Formatters.utcPickerMillisToLocalDayStart(s))
                    else -> "Ketuk 1 tanggal atau rentang tanggal"
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
                )
            },
            showModeToggle = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp),
        )
    }
}

@Composable
private fun HeroCircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (active) ChartHeroAccent.copy(alpha = 0.25f)
                    else Color.White.copy(alpha = 0.12f),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) ChartHeroAccent else Color.White,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun HeroThreeStatRow(
    leftLabel: String,
    leftValue: String,
    centerLabel: String,
    centerValue: String,
    rightLabel: String,
    rightValue: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeroStatCell(
            label = leftLabel,
            value = leftValue,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(34.dp)
                .background(Color.White.copy(alpha = 0.16f)),
        )
        HeroStatCell(
            label = centerLabel,
            value = centerValue,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(34.dp)
                .background(Color.White.copy(alpha = 0.16f)),
        )
        HeroStatCell(
            label = rightLabel,
            value = rightValue,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HeroStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.68f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SummaryInsightsStrip(
    averagePerDay: String,
    largestTransaction: TransactionEntity?,
    transactionCount: Int,
    hideAmounts: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Rata-rata / hari",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = averagePerDay,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Terbesar ($transactionCount tx)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = if (largestTransaction == null) "-"
                    else if (hideAmounts) "Rp •••"
                    else Formatters.formatCompactRupiah(largestTransaction.amount),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (largestTransaction?.type == TransactionType.EXPENSE) ExpenseCoral else MoneyTrackBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CategoryProgressItem(
    row: CategoryBreakdownRow,
    barColor: Color,
    displayAmount: String,
    referenceTotalText: String?,
    progressFraction: Float,
    isHighlighted: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isHighlighted) barColor.copy(alpha = 0.10f)
        else MaterialTheme.colorScheme.surface,
        border = if (isHighlighted) BorderStroke(1.5.dp, barColor) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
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
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(row.category.color.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = row.category.icon,
                            contentDescription = row.category.label,
                            tint = row.category.color,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = row.category.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${row.transactionCount} transaksi • ${String.format(Locale.forLanguageTag("id-ID"), "%.1f%%", row.percentage)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    text = if (referenceTotalText != null) "$displayAmount / $referenceTotalText" else displayAmount,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            LinearProgressIndicator(
                progress = { progressFraction.coerceIn(0f, 1f) },
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
            )
        }
    }
}
