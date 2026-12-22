package com.example.domain

import com.example.data.local.SavingsAccountEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.SavingsCategory
import com.example.data.model.TransactionType

data class BalanceSummary(
    val cashSavings: Long,
    val digitalSavings: Long,
    val totalSavings: Long,
    val cashBalance: Long,
    val transferBalance: Long,
    val totalBalance: Long,
)

object BalanceCalculator {
    /**
     * Signed balance delta applied to a savings account when a transaction is recorded.
     * Income adds (+amount), Expense subtracts (-amount).
     */
    fun signedDelta(amount: Long, type: TransactionType): Long {
        return when (type) {
            TransactionType.INCOME -> amount
            TransactionType.EXPENSE -> -amount
        }
    }

    /**
     * Reverts the effect of an existing transaction on its linked savings account.
     */
    fun revertDelta(amount: Long, type: TransactionType): Long = -signedDelta(amount, type)

    /**
     * Computes account balance preview after applying a new (or edited) transaction.
     */
    fun previewAccountBalance(
        account: SavingsAccountEntity,
        newAmount: Long,
        newType: TransactionType,
        editingTransaction: TransactionEntity?,
    ): Long {
        var projected = account.balance
        if (editingTransaction != null && editingTransaction.savingsAccountId == account.id) {
            projected += revertDelta(editingTransaction.amount, editingTransaction.type)
        }
        projected += signedDelta(newAmount, newType)
        return projected
    }

    /**
     * Aggregates Home balances without double counting transactions that are already applied
     * directly to a SavingsAccountEntity balance.
     */
    fun computeBalances(
        transactions: List<TransactionEntity>,
        savingsAccounts: List<SavingsAccountEntity>,
    ): BalanceSummary {
        var cashSavings = 0L
        var digitalSavings = 0L
        for (acc in savingsAccounts) {
            if (acc.category == SavingsCategory.TUNAI) {
                cashSavings += acc.balance
            } else {
                digitalSavings += acc.balance
            }
        }

        var unlinkedCashNet = 0L
        var unlinkedTransferNet = 0L
        for (tx in transactions) {
            if (tx.savingsAccountId == null) {
                val delta = signedDelta(tx.amount, tx.type)
                if (tx.paymentMethod == PaymentMethod.CASH) {
                    unlinkedCashNet += delta
                } else {
                    unlinkedTransferNet += delta
                }
            }
        }

        val combinedCash = cashSavings + unlinkedCashNet
        val combinedTransfer = digitalSavings + unlinkedTransferNet
        return BalanceSummary(
            cashSavings = cashSavings,
            digitalSavings = digitalSavings,
            totalSavings = cashSavings + digitalSavings,
            cashBalance = combinedCash,
            transferBalance = combinedTransfer,
            totalBalance = combinedCash + combinedTransfer,
        )
    }
}
