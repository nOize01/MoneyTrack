package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.model.BillKind
import com.example.data.model.SavingsCategory
import java.util.Calendar

data class CardVisualStyle(
    val primary: Color,
    val secondary: Color,
    val badgeAccent: Color,
    val shortCode: String? = null,
    val patternType: CardPattern = CardPattern.SUBTLE_ARCS,
) {
    val brush: Brush
        get() = Brush.linearGradient(colors = listOf(primary, secondary))
}

enum class CardPattern {
    SUBTLE_ARCS,
    DIAMOND_LATTICE,
    DIAGONAL_STRIPE,
}

object ReportCardStyles {

    fun forSavingsAccount(name: String, category: SavingsCategory): CardVisualStyle {
        val key = name.trim().lowercase()
        return when {
            key.contains("bca") && !key.contains("flazz") -> CardVisualStyle(
                primary = Color(0xFF1E56A0),
                secondary = Color(0xFF0E2F66),
                badgeAccent = Color(0xFF60A5FA),
                shortCode = "BCA",
                patternType = CardPattern.DIAGONAL_STRIPE,
            )
            key.contains("gopay") -> CardVisualStyle(
                primary = Color(0xFF00A8C6),
                secondary = Color(0xFF006D82),
                badgeAccent = Color(0xFF67E8F9),
                shortCode = "GP",
                patternType = CardPattern.SUBTLE_ARCS,
            )
            key.contains("dana") -> CardVisualStyle(
                primary = Color(0xFF118EEA),
                secondary = Color(0xFF0A5EA8),
                badgeAccent = Color(0xFF93C5FD),
                shortCode = "DN",
                patternType = CardPattern.SUBTLE_ARCS,
            )
            key.contains("mandiri") -> CardVisualStyle(
                primary = Color(0xFFD99426),
                secondary = Color(0xFF8F5408),
                badgeAccent = Color(0xFFFDE68A),
                shortCode = "MDR",
                patternType = CardPattern.DIAMOND_LATTICE,
            )
            key.contains("bibit") || key.contains("bsi") || key.contains("reksadana") -> CardVisualStyle(
                primary = Color(0xFF0E9F6E),
                secondary = Color(0xFF065F46),
                badgeAccent = Color(0xFF6EE7B7),
                shortCode = if (key.contains("bsi")) "BSI" else "BBT",
                patternType = CardPattern.SUBTLE_ARCS,
            )
            key.contains("ovo") || key.contains("jago") -> CardVisualStyle(
                primary = Color(0xFF6D4AFF),
                secondary = Color(0xFF3E23A3),
                badgeAccent = Color(0xFFC4B5FD),
                shortCode = if (key.contains("jago")) "JGO" else "OVO",
                patternType = CardPattern.DIAGONAL_STRIPE,
            )
            key.contains("shopee") || key.contains("seabank") -> CardVisualStyle(
                primary = Color(0xFFEA580C),
                secondary = Color(0xFF9A3412),
                badgeAccent = Color(0xFFFDBA74),
                shortCode = if (key.contains("sea")) "SEA" else "SPY",
                patternType = CardPattern.SUBTLE_ARCS,
            )
            key.contains("bni") -> CardVisualStyle(
                primary = Color(0xFF0F766E),
                secondary = Color(0xFF134E4A),
                badgeAccent = Color(0xFF5EEAD4),
                shortCode = "BNI",
                patternType = CardPattern.DIAGONAL_STRIPE,
            )
            key.contains("bri") -> CardVisualStyle(
                primary = Color(0xFF1D4ED8),
                secondary = Color(0xFF172554),
                badgeAccent = Color(0xFF93C5FD),
                shortCode = "BRI",
                patternType = CardPattern.DIAMOND_LATTICE,
            )
            key.contains("flazz") || key.contains("emoney") || key.contains("e-money") || key.contains("brizzi") -> CardVisualStyle(
                primary = Color(0xFF14B8A6),
                secondary = Color(0xFF0F5E57),
                badgeAccent = Color(0xFF99F6E4),
                shortCode = "EM",
                patternType = CardPattern.DIAMOND_LATTICE,
            )
            key.contains("tunai") || key.contains("cash") -> CardVisualStyle(
                primary = Color(0xFF8C7A5B),
                secondary = Color(0xFF574A34),
                badgeAccent = Color(0xFFE7DBC5),
                shortCode = "CSH",
                patternType = CardPattern.SUBTLE_ARCS,
            )
            else -> when (category) {
                SavingsCategory.REKENING -> CardVisualStyle(
                    primary = Color(0xFF2B6CB0),
                    secondary = Color(0xFF1A365D),
                    badgeAccent = Color(0xFF90CDF4),
                    patternType = CardPattern.DIAMOND_LATTICE,
                )
                SavingsCategory.EMONEY -> CardVisualStyle(
                    primary = Color(0xFF14B8A6),
                    secondary = Color(0xFF0F5E57),
                    badgeAccent = Color(0xFF99F6E4),
                    patternType = CardPattern.DIAGONAL_STRIPE,
                )
                SavingsCategory.DOMPET_DIGITAL -> CardVisualStyle(
                    primary = Color(0xFF6366F1),
                    secondary = Color(0xFF3730A3),
                    badgeAccent = Color(0xFFC7D2FE),
                    patternType = CardPattern.SUBTLE_ARCS,
                )
                SavingsCategory.TUNAI -> CardVisualStyle(
                    primary = Color(0xFF9C7B48),
                    secondary = Color(0xFF5D4827),
                    badgeAccent = Color(0xFFF3E2C7),
                    shortCode = "CSH",
                    patternType = CardPattern.SUBTLE_ARCS,
                )
            }
        }
    }

    fun forBillItem(title: String, kind: BillKind): CardVisualStyle {
        val key = title.trim().lowercase()
        return when {
            key.contains("pln") || key.contains("listrik") || key.contains("token") || key.contains("pdam") || key.contains("air") -> CardVisualStyle(
                primary = Color(0xFF0F5E63),
                secondary = Color(0xFF0A3D42),
                badgeAccent = Color(0xFF0F5E63),
                shortCode = if (key.contains("pln") || key.contains("listrik")) "PLN" else null,
            )
            key.contains("netflix") -> CardVisualStyle(
                primary = Color(0xFFB91C1C),
                secondary = Color(0xFF7F1D1D),
                badgeAccent = Color(0xFFDC2626),
                shortCode = "N",
            )
            key.contains("spotify") -> CardVisualStyle(
                primary = Color(0xFF15803D),
                secondary = Color(0xFF14532D),
                badgeAccent = Color(0xFF16A34A),
                shortCode = "S",
            )
            key.contains("youtube") -> CardVisualStyle(
                primary = Color(0xFFDC2626),
                secondary = Color(0xFF991B1B),
                badgeAccent = Color(0xFFEF4444),
                shortCode = "YT",
            )
            key.contains("disney") || key.contains("wifi") || key.contains("indihome") || key.contains("biznet") -> CardVisualStyle(
                primary = Color(0xFF1D4ED8),
                secondary = Color(0xFF1E3A8A),
                badgeAccent = Color(0xFF2563EB),
                shortCode = if (key.contains("disney")) "D+" else null,
            )
            key.contains("github") || key.contains("copilot") || key.contains("chatgpt") || key.contains("claude") || key.contains("gemini") || key.contains("google") -> CardVisualStyle(
                primary = Color(0xFF273452),
                secondary = Color(0xFF151E33),
                badgeAccent = Color(0xFF1E293B),
                shortCode = if (key.contains("github")) "GH" else if (key.contains("google")) "G" else "AI",
            )
            key.contains("adobe") -> CardVisualStyle(
                primary = Color(0xFFC22D1C),
                secondary = Color(0xFF7F1D1D),
                badgeAccent = Color(0xFFDC2626),
                shortCode = "A",
            )
            key.contains("figma") -> CardVisualStyle(
                primary = Color(0xFF5B3B9E),
                secondary = Color(0xFF3B1F70),
                badgeAccent = Color(0xFF6D28D9),
                shortCode = "F",
            )
            else -> when (kind) {
                BillKind.HUTANG -> CardVisualStyle(
                    primary = Color(0xFF9F2B3F),
                    secondary = Color(0xFF641826),
                    badgeAccent = Color(0xFFBE123C),
                )
                BillKind.TAGIHAN_BULANAN -> CardVisualStyle(
                    primary = Color(0xFF0F6B73),
                    secondary = Color(0xFF0B444A),
                    badgeAccent = Color(0xFF0F766E),
                )
                BillKind.LANGGANAN -> CardVisualStyle(
                    primary = Color(0xFF3B5BA5),
                    secondary = Color(0xFF1E3469),
                    badgeAccent = Color(0xFF2563EB),
                )
                BillKind.PIUTANG -> CardVisualStyle(
                    primary = Color(0xFF138A63),
                    secondary = Color(0xFF0A523B),
                    badgeAccent = Color(0xFF0E9F6E),
                )
            }
        }
    }

    fun dueCountdownLabel(dueDayOfMonth: Int, isPaid: Boolean, customDueText: String, kind: BillKind): String {
        if (isPaid) return if (kind == BillKind.PIUTANG) "Kembali" else "Lunas"
        if ((kind == BillKind.HUTANG || kind == BillKind.PIUTANG) && customDueText.isNotBlank()) return customDueText

        val today = Calendar.getInstance()
        val todayDay = today.get(Calendar.DAY_OF_MONTH)
        val clampedDueDay = dueDayOfMonth.coerceIn(1, 31)

        val nextDue = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (clampedDueDay < todayDay) {
                add(Calendar.MONTH, 1)
            }
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, clampedDueDay.coerceAtMost(maxDay))
        }
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val diffDays = ((nextDue.timeInMillis - todayStart.timeInMillis) / 86_400_000L).toInt()
        return when {
            diffDays <= 0 -> "Hari ini"
            diffDays == 1 -> "Besok"
            else -> "$diffDays hari lagi"
        }
    }
}

fun DrawScope.drawCardPattern(patternType: CardPattern) {
    val lineColor = Color.White.copy(alpha = 0.09f)
    when (patternType) {
        CardPattern.DIAMOND_LATTICE -> {
            val step = 36f
            var x = -size.height
            while (x < size.width + size.height) {
                drawLine(
                    color = lineColor,
                    start = Offset(x, 0f),
                    end = Offset(x + size.height, size.height),
                    strokeWidth = 1.4f,
                )
                drawLine(
                    color = lineColor,
                    start = Offset(x + size.height, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.4f,
                )
                x += step
            }
            // Subtle accent dots at key intersections
            val dotColor = Color.White.copy(alpha = 0.14f)
            drawCircle(dotColor, radius = 4f, center = Offset(size.width * 0.72f, size.height * 0.36f))
            drawCircle(dotColor, radius = 3f, center = Offset(size.width * 0.85f, size.height * 0.62f))
        }
        CardPattern.DIAGONAL_STRIPE -> {
            val path = Path().apply {
                moveTo(size.width * 0.58f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height)
                lineTo(size.width * 0.38f, size.height)
                close()
            }
            drawPath(path = path, color = Color.White.copy(alpha = 0.06f))
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = size.height * 0.72f,
                center = Offset(size.width * 0.96f, size.height * 0.12f),
            )
        }
        CardPattern.SUBTLE_ARCS -> {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.height * 0.68f,
                center = Offset(size.width * 0.90f, size.height * 0.25f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.height * 0.48f,
                center = Offset(size.width * 0.10f, size.height * 0.95f),
            )
            drawArc(
                color = lineColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(size.width * 0.52f, size.height * 0.2f),
                size = androidx.compose.ui.geometry.Size(size.height * 0.9f, size.height * 0.9f),
                style = Stroke(width = 2f),
            )
        }
    }
}
