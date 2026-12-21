package com.example.data.repository

import com.example.data.local.BillItemDao
import com.example.data.local.BillItemEntity
import com.example.data.local.SavingsAccountDao
import com.example.data.local.SavingsAccountEntity
import kotlinx.coroutines.flow.Flow

class ReportRepository(
    private val savingsDao: SavingsAccountDao,
    private val billDao: BillItemDao,
) {
    val allSavingsAccounts: Flow<List<SavingsAccountEntity>> = savingsDao.getAllAccounts()
    val allBills: Flow<List<BillItemEntity>> = billDao.getAllBills()

    suspend fun saveAccount(account: SavingsAccountEntity) {
        if (account.id > 0L) savingsDao.update(account) else savingsDao.insert(account)
    }

    suspend fun deleteAccount(account: SavingsAccountEntity) {
        savingsDao.delete(account)
    }

    suspend fun saveBill(bill: BillItemEntity) {
        if (bill.id > 0L) billDao.update(bill) else billDao.insert(bill)
    }

    suspend fun deleteBill(bill: BillItemEntity) {
        billDao.delete(bill)
    }
}
