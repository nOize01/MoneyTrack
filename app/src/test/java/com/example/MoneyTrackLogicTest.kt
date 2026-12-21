package com.example

import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentPreference
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.preferences.PinHasher
import com.example.data.remote.VersionComparator
import com.example.domain.AutoCategorizer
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
}
