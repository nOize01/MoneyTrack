package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.SavingsAccountEntity
import com.example.ui.theme.MoneyTrackBlue
import com.example.util.Formatters

@Composable
fun AccountBalanceLineChart(
    points: List<Long>,
    lineColor: Color,
    fillTopAlpha: Float = 0.28f,
    strokeWidth: Dp = 2.5.dp,
    showEndDot: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 700),
        label = "account_line_anim",
    )

    Canvas(modifier = modifier) {
        if (points.isEmpty()) return@Canvas

        val minVal = points.minOrNull() ?: 0L
        val maxVal = points.maxOrNull() ?: 0L
        val range = (maxVal - minVal).toFloat()

        val padTop = 8.dp.toPx()
        val padBottom = 6.dp.toPx()
        val padEnd = if (showEndDot) 7.dp.toPx() else 2.dp.toPx()
        val usableWidth = (size.width - padEnd).coerceAtLeast(1f)
        val usableHeight = (size.height - padTop - padBottom).coerceAtLeast(1f)

        val stepX = if (points.size > 1) usableWidth / (points.size - 1) else 0f

        fun yFor(value: Long): Float {
            return if (range <= 0f) {
                padTop + usableHeight * 0.65f
            } else {
                val normalized = (value - minVal).toFloat() / range
                padTop + usableHeight * (1f - normalized)
            }
        }

        val lastVisibleIndex = ((points.size - 1) * progress).toInt().coerceIn(0, points.lastIndex)
        val linePath = Path()
        val fillPath = Path()
        var lastPoint = Offset(0f, yFor(points.first()))

        for (i in 0..lastVisibleIndex) {
            val x = i * stepX
            val y = yFor(points[i])
            if (i == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            lastPoint = Offset(x, y)
        }

        fillPath.lineTo(lastPoint.x, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lineColor.copy(alpha = fillTopAlpha),
                    lineColor.copy(alpha = 0f),
                ),
            ),
        )

        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(
                width = strokeWidth.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        if (showEndDot) {
            drawCircle(
                color = lineColor.copy(alpha = 0.28f),
                radius = 7.dp.toPx(),
                center = lastPoint,
            )
            drawCircle(
                color = lineColor,
                radius = 4.dp.toPx(),
                center = lastPoint,
            )
        }
    }
}

@Composable
fun TransferBetweenAccountsDialog(
    fromAccount: SavingsAccountEntity,
    allAccounts: List<SavingsAccountEntity>,
    onDismiss: () -> Unit,
    onConfirmTransfer: (from: SavingsAccountEntity, to: SavingsAccountEntity, amount: Long, note: String) -> Unit,
) {
    val destinations = remember(fromAccount, allAccounts) {
        allAccounts.filter { it.id != fromAccount.id }
    }
    var selectedTargetId by remember(destinations) {
        mutableStateOf(destinations.firstOrNull()?.id)
    }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }

    val parsedAmount = amountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val targetAccount = destinations.firstOrNull { it.id == selectedTargetId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Transfer Antar Rekening",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Dari: ${fromAccount.name} (${Formatters.formatRupiah(fromAccount.balance)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (destinations.isEmpty()) {
                    Text(
                        text = "Tambahkan minimal satu rekening/e-wallet/tunai lain di menu Laporan untuk melakukan transfer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    Text(
                        text = "Rekening Tujuan",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        destinations.forEach { acc ->
                            val selected = acc.id == selectedTargetId
                            FilterChip(
                                selected = selected,
                                onClick = { selectedTargetId = acc.id },
                                label = { Text("${acc.name} • ${Formatters.formatCompactRupiah(acc.balance)}") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = acc.category.icon,
                                        contentDescription = acc.category.label,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MoneyTrackBlue.copy(alpha = 0.16f),
                                    selectedLeadingIconColor = MoneyTrackBlue,
                                ),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { raw -> amountText = raw.filter { it.isDigit() }.take(12) },
                        label = { Text("Nominal Transfer (Rp)") },
                        prefix = { Text("Rp ", fontWeight = FontWeight.Bold, color = MoneyTrackBlue) },
                        supportingText = {
                            if (parsedAmount > 0L) {
                                Text("Terbaca: ${Formatters.formatRupiah(parsedAmount)}")
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transfer_amount_input"),
                    )

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Catatan (Opsional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (targetAccount != null && parsedAmount > 0L) {
                        onConfirmTransfer(fromAccount, targetAccount, parsedAmount, noteText.trim())
                        onDismiss()
                    }
                },
                enabled = targetAccount != null && parsedAmount > 0L,
                colors = ButtonDefaults.buttonColors(containerColor = MoneyTrackBlue),
                modifier = Modifier.testTag("transfer_confirm_button"),
            ) {
                Text("Transfer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}
