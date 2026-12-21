package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.BillKind
import com.example.data.model.SavingsCategory

@Entity(tableName = "savings_accounts")
data class SavingsAccountEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val category: SavingsCategory,
    val accountNumber: String = "",
    val balance: Long = 0L,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "bill_items")
data class BillItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val kind: BillKind,
    val amount: Long,
    val dueDayOfMonth: Int = 1,
    val dueDateText: String = "",
    val counterparty: String = "",
    val isPaid: Boolean = false,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)
