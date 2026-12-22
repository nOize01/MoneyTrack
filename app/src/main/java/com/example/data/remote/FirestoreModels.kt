package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.local.BillItemEntity
import com.example.data.local.SavingsAccountEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.BillKind
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentPreference
import com.example.data.model.SavingsCategory
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "Pengguna Alurna",
    val userEmail: String = "",
    val monthlyBudget: Long = 5_000_000L,
    val themeMode: String = ThemeMode.LIGHT.name,
    val paymentPreference: String = PaymentPreference.AUTO.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedThemeMode(): ThemeMode =
        ThemeMode.entries.firstOrNull { it.name == themeMode } ?: ThemeMode.LIGHT

    fun resolvedPaymentPreference(): PaymentPreference =
        PaymentPreference.entries.firstOrNull { it.name == paymentPreference } ?: PaymentPreference.AUTO
}

@Keep
@IgnoreExtraProperties
data class FirestoreTransaction(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val title: String = "",
    val amount: Long = 0L,
    val type: String = TransactionType.EXPENSE.name,
    val category: String = TransactionCategory.LAINNYA_KELUAR.name,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val timestamp: Long = 0L,
    val note: String = "",
    val autoCategorized: Boolean = false,
    val savingsAccountId: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): TransactionEntity {
        val resolvedType = TransactionType.entries.firstOrNull { it.name == type } ?: TransactionType.EXPENSE
        val fallbackCategory = if (resolvedType == TransactionType.INCOME) {
            TransactionCategory.LAINNYA_MASUK
        } else {
            TransactionCategory.LAINNYA_KELUAR
        }
        val resolvedCategory = TransactionCategory.entries.firstOrNull { it.name == category } ?: fallbackCategory
        val resolvedPayment = PaymentMethod.entries.firstOrNull { it.name == paymentMethod } ?: PaymentMethod.CASH
        return TransactionEntity(
            id = localId,
            title = title,
            amount = amount,
            type = resolvedType,
            category = resolvedCategory,
            paymentMethod = resolvedPayment,
            timestamp = timestamp,
            note = note,
            isAutoCategorized = autoCategorized,
            savingsAccountId = savingsAccountId?.takeIf { it > 0L },
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreSavingsAccount(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val name: String = "",
    val category: String = SavingsCategory.REKENING.name,
    val accountNumber: String = "",
    val balance: Long = 0L,
    val note: String = "",
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): SavingsAccountEntity {
        val resolvedCategory = SavingsCategory.entries.firstOrNull { it.name == category } ?: SavingsCategory.REKENING
        return SavingsAccountEntity(
            id = localId,
            name = name,
            category = resolvedCategory,
            accountNumber = accountNumber,
            balance = balance,
            note = note,
            updatedAt = updatedAtMillis,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreBillItem(
    @DocumentId val id: String = "",
    val localId: Long = 0L,
    val title: String = "",
    val kind: String = BillKind.TAGIHAN_BULANAN.name,
    val amount: Long = 0L,
    val dueDayOfMonth: Int = 1,
    val dueDateText: String = "",
    val counterparty: String = "",
    val paid: Boolean = false,
    val note: String = "",
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): BillItemEntity {
        val resolvedKind = BillKind.entries.firstOrNull { it.name == kind } ?: BillKind.TAGIHAN_BULANAN
        return BillItemEntity(
            id = localId,
            title = title,
            kind = resolvedKind,
            amount = amount,
            dueDayOfMonth = dueDayOfMonth.coerceIn(1, 31),
            dueDateText = dueDateText,
            counterparty = counterparty,
            isPaid = paid,
            note = note,
            updatedAt = updatedAtMillis,
        )
    }
}
