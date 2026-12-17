package com.example.data.repository

import com.example.data.local.TransactionDao
import com.example.data.local.TransactionEntity
import kotlinx.coroutines.flow.Flow

class TransactionRepository(private val dao: TransactionDao) {
    val allTransactions: Flow<List<TransactionEntity>> = dao.getAllTransactions()

    suspend fun insertTransaction(transaction: TransactionEntity): Long = dao.insert(transaction)

    suspend fun updateTransaction(transaction: TransactionEntity) = dao.update(transaction)

    suspend fun deleteTransaction(transaction: TransactionEntity) = dao.delete(transaction)

    suspend fun deleteTransactionById(id: Long) = dao.deleteById(id)

    suspend fun clearAllTransactions() = dao.deleteAll()
}
