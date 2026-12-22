package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.MoneyTrackDatabase
import com.example.data.local.SavingsAccountDao
import com.example.data.local.TransactionDao
import com.example.data.local.TransactionEntity
import com.example.domain.BalanceCalculator
import kotlinx.coroutines.flow.Flow

class TransactionRepository(
    private val dao: TransactionDao,
    private val savingsDao: SavingsAccountDao,
    private val database: MoneyTrackDatabase,
) {
    val allTransactions: Flow<List<TransactionEntity>> = dao.getAllTransactions()

    suspend fun insertTransaction(transaction: TransactionEntity): Long {
        return database.withTransaction {
            val insertedId = dao.insert(transaction)
            transaction.savingsAccountId?.let { accountId ->
                val delta = BalanceCalculator.signedDelta(transaction.amount, transaction.type)
                savingsDao.adjustBalance(
                    id = accountId,
                    delta = delta,
                    updatedAt = System.currentTimeMillis(),
                )
            }
            insertedId
        }
    }

    suspend fun updateTransaction(transaction: TransactionEntity) {
        database.withTransaction {
            val now = System.currentTimeMillis()
            val previous = dao.getById(transaction.id)
            if (previous != null) {
                previous.savingsAccountId?.let { oldAccountId ->
                    val revert = BalanceCalculator.revertDelta(previous.amount, previous.type)
                    savingsDao.adjustBalance(id = oldAccountId, delta = revert, updatedAt = now)
                }
            }
            dao.update(transaction)
            transaction.savingsAccountId?.let { newAccountId ->
                val delta = BalanceCalculator.signedDelta(transaction.amount, transaction.type)
                savingsDao.adjustBalance(id = newAccountId, delta = delta, updatedAt = now)
            }
        }
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        database.withTransaction {
            val existing = dao.getById(transaction.id) ?: transaction
            dao.delete(existing)
            existing.savingsAccountId?.let { accountId ->
                val revert = BalanceCalculator.revertDelta(existing.amount, existing.type)
                savingsDao.adjustBalance(
                    id = accountId,
                    delta = revert,
                    updatedAt = System.currentTimeMillis(),
                )
            }
        }
    }

    suspend fun deleteTransactionById(id: Long) {
        database.withTransaction {
            val existing = dao.getById(id) ?: return@withTransaction
            dao.deleteById(id)
            existing.savingsAccountId?.let { accountId ->
                val revert = BalanceCalculator.revertDelta(existing.amount, existing.type)
                savingsDao.adjustBalance(
                    id = accountId,
                    delta = revert,
                    updatedAt = System.currentTimeMillis(),
                )
            }
        }
    }

    suspend fun transferBetweenAccounts(
        fromAccountId: Long,
        fromAccountName: String,
        fromIsCash: Boolean,
        toAccountId: Long,
        toAccountName: String,
        toIsCash: Boolean,
        amount: Long,
        note: String,
    ) {
        if (amount <= 0L || fromAccountId == toAccountId) return
        database.withTransaction {
            val now = System.currentTimeMillis()
            val outTx = TransactionEntity(
                title = "Transfer ke $toAccountName",
                amount = amount,
                type = com.example.data.model.TransactionType.EXPENSE,
                category = com.example.data.model.TransactionCategory.LAINNYA_KELUAR,
                paymentMethod = if (fromIsCash) com.example.data.model.PaymentMethod.CASH else com.example.data.model.PaymentMethod.TRANSFER,
                timestamp = now,
                note = note,
                isAutoCategorized = false,
                savingsAccountId = fromAccountId,
            )
            val inTx = TransactionEntity(
                title = "Transfer dari $fromAccountName",
                amount = amount,
                type = com.example.data.model.TransactionType.INCOME,
                category = com.example.data.model.TransactionCategory.LAINNYA_MASUK,
                paymentMethod = if (toIsCash) com.example.data.model.PaymentMethod.CASH else com.example.data.model.PaymentMethod.TRANSFER,
                timestamp = now,
                note = note,
                isAutoCategorized = false,
                savingsAccountId = toAccountId,
            )
            dao.insert(outTx)
            dao.insert(inTx)
            savingsDao.adjustBalance(id = fromAccountId, delta = -amount, updatedAt = now)
            savingsDao.adjustBalance(id = toAccountId, delta = amount, updatedAt = now)
        }
    }

    suspend fun clearAllTransactions() = dao.deleteAll()
}
