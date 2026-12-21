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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: SavingsAccountEntity): Long

    @Update
    suspend fun update(account: SavingsAccountEntity)

    @Delete
    suspend fun delete(account: SavingsAccountEntity)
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
}
