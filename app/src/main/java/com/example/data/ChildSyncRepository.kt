package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.Artisan
import com.example.model.ArtisanAssignment
import com.example.model.ArtisanBirthdayEntry
import com.example.model.ArtisanChildSession
import com.example.model.ArtisanLinkCode
import com.example.model.ArtisanPaymentCollection
import com.example.model.ArtisanProgressEvent
import com.example.model.CollectionVerificationStatus
import com.example.model.DispatchReminder
import com.example.model.HtOfficePayment
import com.example.model.HtOfficePaymentUtils
import com.example.model.PaymentMode
import com.example.model.ProgressEventStatus
import com.example.model.Toy
import com.example.model.Validators
import com.example.security.ActivationCodeCrypto
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class ChildSyncRepository(
    context: Context,
    private val auth: FirebaseAuth = Firebase.auth,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )
) {
    private val linkCodesCol = db.collection("link_codes")
    private val sessionsCol = db.collection("artisan_sessions")

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun toysCol(motherUid: String) = userDoc(motherUid).collection("toys")
    private fun artisansCol(motherUid: String) = userDoc(motherUid).collection("artisans")
    private fun artisanBirthdaysCol(motherUid: String) = userDoc(motherUid).collection("artisan_birthdays")
    private fun assignmentsCol(motherUid: String) = userDoc(motherUid).collection("assignments")
    private fun collectionsCol(motherUid: String) = userDoc(motherUid).collection("artisan_collections")
    private fun progressCol(motherUid: String) = userDoc(motherUid).collection("artisan_progress_events")
    private fun dispatchRemindersCol(motherUid: String) = userDoc(motherUid).collection("dispatch_reminders")
    private fun htOfficePaymentsCol(motherUid: String) = userDoc(motherUid).collection("ht_office_payments")

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
        check(uid != null) { "Authentication required before accessing sync operations" }
        return uid
    }

    private fun logSyncError(error: Throwable, operation: String, path: String) {
        Log.e("ChildSyncRepo", "Sync error [$operation] at $path: ${error.localizedMessage}", error)
    }

    private inline fun <reified T> observeQuery(
        path: String,
        query: Query,
        crossinline sortSelector: (List<T>) -> List<T> = { it }
    ): Flow<List<T>> = flow {
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    val list = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                    sortSelector(list)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    logSyncError(firestoreError ?: error, "LIST", path)
                    throw error
                }
        )
    }

    fun observeActiveChildSession(childUid: String): Flow<ArtisanChildSession?> = flow {
        require(childUid.isNotBlank()) { "Authenticated UID required" }
        val path = "artisan_sessions/$childUid"
        emitAll(
            sessionsCol.document(childUid).snapshots(MetadataChanges.INCLUDE)
                .filter { snap -> !(snap.exists() && snap.metadata.hasPendingWrites()) }
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(ArtisanChildSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.takeIf { it.active }
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (firestoreError?.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        logSyncError(firestoreError ?: error, "GET", path)
                    }
                    emit(null)
                }
        )
    }

    fun observeMotherChildSessions(motherUid: String): Flow<List<ArtisanChildSession>> =
        observeQuery(
            path = "artisan_sessions",
            query = sessionsCol.whereEqualTo("motherUid", motherUid)
        ) { list -> list.filter { it.active } }

    fun observeAllChildSessions(): Flow<List<ArtisanChildSession>> =
        observeQuery(
            path = "artisan_sessions",
            query = sessionsCol
        ) { list -> list.filter { it.active } }

    fun observeChildArtisanProfile(motherUid: String, artisanId: String): Flow<Artisan?> = flow {
        require(motherUid.isNotBlank() && artisanId.isNotBlank())
        val path = "users/$motherUid/artisans/$artisanId"
        emitAll(
            artisansCol(motherUid).document(artisanId).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(Artisan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    logSyncError(firestoreError ?: error, "GET", path)
                    throw error
                }
        )
    }

    fun observeChildToys(motherUid: String): Flow<List<Toy>> =
        observeQuery(
            path = "users/$motherUid/toys",
            query = toysCol(motherUid)
        ) { list -> list.sortedBy { it.toyName.lowercase() } }

    fun observeAllChildToys(): Flow<List<Toy>> =
        observeQuery(
            path = "toys(collectionGroup)",
            query = db.collectionGroup("toys")
        ) { list -> list.sortedBy { it.toyName.lowercase() } }

    fun observeTeamArtisanBirthdays(motherUid: String): Flow<List<ArtisanBirthdayEntry>> =
        observeQuery(
            path = "users/$motherUid/artisan_birthdays",
            query = artisanBirthdaysCol(motherUid)
        ) { list -> list.sortedBy { it.artisanName.lowercase(Locale.US) } }

    fun observeAllTeamArtisanBirthdays(): Flow<List<ArtisanBirthdayEntry>> =
        observeQuery(
            path = "artisan_birthdays(collectionGroup)",
            query = db.collectionGroup("artisan_birthdays")
        ) { list -> list.sortedBy { it.artisanName.lowercase(Locale.US) } }

    fun observeChildAssignments(motherUid: String, artisanId: String): Flow<List<ArtisanAssignment>> =
        observeQuery(
            path = "users/$motherUid/assignments",
            query = assignmentsCol(motherUid).whereEqualTo("artisanId", artisanId)
        ) { list -> list.sortedByDescending { it.artisanOrderDateMillis } }

    fun observeChildCollections(motherUid: String, artisanId: String): Flow<List<ArtisanPaymentCollection>> =
        observeQuery(
            path = "users/$motherUid/artisan_collections",
            query = collectionsCol(motherUid).whereEqualTo("artisanId", artisanId)
        ) { list -> list.sortedByDescending { it.collectionDateMillis } }

    fun observeMotherProgressEvents(motherUid: String): Flow<List<ArtisanProgressEvent>> =
        observeQuery(
            path = "users/$motherUid/artisan_progress_events",
            query = progressCol(motherUid).orderBy("reportedAtMillis", Query.Direction.DESCENDING)
        )

    fun observeAllProgressEvents(): Flow<List<ArtisanProgressEvent>> =
        observeQuery(
            path = "artisan_progress_events(collectionGroup)",
            query = db.collectionGroup("artisan_progress_events")
        ) { list -> list.sortedByDescending { it.reportedAtMillis } }

    fun observeChildProgressEvents(motherUid: String, artisanId: String): Flow<List<ArtisanProgressEvent>> =
        observeQuery(
            path = "users/$motherUid/artisan_progress_events",
            query = progressCol(motherUid).whereEqualTo("artisanId", artisanId)
        ) { list -> list.sortedByDescending { it.reportedAtMillis } }

    fun observeChildDispatchReminders(motherUid: String, artisanId: String): Flow<List<DispatchReminder>> =
        observeQuery(
            path = "users/$motherUid/dispatch_reminders",
            query = dispatchRemindersCol(motherUid).whereEqualTo("artisanId", artisanId)
        ) { list -> list.sortedBy { it.dispatchDateMillis } }

    fun observeChildHtOfficePayments(motherUid: String, artisanId: String): Flow<List<HtOfficePayment>> =
        observeQuery(
            path = "users/$motherUid/ht_office_payments",
            query = htOfficePaymentsCol(motherUid).whereEqualTo("artisanId", artisanId)
        ) { list -> HtOfficePaymentUtils.sortDescending(list) }

    // --- Mother App: Link Code Generation & Child Device Revocation ---
    suspend fun generateArtisanLinkCode(artisan: Artisan): Result<String> {
        val path = "link_codes"
        return try {
            val actorUid = requireUserId()
            val motherUid = artisan.userId.ifBlank { actorUid }
            val newCode = Validators.generateArtisanLinkCode()
            val batch = db.batch()

            // Deactivate previous link code if present
            if (artisan.activeLinkCode.isNotBlank()) {
                val prevRef = linkCodesCol.document(artisan.activeLinkCode)
                if (prevRef.get().await().exists()) {
                    batch.update(
                        prevRef,
                        mapOf("active" to false, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            }

            val linkPayload = mapOf<String, Any>(
                "code" to newCode,
                "motherUid" to motherUid,
                "artisanId" to artisan.id,
                "artisanName" to artisan.artisanName,
                "claimedByUid" to "",
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(
                linkCodesCol.document(newCode),
                linkPayload
            )
            batch.update(
                artisansCol(motherUid).document(artisan.id),
                mapOf(
                    "activeLinkCode" to newCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(newCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logSyncError(e, "CREATE_LINK_CODE", path)
            Result.failure(e)
        }
    }

    suspend fun revokeChildDeviceLink(artisan: Artisan, childSessions: List<ArtisanChildSession>): Result<Unit> {
        val path = "artisan_sessions"
        return try {
            val actorUid = requireUserId()
            val motherUid = artisan.userId.ifBlank { actorUid }
            val batch = db.batch()
            if (artisan.activeLinkCode.isNotBlank()) {
                val prevRef = linkCodesCol.document(artisan.activeLinkCode)
                if (prevRef.get().await().exists()) {
                    batch.update(
                        prevRef,
                        mapOf("active" to false, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            }
            batch.update(
                artisansCol(motherUid).document(artisan.id),
                mapOf(
                    "activeLinkCode" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            childSessions.filter { it.artisanId == artisan.id && it.active }.forEach { session ->
                batch.update(
                    sessionsCol.document(session.childUid),
                    mapOf("active" to false, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logSyncError(e, "REVOKE_CHILD_LINK", path)
            Result.failure(e)
        }
    }

    // --- Child App: Pairing & Unpairing ---
    suspend fun pairChildDeviceWithCode(rawCode: String): Result<ArtisanChildSession> {
        val cleanCode = ActivationCodeCrypto.normalizeCode(rawCode)
        val path = "link_codes/$cleanCode"
        return try {
            val childUid = requireUserId()
            val childEmail = (auth.currentUser?.email ?: "").take(150)
            require(cleanCode.matches(Regex("^CC[A-Z0-9]{6,10}$"))) {
                "Enter a valid Activation Code (e.g. CC4K9M2P)"
            }

            val existingUserProfile = try {
                userDoc(childUid).get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                    throw IllegalStateException("Internet connection required to verify and activate your code.", e)
                }
                null
            } catch (_: Exception) {
                null
            }
            if (existingUserProfile?.exists() == true) {
                throw IllegalStateException(
                    "This Google account is already registered as a Mother Team user and cannot pair as an Artisan Child device."
                )
            }

            val now = System.currentTimeMillis()
            val attemptRef = db.collection("activation_attempts").document(childUid)
            val attemptSnap = try {
                attemptRef.get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                    throw IllegalStateException("Internet connection required to verify and activate your code.", e)
                }
                try {
                    attemptRef.get().await()
                } catch (_: Exception) {
                    null
                }
            } catch (_: Exception) {
                null
            }
            val lockedUntil = attemptSnap?.getLong("lockedUntilMillis") ?: 0L
            if (lockedUntil > now) {
                val remSec = ((lockedUntil - now) / 1000L).coerceAtLeast(1L)
                throw IllegalStateException("Too many failed attempts. Please wait ${remSec}s before trying again.")
            }

            val linkSnap = try {
                linkCodesCol.document(cleanCode).get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                    throw IllegalStateException("Internet connection required to verify and activate your code.", e)
                }
                throw e
            }
            val link = linkSnap.toObject(ArtisanLinkCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: throw IllegalArgumentException("Activation code not found. Check the code with your Admin or Coordinator.")
            require(link.active) { "This Artisan activation code has been revoked or rotated." }
            if (link.claimedByUid.isNotBlank() && link.claimedByUid != childUid) {
                throw IllegalArgumentException(
                    "This Artisan activation code is already linked to another Google account. Ask your Admin to rotate the code if switching devices."
                )
            }

            val sessionPayload = mapOf(
                "childUid" to childUid,
                "motherUid" to link.motherUid,
                "artisanId" to link.artisanId,
                "artisanName" to link.artisanName,
                "linkCode" to cleanCode,
                "childEmail" to childEmail,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val attemptExists = attemptSnap?.exists() == true
            val batch = db.batch()
            if (link.claimedByUid != childUid) {
                batch.update(
                    linkCodesCol.document(cleanCode),
                    mapOf(
                        "claimedByUid" to childUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(sessionsCol.document(childUid), sessionPayload)
            if (attemptExists) {
                batch.update(
                    attemptRef,
                    mapOf(
                        "failedAttempts" to 0,
                        "lockoutTier" to 0,
                        "lockedUntilMillis" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            Result.success(
                ArtisanChildSession(
                    id = childUid,
                    childUid = childUid,
                    motherUid = link.motherUid,
                    artisanId = link.artisanId,
                    artisanName = link.artisanName,
                    linkCode = cleanCode,
                    childEmail = childEmail,
                    active = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            logSyncError(e, "PAIR_CHILD", path)
            val msg = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Permission denied. Please verify your activation code or wait for your lockout cooldown to expire."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "Internet connection required to verify and activate your code."
                else -> e.localizedMessage ?: "Failed to verify activation code."
            }
            Result.failure(IllegalArgumentException(msg, e))
        } catch (e: Exception) {
            logSyncError(e, "PAIR_CHILD", path)
            Result.failure(e)
        }
    }

    suspend fun unpairChildDevice(): Result<Unit> {
        val childUid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            sessionsCol.document(childUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logSyncError(e, "UNPAIR_CHILD", "artisan_sessions/$childUid")
            Result.failure(e)
        }
    }

    // --- Child App -> Mother Sync: Collection Submission (Requires Admin Verification) ---
    suspend fun submitChildCollection(
        motherUid: String,
        artisanId: String,
        artisanName: String,
        assignment: ArtisanAssignment,
        amount: Double,
        collectionDateMillis: Long,
        paymentMode: PaymentMode,
        remarks: String
    ): Result<String> {
        val path = "users/$motherUid/artisan_collections"
        return try {
            val childUid = requireUserId()
            val roundedAmount = Validators.roundCurrency(amount)
            require(roundedAmount > 0.0) { "Amount must be greater than 0" }
            require(collectionDateMillis > 0L) { "Collection date is required" }

            val ref = collectionsCol(motherUid).document()
            ref.set(
                mapOf(
                    "userId" to motherUid,
                    "artisanId" to artisanId,
                    "artisanName" to artisanName,
                    "assignmentId" to assignment.id,
                    "orderId" to assignment.orderId,
                    "orderCode" to assignment.orderCode,
                    "toyName" to assignment.toyName,
                    "amount" to roundedAmount,
                    "collectionDateMillis" to collectionDateMillis,
                    "paymentMode" to paymentMode.name,
                    "remarks" to remarks.trim().take(300),
                    "verificationStatus" to CollectionVerificationStatus.PENDING_VERIFICATION.name,
                    "submittedByRole" to "ARTISAN",
                    "submittedByUid" to childUid,
                    "verifiedByUid" to "",
                    "verifiedAtMillis" to 0L,
                    "verificationNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logSyncError(e, "SUBMIT_CHILD_COLLECTION", path)
            Result.failure(e)
        }
    }

    // --- Mother Admin Verification of Child Payment Collections ---
    suspend fun verifyArtisanCollection(
        collection: ArtisanPaymentCollection,
        approve: Boolean,
        note: String
    ): Result<Unit> {
        val fallbackUid = collection.userId.ifBlank { auth.currentUser?.uid ?: "unauth" }
        val path = "users/$fallbackUid/artisan_collections/${collection.id}"
        return try {
            val adminUid = requireUserId()
            require(collection.id.isNotBlank()) { "Collection ID is required for verification." }
            val workspaceUid = collection.userId.ifBlank { adminUid }
            val colRef = collectionsCol(workspaceUid).document(collection.id)

            db.runTransaction { tx ->
                // Firestore transactions require ALL reads to execute before ANY writes.
                val colSnap = tx.get(colRef)
                require(colSnap.exists()) { "Payment collection record not found." }
                val currentStatus = colSnap.getString("verificationStatus")
                    ?: CollectionVerificationStatus.PENDING_VERIFICATION.name
                require(currentStatus == CollectionVerificationStatus.PENDING_VERIFICATION.name) {
                    "Collection entry was already processed ($currentStatus)"
                }

                val targetAssignmentId = colSnap.getString("assignmentId")?.takeIf { it.isNotBlank() }
                    ?: collection.assignmentId
                val asgRef = targetAssignmentId.takeIf { it.isNotBlank() }?.let {
                    assignmentsCol(workspaceUid).document(it)
                }
                val asgSnap = if (approve && asgRef != null) tx.get(asgRef) else null

                val targetStatus = if (approve) {
                    CollectionVerificationStatus.VERIFIED.name
                } else {
                    CollectionVerificationStatus.REJECTED.name
                }
                val collectionAmount = colSnap.getDouble("amount") ?: collection.amount

                tx.update(
                    colRef,
                    mapOf(
                        "verificationStatus" to targetStatus,
                        "verifiedByUid" to adminUid,
                        "verifiedAtMillis" to System.currentTimeMillis(),
                        "verificationNote" to note.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (approve && asgRef != null && asgSnap != null && asgSnap.exists()) {
                    val existingPaid = asgSnap.getDouble("amountPaid") ?: 0.0
                    val newPaid = Validators.roundCurrency(existingPaid + collectionAmount)
                    tx.update(
                        asgRef,
                        mapOf(
                            "amountPaid" to newPaid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logSyncError(e, "VERIFY_COLLECTION", path)
            Result.failure(e)
        }
    }

    // --- Child -> Mother Production Progress Events ---
    suspend fun submitChildProgressEvent(
        motherUid: String,
        artisanId: String,
        artisanName: String,
        assignment: ArtisanAssignment,
        qtyCompletedDelta: Long,
        note: String
    ): Result<String> {
        val path = "users/$motherUid/artisan_progress_events"
        return try {
            val childUid = requireUserId()
            require(qtyCompletedDelta > 0L) { "Completed quantity must be at least 1" }
            val existingPending = progressCol(motherUid)
                .whereEqualTo("assignmentId", assignment.id)
                .whereEqualTo("status", ProgressEventStatus.PENDING_REVIEW.name)
                .limit(1)
                .get()
                .await()
            require(existingPending.isEmpty) { "Progress update for this order is already under Admin verification." }
            val ref = progressCol(motherUid).document()
            ref.set(
                mapOf(
                    "userId" to motherUid,
                    "artisanId" to artisanId,
                    "artisanName" to artisanName,
                    "assignmentId" to assignment.id,
                    "orderId" to assignment.orderId,
                    "orderCode" to assignment.orderCode,
                    "toyName" to assignment.toyName,
                    "qtyCompletedDelta" to qtyCompletedDelta,
                    "note" to note.trim().take(300),
                    "status" to ProgressEventStatus.PENDING_REVIEW.name,
                    "submittedByUid" to childUid,
                    "reportedAtMillis" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logSyncError(e, "SUBMIT_PROGRESS_EVENT", path)
            Result.failure(e)
        }
    }

    suspend fun updateProgressEventStatus(
        motherUid: String,
        eventId: String,
        status: ProgressEventStatus
    ): Result<Unit> {
        val fallbackUid = motherUid.ifBlank { auth.currentUser?.uid ?: "unauth" }
        val path = "users/$fallbackUid/artisan_progress_events/$eventId"
        return try {
            val adminUid = requireUserId()
            require(eventId.isNotBlank()) { "Progress event ID is required." }
            val resolvedMotherUid = motherUid.ifBlank { adminUid }
            val evtRef = progressCol(resolvedMotherUid).document(eventId)
            db.runTransaction { tx ->
                val evtSnap = tx.get(evtRef)
                require(evtSnap.exists()) { "Progress update record not found." }
                val currentStatus = evtSnap.getString("status") ?: ProgressEventStatus.PENDING_REVIEW.name
                require(currentStatus == ProgressEventStatus.PENDING_REVIEW.name) {
                    "Progress update was already processed ($currentStatus)"
                }
                tx.update(
                    evtRef,
                    mapOf(
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logSyncError(e, "UPDATE_PROGRESS_STATUS", path)
            Result.failure(e)
        }
    }

    suspend fun deleteProgressEvent(
        motherUid: String,
        eventId: String
    ): Result<Unit> {
        val fallbackUid = motherUid.ifBlank { auth.currentUser?.uid ?: "unauth" }
        val path = "users/$fallbackUid/artisan_progress_events/$eventId"
        return try {
            val adminUid = requireUserId()
            require(eventId.isNotBlank()) { "Progress event ID is required." }
            val resolvedMotherUid = motherUid.ifBlank { adminUid }
            val evtRef = progressCol(resolvedMotherUid).document(eventId)
            evtRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logSyncError(e, "DELETE_PROGRESS_EVENT", path)
            Result.failure(e)
        }
    }
}
