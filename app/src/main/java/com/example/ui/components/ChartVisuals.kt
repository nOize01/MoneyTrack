package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.DonutSlice
import com.example.ui.theme.MoneyTrackBlue
import com.example.util.Formatters
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

val ChartHeroAccent = Color(0xFF63D2FF)
val ChartHeroAccentSecondary = Color(0xFF9DE6B8)
val ChartHeroTrack = Color(0x38FFFFFF)

@Composable
fun SemiCircularGauge(
    progress: Float,
    topLabel: String,
    mainValueText: String,
    bottomLabel: String,
    accentColor: Color,
    mainValueColor: Color = Color.White,
    bottomLabelColor: Color = accentColor,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700),
        label = "semi_gauge_progress",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(172.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Canvas(
            modifier = Modifier
                .size(width = 270.dp, height = 160.dp)
                .align(Alignment.TopCenter),
        ) {
            val strokeWidth = 14.dp.toPx()
            val diameter = minOf(size.width - strokeWidth * 2f, (size.height - strokeWidth) * 2f)
            val arcSize = Size(diameter, diameter)
            val topLeft = Offset(
                x = (size.width - diameter) / 2f,
                y = size.height - diameter / 2f - 10.dp.toPx(),
            )
            val startAngle = 180f
            val totalSweep = 180f

            // Track arc
            drawArc(
                color = ChartHeroTrack,
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )

            // Active progress arc
            val activeSweep = (totalSweep * animatedProgress).coerceAtLeast(0f)
            if (activeSweep > 0.5f) {
                drawArc(
                    brush = Brush.horizontalGradient(
                        listOf(accentColor, ChartHeroAccentSecondary),
                    ),
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }

            // Glowing knob dot at current angle tip
            val angleDeg = startAngle + activeSweep
            val angleRad = Math.toRadians(angleDeg.toDouble())
            val radius = diameter / 2f
            val centerX = topLeft.x + radius
            val centerY = topLeft.y + radius
            val dotX = centerX + (radius * cos(angleRad)).toFloat()
            val dotY = centerY + (radius * sin(angleRad)).toFloat()

            drawCircle(
                color = accentColor.copy(alpha = 0.28f),
                radius = strokeWidth * 0.95f,
                center = Offset(dotX, dotY),
            )
            drawCircle(
                color = accentColor,
                radius = strokeWidth * 0.58f,
                center = Offset(dotX, dotY),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .padding(bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = topLabel,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = mainValueText,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = mainValueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = bottomLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = bottomLabelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun HeroInteractiveDonutChart(
    slices: List<DonutSlice>,
    selectedSliceId: String?,
    centerTitle: String,
    centerAmountText: String,
    centerSubtitle: String,
    onSliceTap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalAmount = slices.sumOf { it.amount }.coerceAtLeast(1L)
    val sweepProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 650),
        label = "donut_sweep_anim",
    )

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
            targetValue = if (isSelected) 1.24f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "slice_pop_${slice.id}",
        ).value
    }

    Box(
        modifier = modifier
            .size(196.dp)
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
                        val innerRadius = outerRadius * 0.45f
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
            val baseStrokeWidth = size.minDimension * 0.145f
            val inset = baseStrokeWidth * 0.85f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = ChartHeroTrack,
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

        Column(
            modifier = Modifier
                .size(116.dp)
                .clip(CircleShape)
                .clickable(enabled = selectedSliceId != null) {
                    selectedSliceId?.let(onSliceTap)
                }
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = centerTitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = centerAmountText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = ChartHeroAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthlyBudgetDialog(
    currentBudget: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
) {
    var budgetText by remember(currentBudget) {
        mutableStateOf(if (currentBudget > 0L) currentBudget.toString() else "")
    }
    val parsedBudget = budgetText.filter { it.isDigit() }.toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Susun Anggaran Bulanan",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Tentukan batas pengeluaran bulananmu. Grafik dan batas aman per hari akan otomatis dihitung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { raw -> budgetText = raw.filter { it.isDigit() }.take(12) },
                    label = { Text("Batas Anggaran (Rp)") },
                    prefix = { Text("Rp ", fontWeight = FontWeight.Bold, color = MoneyTrackBlue) },
                    supportingText = {
                        if (parsedBudget > 0L) {
                            Text("Terbaca: ${Formatters.formatRupiah(parsedBudget)}")
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chart_budget_input"),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        2_000_000L to "Rp 2 jt",
                        3_000_000L to "Rp 3 jt",
                        5_000_000L to "Rp 5 jt",
                        10_000_000L to "Rp 10 jt",
                    ).forEach { (value, label) ->
                        Surface(
                            onClick = { budgetText = value.toString() },
                            shape = RoundedCornerShape(10.dp),
                            color = if (parsedBudget == value) MoneyTrackBlue.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (parsedBudget == value) MoneyTrackBlue
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedBudget > 0L) {
                        onSave(parsedBudget)
                        onDismiss()
                    }
                },
                enabled = parsedBudget > 0L,
                colors = ButtonDefaults.buttonColors(containerColor = MoneyTrackBlue),
                modifier = Modifier.testTag("chart_budget_save"),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}
