package com.example

import com.example.data.local.SavingsAccountEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentPreference
import com.example.data.model.SavingsCategory
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.preferences.PinHasher
import com.example.data.remote.VersionComparator
import com.example.domain.AccountHistoryCalculator
import com.example.domain.AutoCategorizer
import com.example.domain.BalanceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTrackLogicTest {

    @Test
    fun autoCategorizer_detectsFoodAndCashForWarteg() {
        val result = AutoCategorizer.analyze(
            text = "Makan siang warteg",
            currentType = TransactionType.EXPENSE,
            amount = 25_000L,
            paymentPreference = PaymentPreference.AUTO,
        )
        assertEquals(TransactionCategory.MAKANAN, result.suggestedCategory)
        assertEquals(PaymentMethod.CASH, result.suggestedPaymentMethod)
        assertTrue(result.matchedKeyword)
    }

    @Test
    fun autoCategorizer_detectsTransportAndTransferForGojek() {
        val result = AutoCategorizer.analyze(
            text = "Gojek ke kantor",
            currentType = TransactionType.EXPENSE,
            amount = 35_000L,
            paymentPreference = PaymentPreference.AUTO,
        )
        assertEquals(TransactionCategory.TRANSPORTASI, result.suggestedCategory)
        assertEquals(PaymentMethod.TRANSFER, result.suggestedPaymentMethod)
    }

    @Test
    fun autoCategorizer_detectsSalaryAndTransferForIncome() {
        val result = AutoCategorizer.analyze(
            text = "Gaji bulanan",
            currentType = TransactionType.INCOME,
            amount = 6_000_000L,
            paymentPreference = PaymentPreference.AUTO,
        )
        assertEquals(TransactionCategory.GAJI, result.suggestedCategory)
        assertEquals(PaymentMethod.TRANSFER, result.suggestedPaymentMethod)
    }

    @Test
    fun versionComparator_comparesSemanticVersionsCorrectly() {
        assertTrue(VersionComparator.isNewerVersion("v1.0.2", "1.0.0"))
        assertTrue(VersionComparator.isNewerVersion("1.1.0", "1.0.9"))
        assertFalse(VersionComparator.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewerVersion("v0.9.9", "1.0.0"))
    }

    @Test
    fun pinHasher_hashesAndVerifiesCorrectly() {
        val hash = PinHasher.hash("123456")
        assertNotEquals("123456", hash)
        assertTrue(PinHasher.matches("123456", hash))
        assertFalse(PinHasher.matches("654321", hash))
        assertFalse(PinHasher.matches("123456", ""))
    }

    @Test
    fun balanceCalculator_avoidsDoubleCountingLinkedTransactions() {
        val bca = SavingsAccountEntity(
            id = 1L,
            name = "BCA",
            category = SavingsCategory.REKENING,
            balance = 900_000L, // already deducted by 100k linked tx
        )
        val tunai = SavingsAccountEntity(
            id = 2L,
            name = "Dompet Tunai",
            category = SavingsCategory.TUNAI,
            balance = 200_000L,
        )
        val linkedExpense = TransactionEntity(
            id = 10L,
            title = "Belanja",
            amount = 100_000L,
            type = TransactionType.EXPENSE,
            category = TransactionCategory.BELANJA,
            paymentMethod = PaymentMethod.TRANSFER,
            savingsAccountId = 1L,
        )
        val unlinkedCashExpense = TransactionEntity(
            id = 11L,
            title = "Parkir",
            amount = 5_000L,
            type = TransactionType.EXPENSE,
            category = TransactionCategory.TRANSPORTASI,
            paymentMethod = PaymentMethod.CASH,
            savingsAccountId = null,
        )

        val summary = BalanceCalculator.computeBalances(
            transactions = listOf(linkedExpense, unlinkedCashExpense),
            savingsAccounts = listOf(bca, tunai),
        )
        assertEquals(900_000L, summary.transferBalance)
        assertEquals(195_000L, summary.cashBalance)
        assertEquals(1_095_000L, summary.totalBalance)
    }

    @Test
    fun balanceCalculator_previewAccountsForEditingExistingTransaction() {
        val gopay = SavingsAccountEntity(
            id = 5L,
            name = "GoPay",
            category = SavingsCategory.DOMPET_DIGITAL,
            balance = 450_000L, // after previous 50k expense was deducted
        )
        val existingTx = TransactionEntity(
            id = 20L,
            title = "Kopi",
            amount = 50_000L,
            type = TransactionType.EXPENSE,
            category = TransactionCategory.MAKANAN,
            paymentMethod = PaymentMethod.TRANSFER,
            savingsAccountId = 5L,
        )

        // Updating expense from 50k to 80k -> net balance should be 500k - 80k = 420k
        val projected = BalanceCalculator.previewAccountBalance(
            account = gopay,
            newAmount = 80_000L,
            newType = TransactionType.EXPENSE,
            editingTransaction = existingTx,
        )
        assertEquals(420_000L, projected)
        assertEquals(50_000L, BalanceCalculator.revertDelta(50_000L, TransactionType.EXPENSE))
        assertEquals(-50_000L, BalanceCalculator.signedDelta(50_000L, TransactionType.EXPENSE))
    }

    @Test
    fun accountHistoryCalculator_buildsAccurate30DaySeries() {
        val now = 1_766_300_000_000L // Fixed timestamp in Dec 2025
        val bca = SavingsAccountEntity(
            id = 1L,
            name = "BCA",
            category = SavingsCategory.REKENING,
            balance = 680_000L,
        )
        val txs = listOf(
            TransactionEntity(
                id = 1L,
                title = "Makan siang",
                amount = 20_000L,
                type = TransactionType.EXPENSE,
                category = TransactionCategory.MAKANAN,
                paymentMethod = PaymentMethod.TRANSFER,
                timestamp = now,
                savingsAccountId = 1L,
            ),
            TransactionEntity(
                id = 2L,
                title = "Lain akun",
                amount = 500_000L,
                type = TransactionType.EXPENSE,
                category = TransactionCategory.BELANJA,
                paymentMethod = PaymentMethod.TRANSFER,
                timestamp = now,
                savingsAccountId = 99L,
            ),
        )

        val series = AccountHistoryCalculator.build30DaySeries(bca, txs, nowMillis = now)
        assertEquals(30, series.points.size)
        assertEquals(700_000L, series.startBalance)
        assertEquals(680_000L, series.endBalance)
        assertEquals(-20_000L, series.delta30Days)
        assertEquals(20_000L, series.totalExpense30Days)
        assertEquals(0L, series.totalIncome30Days)
    }
}
