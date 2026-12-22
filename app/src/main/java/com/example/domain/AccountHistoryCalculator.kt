package com.example.domain

import com.example.data.local.SavingsAccountEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AccountBalanceSeries(
    val points: List<Long>,
    val startBalance: Long,
    val endBalance: Long,
    val delta30Days: Long,
    val totalIncome30Days: Long,
    val totalExpense30Days: Long,
    val startLabel: String,
    val highlightLabel: String,
    val endLabel: String = "Hari ini",
)

object AccountHistoryCalculator {
    private const val WINDOW_DAYS = 30
    private val indonesiaLocale = Locale.forLanguageTag("id-ID")

    private fun startOfDayMillis(cal: Calendar): Long {
        val copy = cal.clone() as Calendar
        copy.set(Calendar.HOUR_OF_DAY, 0)
        copy.set(Calendar.MINUTE, 0)
        copy.set(Calendar.SECOND, 0)
        copy.set(Calendar.MILLISECOND, 0)
        return copy.timeInMillis
    }

    /**
     * Builds a 30-day daily ending balance series for a specific savings account
     * by walking backward from the account's current stored balance.
     */
    fun build30DaySeries(
        account: SavingsAccountEntity,
        allTransactions: List<TransactionEntity>,
        nowMillis: Long = System.currentTimeMillis(),
    ): AccountBalanceSeries {
        val linkedTxs = allTransactions.filter { it.savingsAccountId == account.id }
        val dayFormat = SimpleDateFormat("d MMM", indonesiaLocale)

        val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val todayStart = startOfDayMillis(todayCal)

        val dayStarts = LongArray(WINDOW_DAYS) { idx ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = todayStart
                add(Calendar.DAY_OF_YEAR, -(WINDOW_DAYS - 1 - idx))
            }
            cal.timeInMillis
        }

        // Accumulate net signed delta per day bucket within the 30-day window
        val dailyDeltas = LongArray(WINDOW_DAYS)
        var totalIncome = 0L
        var totalExpense = 0L
        var latestTxInWindow: TransactionEntity? = null

        val oneDayMs = 86_400_000L
        val windowStart = dayStarts.first()
        val windowEndExclusive = todayStart + oneDayMs

        for (tx in linkedTxs) {
            if (tx.timestamp in windowStart until windowEndExclusive) {
                if (tx.type == TransactionType.INCOME) totalIncome += tx.amount
                else totalExpense += tx.amount

                if (latestTxInWindow == null || tx.timestamp > latestTxInWindow.timestamp) {
                    latestTxInWindow = tx
                }

                // Find exact calendar day bucket (handles DST cleanly via binary search / compare)
                val txDayStart = startOfDayMillis(
                    Calendar.getInstance().apply { timeInMillis = tx.timestamp },
                )
                val bucketIdx = dayStarts.indexOfFirst { it == txDayStart }
                if (bucketIdx >= 0) {
                    dailyDeltas[bucketIdx] += BalanceCalculator.signedDelta(tx.amount, tx.type)
                }
            }
        }

        // Walk backward from current balance to get ending balance of each day
        val endingBalances = LongArray(WINDOW_DAYS)
        var runningBalance = account.balance
        for (i in (WINDOW_DAYS - 1) downTo 0) {
            endingBalances[i] = runningBalance
            runningBalance -= dailyDeltas[i]
        }

        val startBalance = runningBalance
        val endBalance = account.balance
        val startLabel = dayFormat.format(Date(dayStarts.first()))
        val highlightLabel = latestTxInWindow?.let { tx ->
            val shortTitle = if (tx.title.length > 16) tx.title.take(15) + "…" else tx.title
            "$shortTitle ${dayFormat.format(Date(tx.timestamp))}"
        } ?: "Belum ada transaksi"

        return AccountBalanceSeries(
            points = endingBalances.toList(),
            startBalance = startBalance,
            endBalance = endBalance,
            delta30Days = endBalance - startBalance,
            totalIncome30Days = totalIncome,
            totalExpense30Days = totalExpense,
            startLabel = startLabel,
            highlightLabel = highlightLabel,
        )
    }

    /**
     * Groups transactions by calendar day descending, paired with formatted day header and daily net sum.
     */
    fun groupByDay(
        transactions: List<TransactionEntity>,
    ): List<Triple<String, Long, List<TransactionEntity>>> {
        val headerFormat = SimpleDateFormat("EEEE, d MMM", indonesiaLocale)
        return transactions
            .sortedByDescending { it.timestamp }
            .groupBy { tx ->
                startOfDayMillis(Calendar.getInstance().apply { timeInMillis = tx.timestamp })
            }
            .entries
            .sortedByDescending { it.key }
            .map { (dayStart, txs) ->
                val net = txs.sumOf { BalanceCalculator.signedDelta(it.amount, it.type) }
                val label = headerFormat.format(Date(dayStart))
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(indonesiaLocale) else it.toString() }
                Triple(label, net, txs)
            }
    }
}
