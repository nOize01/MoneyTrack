package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsAccountDao {
    @Query("SELECT * FROM savings_accounts ORDER BY category ASC, updatedAt DESC, id DESC")
    fun getAllAccounts(): Flow<List<SavingsAccountEntity>>

    @Query("SELECT * FROM savings_accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SavingsAccountEntity?

    @Query("UPDATE savings_accounts SET balance = balance + :delta, updatedAt = :updatedAt WHERE id = :id")
    suspend fun adjustBalance(id: Long, delta: Long, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: SavingsAccountEntity): Long

    @Update
    suspend fun update(account: SavingsAccountEntity)

    @Delete
    suspend fun delete(account: SavingsAccountEntity)

    @Query("DELETE FROM savings_accounts")
    suspend fun deleteAll()
}

@Dao
interface BillItemDao {
    @Query("SELECT * FROM bill_items ORDER BY isPaid ASC, dueDayOfMonth ASC, id DESC")
    fun getAllBills(): Flow<List<BillItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bill: BillItemEntity): Long

    @Update
    suspend fun update(bill: BillItemEntity)

    @Delete
    suspend fun delete(bill: BillItemEntity)

    @Query("DELETE FROM bill_items")
    suspend fun deleteAll()
}
