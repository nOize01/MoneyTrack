package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.BillKind
import com.example.data.model.PaymentMethod
import com.example.data.model.SavingsCategory
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType

class TransactionConverters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType =
        runCatching { TransactionType.valueOf(value) }.getOrDefault(TransactionType.EXPENSE)

    @TypeConverter
    fun fromPaymentMethod(value: PaymentMethod): String = value.name

    @TypeConverter
    fun toPaymentMethod(value: String): PaymentMethod =
        runCatching { PaymentMethod.valueOf(value) }.getOrDefault(PaymentMethod.CASH)

    @TypeConverter
    fun fromCategory(value: TransactionCategory): String = value.name

    @TypeConverter
    fun toCategory(value: String): TransactionCategory =
        runCatching { TransactionCategory.valueOf(value) }
            .getOrDefault(TransactionCategory.LAINNYA_KELUAR)

    @TypeConverter
    fun fromSavingsCategory(value: SavingsCategory): String = value.name

    @TypeConverter
    fun toSavingsCategory(value: String): SavingsCategory =
        runCatching { SavingsCategory.valueOf(value) }.getOrDefault(SavingsCategory.REKENING)

    @TypeConverter
    fun fromBillKind(value: BillKind): String = value.name

    @TypeConverter
    fun toBillKind(value: String): BillKind =
        runCatching { BillKind.valueOf(value) }.getOrDefault(BillKind.TAGIHAN_BULANAN)
}
