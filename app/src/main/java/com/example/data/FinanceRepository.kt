package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FinanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Akun aktif berubah. Silakan muat ulang.")
        }
        return uid
    }

    private fun userRef(uid: String): DocumentReference =
        db.collection("users").document(uid)

    fun observeSettings(userId: String): Flow<FinanceSettings?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userRef(uid).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            FinanceSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.GET, path)
                    throw error
                }
        )
    }

    data class SettingsMetaEvent(
        val isFromCache: Boolean,
        val hasPendingWrites: Boolean,
        val updatedAtMillis: Long?
    )

    fun observeSyncMetadata(userId: String): Flow<SettingsMetaEvent> = flow {
        val uid = requireUserId(userId)
        emitAll(
            userRef(uid).snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    val ts = snapshot.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    SettingsMetaEvent(
                        isFromCache = snapshot.metadata.isFromCache,
                        hasPendingWrites = snapshot.metadata.hasPendingWrites(),
                        updatedAtMillis = ts?.toDate()?.time
                    )
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                }
        )
    }

    suspend fun syncNow(userId: String): Result<Unit> = runFirestoreWrite(
        userId = userId,
        op = OperationType.GET,
        path = "users/$userId"
    ) { uid ->
        runCatching { db.enableNetwork().await() }
        db.waitForPendingWrites().await()
        // Force server pull to confirm latest cloud state across all devices
        userRef(uid).get(Source.SERVER).await()
    }

    suspend fun enableNetworkSafely() {
        runCatching { db.enableNetwork().await() }
        runCatching { db.waitForPendingWrites().await() }
    }

    fun observeTransactions(userId: String): Flow<List<FinanceTransaction>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/transactions"
        emitAll(
            userRef(uid).collection("transactions").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FinanceTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.tanggal }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeBudgets(userId: String): Flow<List<BudgetTarget>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/budgets"
        emitAll(
            userRef(uid).collection("budgets").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BudgetTarget::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeGoals(userId: String): Flow<List<SavingsGoal>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/goals"
        emitAll(
            userRef(uid).collection("goals").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavingsGoal::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeArchives(userId: String): Flow<List<FinanceArchive>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/archives"
        emitAll(
            userRef(uid).collection("archives").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FinanceArchive::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(
        uid: String,
        error: Throwable,
        op: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: error
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun ensureSeeded(userId: String): Result<Unit> = runFirestoreWrite(
        userId = userId,
        op = OperationType.WRITE,
        path = "users/$userId"
    ) { uid ->
        // Check server first so a second device signing in never overwrites cloud data from empty cache
        val settingsSnap = try {
            userRef(uid).get(Source.SERVER).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                return@runFirestoreWrite
            }
            throw e
        }
        if (settingsSnap.exists()) return@runFirestoreWrite

        val ops = mutableListOf<(WriteBatch) -> Unit>()
        ops.add { batch ->
            batch.set(
                userRef(uid),
                mapOf(
                    "userId" to uid,
                    "activeMonth" to FinanceConstants.DEFAULT_ACTIVE_MONTH,
                    "seeded" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        FinanceConstants.DEFAULT_BUDGETS.forEach { (kategori, target) ->
            val slug = FinanceConstants.slugForCategory(kategori)
            val docRef = userRef(uid).collection("budgets").document(slug)
            ops.add { batch ->
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "kategori" to kategori,
                        "target" to target,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        FinanceConstants.DEFAULT_GOALS.forEach { seed ->
            val docRef = userRef(uid).collection("goals").document(seed.id)
            ops.add { batch ->
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "nama" to seed.nama,
                        "keyword" to seed.keyword,
                        "target" to seed.target,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        FinanceConstants.DEFAULT_TRANSACTIONS.forEach { tx ->
            val docRef = userRef(uid).collection("transactions").document(tx.id)
            ops.add { batch ->
                batch.set(docRef, txCreatePayload(uid, tx.tanggal, tx.jenis, tx.kategori, tx.sub, tx.keterangan, tx.metode, tx.nominal))
            }
        }

        commitChunkedBatches(ops)
    }

    suspend fun updateActiveMonth(userId: String, monthLabel: String): Result<Unit> =
        runFirestoreWrite(userId, OperationType.UPDATE, "users/$userId") { uid ->
            require(Regex("^[A-Z][a-z]{2}-\\d{4}$").matches(monthLabel)) {
                "Format bulan tidak valid."
            }
            userRef(uid).update(
                mapOf(
                    "activeMonth" to monthLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun saveCustomization(
        userId: String,
        customLabels: Map<String, String>,
        customTips: List<String>,
        customMethods: List<String>,
        customMonths: List<String>,
        newActiveMonth: String? = null,
        newStartDate: String? = null
    ): Result<Unit> = runFirestoreWrite(userId, OperationType.UPDATE, "users/$userId") { uid ->
        val safeLabels = customLabels.entries
            .take(80)
            .associate { (k, v) -> k.take(64) to v.trim().take(240) }
        val safeTips = customTips.map { it.trim().take(400) }.filter { it.isNotEmpty() }.take(30)
        val safeMethods = customMethods.map { it.trim().take(60) }.filter { it.isNotEmpty() }.take(30)
        val safeMonths = customMonths.map { it.trim().take(60) }.filter { it.isNotEmpty() }.take(36)

        val payload = mutableMapOf<String, Any>(
            "customLabels" to safeLabels,
            "customTips" to safeTips,
            "customMethods" to safeMethods,
            "customMonths" to safeMonths,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!newActiveMonth.isNullOrBlank() && Regex("^[A-Z][a-z]{2}-\\d{4}$").matches(newActiveMonth)) {
            payload["activeMonth"] = newActiveMonth
        }
        if (!newStartDate.isNullOrBlank() && FinanceFormat.isValidDateIso(newStartDate)) {
            payload["startDate"] = newStartDate
        }
        userRef(uid).update(payload).await()
    }

    suspend fun resetCustomization(userId: String): Result<Unit> =
        runFirestoreWrite(userId, OperationType.UPDATE, "users/$userId") { uid ->
            userRef(uid).update(
                mapOf(
                    "customLabels" to FieldValue.delete(),
                    "customTips" to FieldValue.delete(),
                    "customMethods" to FieldValue.delete(),
                    "customMonths" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun saveTransaction(
        userId: String,
        editId: String?,
        tanggal: String,
        jenis: String,
        kategori: String,
        sub: String,
        keterangan: String,
        metode: String,
        nominal: Long
    ): Result<String> = runFirestoreWrite(
        userId = userId,
        op = if (editId == null) OperationType.CREATE else OperationType.UPDATE,
        path = if (editId == null) "users/$userId/transactions" else "users/$userId/transactions/$editId"
    ) { uid ->
        require(FinanceFormat.isValidDateIso(tanggal)) { "Tanggal harus berformat YYYY-MM-DD." }
        require(jenis in FinanceConstants.JENIS_LIST) { "Jenis arus kas tidak valid." }
        val cleanKat = kategori.trim().take(100)
        val cleanSub = sub.trim().take(100)
        val cleanKet = keterangan.trim().take(200)
        val cleanMetode = metode.trim().take(60)
        require(cleanKat.isNotEmpty() && cleanSub.isNotEmpty() && cleanKet.isNotEmpty() && cleanMetode.isNotEmpty()) {
            "Mohon lengkapi semua kolom transaksi."
        }
        val safeNominal = nominal.coerceIn(0L, 100_000_000_000L)

        val col = userRef(uid).collection("transactions")
        if (editId.isNullOrBlank()) {
            val newRef = col.document()
            newRef.set(txCreatePayload(uid, tanggal, jenis, cleanKat, cleanSub, cleanKet, cleanMetode, safeNominal)).await()
            val bulan = FinanceFormat.getBulanLabel(tanggal)
            if (bulan.isNotEmpty()) {
                userRef(uid).update(
                    mapOf("activeMonth" to bulan, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } else {
                touchUserUpdatedAt(uid)
            }
            newRef.id
        } else {
            col.document(editId).update(
                mapOf(
                    "tanggal" to tanggal,
                    "jenis" to jenis,
                    "kategori" to cleanKat,
                    "sub" to cleanSub,
                    "keterangan" to cleanKet,
                    "metode" to cleanMetode,
                    "nominal" to safeNominal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            touchUserUpdatedAt(uid)
            editId
        }
    }

    suspend fun deleteTransaction(userId: String, txId: String): Result<Unit> =
        runFirestoreWrite(userId, OperationType.DELETE, "users/$userId/transactions/$txId") { uid ->
            require(txId.isNotBlank()) { "ID transaksi kosong." }
            userRef(uid).collection("transactions").document(txId).delete().await()
            touchUserUpdatedAt(uid)
        }

    suspend fun updateBudget(userId: String, kategori: String, target: Long): Result<Unit> {
        val slug = FinanceConstants.slugForCategory(kategori)
        return runFirestoreWrite(userId, OperationType.WRITE, "users/$userId/budgets/$slug") { uid ->
            val cleanKat = kategori.trim().take(100)
            require(cleanKat.isNotEmpty()) { "Kategori tidak boleh kosong." }
            val safeTarget = target.coerceIn(0L, 100_000_000_000L)
            val docRef = userRef(uid).collection("budgets").document(slug)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "kategori" to cleanKat,
                        "target" to safeTarget,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "kategori" to cleanKat,
                        "target" to safeTarget,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            touchUserUpdatedAt(uid)
        }
    }

    suspend fun saveGoal(
        userId: String,
        editId: String?,
        nama: String,
        keyword: String,
        target: Long
    ): Result<Unit> = runFirestoreWrite(
        userId = userId,
        op = if (editId == null) OperationType.CREATE else OperationType.UPDATE,
        path = if (editId == null) "users/$userId/goals" else "users/$userId/goals/$editId"
    ) { uid ->
        val cleanNama = nama.trim().take(120)
        val cleanKw = keyword.trim().take(80)
        require(cleanNama.isNotEmpty() && cleanKw.isNotEmpty()) { "Nama dan kata kunci wajib diisi." }
        val safeTarget = target.coerceIn(1_000L, 100_000_000_000L)
        val col = userRef(uid).collection("goals")
        if (editId.isNullOrBlank()) {
            col.document().set(
                mapOf(
                    "userId" to uid,
                    "nama" to cleanNama,
                    "keyword" to cleanKw,
                    "target" to safeTarget,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            col.document(editId).update(
                mapOf(
                    "nama" to cleanNama,
                    "keyword" to cleanKw,
                    "target" to safeTarget,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        touchUserUpdatedAt(uid)
    }

    suspend fun deleteGoal(userId: String, goalId: String): Result<Unit> =
        runFirestoreWrite(userId, OperationType.DELETE, "users/$userId/goals/$goalId") { uid ->
            require(goalId.isNotBlank()) { "ID target kosong." }
            userRef(uid).collection("goals").document(goalId).delete().await()
            touchUserUpdatedAt(uid)
        }

    suspend fun freshStart(
        userId: String,
        startDate: String,
        keepBudgets: Boolean,
        keepGoals: Boolean
    ): Result<Unit> = runFirestoreWrite(userId, OperationType.WRITE, "users/$userId") { uid ->
        require(FinanceFormat.isValidDateIso(startDate)) { "Tanggal mulai tidak valid." }
        val newMonth = FinanceFormat.getBulanLabel(startDate).ifBlank { FinanceConstants.DEFAULT_ACTIVE_MONTH }

        val ops = mutableListOf<(WriteBatch) -> Unit>()
        val txDocs = userRef(uid).collection("transactions").get().await().documents
        txDocs.forEach { doc -> ops.add { batch -> batch.delete(doc.reference) } }

        if (!keepBudgets) {
            val budgetDocs = userRef(uid).collection("budgets").get().await().documents
            budgetDocs.forEach { doc ->
                ops.add { batch ->
                    batch.update(
                        doc.reference,
                        mapOf("target" to 0L, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            }
        }

        if (!keepGoals) {
            val goalDocs = userRef(uid).collection("goals").get().await().documents
            goalDocs.forEach { doc -> ops.add { batch -> batch.delete(doc.reference) } }
        }

        ops.add { batch ->
            batch.update(
                userRef(uid),
                mapOf(
                    "activeMonth" to newMonth,
                    "startDate" to startDate,
                    "seeded" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        commitChunkedBatches(ops)
    }

    suspend fun resetToExcelDefaults(userId: String): Result<Unit> =
        runFirestoreWrite(userId, OperationType.WRITE, "users/$userId") { uid ->
            val ops = mutableListOf<(WriteBatch) -> Unit>()
            val existingTx = userRef(uid).collection("transactions").get().await().documents
            val existingGoals = userRef(uid).collection("goals").get().await().documents
            val existingBudgets = userRef(uid).collection("budgets").get().await().documents

            existingTx.forEach { doc -> ops.add { batch -> batch.delete(doc.reference) } }
            existingGoals.forEach { doc -> ops.add { batch -> batch.delete(doc.reference) } }
            existingBudgets.forEach { doc -> ops.add { batch -> batch.delete(doc.reference) } }

            FinanceConstants.DEFAULT_BUDGETS.forEach { (kategori, target) ->
                val slug = FinanceConstants.slugForCategory(kategori)
                val ref = userRef(uid).collection("budgets").document(slug)
                ops.add { batch ->
                    batch.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "kategori" to kategori,
                            "target" to target,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            FinanceConstants.DEFAULT_GOALS.forEach { g ->
                val ref = userRef(uid).collection("goals").document(g.id)
                ops.add { batch ->
                    batch.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "nama" to g.nama,
                            "keyword" to g.keyword,
                            "target" to g.target,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            FinanceConstants.DEFAULT_TRANSACTIONS.forEach { tx ->
                val ref = userRef(uid).collection("transactions").document(tx.id)
                ops.add { batch ->
                    batch.set(
                        ref,
                        txCreatePayload(uid, tx.tanggal, tx.jenis, tx.kategori, tx.sub, tx.keterangan, tx.metode, tx.nominal)
                    )
                }
            }

            ops.add { batch ->
                batch.update(
                    userRef(uid),
                    mapOf(
                        "activeMonth" to FinanceConstants.DEFAULT_ACTIVE_MONTH,
                        "startDate" to FieldValue.delete(),
                        "seeded" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            commitChunkedBatches(ops)
        }

    suspend fun saveArchive(
        userId: String,
        existingArchiveId: String?,
        name: String,
        activeMonth: String,
        startDate: String?,
        transactions: List<FinanceTransaction>,
        budgets: Map<String, Long>,
        goals: List<SavingsGoal>
    ): Result<Unit> = runFirestoreWrite(
        userId = userId,
        op = if (existingArchiveId == null) OperationType.CREATE else OperationType.UPDATE,
        path = "users/$userId/archives/${existingArchiveId ?: "new"}"
    ) { uid ->
        val cleanName = name.trim().take(120)
        require(cleanName.isNotEmpty()) { "Nama arsip wajib diisi." }
        val safeMonth = activeMonth.takeIf { Regex("^[A-Z][a-z]{2}-\\d{4}$").matches(it) }
            ?: FinanceConstants.DEFAULT_ACTIVE_MONTH

        val archiveRef = if (existingArchiveId.isNullOrBlank()) {
            userRef(uid).collection("archives").document()
        } else {
            userRef(uid).collection("archives").document(existingArchiveId)
        }

        val slugBudgets = budgets.entries.associate { (kategori, value) ->
            FinanceConstants.slugForCategory(kategori) to value.coerceIn(0L, 100_000_000_000L)
        }
        val totInc = transactions.filter { it.jenis == FinanceConstants.JENIS_PEMASUKAN }.sumOf { it.nominal }
        val totOut = transactions.filter { it.jenis == FinanceConstants.JENIS_PENGELUARAN }.sumOf { it.nominal }
        val totSav = transactions.filter { it.jenis == FinanceConstants.JENIS_INVESTASI }.sumOf { it.nominal }

        val ops = mutableListOf<(WriteBatch) -> Unit>()

        if (!existingArchiveId.isNullOrBlank()) {
            val oldTx = archiveRef.collection("transactions").get().await().documents
            val oldGoals = archiveRef.collection("goals").get().await().documents
            oldTx.forEach { doc -> ops.add { b -> b.delete(doc.reference) } }
            oldGoals.forEach { doc -> ops.add { b -> b.delete(doc.reference) } }

            val updatePayload = mutableMapOf<String, Any>(
                "name" to cleanName,
                "activeMonth" to safeMonth,
                "transactionCount" to transactions.size.toLong(),
                "goalCount" to goals.size.toLong(),
                "totalPemasukan" to totInc,
                "totalPengeluaran" to totOut,
                "totalTabungan" to totSav,
                "budgets" to slugBudgets,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!startDate.isNullOrBlank() && FinanceFormat.isValidDateIso(startDate)) {
                updatePayload["startDate"] = startDate
            } else {
                updatePayload["startDate"] = FieldValue.delete()
            }
            ops.add { b -> b.update(archiveRef, updatePayload) }
        } else {
            val createPayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "name" to cleanName,
                "activeMonth" to safeMonth,
                "startDate" to startDate?.takeIf { FinanceFormat.isValidDateIso(it) },
                "transactionCount" to transactions.size.toLong(),
                "goalCount" to goals.size.toLong(),
                "totalPemasukan" to totInc,
                "totalPengeluaran" to totOut,
                "totalTabungan" to totSav,
                "budgets" to slugBudgets,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            @Suppress("UNCHECKED_CAST")
            ops.add { b -> b.set(archiveRef, createPayload as Map<String, Any>) }
        }

        transactions.forEachIndexed { idx, tx ->
            val docId = tx.id.takeIf { it.isNotBlank() && Regex("^[a-zA-Z0-9_\\-]+$").matches(it) }
                ?: "tx_$idx"
            val ref = archiveRef.collection("transactions").document(docId)
            ops.add { b ->
                b.set(ref, txCreatePayload(uid, tx.tanggal, tx.jenis, tx.kategori, tx.sub, tx.keterangan, tx.metode, tx.nominal))
            }
        }

        goals.forEachIndexed { idx, g ->
            val docId = g.id.takeIf { it.isNotBlank() && Regex("^[a-zA-Z0-9_\\-]+$").matches(it) }
                ?: "g_$idx"
            val ref = archiveRef.collection("goals").document(docId)
            ops.add { b ->
                b.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "nama" to g.nama.take(120),
                        "keyword" to g.keyword.take(80),
                        "target" to g.target.coerceIn(1_000L, 100_000_000_000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        commitChunkedBatches(ops)
        touchUserUpdatedAt(uid)
    }

    suspend fun loadArchive(userId: String, archiveId: String): Result<String> =
        runFirestoreWrite(userId, OperationType.WRITE, "users/$userId/archives/$archiveId") { uid ->
            val archiveRef = userRef(uid).collection("archives").document(archiveId)
            val arcSnap = archiveRef.get().await()
            val arc = arcSnap.toObject(FinanceArchive::class.java)
                ?: throw IllegalStateException("Arsip tidak ditemukan.")

            val arcTxDocs = archiveRef.collection("transactions").get().await().toObjects(FinanceTransaction::class.java)
            val arcGoalDocs = archiveRef.collection("goals").get().await().toObjects(SavingsGoal::class.java)

            val liveTxDocs = userRef(uid).collection("transactions").get().await().documents
            val liveGoalDocs = userRef(uid).collection("goals").get().await().documents
            val liveBudgetDocs = userRef(uid).collection("budgets").get().await().documents

            val ops = mutableListOf<(WriteBatch) -> Unit>()
            liveTxDocs.forEach { d -> ops.add { b -> b.delete(d.reference) } }
            liveGoalDocs.forEach { d -> ops.add { b -> b.delete(d.reference) } }
            liveBudgetDocs.forEach { d -> ops.add { b -> b.delete(d.reference) } }

            val rawBudgets = arcSnap.get("budgets") as? Map<*, *>
            val budgetsToRestore = if (!rawBudgets.isNullOrEmpty()) {
                rawBudgets.entries.mapNotNull { (k, v) ->
                    val slug = k as? String ?: return@mapNotNull null
                    val catName = FinanceConstants.SLUG_TO_CATEGORY[slug] ?: return@mapNotNull null
                    val amount = (v as? Number)?.toLong() ?: 0L
                    slug to (catName to amount)
                }
            } else {
                FinanceConstants.DEFAULT_BUDGETS.map { (cat, amt) ->
                    FinanceConstants.slugForCategory(cat) to (cat to amt)
                }
            }

            budgetsToRestore.forEach { (slug, pair) ->
                val ref = userRef(uid).collection("budgets").document(slug)
                ops.add { b ->
                    b.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "kategori" to pair.first,
                            "target" to pair.second.coerceIn(0L, 100_000_000_000L),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            arcTxDocs.forEachIndexed { idx, tx ->
                val docId = tx.id.takeIf { it.isNotBlank() && Regex("^[a-zA-Z0-9_\\-]+$").matches(it) }
                    ?: "tx_$idx"
                val ref = userRef(uid).collection("transactions").document(docId)
                ops.add { b ->
                    b.set(ref, txCreatePayload(uid, tx.tanggal, tx.jenis, tx.kategori, tx.sub, tx.keterangan, tx.metode, tx.nominal))
                }
            }

            arcGoalDocs.forEachIndexed { idx, g ->
                val docId = g.id.takeIf { it.isNotBlank() && Regex("^[a-zA-Z0-9_\\-]+$").matches(it) }
                    ?: "g_$idx"
                val ref = userRef(uid).collection("goals").document(docId)
                ops.add { b ->
                    b.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "nama" to g.nama.take(120),
                            "keyword" to g.keyword.take(80),
                            "target" to g.target.coerceIn(1_000L, 100_000_000_000L),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            val settingsUpdate = mutableMapOf<String, Any>(
                "activeMonth" to arc.activeMonth,
                "seeded" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!arc.startDate.isNullOrBlank() && FinanceFormat.isValidDateIso(arc.startDate)) {
                settingsUpdate["startDate"] = arc.startDate
            } else {
                settingsUpdate["startDate"] = FieldValue.delete()
            }
            ops.add { b -> b.update(userRef(uid), settingsUpdate) }

            commitChunkedBatches(ops)
            arc.name
        }

    suspend fun deleteArchive(userId: String, archiveId: String): Result<Unit> =
        runFirestoreWrite(userId, OperationType.DELETE, "users/$userId/archives/$archiveId") { uid ->
            val archiveRef = userRef(uid).collection("archives").document(archiveId)
            val txDocs = archiveRef.collection("transactions").get().await().documents
            val goalDocs = archiveRef.collection("goals").get().await().documents
            val ops = mutableListOf<(WriteBatch) -> Unit>()
            txDocs.forEach { d -> ops.add { b -> b.delete(d.reference) } }
            goalDocs.forEach { d -> ops.add { b -> b.delete(d.reference) } }
            ops.add { b -> b.delete(archiveRef) }
            commitChunkedBatches(ops)
            touchUserUpdatedAt(uid)
        }

    suspend fun replaceAllFromBackup(
        userId: String,
        backup: FinanceBackupPayload
    ): Result<Unit> = runFirestoreWrite(userId, OperationType.WRITE, "users/$userId") { uid ->
        val ops = mutableListOf<(WriteBatch) -> Unit>()
        userRef(uid).collection("transactions").get().await().documents.forEach { d -> ops.add { b -> b.delete(d.reference) } }
        userRef(uid).collection("goals").get().await().documents.forEach { d -> ops.add { b -> b.delete(d.reference) } }
        userRef(uid).collection("budgets").get().await().documents.forEach { d -> ops.add { b -> b.delete(d.reference) } }

        backup.budgets.forEach { (kategori, target) ->
            val slug = FinanceConstants.slugForCategory(kategori)
            val ref = userRef(uid).collection("budgets").document(slug)
            ops.add { b ->
                b.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "kategori" to kategori.take(100),
                        "target" to target.coerceIn(0L, 100_000_000_000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        backup.goals.forEachIndexed { idx, g ->
            val docId = g.id.takeIf { it.isNotBlank() && Regex("^[a-zA-Z0-9_\\-]+$").matches(it) }
                ?: "g_$idx"
            val ref = userRef(uid).collection("goals").document(docId)
            ops.add { b ->
                b.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "nama" to g.nama.take(120).ifBlank { "Target $idx" },
                        "keyword" to g.keyword.take(80).ifBlank { "Tabungan" },
                        "target" to g.target.coerceIn(1_000L, 100_000_000_000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        backup.transactions.forEachIndexed { idx, tx ->
            if (!FinanceFormat.isValidDateIso(tx.tanggal)) return@forEachIndexed
            val docId = tx.id.takeIf { it.isNotBlank() && Regex("^[a-zA-Z0-9_\\-]+$").matches(it) }
                ?: "tx_$idx"
            val ref = userRef(uid).collection("transactions").document(docId)
            val safeJenis = tx.jenis.takeIf { it in FinanceConstants.JENIS_LIST }
                ?: FinanceConstants.JENIS_PENGELUARAN
            ops.add { b ->
                b.set(
                    ref,
                    txCreatePayload(
                        uid,
                        tx.tanggal,
                        safeJenis,
                        tx.kategori.take(100).ifBlank { "Kebutuhan Pokok" },
                        tx.sub.take(100).ifBlank { "Makan & Minum Harian" },
                        tx.keterangan.take(200).ifBlank { "Transaksi" },
                        tx.metode.take(60).ifBlank { FinanceConstants.METODE_BAYAR[1] },
                        tx.nominal.coerceIn(0L, 100_000_000_000L)
                    )
                )
            }
        }

        val safeMonth = backup.activeMonth.takeIf { Regex("^[A-Z][a-z]{2}-\\d{4}$").matches(it) }
            ?: FinanceConstants.DEFAULT_ACTIVE_MONTH
        val settingsUpdate = mutableMapOf<String, Any>(
            "activeMonth" to safeMonth,
            "seeded" to true,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!backup.startDate.isNullOrBlank() && FinanceFormat.isValidDateIso(backup.startDate)) {
            settingsUpdate["startDate"] = backup.startDate
        } else {
            settingsUpdate["startDate"] = FieldValue.delete()
        }
        ops.add { b -> b.update(userRef(uid), settingsUpdate) }

        commitChunkedBatches(ops)
    }

    private fun txCreatePayload(
        uid: String,
        tanggal: String,
        jenis: String,
        kategori: String,
        sub: String,
        keterangan: String,
        metode: String,
        nominal: Long
    ): Map<String, Any> = mapOf(
        "userId" to uid,
        "tanggal" to tanggal,
        "jenis" to jenis,
        "kategori" to kategori,
        "sub" to sub,
        "keterangan" to keterangan,
        "metode" to metode,
        "nominal" to nominal,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private suspend fun touchUserUpdatedAt(uid: String) {
        runCatching {
            userRef(uid).update("updatedAt", FieldValue.serverTimestamp()).await()
        }
    }

    private suspend fun commitChunkedBatches(operations: List<(WriteBatch) -> Unit>) {
        operations.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { applyOp -> applyOp(batch) }
            batch.commit().await()
        }
    }

    private suspend fun <T> runFirestoreWrite(
        userId: String,
        op: OperationType,
        path: String,
        block: suspend (uid: String) -> T
    ): Result<T> {
        return try {
            val uid = requireUserId(userId)
            Result.success(block(uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }
}
