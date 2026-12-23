package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.BillItemEntity
import com.example.data.local.SavingsAccountEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentPreference
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.domain.BalanceCalculator
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.atomic.AtomicLong

sealed interface CloudStreamResult<out T> {
    data class Success<T>(val data: T) : CloudStreamResult<T>
    data class Error(val message: String) : CloudStreamResult<Nothing>
}

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth = Firebase.auth
    private val idCounter = AtomicLong(
        ((System.currentTimeMillis() - 1_700_000_000_000L).coerceAtLeast(1L)) * 1000L,
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan akun Google terlebih dahulu.")
    }

    private fun nextLocalId(): Long = idCounter.incrementAndGet()

    private fun userRoot(uid: String) = db.collection("users").document(uid)
    private fun settingsDoc(uid: String) = userRoot(uid).collection("profile").document("settings")
    private fun transactionsCol(uid: String) = userRoot(uid).collection("transactions")
    private fun accountsCol(uid: String) = userRoot(uid).collection("savingsAccounts")
    private fun billsCol(uid: String) = userRoot(uid).collection("billItems")

    private fun txDocId(localId: Long) = "tx_$localId"
    private fun accDocId(localId: Long) = "acc_$localId"
    private fun billDocId(localId: Long) = "bill_$localId"

    private fun sanitize(value: String, maxLen: Int): String = value.trim().take(maxLen)

    private fun clampAmount(value: Long, minVal: Long = 1L): Long =
        value.coerceIn(minVal, 999_999_999_999L)

    fun observeTransactions(uid: String): Flow<CloudStreamResult<List<TransactionEntity>>> = flow {
        val path = "users/$uid/transactions"
        emitAll(
            transactionsCol(uid)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .snapshots()
                .map<_, CloudStreamResult<List<TransactionEntity>>> { snapshot ->
                    val items = snapshot.toObjects(
                        FirestoreTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { it.toEntity() }
                    CloudStreamResult.Success(items)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    emit(
                        CloudStreamResult.Error(
                            (firestoreError ?: error).localizedMessage
                                ?: "Gagal memuat transaksi dari cloud.",
                        ),
                    )
                },
        )
    }

    fun observeSavingsAccounts(uid: String): Flow<CloudStreamResult<List<SavingsAccountEntity>>> = flow {
        val path = "users/$uid/savingsAccounts"
        emitAll(
            accountsCol(uid)
                .orderBy("updatedAtMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map<_, CloudStreamResult<List<SavingsAccountEntity>>> { snapshot ->
                    val items = snapshot.toObjects(
                        FirestoreSavingsAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { it.toEntity() }
                    CloudStreamResult.Success(items)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    emit(
                        CloudStreamResult.Error(
                            (firestoreError ?: error).localizedMessage
                                ?: "Gagal memuat rekening dari cloud.",
                        ),
                    )
                },
        )
    }

    fun observeBillItems(uid: String): Flow<CloudStreamResult<List<BillItemEntity>>> = flow {
        val path = "users/$uid/billItems"
        emitAll(
            billsCol(uid)
                .snapshots()
                .map<_, CloudStreamResult<List<BillItemEntity>>> { snapshot ->
                    val items = snapshot.toObjects(
                        FirestoreBillItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { it.toEntity() }
                        .sortedWith(compareBy<BillItemEntity> { it.isPaid }.thenBy { it.dueDayOfMonth })
                    CloudStreamResult.Success(items)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    emit(
                        CloudStreamResult.Error(
                            (firestoreError ?: error).localizedMessage
                                ?: "Gagal memuat tagihan dari cloud.",
                        ),
                    )
                },
        )
    }

    fun observeUserSettings(uid: String): Flow<CloudStreamResult<FirestoreUserSettings?>> = flow {
        val path = "users/$uid/profile/settings"
        emitAll(
            settingsDoc(uid)
                .snapshots()
                .map<_, CloudStreamResult<FirestoreUserSettings?>> { snapshot ->
                    val data = if (snapshot.exists()) {
                        snapshot.toObject(
                            FirestoreUserSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                    CloudStreamResult.Success(data)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    emit(
                        CloudStreamResult.Error(
                            (firestoreError ?: error).localizedMessage
                                ?: "Gagal memuat pengaturan akun dari cloud.",
                        ),
                    )
                },
        )
    }

    suspend fun ensureUserSettingsInitialized(
        displayName: String?,
        email: String?,
        initialBudget: Long? = null,
        initialThemeMode: ThemeMode? = null,
        initialPaymentPreference: PaymentPreference? = null,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/profile/settings"
        return try {
            val docRef = settingsDoc(uid)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val safeEmail = sanitize(email.orEmpty().ifBlank { "pengguna@alurna.id" }, 120)
                val safeName = sanitize(
                    displayName.orEmpty().ifBlank { safeEmail.substringBefore("@").ifBlank { "Pengguna Alurna" } },
                    80,
                )
                if (!snap.exists()) {
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "userName" to safeName,
                            "userEmail" to safeEmail,
                            "monthlyBudget" to (initialBudget ?: 5_000_000L).coerceIn(0L, 999_999_999_999L),
                            "themeMode" to (initialThemeMode ?: ThemeMode.LIGHT).name,
                            "paymentPreference" to (initialPaymentPreference ?: PaymentPreference.AUTO).name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else if (safeEmail.isNotBlank() && snap.getString("userEmail") != safeEmail) {
                    tx.update(
                        docRef,
                        mapOf(
                            "userEmail" to safeEmail,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserSettings(
        userName: String? = null,
        userEmail: String? = null,
        monthlyBudget: Long? = null,
        themeMode: ThemeMode? = null,
        paymentPreference: PaymentPreference? = null,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/profile/settings"
        return try {
            val docRef = settingsDoc(uid)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) {
                    val fallbackEmail = sanitize(
                        (userEmail ?: auth.currentUser?.email).orEmpty().ifBlank { "pengguna@alurna.id" },
                        120,
                    )
                    val fallbackName = sanitize(
                        (userName ?: auth.currentUser?.displayName).orEmpty()
                            .ifBlank { fallbackEmail.substringBefore("@").ifBlank { "Pengguna Alurna" } },
                        80,
                    )
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "userName" to fallbackName,
                            "userEmail" to fallbackEmail,
                            "monthlyBudget" to (monthlyBudget ?: 5_000_000L).coerceIn(0L, 999_999_999_999L),
                            "themeMode" to (themeMode ?: ThemeMode.LIGHT).name,
                            "paymentPreference" to (paymentPreference ?: PaymentPreference.AUTO).name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else {
                    val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                    userName?.let { updates["userName"] = sanitize(it.ifBlank { "Pengguna Alurna" }, 80) }
                    userEmail?.let { updates["userEmail"] = sanitize(it.ifBlank { "pengguna@alurna.id" }, 120) }
                    monthlyBudget?.let { updates["monthlyBudget"] = it.coerceIn(0L, 999_999_999_999L) }
                    themeMode?.let { updates["themeMode"] = it.name }
                    paymentPreference?.let { updates["paymentPreference"] = it.name }
                    tx.update(docRef, updates)
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveTransaction(transaction: TransactionEntity): Result<Long> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val localId = if (transaction.id > 0L) transaction.id else nextLocalId()
        val path = "users/$uid/transactions/${txDocId(localId)}"
        val safeAmount = clampAmount(transaction.amount, minVal = 1L)
        val safeTitle = sanitize(transaction.title.ifBlank { transaction.category.label }, 120)
        val safeNote = sanitize(transaction.note, 500)
        val safeTimestamp = transaction.timestamp.coerceAtLeast(1L)
        val newAccountId = transaction.savingsAccountId?.takeIf { it > 0L }

        return try {
            val txRef = transactionsCol(uid).document(txDocId(localId))
            val now = System.currentTimeMillis()
            db.runTransaction { tr ->
                val existingSnap = tr.get(txRef)
                val oldAccountId = if (existingSnap.exists()) {
                    (existingSnap.get("savingsAccountId") as? Number)?.toLong()?.takeIf { it > 0L }
                } else {
                    null
                }
                val oldAmount = if (existingSnap.exists()) {
                    (existingSnap.get("amount") as? Number)?.toLong() ?: 0L
                } else {
                    0L
                }
                val oldType = if (existingSnap.exists()) {
                    TransactionType.entries.firstOrNull { it.name == existingSnap.getString("type") }
                        ?: TransactionType.EXPENSE
                } else {
                    TransactionType.EXPENSE
                }

                // Read any involved accounts BEFORE writing (Firestore transaction requirement)
                val accountIds = listOfNotNull(oldAccountId, newAccountId).distinct()
                val accountSnaps = accountIds.associateWith { accId ->
                    tr.get(accountsCol(uid).document(accDocId(accId)))
                }

                val deltas = mutableMapOf<Long, Long>()
                if (existingSnap.exists() && oldAccountId != null) {
                    val revert = BalanceCalculator.revertDelta(oldAmount, oldType)
                    deltas[oldAccountId] = (deltas[oldAccountId] ?: 0L) + revert
                }
                if (newAccountId != null) {
                    val apply = BalanceCalculator.signedDelta(safeAmount, transaction.type)
                    deltas[newAccountId] = (deltas[newAccountId] ?: 0L) + apply
                }

                if (existingSnap.exists()) {
                    val updates = mutableMapOf<String, Any>(
                        "title" to safeTitle,
                        "amount" to safeAmount,
                        "type" to transaction.type.name,
                        "category" to transaction.category.name,
                        "paymentMethod" to transaction.paymentMethod.name,
                        "timestamp" to safeTimestamp,
                        "note" to safeNote,
                        "autoCategorized" to transaction.isAutoCategorized,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    if (newAccountId != null) {
                        updates["savingsAccountId"] = newAccountId
                    } else if (existingSnap.contains("savingsAccountId")) {
                        updates["savingsAccountId"] = FieldValue.delete()
                    }
                    tr.update(txRef, updates)
                } else {
                    val createMap = mutableMapOf<String, Any?>(
                        "localId" to localId,
                        "title" to safeTitle,
                        "amount" to safeAmount,
                        "type" to transaction.type.name,
                        "category" to transaction.category.name,
                        "paymentMethod" to transaction.paymentMethod.name,
                        "timestamp" to safeTimestamp,
                        "note" to safeNote,
                        "autoCategorized" to transaction.isAutoCategorized,
                        "savingsAccountId" to newAccountId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                    tr.set(txRef, createMap)
                }

                deltas.forEach { (accId, delta) ->
                    val accSnap = accountSnaps[accId]
                    if (delta != 0L && accSnap != null && accSnap.exists()) {
                        val currentBalance = (accSnap.get("balance") as? Number)?.toLong() ?: 0L
                        val nextBalance = (currentBalance + delta).coerceIn(-999_999_999_999L, 999_999_999_999L)
                        tr.update(
                            accountsCol(uid).document(accDocId(accId)),
                            mapOf(
                                "balance" to nextBalance,
                                "updatedAtMillis" to now,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                    }
                }
            }.await()
            Result.success(localId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(transaction: TransactionEntity): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/transactions/${txDocId(transaction.id)}"
        return try {
            val txRef = transactionsCol(uid).document(txDocId(transaction.id))
            val now = System.currentTimeMillis()
            db.runTransaction { tr ->
                val snap = tr.get(txRef)
                if (!snap.exists()) return@runTransaction
                val accId = (snap.get("savingsAccountId") as? Number)?.toLong()?.takeIf { it > 0L }
                val amount = (snap.get("amount") as? Number)?.toLong() ?: transaction.amount
                val type = TransactionType.entries.firstOrNull { it.name == snap.getString("type") }
                    ?: transaction.type
                val accSnap = accId?.let { tr.get(accountsCol(uid).document(accDocId(it))) }

                tr.delete(txRef)

                if (accId != null && accSnap != null && accSnap.exists()) {
                    val currentBalance = (accSnap.get("balance") as? Number)?.toLong() ?: 0L
                    val nextBalance = (currentBalance + BalanceCalculator.revertDelta(amount, type))
                        .coerceIn(-999_999_999_999L, 999_999_999_999L)
                    tr.update(
                        accountsCol(uid).document(accDocId(accId)),
                        mapOf(
                            "balance" to nextBalance,
                            "updatedAtMillis" to now,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllTransactions(): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/transactions"
        return try {
            val docs = transactionsCol(uid).get().await().documents
            docs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSavingsAccount(account: SavingsAccountEntity): Result<Long> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val localId = if (account.id > 0L) account.id else nextLocalId()
        val path = "users/$uid/savingsAccounts/${accDocId(localId)}"
        val safeName = sanitize(account.name, 80)
        if (safeName.isEmpty()) return Result.failure(IllegalArgumentException("Nama rekening wajib diisi."))
        val safeNumber = sanitize(account.accountNumber, 80)
        val safeNote = sanitize(account.note, 500)
        val safeBalance = account.balance.coerceIn(-999_999_999_999L, 999_999_999_999L)
        val now = System.currentTimeMillis()

        return try {
            val docRef = accountsCol(uid).document(accDocId(localId))
            db.runTransaction { tr ->
                val snap = tr.get(docRef)
                if (snap.exists()) {
                    tr.update(
                        docRef,
                        mapOf(
                            "name" to safeName,
                            "category" to account.category.name,
                            "accountNumber" to safeNumber,
                            "balance" to safeBalance,
                            "note" to safeNote,
                            "updatedAtMillis" to now,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else {
                    tr.set(
                        docRef,
                        mapOf(
                            "localId" to localId,
                            "name" to safeName,
                            "category" to account.category.name,
                            "accountNumber" to safeNumber,
                            "balance" to safeBalance,
                            "note" to safeNote,
                            "updatedAtMillis" to now,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }.await()
            Result.success(localId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavingsAccount(account: SavingsAccountEntity): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/savingsAccounts/${accDocId(account.id)}"
        return try {
            accountsCol(uid).document(accDocId(account.id)).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun transferBetweenAccounts(
        from: SavingsAccountEntity,
        fromIsCash: Boolean,
        to: SavingsAccountEntity,
        toIsCash: Boolean,
        amount: Long,
        note: String,
    ): Result<Unit> {
        if (amount <= 0L || from.id == to.id) return Result.success(Unit)
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/savingsAccounts"
        val safeAmount = clampAmount(amount, minVal = 1L)
        val safeNote = sanitize(note, 500)
        val now = System.currentTimeMillis()
        val outId = nextLocalId()
        val inId = nextLocalId()

        return try {
            val fromRef = accountsCol(uid).document(accDocId(from.id))
            val toRef = accountsCol(uid).document(accDocId(to.id))
            val outRef = transactionsCol(uid).document(txDocId(outId))
            val inRef = transactionsCol(uid).document(txDocId(inId))

            db.runTransaction { tr ->
                val fromSnap = tr.get(fromRef)
                val toSnap = tr.get(toRef)

                tr.set(
                    outRef,
                    mapOf(
                        "localId" to outId,
                        "title" to sanitize("Transfer ke ${to.name}", 120),
                        "amount" to safeAmount,
                        "type" to TransactionType.EXPENSE.name,
                        "category" to TransactionCategory.LAINNYA_KELUAR.name,
                        "paymentMethod" to if (fromIsCash) PaymentMethod.CASH.name else PaymentMethod.TRANSFER.name,
                        "timestamp" to now,
                        "note" to safeNote,
                        "autoCategorized" to false,
                        "savingsAccountId" to from.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tr.set(
                    inRef,
                    mapOf(
                        "localId" to inId,
                        "title" to sanitize("Transfer dari ${from.name}", 120),
                        "amount" to safeAmount,
                        "type" to TransactionType.INCOME.name,
                        "category" to TransactionCategory.LAINNYA_MASUK.name,
                        "paymentMethod" to if (toIsCash) PaymentMethod.CASH.name else PaymentMethod.TRANSFER.name,
                        "timestamp" to now,
                        "note" to safeNote,
                        "autoCategorized" to false,
                        "savingsAccountId" to to.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )

                if (fromSnap.exists()) {
                    val curFrom = (fromSnap.get("balance") as? Number)?.toLong() ?: 0L
                    tr.update(
                        fromRef,
                        mapOf(
                            "balance" to (curFrom - safeAmount).coerceIn(-999_999_999_999L, 999_999_999_999L),
                            "updatedAtMillis" to now,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                if (toSnap.exists()) {
                    val curTo = (toSnap.get("balance") as? Number)?.toLong() ?: 0L
                    tr.update(
                        toRef,
                        mapOf(
                            "balance" to (curTo + safeAmount).coerceIn(-999_999_999_999L, 999_999_999_999L),
                            "updatedAtMillis" to now,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBillItem(bill: BillItemEntity): Result<Long> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val localId = if (bill.id > 0L) bill.id else nextLocalId()
        val path = "users/$uid/billItems/${billDocId(localId)}"
        val safeTitle = sanitize(bill.title, 120)
        if (safeTitle.isEmpty()) return Result.failure(IllegalArgumentException("Judul tagihan wajib diisi."))
        val safeAmount = clampAmount(bill.amount, minVal = 1L)
        val safeDueDay = bill.dueDayOfMonth.coerceIn(1, 31)
        val safeDueText = sanitize(bill.dueDateText, 60)
        val safeParty = sanitize(bill.counterparty, 100)
        val safeNote = sanitize(bill.note, 500)
        val now = System.currentTimeMillis()

        return try {
            val docRef = billsCol(uid).document(billDocId(localId))
            db.runTransaction { tr ->
                val snap = tr.get(docRef)
                if (snap.exists()) {
                    tr.update(
                        docRef,
                        mapOf(
                            "title" to safeTitle,
                            "kind" to bill.kind.name,
                            "amount" to safeAmount,
                            "dueDayOfMonth" to safeDueDay,
                            "dueDateText" to safeDueText,
                            "counterparty" to safeParty,
                            "paid" to bill.isPaid,
                            "note" to safeNote,
                            "updatedAtMillis" to now,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else {
                    tr.set(
                        docRef,
                        mapOf(
                            "localId" to localId,
                            "title" to safeTitle,
                            "kind" to bill.kind.name,
                            "amount" to safeAmount,
                            "dueDayOfMonth" to safeDueDay,
                            "dueDateText" to safeDueText,
                            "counterparty" to safeParty,
                            "paid" to bill.isPaid,
                            "note" to safeNote,
                            "updatedAtMillis" to now,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }.await()
            Result.success(localId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBillItem(bill: BillItemEntity): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/billItems/${billDocId(bill.id)}"
        return try {
            billsCol(uid).document(billDocId(bill.id)).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Merges all local guest Room records (accounts, transactions with preserved account links,
     * and bills/receivables) into the signed-in user's Firestore account using fresh non-colliding
     * IDs so records created before login are never lost and never overwrite existing cloud items.
     */
    suspend fun mergeLocalGuestData(
        localTransactions: List<TransactionEntity>,
        localAccounts: List<SavingsAccountEntity>,
        localBills: List<BillItemEntity>,
    ): Result<Int> {
        if (localTransactions.isEmpty() && localAccounts.isEmpty() && localBills.isEmpty()) {
            return Result.success(0)
        }
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            val now = System.currentTimeMillis()
            val ops = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
            val accountIdMap = mutableMapOf<Long, Long>()

            localAccounts.forEach { acc ->
                val newId = nextLocalId()
                if (acc.id > 0L) {
                    accountIdMap[acc.id] = newId
                }
                val map = mapOf(
                    "localId" to newId,
                    "name" to sanitize(acc.name.ifBlank { "Rekening" }, 80),
                    "category" to acc.category.name,
                    "accountNumber" to sanitize(acc.accountNumber, 80),
                    "balance" to acc.balance.coerceIn(-999_999_999_999L, 999_999_999_999L),
                    "note" to sanitize(acc.note, 500),
                    "updatedAtMillis" to (if (acc.updatedAt > 0L) acc.updatedAt else now),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ops.add(accountsCol(uid).document(accDocId(newId)) to map)
            }

            localTransactions.forEach { tx ->
                val newId = nextLocalId()
                val remappedAccountId = tx.savingsAccountId?.let { oldId -> accountIdMap[oldId] }
                val map = mutableMapOf<String, Any?>(
                    "localId" to newId,
                    "title" to sanitize(tx.title.ifBlank { tx.category.label }, 120),
                    "amount" to clampAmount(tx.amount, minVal = 1L),
                    "type" to tx.type.name,
                    "category" to tx.category.name,
                    "paymentMethod" to tx.paymentMethod.name,
                    "timestamp" to tx.timestamp.coerceAtLeast(1L),
                    "note" to sanitize(tx.note, 500),
                    "autoCategorized" to tx.isAutoCategorized,
                    "savingsAccountId" to remappedAccountId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                ops.add(transactionsCol(uid).document(txDocId(newId)) to (map as Map<String, Any>))
            }

            localBills.forEach { bill ->
                val newId = nextLocalId()
                val map = mapOf(
                    "localId" to newId,
                    "title" to sanitize(bill.title.ifBlank { "Tagihan" }, 120),
                    "kind" to bill.kind.name,
                    "amount" to clampAmount(bill.amount, minVal = 1L),
                    "dueDayOfMonth" to bill.dueDayOfMonth.coerceIn(1, 31),
                    "dueDateText" to sanitize(bill.dueDateText, 60),
                    "counterparty" to sanitize(bill.counterparty, 100),
                    "paid" to bill.isPaid,
                    "note" to sanitize(bill.note, 500),
                    "updatedAtMillis" to (if (bill.updatedAt > 0L) bill.updatedAt else now),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ops.add(billsCol(uid).document(billDocId(newId)) to map)
            }

            var migrated = 0
            ops.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) -> batch.set(ref, payload) }
                batch.commit().await()
                migrated += chunk.size
            }
            Result.success(migrated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
