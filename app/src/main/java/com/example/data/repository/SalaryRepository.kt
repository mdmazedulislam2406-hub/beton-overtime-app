package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.MonthConfig
import com.example.data.model.OvertimeEntry
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SalaryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireSignedInUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("ব্যবহারকারী সাইন-ইন করা নেই।")
        check(uid == expectedUserId) { "সাইন-ইন করা অ্যাকাউন্ট পরিবর্তিত হয়েছে।" }
        return uid
    }

    fun observeMonthConfig(userId: String, monthKey: String): Flow<MonthConfig> {
        val docPath = "users/$userId/monthConfigs/$monthKey"
        return db.collection("users")
            .document(userId)
            .collection("monthConfigs")
            .document(monthKey)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    MonthConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: MonthConfig.defaultForMonth(userId, monthKey)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, docPath)
                }
                throw error
            }
    }

    fun observeEntriesForMonth(userId: String, monthKey: String): Flow<List<OvertimeEntry>> {
        val colPath = "users/$userId/overtimeEntries"
        return db.collection("users")
            .document(userId)
            .collection("overtimeEntries")
            .whereEqualTo("monthKey", monthKey)
            .snapshots()
            .map { querySnapshot ->
                querySnapshot.toObjects(
                    OvertimeEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(
                    compareByDescending<OvertimeEntry> { it.date }
                        .thenByDescending { it.createdAt?.seconds ?: 0L }
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, colPath)
                }
                throw error
            }
    }

    suspend fun syncFromServer(userId: String, monthKey: String): Result<Int> {
        val path = "users/$userId/overtimeEntries"
        return try {
            val uid = requireSignedInUserId(userId)
            db.collection("users")
                .document(uid)
                .collection("monthConfigs")
                .document(monthKey)
                .get(com.google.firebase.firestore.Source.SERVER)
                .await()

            val entriesSnapshot = db.collection("users")
                .document(uid)
                .collection("overtimeEntries")
                .whereEqualTo("monthKey", monthKey)
                .get(com.google.firebase.firestore.Source.SERVER)
                .await()

            Result.success(entriesSnapshot.size())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun saveMonthConfig(
        userId: String,
        monthKey: String,
        baseSalary: Long,
        employeeName: String,
        designation: String,
        offDayOfWeek: Int,
        otRate: Long,
        jhukiRate: Long,
        nightRate: Long,
        tiffinRate: Long,
        bonusRate: Long,
        lunchRate: Long,
    ): Result<Unit> {
        val docPath = "users/$userId/monthConfigs/$monthKey"
        return try {
            val uid = requireSignedInUserId(userId)
            require(MONTH_KEY_REGEX.matches(monthKey)) { "মাসের ফরম্যাট সঠিক নয়।" }
            require(baseSalary in 0L..10_000_000L) { "মূল বেতন ০ থেকে ১,০০,০০,০০০ টাকার মধ্যে হতে হবে।" }
            require(offDayOfWeek in 0..7) { "সাপ্তাহিক ছুটি সঠিক নয়।" }
            require(otRate in 0L..100_000L) { "ওভারটাইম রেট সঠিক নয়।" }
            require(jhukiRate in 0L..100_000L) { "ঝুঁকি রেট সঠিক নয়।" }
            require(nightRate in 0L..100_000L) { "নাইট রেট সঠিক নয়।" }
            require(tiffinRate in 0L..100_000L) { "টিফিন রেট সঠিক নয়।" }
            require(bonusRate in 0L..100_000L) { "বোনাস রেট সঠিক নয়।" }
            require(lunchRate in 0L..100_000L) { "লাঞ্চ রেট সঠিক নয়।" }

            val cleanName = employeeName.trim().take(80)
            val cleanDesignation = designation.trim().take(80)

            val docRef = db.collection("users")
                .document(uid)
                .collection("monthConfigs")
                .document(monthKey)

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updatePayload = mutableMapOf<String, Any>(
                    "baseSalary" to baseSalary,
                    "offDayOfWeek" to offDayOfWeek,
                    "otRate" to otRate,
                    "jhukiRate" to jhukiRate,
                    "nightRate" to nightRate,
                    "tiffinRate" to tiffinRate,
                    "bonusRate" to bonusRate,
                    "lunchRate" to lunchRate,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                updatePayload["employeeName"] = cleanName
                updatePayload["designation"] = cleanDesignation
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "monthKey" to monthKey,
                    "baseSalary" to baseSalary,
                    "offDayOfWeek" to offDayOfWeek,
                    "otRate" to otRate,
                    "jhukiRate" to jhukiRate,
                    "nightRate" to nightRate,
                    "tiffinRate" to tiffinRate,
                    "bonusRate" to bonusRate,
                    "lunchRate" to lunchRate,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanName.isNotEmpty()) {
                    createPayload["employeeName"] = cleanName
                }
                if (cleanDesignation.isNotEmpty()) {
                    createPayload["designation"] = cleanDesignation
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveOvertimeEntry(
        userId: String,
        existingEntryId: String?,
        monthKey: String,
        date: String,
        dayName: String,
        otHours: Double,
        otAmount: Long,
        jhukiAmount: Long,
        nightAmount: Long,
        tiffinAmount: Long,
        bonusAmount: Long,
        lunchAmount: Long,
        note: String,
    ): Result<Unit> {
        val basePath = "users/$userId/overtimeEntries"
        var targetPath = basePath
        return try {
            val uid = requireSignedInUserId(userId)
            require(MONTH_KEY_REGEX.matches(monthKey)) { "মাসের ফরম্যাট সঠিক নয়।" }
            require(DATE_REGEX.matches(date)) { "তারিখ সঠিক নয়।" }
            require(dayName.isNotBlank() && dayName.length <= 30) { "বার সঠিক নয়।" }
            require(otHours in 0.0..24.0) { "ওভারটাইম ০ থেকে ২৪ ঘণ্টার মধ্যে হতে হবে।" }
            require(otAmount in 0L..1_000_000L) { "ওভারটাইম টাকা সীমার মধ্যে নয়।" }
            require(jhukiAmount in 0L..100_000L) { "ঝুঁকি ভাতা সঠিক নয়।" }
            require(nightAmount in 0L..100_000L) { "নাইট বিল সঠিক নয়।" }
            require(tiffinAmount in 0L..100_000L) { "টিফিন বিল সঠিক নয়।" }
            require(bonusAmount in 0L..100_000L) { "বোনাস সঠিক নয়।" }
            require(lunchAmount in 0L..100_000L) { "লাঞ্চ বিল সঠিক নয়।" }

            val cleanNote = note.trim().take(200)
            val colRef = db.collection("users").document(uid).collection("overtimeEntries")

            if (existingEntryId.isNullOrBlank()) {
                val docRef = colRef.document()
                targetPath = docRef.path
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "monthKey" to monthKey,
                    "date" to date,
                    "dayName" to dayName.trim(),
                    "otHours" to otHours,
                    "otAmount" to otAmount,
                    "jhukiAmount" to jhukiAmount,
                    "nightAmount" to nightAmount,
                    "tiffinAmount" to tiffinAmount,
                    "bonusAmount" to bonusAmount,
                    "lunchAmount" to lunchAmount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanNote.isNotEmpty()) {
                    payload["note"] = cleanNote
                }
                docRef.set(payload).await()
            } else {
                val docRef = colRef.document(existingEntryId)
                targetPath = docRef.path
                val updatePayload = mapOf<String, Any>(
                    "monthKey" to monthKey,
                    "date" to date,
                    "dayName" to dayName.trim(),
                    "otHours" to otHours,
                    "otAmount" to otAmount,
                    "jhukiAmount" to jhukiAmount,
                    "nightAmount" to nightAmount,
                    "tiffinAmount" to tiffinAmount,
                    "bonusAmount" to bonusAmount,
                    "lunchAmount" to lunchAmount,
                    "note" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (existingEntryId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, targetPath)
            Result.failure(e)
        }
    }

    suspend fun deleteEntry(userId: String, entryId: String): Result<Unit> {
        val docPath = "users/$userId/overtimeEntries/$entryId"
        return try {
            val uid = requireSignedInUserId(userId)
            require(entryId.isNotBlank()) { "এন্ট্রি আইডি পাওয়া যায়নি।" }
            db.collection("users")
                .document(uid)
                .collection("overtimeEntries")
                .document(entryId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAllEntriesForMonth(userId: String, monthKey: String): Result<Unit> {
        val colPath = "users/$userId/overtimeEntries"
        return try {
            val uid = requireSignedInUserId(userId)
            val snapshot = db.collection("users")
                .document(uid)
                .collection("overtimeEntries")
                .whereEqualTo("monthKey", monthKey)
                .get()
                .await()

            val docs = snapshot.documents
            for (chunk in docs.chunked(450)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, colPath)
            Result.failure(e)
        }
    }

    private companion object {
        val MONTH_KEY_REGEX = Regex("^[0-9]{4}-[0-9]{2}$")
        val DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    }
}
