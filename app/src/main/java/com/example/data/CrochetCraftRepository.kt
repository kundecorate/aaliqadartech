package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.ActivationCodeStatus
import com.example.model.Artisan
import com.example.model.ArtisanAssignment
import com.example.model.ArtisanPaymentCollection
import com.example.model.ArtisanScheduleConfig
import com.example.model.BirthdayWishEngine
import com.example.model.DispatchCalendarEngine
import com.example.model.DispatchLineItem
import com.example.model.DispatchReminder
import com.example.model.HtOfficePayment
import com.example.model.HtOfficePaymentUtils
import com.example.model.MaterialCalculationLineItem
import com.example.model.MaterialCalculationRecord
import com.example.model.MaterialItem
import com.example.model.OrderDispatch
import com.example.model.OrderStatus
import com.example.model.PaymentMode
import com.example.model.RoleActivationCode
import com.example.model.Toy
import com.example.model.ToyCategory
import com.example.model.ToyMaterialEntry
import com.example.model.ToyOrder
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.Validators
import com.example.security.ActivationCodeCrypto
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.tasks.await

data class AssignmentPlacementDraft(
    val artisan: Artisan,
    val qtyAssigned: Long,
    val unitMaterialCost: Double = 0.0
)

data class DispatchEntryDraft(
    val assignment: ArtisanAssignment,
    val completedNowQty: Long
)

data class GeneratedActivationCodeResult(
    val plaintextCode: String,
    val record: RoleActivationCode
)

data class ActivationAttemptRecord(
    val failedAttempts: Int = 0,
    val lockoutTier: Int = 0,
    val lockedUntilMillis: Long = 0L
)

data class HtOfficePaymentDraft(
    val mouze: String,
    val refId: String,
    val artisanName: String,
    val accountNo: String,
    val paymentDateText: String,
    val paymentDateMillis: Long,
    val amount: Double
)

data class HtOfficePaymentSaveResult(
    val savedCount: Int,
    val duplicateSkippedCount: Int
)

interface ManufacturingRepository {
    fun observeUserProfile(uid: String): Flow<UserProfile?>
    fun observeAllUserProfiles(): Flow<List<UserProfile>>
    fun observeRoleActivationCodes(): Flow<List<RoleActivationCode>>
    fun observeWorkspaceOwnerUid(fallbackUid: String): Flow<String>
    fun observeCategories(uid: String): Flow<List<ToyCategory>>
    fun observeMaterials(uid: String): Flow<List<MaterialItem>>
    fun observeToys(uid: String): Flow<List<Toy>>
    fun observeArtisans(uid: String): Flow<List<Artisan>>
    fun observeOrders(uid: String): Flow<List<ToyOrder>>
    fun observeAssignments(uid: String): Flow<List<ArtisanAssignment>>
    fun observeArtisanCollections(uid: String): Flow<List<ArtisanPaymentCollection>>
    fun observeDispatches(uid: String): Flow<List<OrderDispatch>>
    fun observeDispatchReminders(uid: String): Flow<List<DispatchReminder>>
    fun observeMaterialCalculations(uid: String): Flow<List<MaterialCalculationRecord>>
    fun observeHtOfficePayments(uid: String): Flow<List<HtOfficePayment>>

    fun observeAllCategories(): Flow<List<ToyCategory>>
    fun observeAllMaterials(): Flow<List<MaterialItem>>
    fun observeAllToys(): Flow<List<Toy>>
    fun observeAllArtisans(): Flow<List<Artisan>>
    fun observeAllOrders(): Flow<List<ToyOrder>>
    fun observeAllAssignments(): Flow<List<ArtisanAssignment>>
    fun observeAllArtisanCollections(): Flow<List<ArtisanPaymentCollection>>
    fun observeAllDispatches(): Flow<List<OrderDispatch>>
    fun observeAllDispatchReminders(): Flow<List<DispatchReminder>>
    fun observeAllMaterialCalculations(): Flow<List<MaterialCalculationRecord>>
    fun observeAllHtOfficePayments(): Flow<List<HtOfficePayment>>

    suspend fun ensureBootstrappedAdminProfile(user: FirebaseUser): Result<Unit>
    suspend fun unregisterTargetRecords(
        emails: Set<String> = emptySet(),
        linkCodes: Set<String> = emptySet()
    ): Result<Unit>
    suspend fun unregisterTeamMember(targetUid: String): Result<Unit>
    suspend fun generateRoleActivationCode(
        role: UserRole,
        expiresInDays: Int?,
        note: String
    ): Result<GeneratedActivationCodeResult>
    suspend fun revokeRoleActivationCode(codeHash: String): Result<Unit>
    suspend fun regenerateRoleActivationCode(
        oldCodeHash: String,
        role: UserRole,
        expiresInDays: Int?,
        note: String
    ): Result<GeneratedActivationCodeResult>
    suspend fun updateRoleActivationCodeNote(
        codeHash: String,
        note: String
    ): Result<Unit>
    suspend fun deleteRoleActivationCode(codeHash: String): Result<Unit>
    suspend fun redeemRoleActivationCode(rawCode: String): Result<UserProfile>
    suspend fun getActivationAttemptState(uid: String): ActivationAttemptRecord?
    suspend fun recordFailedActivationAttempt(
        uid: String,
        failedAttempts: Int,
        lockoutTier: Int,
        lockedUntilMillis: Long
    ): Result<Unit>
    suspend fun updateUserRole(targetUid: String, newRole: UserRole): Result<Unit>
    suspend fun updateDisplayName(targetUid: String, displayName: String): Result<Unit>

    suspend fun getCategory(categoryId: String): Result<ToyCategory?>
    suspend fun addCategory(name: String): Result<String>
    suspend fun updateCategory(categoryId: String, name: String, ownerUid: String = ""): Result<Unit>
    suspend fun deleteCategory(categoryId: String, ownerUid: String = ""): Result<Unit>

    suspend fun getMaterial(materialId: String): Result<MaterialItem?>
    suspend fun saveMaterial(material: MaterialItem): Result<Unit>
    suspend fun saveMaterial(
        editingId: String?,
        colourName: String,
        colourCode: String,
        gramsUsed: Double,
        amountPerGram: Double,
        ownerUid: String = ""
    ): Result<Unit>
    suspend fun deleteMaterial(materialId: String, ownerUid: String = ""): Result<Unit>

    suspend fun getToy(toyId: String): Result<Toy?>
    suspend fun saveToy(toy: Toy): Result<Unit>
    suspend fun saveToy(
        editingId: String?,
        toyName: String,
        toyCode: String,
        price: Double,
        photoUri: String?,
        height: Double,
        heightUnit: String,
        width: Double,
        widthUnit: String,
        categoryId: String,
        categoryName: String,
        materialsUsed: List<ToyMaterialEntry>,
        ownerUid: String = ""
    ): Result<Unit>
    suspend fun syncToyPhoto(toyId: String, ownerUid: String, encodedPhotoDataUri: String): Result<Unit>
    suspend fun deleteToy(toyId: String, ownerUid: String = ""): Result<Unit>

    suspend fun getArtisan(artisanId: String): Result<Artisan?>
    suspend fun saveArtisan(artisan: Artisan): Result<Unit>
    suspend fun saveArtisan(
        editingId: String?,
        photoUri: String?,
        artisanName: String,
        mobileNo: String,
        itsNo: String,
        panNo: String,
        aadharNumber: String,
        accountHolderName: String,
        bankName: String,
        accountNo: String,
        branch: String,
        ifscCode: String,
        backupContactName: String,
        backupContactNumber: String,
        artisanEmail: String = "",
        dobMillis: Long? = null,
        warasMillis: Long? = null,
        active: Boolean = true,
        ownerUid: String = ""
    ): Result<Unit>
    suspend fun setArtisanActive(artisanId: String, active: Boolean, ownerUid: String = ""): Result<Unit>
    suspend fun deleteArtisan(artisanId: String, ownerUid: String = ""): Result<Unit>
    suspend fun syncArtisanBirthdays(artisans: List<Artisan>): Result<Unit>

    suspend fun getOrder(orderId: String): Result<ToyOrder?>
    suspend fun createOrder(
        orderCode: String,
        orderDateMillis: Long,
        toy: Toy,
        quantity: Long,
        desiredDispatchDateMillis: Long
    ): Result<String>
    suspend fun updateOrder(order: ToyOrder): Result<Unit>
    suspend fun deleteOrder(
        orderId: String,
        ownerUid: String = "",
        extraAssignmentOwnerUids: List<String> = emptyList()
    ): Result<Unit>

    suspend fun getAssignment(assignmentId: String): Result<ArtisanAssignment?>
    suspend fun placeOrderToArtisans(
        order: ToyOrder,
        artisanOrderDateMillis: Long,
        drafts: List<AssignmentPlacementDraft>,
        defaultLeadTimeDays: Int = ArtisanScheduleConfig.DEFAULT_LEAD_TIME_DAYS
    ): Result<Unit>
    suspend fun deleteAssignment(
        assignmentId: String,
        ownerUid: String = "",
        orderOwnerUid: String = ""
    ): Result<Unit>

    suspend fun getArtisanCollection(collectionId: String): Result<ArtisanPaymentCollection?>
    suspend fun recordArtisanCollection(
        artisan: Artisan,
        assignment: ArtisanAssignment,
        amount: Double,
        collectionDateMillis: Long,
        paymentMode: PaymentMode,
        remarks: String,
        currentPaidAmount: Double
    ): Result<String>
    suspend fun deleteArtisanCollection(collectionId: String, ownerUid: String = ""): Result<Unit>

    suspend fun getDispatch(dispatchId: String): Result<OrderDispatch?>
    suspend fun createDispatch(
        dispatchCode: String,
        dispatchDateMillis: Long,
        dispatchCity: String,
        dispatchedBy: String,
        bundleWeightKg: Double,
        courierCharges: Double = 0.0,
        bundlePhotoUri: String?,
        receiptUri: String?,
        receiptName: String?,
        entries: List<DispatchEntryDraft>,
        allOrders: List<ToyOrder>
    ): Result<String>
    suspend fun updateDispatch(dispatch: OrderDispatch): Result<Unit>
    suspend fun deleteDispatch(
        dispatchId: String,
        ownerUid: String = "",
        orderOwnerUids: Map<String, String> = emptyMap(),
        assignmentOwnerUids: Map<String, String> = emptyMap()
    ): Result<Unit>

    suspend fun saveMaterialCalculation(
        toy: Toy,
        toyQuantity: Long,
        items: List<MaterialCalculationLineItem>,
        calculatedAtMillis: Long = System.currentTimeMillis()
    ): Result<String>
    suspend fun deleteMaterialCalculation(calculationId: String, ownerUid: String = ""): Result<Unit>

    suspend fun saveHtOfficePayments(
        records: List<HtOfficePaymentDraft>,
        artisans: List<Artisan>
    ): Result<HtOfficePaymentSaveResult>
    suspend fun deleteHtOfficePayment(paymentId: String, ownerUid: String = ""): Result<Unit>
}

class CrochetCraftRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : ManufacturingRepository {
    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    companion object {
        private const val ADMIN_EMAIL = "kundecorate@gmail.com"
        private val DEFAULT_UNREGISTER_EMAILS = emptySet<String>()
        private val DEFAULT_UNREGISTER_LINK_CODES = emptySet<String>()

        fun createConfiguredFirestore(appContext: Context): FirebaseFirestore {
            val dbId = appContext.getString(R.string.firestore_database_id)
            val instance = FirebaseFirestore.getInstance(dbId)
            try {
                val cacheSettings = PersistentCacheSettings.newBuilder()
                    .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                    .build()
                instance.firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(cacheSettings)
                    .build()
            } catch (_: IllegalStateException) {
                // Firestore instance already started; settings already active
            }
            return instance
        }
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private suspend fun isAdminActor(uid: String): Boolean {
        val currentUser = auth.currentUser
        if (currentUser != null &&
            currentUser.email.equals(ADMIN_EMAIL, ignoreCase = true) &&
            currentUser.isEmailVerified
        ) {
            return true
        }
        val profileRole = userDoc(uid).get().await().getString("role")
        if (profileRole == UserRole.ADMIN.name) return true
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun requireOrderManagerOrAdminActor(uid: String): Boolean {
        if (isAdminActor(uid)) return true
        val profileRole = userDoc(uid).get().await().getString("role")
        if (profileRole == UserRole.ORDER_MANAGER.name || profileRole == null) {
            return false
        }
        throw IllegalStateException("Permission required: Only Admin or Order Manager can edit or delete orders in the Mother App.")
    }

    private data class ActorAuditInfo(
        val uid: String,
        val name: String,
        val role: String
    )

    private fun workspaceDoc() = db.collection("app_config").document("workspace")

    private suspend fun resolveWorkspaceUid(preferredOwnerUid: String = ""): String {
        if (preferredOwnerUid.isNotBlank()) return preferredOwnerUid
        val actorUid = requireUserId()
        return try {
            val wsSnap = workspaceDoc().get().await()
            wsSnap.getString("ownerUid")?.takeIf { it.isNotBlank() } ?: actorUid
        } catch (_: Exception) {
            actorUid
        }
    }

    private suspend fun resolveActorAudit(uid: String): ActorAuditInfo {
        val user = auth.currentUser
        val profileSnap = try {
            userDoc(uid).get().await()
        } catch (_: Exception) {
            null
        }
        val name = (profileSnap?.getString("displayName")?.takeIf { it.isNotBlank() }
            ?: user?.displayName?.takeIf { it.isNotBlank() }
            ?: user?.email?.substringBefore("@")
            ?: "Team Member").take(100)
        val role = profileSnap?.getString("role")?.takeIf {
            it == UserRole.ADMIN.name || it == UserRole.ORDER_MANAGER.name || it == UserRole.DISPATCHER.name
        } ?: if (user?.email.equals(ADMIN_EMAIL, ignoreCase = true) && user?.isEmailVerified == true) {
            UserRole.ADMIN.name
        } else {
            UserRole.ORDER_MANAGER.name
        }
        return ActorAuditInfo(uid = uid, name = name, role = role)
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun roleCodesCol() = db.collection("role_activation_codes")
    private fun activationAttemptDoc(uid: String) = db.collection("activation_attempts").document(uid)
    private fun categoriesCol(uid: String) = userDoc(uid).collection("categories")
    private fun materialsCol(uid: String) = userDoc(uid).collection("materials")
    private fun toysCol(uid: String) = userDoc(uid).collection("toys")
    private fun artisansCol(uid: String) = userDoc(uid).collection("artisans")
    private fun artisanBirthdaysCol(uid: String) = userDoc(uid).collection("artisan_birthdays")
    private fun ordersCol(uid: String) = userDoc(uid).collection("orders")
    private fun assignmentsCol(uid: String) = userDoc(uid).collection("assignments")
    private fun artisanCollectionsCol(uid: String) = userDoc(uid).collection("artisan_collections")
    private fun dispatchesCol(uid: String) = userDoc(uid).collection("dispatches")
    private fun dispatchRemindersCol(uid: String) = userDoc(uid).collection("dispatch_reminders")
    private fun progressEventsCol(uid: String) = userDoc(uid).collection("artisan_progress_events")
    private fun materialCalculationsCol(uid: String) = userDoc(uid).collection("material_calculations")
    private fun htOfficePaymentsCol(uid: String) = userDoc(uid).collection("ht_office_payments")

    private inline fun <reified T> observeCollection(
        uid: String,
        path: String,
        query: Query
    ): Flow<List<T>> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required" }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    private inline fun <reified T> observeCollectionGroup(
        path: String,
        collectionName: String,
        crossinline sortSelector: (List<T>) -> List<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collectionGroup(collectionName).snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    sortSelector(items)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    private suspend inline fun <reified T> getDocumentById(
        collectionName: String,
        documentId: String,
        crossinline colProvider: (String) -> CollectionReference
    ): Result<T?> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/$collectionName/$documentId"
        return try {
            val uid = requireUserId()
            require(documentId.isNotBlank()) { "Document ID for $collectionName is required" }
            val ref = colProvider(uid).document(documentId)
            path = ref.path
            val snapshot = ref.get().await()
            val item = if (snapshot.exists()) {
                snapshot.toObject(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            Result.success(item)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    override fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required" }
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots(MetadataChanges.INCLUDE)
                .filter { snapshot -> !(snapshot.exists() && snapshot.metadata.hasPendingWrites()) }
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .retryWhen { error, attempt ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    val transient = firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                        firestoreError?.code == FirebaseFirestoreException.Code.UNAVAILABLE
                    if (transient && attempt < 2 && auth.currentUser?.uid == uid) {
                        delay(350L * (attempt + 1))
                        true
                    } else {
                        false
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeAllUserProfiles(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeRoleActivationCodes(): Flow<List<RoleActivationCode>> = flow {
        val uid = requireUserId()
        val path = "role_activation_codes"
        emitAll(
            roleCodesCol()
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RoleActivationCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeWorkspaceOwnerUid(fallbackUid: String): Flow<String> = flow {
        require(fallbackUid.isNotBlank()) { "Fallback user ID required" }
        emitAll(
            workspaceDoc().snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.getString("ownerUid")?.takeIf { it.isNotBlank() } ?: fallbackUid
                    } else {
                        fallbackUid
                    }
                }
                .retryWhen { error, attempt ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    val transient = firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                        firestoreError?.code == FirebaseFirestoreException.Code.UNAVAILABLE
                    if (transient && attempt < 3 && auth.currentUser != null) {
                        delay(350L * (attempt + 1))
                        true
                    } else {
                        false
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(fallbackUid)
                }
        )
    }

    override fun observeCategories(uid: String): Flow<List<ToyCategory>> =
        observeCollection(uid, "users/$uid/categories", categoriesCol(uid).orderBy("name"))

    override fun observeMaterials(uid: String): Flow<List<MaterialItem>> =
        observeCollection(uid, "users/$uid/materials", materialsCol(uid).orderBy("colourName"))

    override fun observeToys(uid: String): Flow<List<Toy>> =
        observeCollection(uid, "users/$uid/toys", toysCol(uid).orderBy("toyName"))

    override fun observeArtisans(uid: String): Flow<List<Artisan>> =
        observeCollection(uid, "users/$uid/artisans", artisansCol(uid).orderBy("artisanName"))

    override fun observeOrders(uid: String): Flow<List<ToyOrder>> =
        observeCollection(
            uid,
            "users/$uid/orders",
            ordersCol(uid).orderBy("orderDateMillis", Query.Direction.DESCENDING)
        )

    override fun observeAssignments(uid: String): Flow<List<ArtisanAssignment>> =
        observeCollection(
            uid,
            "users/$uid/assignments",
            assignmentsCol(uid).orderBy("artisanOrderDateMillis", Query.Direction.DESCENDING)
        )

    override fun observeArtisanCollections(uid: String): Flow<List<ArtisanPaymentCollection>> =
        observeCollection(
            uid,
            "users/$uid/artisan_collections",
            artisanCollectionsCol(uid).orderBy("collectionDateMillis", Query.Direction.DESCENDING)
        )

    override fun observeDispatches(uid: String): Flow<List<OrderDispatch>> =
        observeCollection(
            uid,
            "users/$uid/dispatches",
            dispatchesCol(uid).orderBy("dispatchDateMillis", Query.Direction.DESCENDING)
        )

    override fun observeDispatchReminders(uid: String): Flow<List<DispatchReminder>> =
        observeCollection(
            uid,
            "users/$uid/dispatch_reminders",
            dispatchRemindersCol(uid).orderBy("dispatchDateMillis", Query.Direction.ASCENDING)
        )

    override fun observeMaterialCalculations(uid: String): Flow<List<MaterialCalculationRecord>> =
        observeCollection(
            uid,
            "users/$uid/material_calculations",
            materialCalculationsCol(uid).orderBy("calculatedAtMillis", Query.Direction.DESCENDING)
        )

    override fun observeHtOfficePayments(uid: String): Flow<List<HtOfficePayment>> =
        observeCollection<HtOfficePayment>(
            uid,
            "users/$uid/ht_office_payments",
            htOfficePaymentsCol(uid).orderBy("paymentDateMillis", Query.Direction.DESCENDING)
        ).map { HtOfficePaymentUtils.sortDescending(it) }

    // --- Admin Organization-Wide Collection Group Observers ---
    override fun observeAllCategories(): Flow<List<ToyCategory>> =
        observeCollectionGroup("categories(collectionGroup)", "categories") { list ->
            list.sortedBy { it.name.lowercase() }
        }

    override fun observeAllMaterials(): Flow<List<MaterialItem>> =
        observeCollectionGroup("materials(collectionGroup)", "materials") { list ->
            list.sortedBy { it.colourName.lowercase() }
        }

    override fun observeAllToys(): Flow<List<Toy>> =
        observeCollectionGroup("toys(collectionGroup)", "toys") { list ->
            list.sortedBy { it.toyName.lowercase() }
        }

    override fun observeAllArtisans(): Flow<List<Artisan>> =
        observeCollectionGroup("artisans(collectionGroup)", "artisans") { list ->
            list.sortedBy { it.artisanName.lowercase() }
        }

    override fun observeAllOrders(): Flow<List<ToyOrder>> =
        observeCollectionGroup("orders(collectionGroup)", "orders") { list ->
            list.sortedByDescending { it.orderDateMillis }
        }

    override fun observeAllAssignments(): Flow<List<ArtisanAssignment>> =
        observeCollectionGroup("assignments(collectionGroup)", "assignments") { list ->
            list.sortedByDescending { it.artisanOrderDateMillis }
        }

    override fun observeAllArtisanCollections(): Flow<List<ArtisanPaymentCollection>> =
        observeCollectionGroup("artisan_collections(collectionGroup)", "artisan_collections") { list ->
            list.sortedByDescending { it.collectionDateMillis }
        }

    override fun observeAllDispatches(): Flow<List<OrderDispatch>> =
        observeCollectionGroup("dispatches(collectionGroup)", "dispatches") { list ->
            list.sortedByDescending { it.dispatchDateMillis }
        }

    override fun observeAllDispatchReminders(): Flow<List<DispatchReminder>> =
        observeCollectionGroup("dispatch_reminders(collectionGroup)", "dispatch_reminders") { list ->
            list.sortedBy { it.dispatchDateMillis }
        }

    override fun observeAllMaterialCalculations(): Flow<List<MaterialCalculationRecord>> =
        observeCollectionGroup("material_calculations(collectionGroup)", "material_calculations") { list ->
            list.sortedByDescending { it.calculatedAtMillis }
        }

    override fun observeAllHtOfficePayments(): Flow<List<HtOfficePayment>> =
        observeCollectionGroup("ht_office_payments(collectionGroup)", "ht_office_payments") { list ->
            HtOfficePaymentUtils.sortDescending(list)
        }

    private suspend fun ensureWorkspacePointerIfMissing(adminUid: String, adminEmail: String) {
        try {
            val wsSnap = workspaceDoc().get().await()
            val existingOwner = wsSnap.getString("ownerUid")
            if (!wsSnap.exists() || existingOwner.isNullOrBlank()) {
                workspaceDoc().set(
                    mapOf(
                        "ownerUid" to adminUid,
                        "ownerEmail" to adminEmail.take(150),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (_: Exception) {
            // Best-effort workspace pointer initialization
        }
    }

    override suspend fun ensureBootstrappedAdminProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Authenticated UID mismatch" }
            val ref = userDoc(uid)
            val snap = ref.get().await()
            val isFounderAdmin = user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
            if (!snap.exists()) {
                // Non-founder users MUST activate via a valid Activation Code; never auto-provision a role.
                if (isFounderAdmin) {
                    val displayName = (user.displayName?.takeIf { it.isNotBlank() }
                        ?: user.email?.substringBefore("@")
                        ?: "Foundation Admin").take(100)
                    val email = (user.email ?: ADMIN_EMAIL).take(150)
                    ref.set(
                        mapOf(
                            "userId" to uid,
                            "displayName" to displayName,
                            "email" to email,
                            "role" to UserRole.ADMIN.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else if (isFounderAdmin && snap.getString("role") != UserRole.ADMIN.name) {
                // Recovery safeguard: bootstrapped foundation owner retains Admin privileges
                ref.update(
                    mapOf(
                        "role" to UserRole.ADMIN.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val effectiveIsAdmin = isFounderAdmin || snap.getString("role") == UserRole.ADMIN.name
            if (effectiveIsAdmin) {
                ensureWorkspacePointerIfMissing(uid, user.email.orEmpty())
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun unregisterTargetRecords(
        emails: Set<String>,
        linkCodes: Set<String>
    ): Result<Unit> {
        return try {
            val actorUid = requireUserId()
            if (!isAdminActor(actorUid)) {
                return Result.success(Unit)
            }
            unregisterTargetRecordsInternal(
                actorUid = actorUid,
                emails = emails,
                linkCodes = linkCodes
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users")
            Result.failure(e)
        }
    }

    override suspend fun unregisterTeamMember(targetUid: String): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val actorUid = requireUserId()
            check(isAdminActor(actorUid)) { "Only an Admin can unregister team members." }
            require(targetUid.isNotBlank()) { "Target user ID is required." }
            if (actorUid == targetUid) {
                throw IllegalStateException("Safeguard: Active Admin cannot unregister their own account.")
            }

            val targetSnap = userDoc(targetUid).get().await()
            val targetEmail = targetSnap.getString("email").orEmpty().trim()
            if (targetEmail.equals(ADMIN_EMAIL, ignoreCase = true)) {
                throw IllegalStateException("Safeguard: Protected foundation owner cannot be unregistered.")
            }
            if (targetSnap.getString("role") == UserRole.ADMIN.name) {
                val admins = db.collection("users").whereEqualTo("role", UserRole.ADMIN.name).get().await()
                val remainingAdmins = admins.documents.count { it.id != targetUid }
                if (remainingAdmins == 0) {
                    throw IllegalStateException("Safeguard: At least one active Admin must remain enabled.")
                }
            }

            val emails = if (targetEmail.isNotBlank()) setOf(targetEmail) else emptySet()
            unregisterTargetRecordsInternal(
                actorUid = actorUid,
                emails = emails,
                linkCodes = emptySet(),
                explicitUids = setOf(targetUid)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun unregisterTargetRecordsInternal(
        actorUid: String,
        emails: Set<String>,
        linkCodes: Set<String>,
        explicitUids: Set<String> = emptySet()
    ) {
        val targetEmails = emails.map { it.trim().lowercase() }
            .filter { it.isNotBlank() && !it.equals(ADMIN_EMAIL, ignoreCase = true) }
            .toSet()
        val targetLinkCodes = linkCodes.map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
            .toMutableSet()
        val matchedUids = explicitUids.map { it.trim() }
            .filter { it.isNotBlank() && it != actorUid }
            .toMutableSet()
        val matchedArtisanIds = mutableSetOf<String>()

        if (targetEmails.isEmpty() && targetLinkCodes.isEmpty() && matchedUids.isEmpty()) return

        // 1. Delete matching Mother App Team Roles / UserProfile documents (users/{uid})
        try {
            val allUsersSnap = db.collection("users").get().await()
            for (doc in allUsersSnap.documents) {
                val docEmail = doc.getString("email")?.trim()?.lowercase().orEmpty()
                val docUid = doc.getString("userId")?.takeIf { it.isNotBlank() } ?: doc.id
                val isProtectedOwner = docEmail == ADMIN_EMAIL.lowercase() || doc.id == actorUid
                if (!isProtectedOwner && (docEmail in targetEmails || doc.id in matchedUids || docUid in matchedUids)) {
                    matchedUids += doc.id
                    matchedUids += docUid
                    doc.reference.delete().await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("CrochetCraft", "Unregister users cleanup warning: ${e.message}")
        }

        // 2. Delete matching Artisan records across all workspaces (users/{uid}/artisans/{artisanId})
        try {
            val allArtisansSnap = db.collectionGroup("artisans").get().await()
            for (doc in allArtisansSnap.documents) {
                val artisanEmail = doc.getString("artisanEmail")?.trim()?.lowercase().orEmpty()
                val activeCode = doc.getString("activeLinkCode")?.trim()?.uppercase().orEmpty()
                if (artisanEmail in targetEmails || activeCode in targetLinkCodes) {
                    matchedArtisanIds += doc.id
                    if (activeCode.isNotBlank()) {
                        targetLinkCodes += activeCode
                    }
                    doc.reference.delete().await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("CrochetCraft", "Unregister artisans cleanup warning: ${e.message}")
        }

        // 3. Delete matching Linked Artisan Child Sessions (artisan_sessions/{childUid})
        try {
            val sessionsSnap = db.collection("artisan_sessions").get().await()
            for (doc in sessionsSnap.documents) {
                val childEmail = doc.getString("childEmail")?.trim()?.lowercase().orEmpty()
                val childUid = doc.getString("childUid")?.takeIf { it.isNotBlank() } ?: doc.id
                val sessionLinkCode = doc.getString("linkCode")?.trim()?.uppercase().orEmpty()
                val sessionArtisanId = doc.getString("artisanId").orEmpty()
                if (childEmail in targetEmails ||
                    sessionLinkCode in targetLinkCodes ||
                    sessionArtisanId in matchedArtisanIds ||
                    doc.id in matchedUids ||
                    childUid in matchedUids
                ) {
                    if (doc.id != actorUid) matchedUids += doc.id
                    if (childUid != actorUid) matchedUids += childUid
                    if (sessionArtisanId.isNotBlank()) matchedArtisanIds += sessionArtisanId
                    if (sessionLinkCode.isNotBlank()) targetLinkCodes += sessionLinkCode
                    doc.reference.delete().await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("CrochetCraft", "Unregister artisan_sessions cleanup warning: ${e.message}")
        }

        // 4. Delete matching Link Codes by exact document ID (link_codes/{code})
        for (code in targetLinkCodes) {
            try {
                val ref = db.collection("link_codes").document(code)
                if (ref.get().await().exists()) {
                    ref.delete().await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("CrochetCraft", "Unregister link_codes/$code cleanup warning: ${e.message}")
            }
        }

        // 5. Delete dependent Artisan records across all workspaces (reminders, progress, collections, assignments)
        if (matchedArtisanIds.isNotEmpty()) {
            for (groupName in listOf("dispatch_reminders", "artisan_progress_events", "artisan_collections")) {
                try {
                    val snap = db.collectionGroup(groupName).get().await()
                    for (doc in snap.documents) {
                        if (doc.getString("artisanId") in matchedArtisanIds) {
                            doc.reference.delete().await()
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("CrochetCraft", "Unregister $groupName cleanup warning: ${e.message}")
                }
            }

            try {
                val assignmentsSnap = db.collectionGroup("assignments").get().await()
                for (doc in assignmentsSnap.documents) {
                    if (doc.getString("artisanId") in matchedArtisanIds) {
                        val assignment = doc.toObject(ArtisanAssignment::class.java)
                        val ownerUid = doc.reference.parent.parent?.id.orEmpty()
                        if (assignment != null && assignment.orderId.isNotBlank() && ownerUid.isNotBlank()) {
                            val orderRef = ordersCol(ownerUid).document(assignment.orderId)
                            val order = orderRef.get().await().toObject(ToyOrder::class.java)
                            if (order != null) {
                                val newAssigned = (order.assignedQty - assignment.qtyAssigned).coerceAtLeast(0L)
                                val newDispatched = (order.dispatchedQty - assignment.completedQty).coerceAtLeast(0L)
                                val newStatus = Validators.computeOrderStatus(order.quantity, newAssigned, newDispatched)
                                orderRef.update(
                                    mapOf(
                                        "assignedQty" to newAssigned,
                                        "dispatchedQty" to newDispatched,
                                        "status" to newStatus.name,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }
                        }
                        doc.reference.delete().await()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("CrochetCraft", "Unregister assignments cleanup warning: ${e.message}")
            }
        }

        // 6. Clean Role Activation Codes (role_activation_codes)
        try {
            val codesSnap = roleCodesCol().get().await()
            for (doc in codesSnap.documents) {
                val assignedEmail = doc.getString("assignedEmail")?.trim()?.lowercase().orEmpty()
                val usedByEmail = doc.getString("usedByEmail")?.trim()?.lowercase().orEmpty()
                val usedByUid = doc.getString("usedByUid").orEmpty()
                if (assignedEmail in targetEmails || usedByEmail in targetEmails || usedByUid in matchedUids) {
                    val status = doc.getString("status").orEmpty()
                    if (status != ActivationCodeStatus.USED.name) {
                        doc.reference.delete().await()
                    } else if (doc.getString("note") != "Unregistered user removed") {
                        doc.reference.update(
                            mapOf(
                                "note" to "Unregistered user removed",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("CrochetCraft", "Unregister role_activation_codes cleanup warning: ${e.message}")
        }

        // 7. Clean Activation Attempts & Admin Registry (activation_attempts/{uid}, admins/{uid})
        val currentUser = auth.currentUser
        val isFounder = currentUser?.email.equals(ADMIN_EMAIL, ignoreCase = true) && currentUser?.isEmailVerified == true
        for (uid in matchedUids) {
            if (uid.isBlank() || uid == actorUid) continue
            try {
                val attemptRef = activationAttemptDoc(uid)
                if (attemptRef.get().await().exists()) {
                    attemptRef.delete().await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("CrochetCraft", "Unregister activation_attempts/$uid warning: ${e.message}")
            }
            if (isFounder) {
                try {
                    val adminRef = db.collection("admins").document(uid)
                    if (adminRef.get().await().exists()) {
                        adminRef.delete().await()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("CrochetCraft", "Unregister admins/$uid warning: ${e.message}")
                }
            }
        }
    }

    override suspend fun generateRoleActivationCode(
        role: UserRole,
        expiresInDays: Int?,
        note: String
    ): Result<GeneratedActivationCodeResult> {
        val path = "role_activation_codes"
        return try {
            val actorUid = requireUserId()
            check(isAdminActor(actorUid)) { "Only an Admin can generate role activation codes." }
            val audit = resolveActorAudit(actorUid)
            val plaintext = ActivationCodeCrypto.generateRoleActivationCode()
            val normalized = ActivationCodeCrypto.normalizeCode(plaintext)
            val codeHash = ActivationCodeCrypto.sha256Hex(normalized)
            val preview = ActivationCodeCrypto.maskPreview(plaintext)
            val nowMillis = System.currentTimeMillis()
            val expiresAtMillis = if (expiresInDays != null && expiresInDays > 0) {
                nowMillis + expiresInDays.toLong() * 86_400_000L
            } else 0L
            val cleanNote = note.trim().take(300)

            val payload = mapOf(
                "codeHash" to codeHash,
                "codePreview" to preview,
                "role" to role.name,
                "status" to "ACTIVE",
                "assignedEmail" to "",
                "issuedByUid" to actorUid,
                "issuedByName" to audit.name,
                "usedByUid" to "",
                "usedByEmail" to "",
                "usedAtMillis" to 0L,
                "expiresAtMillis" to expiresAtMillis,
                "note" to cleanNote,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roleCodesCol().document(codeHash).set(payload).await()
            Result.success(
                GeneratedActivationCodeResult(
                    plaintextCode = plaintext,
                    record = RoleActivationCode(
                        id = codeHash,
                        codeHash = codeHash,
                        codePreview = preview,
                        role = role.name,
                        status = "ACTIVE",
                        assignedEmail = "",
                        issuedByUid = actorUid,
                        issuedByName = audit.name,
                        expiresAtMillis = expiresAtMillis,
                        note = cleanNote
                    )
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun revokeRoleActivationCode(codeHash: String): Result<Unit> {
        val path = "role_activation_codes/$codeHash"
        return try {
            val actorUid = requireUserId()
            check(isAdminActor(actorUid)) { "Only an Admin can revoke activation codes." }
            require(codeHash.matches(Regex("^[a-f0-9]{64}$"))) { "Invalid activation code reference." }
            val snap = roleCodesCol().document(codeHash).get().await()
            val existingStatus = snap.getString("status")
            check(snap.exists()) { "Activation code not found." }
            check(existingStatus == "ACTIVE") { "Only active codes can be revoked." }
            roleCodesCol().document(codeHash).update(
                mapOf(
                    "status" to "REVOKED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun regenerateRoleActivationCode(
        oldCodeHash: String,
        role: UserRole,
        expiresInDays: Int?,
        note: String
    ): Result<GeneratedActivationCodeResult> {
        val path = "role_activation_codes"
        return try {
            val actorUid = requireUserId()
            check(isAdminActor(actorUid)) { "Only an Admin can regenerate activation codes." }
            val audit = resolveActorAudit(actorUid)
            val plaintext = ActivationCodeCrypto.generateRoleActivationCode()
            val normalized = ActivationCodeCrypto.normalizeCode(plaintext)
            val newHash = ActivationCodeCrypto.sha256Hex(normalized)
            val preview = ActivationCodeCrypto.maskPreview(plaintext)
            val nowMillis = System.currentTimeMillis()
            val expiresAtMillis = if (expiresInDays != null && expiresInDays > 0) {
                nowMillis + expiresInDays.toLong() * 86_400_000L
            } else 0L
            val cleanNote = note.trim().take(300)

            val batch = db.batch()
            if (oldCodeHash.matches(Regex("^[a-f0-9]{64}$"))) {
                val oldSnap = roleCodesCol().document(oldCodeHash).get().await()
                if (oldSnap.exists() && oldSnap.getString("status") == "ACTIVE") {
                    batch.update(
                        roleCodesCol().document(oldCodeHash),
                        mapOf(
                            "status" to "REVOKED",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            val payload = mapOf(
                "codeHash" to newHash,
                "codePreview" to preview,
                "role" to role.name,
                "status" to "ACTIVE",
                "assignedEmail" to "",
                "issuedByUid" to actorUid,
                "issuedByName" to audit.name,
                "usedByUid" to "",
                "usedByEmail" to "",
                "usedAtMillis" to 0L,
                "expiresAtMillis" to expiresAtMillis,
                "note" to cleanNote,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(roleCodesCol().document(newHash), payload)
            batch.commit().await()
            Result.success(
                GeneratedActivationCodeResult(
                    plaintextCode = plaintext,
                    record = RoleActivationCode(
                        id = newHash,
                        codeHash = newHash,
                        codePreview = preview,
                        role = role.name,
                        status = "ACTIVE",
                        assignedEmail = "",
                        issuedByUid = actorUid,
                        issuedByName = audit.name,
                        expiresAtMillis = expiresAtMillis,
                        note = cleanNote
                    )
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateRoleActivationCodeNote(
        codeHash: String,
        note: String
    ): Result<Unit> {
        val path = "role_activation_codes/$codeHash"
        return try {
            val actorUid = requireUserId()
            check(isAdminActor(actorUid)) { "Only an Admin can edit activation code notes." }
            require(codeHash.matches(Regex("^[a-f0-9]{64}$"))) { "Invalid activation code reference." }
            val snap = roleCodesCol().document(codeHash).get().await()
            check(snap.exists()) { "Activation code not found." }
            roleCodesCol().document(codeHash).update(
                mapOf(
                    "note" to note.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteRoleActivationCode(codeHash: String): Result<Unit> {
        val path = "role_activation_codes/$codeHash"
        return try {
            val actorUid = requireUserId()
            check(isAdminActor(actorUid)) { "Only an Admin can delete activation codes." }
            require(codeHash.matches(Regex("^[a-f0-9]{64}$"))) { "Invalid activation code reference." }
            val snap = roleCodesCol().document(codeHash).get().await()
            check(snap.exists()) { "Activation code not found." }
            check(snap.getString("status") != ActivationCodeStatus.USED.name) {
                "Used activation codes cannot be deleted."
            }
            roleCodesCol().document(codeHash).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun redeemRoleActivationCode(rawCode: String): Result<UserProfile> {
        val path = "role_activation_codes"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("Please sign in with Google before entering an activation code.")
            val uid = user.uid
            val normalized = ActivationCodeCrypto.normalizeCode(rawCode)
            require(normalized.matches(Regex("^AC[A-Z0-9]{8,16}$"))) {
                "Invalid activation code format."
            }
            val codeHash = ActivationCodeCrypto.sha256Hex(normalized)

            val existingProfile = try {
                userDoc(uid).get(Source.SERVER).await()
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
            if (existingProfile?.exists() == true) {
                val existingObj = existingProfile.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existingObj != null) {
                    return Result.success(existingObj)
                }
            }

            val now = System.currentTimeMillis()
            val attemptSnap = try {
                activationAttemptDoc(uid).get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                    throw IllegalStateException("Internet connection required to verify and activate your code.", e)
                }
                try {
                    activationAttemptDoc(uid).get().await()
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

            val codeSnap = try {
                roleCodesCol().document(codeHash).get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                    throw IllegalStateException("Internet connection required to verify and activate your code.", e)
                }
                throw e
            }
            if (!codeSnap.exists()) {
                throw IllegalArgumentException("Activation code not found or invalid. Check the code with your Admin.")
            }
            val codeRecord = codeSnap.toObject(
                RoleActivationCode::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: throw IllegalArgumentException("Invalid activation code record.")

            when (codeRecord.status) {
                "REVOKED" -> throw IllegalArgumentException("This activation code has been revoked by an Admin.")
                "USED" -> throw IllegalArgumentException("This activation code has already been redeemed.")
            }
            if (codeRecord.expiresAtMillis > 0L && codeRecord.expiresAtMillis <= now) {
                throw IllegalArgumentException("This activation code has expired. Request a regenerated code from an Admin.")
            }

            val userEmail = (user.email ?: "").trim().take(150)

            val displayName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: userEmail.substringBefore("@").takeIf { it.isNotBlank() }
                ?: "Studio Member").take(100)
            val safeEmail = if (userEmail.length >= 3) userEmail else "member@crochetcraft.local"
            val assignedRole = codeRecord.roleEnum

            val batch = db.batch()
            batch.update(
                roleCodesCol().document(codeHash),
                mapOf(
                    "status" to "USED",
                    "usedByUid" to uid,
                    "usedByEmail" to safeEmail,
                    "usedAtMillis" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userDoc(uid),
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to safeEmail,
                    "role" to assignedRole.name,
                    "activationCodeHash" to codeHash,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (attemptSnap?.exists() == true) {
                batch.update(
                    activationAttemptDoc(uid),
                    mapOf(
                        "failedAttempts" to 0,
                        "lockoutTier" to 0,
                        "lockedUntilMillis" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            if (assignedRole == UserRole.ADMIN) {
                ensureWorkspacePointerIfMissing(uid, safeEmail)
            }

            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = displayName,
                    email = safeEmail,
                    role = assignedRole.name,
                    activationCodeHash = codeHash
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.WRITE, path)
            val msg = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Permission denied. Please verify your activation code or wait for your lockout cooldown to expire."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "Internet connection required to verify and activate your code."
                else -> e.localizedMessage ?: "Failed to redeem activation code."
            }
            Result.failure(IllegalArgumentException(msg, e))
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun getActivationAttemptState(uid: String): ActivationAttemptRecord? {
        return try {
            val snap = try {
                activationAttemptDoc(uid).get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                activationAttemptDoc(uid).get().await()
            }
            if (!snap.exists()) null
            else ActivationAttemptRecord(
                failedAttempts = (snap.getLong("failedAttempts") ?: 0L).toInt(),
                lockoutTier = (snap.getLong("lockoutTier") ?: 0L).toInt(),
                lockedUntilMillis = snap.getLong("lockedUntilMillis") ?: 0L
            )
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun recordFailedActivationAttempt(
        uid: String,
        failedAttempts: Int,
        lockoutTier: Int,
        lockedUntilMillis: Long
    ): Result<Unit> {
        val path = "activation_attempts/$uid"
        return try {
            val actorUid = requireUserId()
            check(actorUid == uid) { "UID mismatch" }
            val ref = activationAttemptDoc(uid)
            val snap = try {
                ref.get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ref.get().await()
            }
            val safeFailures = failedAttempts.coerceAtLeast(1).coerceAtMost(100)
            val safeTier = lockoutTier.coerceIn(0, 20)
            val safeUntil = lockedUntilMillis.coerceAtLeast(0L)
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "failedAttempts" to safeFailures,
                        "lockoutTier" to safeTier,
                        "lockedUntilMillis" to safeUntil,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val prevFailures = (snap.getLong("failedAttempts") ?: 0L).toInt()
                val nextFailures = maxOf(prevFailures + 1, safeFailures).coerceAtMost(100)
                val prevTier = (snap.getLong("lockoutTier") ?: 0L).toInt()
                val prevUntil = snap.getLong("lockedUntilMillis") ?: 0L
                val nextTier = maxOf(prevTier, safeTier)
                val nextUntil = maxOf(prevUntil, safeUntil)
                if (prevFailures >= 100 && nextTier <= prevTier && nextUntil <= prevUntil) {
                    return Result.success(Unit)
                }
                ref.update(
                    mapOf(
                        "failedAttempts" to nextFailures,
                        "lockoutTier" to nextTier,
                        "lockedUntilMillis" to nextUntil,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateUserRole(targetUid: String, newRole: UserRole): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val actorUid = requireUserId()
            // Safeguard 1: prevent accidental self-demotion of the active Admin account
            if (actorUid == targetUid && newRole != UserRole.ADMIN) {
                val currentSnap = userDoc(targetUid).get().await()
                if (currentSnap.getString("role") == UserRole.ADMIN.name) {
                    throw IllegalStateException(
                        "Safeguard: An Admin cannot demote their own active Admin role. Assign another verified Admin first."
                    )
                }
            }
            // Safeguard 2: prevent demoting the last remaining Admin in the users directory
            if (newRole != UserRole.ADMIN) {
                val targetSnap = userDoc(targetUid).get().await()
                if (targetSnap.getString("role") == UserRole.ADMIN.name) {
                    val admins = db.collection("users").whereEqualTo("role", UserRole.ADMIN.name).get().await()
                    val remainingAdmins = admins.documents.count { it.id != targetUid }
                    if (remainingAdmins == 0) {
                        throw IllegalStateException("Safeguard: At least one active Admin must remain enabled.")
                    }
                }
            }
            userDoc(targetUid).update(
                mapOf(
                    "role" to newRole.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateDisplayName(targetUid: String, displayName: String): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val actorUid = requireUserId()
            check(actorUid == targetUid) { "You can only update your own display name." }
            val trimmed = displayName.trim()
            require(trimmed.length in 1..100) { "Display name must be 1 to 100 characters" }
            userDoc(targetUid).update(
                mapOf(
                    "displayName" to trimmed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Categories ---
    override suspend fun getCategory(categoryId: String): Result<ToyCategory?> =
        getDocumentById("categories", categoryId) { categoriesCol(it) }

    override suspend fun addCategory(name: String): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/categories"
        return try {
            val actorUid = requireUserId()
            val workspaceUid = resolveWorkspaceUid()
            val actor = resolveActorAudit(actorUid)
            val trimmed = name.trim()
            require(trimmed.length in 1..60) { "Category name must be 1 to 60 characters" }
            val ref = categoriesCol(workspaceUid).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to workspaceUid,
                    "name" to trimmed,
                    "recordedByUid" to actor.uid,
                    "recordedByName" to actor.name,
                    "recordedByRole" to actor.role,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateCategory(categoryId: String, name: String, ownerUid: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/categories/$categoryId"
        return try {
            val targetUid = resolveWorkspaceUid(ownerUid)
            require(categoryId.isNotBlank()) { "Category ID is required" }
            val trimmed = name.trim()
            require(trimmed.length in 1..60) { "Category name must be 1 to 60 characters" }
            val ref = categoriesCol(targetUid).document(categoryId)
            path = ref.path
            ref.update(
                mapOf(
                    "name" to trimmed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteCategory(categoryId: String, ownerUid: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/categories/$categoryId"
        return try {
            val targetUid = resolveWorkspaceUid(ownerUid)
            val ref = categoriesCol(targetUid).document(categoryId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Materials ---
    override suspend fun getMaterial(materialId: String): Result<MaterialItem?> =
        getDocumentById("materials", materialId) { materialsCol(it) }

    override suspend fun saveMaterial(material: MaterialItem): Result<Unit> =
        saveMaterial(
            editingId = material.id.ifBlank { null },
            colourName = material.colourName,
            colourCode = material.colourCode,
            gramsUsed = material.gramsUsed,
            amountPerGram = material.amountPerGram,
            ownerUid = material.userId
        )

    override suspend fun saveMaterial(
        editingId: String?,
        colourName: String,
        colourCode: String,
        gramsUsed: Double,
        amountPerGram: Double,
        ownerUid: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/materials"
        return try {
            val actorUid = requireUserId()
            val trimmedName = colourName.trim()
            val trimmedCode = colourCode.trim()
            require(trimmedName.length in 1..80) { "Colour name is required (max 80 chars)" }
            require(trimmedCode.length in 1..30) { "Colour code is required (max 30 chars)" }
            require(gramsUsed > 0.0) { "Grams used must be greater than 0" }
            require(amountPerGram >= 0.0) { "Amount per gram must be 0 or greater" }
            val totalCost = Validators.calculateMaterialTotal(gramsUsed, amountPerGram)

            if (editingId.isNullOrBlank()) {
                val workspaceUid = resolveWorkspaceUid()
                val actor = resolveActorAudit(actorUid)
                val ref = materialsCol(workspaceUid).document()
                path = ref.path
                ref.set(
                    mapOf(
                        "userId" to workspaceUid,
                        "colourName" to trimmedName,
                        "colourCode" to trimmedCode,
                        "gramsUsed" to gramsUsed,
                        "amountPerGram" to amountPerGram,
                        "totalCost" to totalCost,
                        "recordedByUid" to actor.uid,
                        "recordedByName" to actor.name,
                        "recordedByRole" to actor.role,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val targetUid = resolveWorkspaceUid(ownerUid)
                val ref = materialsCol(targetUid).document(editingId)
                path = ref.path
                ref.update(
                    mapOf(
                        "colourName" to trimmedName,
                        "colourCode" to trimmedCode,
                        "gramsUsed" to gramsUsed,
                        "amountPerGram" to amountPerGram,
                        "totalCost" to totalCost,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (editingId == null) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteMaterial(materialId: String, ownerUid: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/materials/$materialId"
        return try {
            val targetUid = resolveWorkspaceUid(ownerUid)
            val ref = materialsCol(targetUid).document(materialId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Toys ---
    override suspend fun getToy(toyId: String): Result<Toy?> =
        getDocumentById("toys", toyId) { toysCol(it) }

    override suspend fun saveToy(toy: Toy): Result<Unit> =
        saveToy(
            editingId = toy.id.ifBlank { null },
            toyName = toy.toyName,
            toyCode = toy.toyCode,
            price = toy.price,
            photoUri = toy.photoUri,
            height = toy.height,
            heightUnit = toy.heightUnit,
            width = toy.width,
            widthUnit = toy.widthUnit,
            categoryId = toy.categoryId,
            categoryName = toy.categoryName,
            materialsUsed = toy.materialsUsed,
            ownerUid = toy.userId
        )

    override suspend fun saveToy(
        editingId: String?,
        toyName: String,
        toyCode: String,
        price: Double,
        photoUri: String?,
        height: Double,
        heightUnit: String,
        width: Double,
        widthUnit: String,
        categoryId: String,
        categoryName: String,
        materialsUsed: List<ToyMaterialEntry>,
        ownerUid: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/toys"
        return try {
            val actorUid = requireUserId()
            val cleanName = toyName.trim()
            val cleanCode = toyCode.trim().uppercase()
            val totalMaterialCost = Validators.calculateToyMaterialsTotal(materialsUsed)
            val cleanPhoto = photoUri?.trim()?.takeIf { it.isNotEmpty() }?.also {
                require(it.length <= PhotoSyncCodec.MAX_FIRESTORE_PHOTO_LENGTH) {
                    "Toy photo is too large to sync"
                }
            }
            require(cleanName.length in 1..100) { "Toy name is required" }
            require(cleanCode.matches(Regex("^[A-Z0-9]{1,30}$"))) { "Invalid Toy Code" }
            require(price > 0.0) { "Price must be positive" }
            require(height > 0.0 && width > 0.0) { "Dimensions must be positive" }
            require(heightUnit in listOf("cm", "in") && widthUnit in listOf("cm", "in")) { "Invalid unit" }
            require(categoryId.isNotBlank() && categoryName.isNotBlank()) { "Category is required" }
            require(materialsUsed.size <= 30) { "Maximum 30 materials per toy" }

            val materialMaps = materialsUsed.map { it.toMap() }
            if (editingId.isNullOrBlank()) {
                val workspaceUid = resolveWorkspaceUid()
                val actor = resolveActorAudit(actorUid)
                val ref = toysCol(workspaceUid).document()
                path = ref.path
                val payload = mapOf(
                    "userId" to workspaceUid,
                    "toyName" to cleanName,
                    "toyCode" to cleanCode,
                    "price" to price,
                    "photoUri" to cleanPhoto,
                    "height" to height,
                    "heightUnit" to heightUnit,
                    "width" to width,
                    "widthUnit" to widthUnit,
                    "categoryId" to categoryId,
                    "categoryName" to categoryName,
                    "materialsUsed" to materialMaps,
                    "totalMaterialCost" to totalMaterialCost,
                    "recordedByUid" to actor.uid,
                    "recordedByName" to actor.name,
                    "recordedByRole" to actor.role,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val targetUid = resolveWorkspaceUid(ownerUid)
                val ref = toysCol(targetUid).document(editingId)
                path = ref.path
                val updateMap = mutableMapOf<String, Any>(
                    "toyName" to cleanName,
                    "toyCode" to cleanCode,
                    "price" to price,
                    "height" to height,
                    "heightUnit" to heightUnit,
                    "width" to width,
                    "widthUnit" to widthUnit,
                    "categoryId" to categoryId,
                    "categoryName" to categoryName,
                    "materialsUsed" to materialMaps,
                    "totalMaterialCost" to totalMaterialCost,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanPhoto != null) {
                    updateMap["photoUri"] = cleanPhoto
                }
                ref.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (editingId == null) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun syncToyPhoto(
        toyId: String,
        ownerUid: String,
        encodedPhotoDataUri: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/toys/$toyId"
        return try {
            requireUserId()
            require(toyId.isNotBlank()) { "Toy ID is required" }
            val cleanPhoto = encodedPhotoDataUri.trim()
            require(cleanPhoto.isNotEmpty() && cleanPhoto.length <= PhotoSyncCodec.MAX_FIRESTORE_PHOTO_LENGTH) {
                "Invalid synced toy photo payload"
            }
            val targetUid = resolveWorkspaceUid(ownerUid)
            val ref = toysCol(targetUid).document(toyId)
            path = ref.path
            ref.update(
                mapOf(
                    "photoUri" to cleanPhoto,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteToy(toyId: String, ownerUid: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/toys/$toyId"
        return try {
            val targetUid = resolveWorkspaceUid(ownerUid)
            val ref = toysCol(targetUid).document(toyId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Artisans ---
    override suspend fun getArtisan(artisanId: String): Result<Artisan?> =
        getDocumentById("artisans", artisanId) { artisansCol(it) }

    override suspend fun saveArtisan(artisan: Artisan): Result<Unit> =
        saveArtisan(
            editingId = artisan.id.ifBlank { null },
            photoUri = artisan.photoUri,
            artisanName = artisan.artisanName,
            mobileNo = artisan.mobileNo,
            itsNo = artisan.itsNo,
            panNo = artisan.panNo,
            aadharNumber = artisan.aadharNumber,
            accountHolderName = artisan.accountHolderName,
            bankName = artisan.bankName,
            accountNo = artisan.accountNo,
            branch = artisan.branch,
            ifscCode = artisan.ifscCode,
            backupContactName = artisan.backupContactName,
            backupContactNumber = artisan.backupContactNumber,
            artisanEmail = artisan.artisanEmail,
            dobMillis = artisan.dobMillis,
            warasMillis = artisan.warasMillis,
            active = artisan.active,
            ownerUid = artisan.userId
        )

    override suspend fun saveArtisan(
        editingId: String?,
        photoUri: String?,
        artisanName: String,
        mobileNo: String,
        itsNo: String,
        panNo: String,
        aadharNumber: String,
        accountHolderName: String,
        bankName: String,
        accountNo: String,
        branch: String,
        ifscCode: String,
        backupContactName: String,
        backupContactNumber: String,
        artisanEmail: String,
        dobMillis: Long?,
        warasMillis: Long?,
        active: Boolean,
        ownerUid: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/artisans"
        return try {
            val actorUid = requireUserId()
            val cleanPhoto = photoUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
            val cleanPan = panNo.trim().uppercase()
            val cleanAadhar = aadharNumber.trim()
            val cleanIfsc = ifscCode.trim().uppercase()
            val cleanEmail = artisanEmail.trim().take(150)
            val dobError = BirthdayWishEngine.validateDobMillis(dobMillis)
            require(dobError == null) { dobError ?: "Invalid date of birth" }
            require(artisanName.trim().isNotEmpty()) { "Artisan name is required" }
            require(mobileNo.trim().matches(Regex("^[0-9]{10}$"))) { "Invalid mobile number" }
            require(itsNo.trim().isNotEmpty()) { "ITS No. is required" }
            require(cleanPan.matches(Regex("^[A-Z]{5}[0-9]{4}[A-Z]$"))) { "Invalid PAN" }
            require(cleanAadhar.matches(Regex("^[0-9]{12}$"))) { "Invalid Aadhar Number" }
            require(accountHolderName.trim().isNotEmpty() && bankName.trim().isNotEmpty()) { "Bank info required" }
            require(accountNo.trim().matches(Regex("^[0-9]{6,24}$"))) { "Invalid account number" }
            require(branch.trim().isNotEmpty()) { "Branch is required" }
            require(cleanIfsc.matches(Regex("^[A-Z]{4}0[A-Z0-9]{6}$"))) { "Invalid IFSC" }
            require(backupContactName.trim().isNotEmpty()) { "Backup contact name required" }
            require(backupContactNumber.trim().matches(Regex("^[0-9]{10}$"))) { "Invalid backup contact number" }

            if (editingId.isNullOrBlank()) {
                val workspaceUid = resolveWorkspaceUid()
                val actor = resolveActorAudit(actorUid)
                val ref = artisansCol(workspaceUid).document()
                path = ref.path
                val payload = mapOf(
                    "userId" to workspaceUid,
                    "photoUri" to cleanPhoto,
                    "artisanName" to artisanName.trim(),
                    "mobileNo" to mobileNo.trim(),
                    "dobMillis" to dobMillis,
                    "warasMillis" to warasMillis,
                    "itsNo" to itsNo.trim(),
                    "panNo" to cleanPan,
                    "aadharNumber" to cleanAadhar,
                    "accountHolderName" to accountHolderName.trim(),
                    "bankName" to bankName.trim(),
                    "accountNo" to accountNo.trim(),
                    "branch" to branch.trim(),
                    "ifscCode" to cleanIfsc,
                    "backupContactName" to backupContactName.trim(),
                    "backupContactNumber" to backupContactNumber.trim(),
                    "artisanEmail" to cleanEmail,
                    "active" to active,
                    "recordedByUid" to actor.uid,
                    "recordedByName" to actor.name,
                    "recordedByRole" to actor.role,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
                syncSingleArtisanBirthday(
                    ownerUid = workspaceUid,
                    artisanId = ref.id,
                    artisanName = artisanName.trim(),
                    dobMillis = dobMillis,
                    warasMillis = warasMillis,
                    active = active
                )
                linkUnmatchedHtOfficePayments(workspaceUid, ref.id, accountNo.trim())
            } else {
                val targetUid = resolveWorkspaceUid(ownerUid)
                val ref = artisansCol(targetUid).document(editingId)
                path = ref.path
                val updateMap = mutableMapOf<String, Any>(
                    "artisanName" to artisanName.trim(),
                    "mobileNo" to mobileNo.trim(),
                    "itsNo" to itsNo.trim(),
                    "panNo" to cleanPan,
                    "aadharNumber" to cleanAadhar,
                    "accountHolderName" to accountHolderName.trim(),
                    "bankName" to bankName.trim(),
                    "accountNo" to accountNo.trim(),
                    "branch" to branch.trim(),
                    "ifscCode" to cleanIfsc,
                    "backupContactName" to backupContactName.trim(),
                    "backupContactNumber" to backupContactNumber.trim(),
                    "artisanEmail" to cleanEmail,
                    "active" to active,
                    "dobMillis" to (dobMillis ?: FieldValue.delete()),
                    "warasMillis" to (warasMillis ?: FieldValue.delete()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanPhoto != null) {
                    updateMap["photoUri"] = cleanPhoto
                }
                ref.update(updateMap).await()
                syncSingleArtisanBirthday(
                    ownerUid = targetUid,
                    artisanId = editingId,
                    artisanName = artisanName.trim(),
                    dobMillis = dobMillis,
                    warasMillis = warasMillis,
                    active = active
                )
                linkUnmatchedHtOfficePayments(targetUid, editingId, accountNo.trim())
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (editingId == null) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun setArtisanActive(artisanId: String, active: Boolean, ownerUid: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/artisans/$artisanId"
        return try {
            val targetUid = resolveWorkspaceUid(ownerUid)
            val ref = artisansCol(targetUid).document(artisanId)
            path = ref.path
            ref.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                val birthdayRef = artisanBirthdaysCol(targetUid).document(artisanId)
                if (birthdayRef.get().await().exists()) {
                    birthdayRef.update(
                        mapOf(
                            "active" to active,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteArtisan(artisanId: String, ownerUid: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/artisans/$artisanId"
        return try {
            val targetUid = resolveWorkspaceUid(ownerUid)
            val ref = artisansCol(targetUid).document(artisanId)
            path = ref.path
            ref.delete().await()
            runCatching {
                artisanBirthdaysCol(targetUid).document(artisanId).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun syncArtisanBirthdays(artisans: List<Artisan>): Result<Unit> {
        return try {
            val actorUid = requireUserId()
            val withCelebration = artisans.filter {
                it.id.isNotBlank() && (it.dobMillis != null || it.warasMillis != null)
            }
            if (withCelebration.isEmpty()) return Result.success(Unit)
            val existingByOwnerAndId = mutableMapOf<String, Pair<Long?, Long?>>()
            val workspaceUid = resolveWorkspaceUid()
            val owners = (withCelebration.mapNotNull { it.userId.takeIf(String::isNotBlank) } + workspaceUid).distinct()
            for (owner in owners) {
                runCatching {
                    artisanBirthdaysCol(owner).get().await().documents.forEach { doc ->
                        existingByOwnerAndId["$owner/${doc.id}"] =
                            doc.getLong("dobMillis") to doc.getLong("warasMillis")
                    }
                }
            }
            for (chunk in withCelebration.chunked(200)) {
                val batch = db.batch()
                var writes = 0
                for (artisan in chunk) {
                    val targetOwner = artisan.userId.ifBlank { workspaceUid }
                    val key = "$targetOwner/${artisan.id}"
                    val currentDates = artisan.dobMillis to artisan.warasMillis
                    if (!existingByOwnerAndId.containsKey(key) || existingByOwnerAndId[key] != currentDates) {
                        val payload = buildArtisanBirthdayPayload(
                            ownerUid = targetOwner,
                            artisanId = artisan.id,
                            artisanName = artisan.artisanName,
                            dobMillis = artisan.dobMillis,
                            warasMillis = artisan.warasMillis,
                            active = artisan.active
                        )
                        batch.set(artisanBirthdaysCol(targetOwner).document(artisan.id), payload)
                        writes++
                    }
                }
                if (writes > 0) {
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildArtisanBirthdayPayload(
        ownerUid: String,
        artisanId: String,
        artisanName: String,
        dobMillis: Long?,
        warasMillis: Long?,
        active: Boolean
    ): Map<String, Any> {
        val cleanName = artisanName.trim().take(100).ifBlank { "Artisan" }
        val map = mutableMapOf<String, Any>(
            "userId" to ownerUid,
            "artisanId" to artisanId,
            "artisanName" to cleanName,
            "active" to active,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (dobMillis != null) {
            map["dobMillis"] = dobMillis
        }
        if (warasMillis != null) {
            map["warasMillis"] = warasMillis
        }
        return map
    }

    private suspend fun syncSingleArtisanBirthday(
        ownerUid: String,
        artisanId: String,
        artisanName: String,
        dobMillis: Long?,
        warasMillis: Long?,
        active: Boolean
    ) {
        if (artisanId.isBlank()) return
        runCatching {
            val birthdayRef = artisanBirthdaysCol(ownerUid).document(artisanId)
            if (dobMillis != null || warasMillis != null) {
                birthdayRef.set(
                    buildArtisanBirthdayPayload(
                        ownerUid = ownerUid,
                        artisanId = artisanId,
                        artisanName = artisanName,
                        dobMillis = dobMillis,
                        warasMillis = warasMillis,
                        active = active
                    )
                ).await()
            } else if (birthdayRef.get().await().exists()) {
                birthdayRef.delete().await()
            }
        }
    }

    // --- Orders ---
    override suspend fun getOrder(orderId: String): Result<ToyOrder?> =
        getDocumentById("orders", orderId) { ordersCol(it) }

    override suspend fun createOrder(
        orderCode: String,
        orderDateMillis: Long,
        toy: Toy,
        quantity: Long,
        desiredDispatchDateMillis: Long
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/orders"
        return try {
            val actorUid = requireUserId()
            val workspaceUid = resolveWorkspaceUid()
            val actor = resolveActorAudit(actorUid)
            require(orderCode.isNotBlank()) { "Order code required" }
            require(quantity > 0L) { "Order quantity must be positive" }
            require(desiredDispatchDateMillis >= orderDateMillis) { "Dispatch date must be on or after order date" }
            val ref = ordersCol(workspaceUid).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to workspaceUid,
                    "orderCode" to orderCode,
                    "orderDateMillis" to orderDateMillis,
                    "toyId" to toy.id,
                    "toyName" to toy.toyName,
                    "toyCode" to toy.toyCode,
                    "categoryName" to toy.categoryName,
                    "unitPrice" to toy.price,
                    "quantity" to quantity,
                    "assignedQty" to 0L,
                    "dispatchedQty" to 0L,
                    "desiredDispatchDateMillis" to desiredDispatchDateMillis,
                    "status" to OrderStatus.PENDING.name,
                    "recordedByUid" to actor.uid,
                    "recordedByName" to actor.name,
                    "recordedByRole" to actor.role,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(orderCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateOrder(order: ToyOrder): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/orders/${order.id}"
        return try {
            val actorUid = requireUserId()
            val actorIsAdmin = requireOrderManagerOrAdminActor(actorUid)
            val targetUid = resolveWorkspaceUid(order.userId)
            val workspaceUid = resolveWorkspaceUid()
            require(order.id.isNotBlank()) { "Order ID is required" }
            require(order.orderDateMillis > 0L) { "Order date is required" }
            require(order.quantity > 0L) { "Order quantity must be positive" }
            require(order.desiredDispatchDateMillis >= order.orderDateMillis) {
                "Dispatch date must be on or after order date"
            }

            val ref = ordersCol(targetUid).document(order.id)
            path = ref.path
            val existingOrder = ref.get().await().toObject(ToyOrder::class.java)
                ?: throw IllegalStateException("Order not found")

            if (existingOrder.statusEnum == OrderStatus.DISPATCHED && !actorIsAdmin) {
                throw IllegalStateException("Only Admin can edit an already Dispatched order.")
            }

            require(order.quantity >= existingOrder.assignedQty) {
                "Order quantity (${order.quantity}) cannot be less than assigned qty (${existingOrder.assignedQty})"
            }
            require(order.quantity >= existingOrder.dispatchedQty) {
                "Order quantity (${order.quantity}) cannot be less than dispatched qty (${existingOrder.dispatchedQty})"
            }
            if (existingOrder.assignedQty > 0L || existingOrder.dispatchedQty > 0L) {
                require(order.toyId.trim() == existingOrder.toyId) {
                    "Toy cannot be changed once artisan placements or dispatches exist"
                }
            }

            val computedStatus = Validators.computeOrderStatus(
                quantity = order.quantity,
                assignedQty = existingOrder.assignedQty,
                dispatchedQty = existingOrder.dispatchedQty
            )
            val dispatchDay = DispatchCalendarEngine.resolveDispatchDateMillis(
                assignmentDesiredDispatchMillis = 0L,
                orderDesiredDispatchMillis = order.desiredDispatchDateMillis,
                artisanOrderDateMillis = order.orderDateMillis
            )
            val (activeFrom, activeUntil) = DispatchCalendarEngine.computeReminderWindow(dispatchDay)

            val ownersToSync = listOfNotNull(targetUid, workspaceUid.takeIf { it != targetUid && actorIsAdmin }).distinct()
            val batch = db.batch()
            batch.update(
                ref,
                mapOf(
                    "orderDateMillis" to order.orderDateMillis,
                    "toyId" to order.toyId.trim(),
                    "toyName" to order.toyName.trim(),
                    "toyCode" to order.toyCode.trim().uppercase(),
                    "categoryName" to order.categoryName.trim(),
                    "unitPrice" to order.unitPrice,
                    "quantity" to order.quantity,
                    "assignedQty" to existingOrder.assignedQty,
                    "dispatchedQty" to existingOrder.dispatchedQty,
                    "desiredDispatchDateMillis" to dispatchDay,
                    "status" to computedStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            for (ownerId in ownersToSync) {
                val linkedAssignments = assignmentsCol(ownerId).whereEqualTo("orderId", order.id).get().await()
                val linkedReminders = dispatchRemindersCol(ownerId).whereEqualTo("orderId", order.id).get().await()
                val existingReminderIds = linkedReminders.documents.map { it.id }.toSet()

                linkedAssignments.documents.forEach { doc ->
                    val asg = doc.toObject(ArtisanAssignment::class.java)
                    batch.update(
                        doc.reference,
                        mapOf(
                            "toyName" to order.toyName.trim(),
                            "categoryName" to order.categoryName.trim(),
                            "desiredDispatchDateMillis" to dispatchDay,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val remRef = dispatchRemindersCol(ownerId).document(doc.id)
                    if (asg != null && asg.pendingBalanceQty > 0L && computedStatus != OrderStatus.DISPATCHED) {
                        if (doc.id in existingReminderIds) {
                            batch.update(
                                remRef,
                                mapOf(
                                    "toyName" to order.toyName.trim(),
                                    "pendingQty" to asg.pendingBalanceQty,
                                    "dispatchDateMillis" to dispatchDay,
                                    "activeFromMillis" to activeFrom,
                                    "activeUntilMillis" to activeUntil,
                                    "status" to "ACTIVE",
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        } else {
                            batch.set(
                                remRef,
                                buildReminderPayload(
                                    uid = ownerId,
                                    artisanId = asg.artisanId,
                                    artisanName = asg.artisanName,
                                    assignmentId = doc.id,
                                    orderId = order.id,
                                    orderCode = existingOrder.orderCode,
                                    toyName = order.toyName.trim(),
                                    pendingQty = asg.pendingBalanceQty,
                                    dispatchDateMillis = dispatchDay,
                                    activeFromMillis = activeFrom,
                                    activeUntilMillis = activeUntil
                                )
                            )
                        }
                    } else if (doc.id in existingReminderIds) {
                        batch.delete(remRef)
                    }
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteOrder(
        orderId: String,
        ownerUid: String,
        extraAssignmentOwnerUids: List<String>
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/orders/$orderId"
        return try {
            val actorUid = requireUserId()
            val actorIsAdmin = requireOrderManagerOrAdminActor(actorUid)
            val targetUid = resolveWorkspaceUid(ownerUid)
            val ref = ordersCol(targetUid).document(orderId)
            path = ref.path
            val existingOrder = ref.get().await().toObject(ToyOrder::class.java)
            if (existingOrder != null &&
                (existingOrder.statusEnum == OrderStatus.DISPATCHED || existingOrder.dispatchedQty > 0L) &&
                !actorIsAdmin
            ) {
                throw IllegalStateException("Only Admin can delete an order with recorded dispatches.")
            }

            val ownersToClean = buildList {
                add(targetUid)
                if (actorIsAdmin) {
                    extraAssignmentOwnerUids.filter { it.isNotBlank() }.forEach { add(it) }
                }
            }.distinct()

            val batch = db.batch()
            batch.delete(ref)
            for (ownerId in ownersToClean) {
                val linkedReminders = dispatchRemindersCol(ownerId).whereEqualTo("orderId", orderId).get().await()
                val linkedAssignments = assignmentsCol(ownerId).whereEqualTo("orderId", orderId).get().await()
                val linkedProgressEvents = progressEventsCol(ownerId).whereEqualTo("orderId", orderId).get().await()
                linkedReminders.documents.forEach { batch.delete(it.reference) }
                linkedProgressEvents.documents.forEach { batch.delete(it.reference) }
                linkedAssignments.documents.forEach { doc ->
                    batch.delete(dispatchRemindersCol(ownerId).document(doc.id))
                    batch.delete(doc.reference)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Order Placement to Artisans (Atomic Batch) ---
    override suspend fun getAssignment(assignmentId: String): Result<ArtisanAssignment?> =
        getDocumentById("assignments", assignmentId) { assignmentsCol(it) }

    override suspend fun placeOrderToArtisans(
        order: ToyOrder,
        artisanOrderDateMillis: Long,
        drafts: List<AssignmentPlacementDraft>,
        defaultLeadTimeDays: Int
    ): Result<Unit> {
        val uidSnapshot = auth.currentUser?.uid ?: "unauth"
        val path = "users/$uidSnapshot/assignments"
        return try {
            val actorUid = requireUserId()
            val workspaceUid = resolveWorkspaceUid()
            val actor = resolveActorAudit(actorUid)
            require(drafts.isNotEmpty()) { "Add at least one artisan assignment" }
            val totalNewAssign = drafts.sumOf { it.qtyAssigned }
            require(totalNewAssign > 0L) { "Assigned quantity must be positive" }
            require(totalNewAssign <= order.pendingToAssignQty) {
                "Assigned qty ($totalNewAssign) exceeds pending order qty (${order.pendingToAssignQty})"
            }

            val dispatchDay = DispatchCalendarEngine.resolveDispatchDateMillis(
                assignmentDesiredDispatchMillis = 0L,
                orderDesiredDispatchMillis = order.desiredDispatchDateMillis,
                artisanOrderDateMillis = artisanOrderDateMillis,
                defaultLeadTimeDays = defaultLeadTimeDays
            )
            val (activeFrom, activeUntil) = DispatchCalendarEngine.computeReminderWindow(dispatchDay)

            val batch = db.batch()
            drafts.forEach { draft ->
                val targetAsgUid = draft.artisan.userId.ifBlank { workspaceUid }
                val assignRef = assignmentsCol(targetAsgUid).document()
                val unitCost = Validators.roundCurrency(draft.unitMaterialCost.coerceAtLeast(0.0))
                val assignedMatCost = Validators.roundCurrency(unitCost * draft.qtyAssigned)
                batch.set(
                    assignRef,
                    mapOf(
                        "userId" to targetAsgUid,
                        "artisanOrderDateMillis" to artisanOrderDateMillis,
                        "orderId" to order.id,
                        "orderCode" to order.orderCode,
                        "toyId" to order.toyId,
                        "toyName" to order.toyName,
                        "categoryName" to order.categoryName,
                        "artisanId" to draft.artisan.id,
                        "artisanName" to draft.artisan.artisanName,
                        "qtyAssigned" to draft.qtyAssigned,
                        "completedQty" to 0L,
                        "unitMaterialCost" to unitCost,
                        "assignedMaterialCost" to assignedMatCost,
                        "amountPaid" to 0.0,
                        "desiredDispatchDateMillis" to dispatchDay,
                        "recordedByUid" to actor.uid,
                        "recordedByName" to actor.name,
                        "recordedByRole" to actor.role,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    dispatchRemindersCol(targetAsgUid).document(assignRef.id),
                    buildReminderPayload(
                        uid = targetAsgUid,
                        artisanId = draft.artisan.id,
                        artisanName = draft.artisan.artisanName,
                        assignmentId = assignRef.id,
                        orderId = order.id,
                        orderCode = order.orderCode,
                        toyName = order.toyName,
                        pendingQty = draft.qtyAssigned,
                        dispatchDateMillis = dispatchDay,
                        activeFromMillis = activeFrom,
                        activeUntilMillis = activeUntil
                    )
                )
            }

            val newAssignedTotal = order.assignedQty + totalNewAssign
            val newStatus = Validators.computeOrderStatus(order.quantity, newAssignedTotal, order.dispatchedQty)
            val orderOwnerUid = order.userId.ifBlank { workspaceUid }
            val orderRef = ordersCol(orderOwnerUid).document(order.id)
            batch.update(
                orderRef,
                mapOf(
                    "assignedQty" to newAssignedTotal,
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteAssignment(
        assignmentId: String,
        ownerUid: String,
        orderOwnerUid: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/assignments/$assignmentId"
        return try {
            val actorUid = requireUserId()
            val actorIsAdmin = requireOrderManagerOrAdminActor(actorUid)
            val targetUid = resolveWorkspaceUid(ownerUid)
            require(assignmentId.isNotBlank()) { "Assignment ID is required" }
            val ref = assignmentsCol(targetUid).document(assignmentId)
            val remRef = dispatchRemindersCol(targetUid).document(assignmentId)
            path = ref.path
            val snap = ref.get().await()
            val assignment = snap.toObject(ArtisanAssignment::class.java)
            if (assignment == null) {
                val batch = db.batch()
                batch.delete(ref)
                batch.delete(remRef)
                batch.commit().await()
                return Result.success(Unit)
            }
            if (assignment.completedQty > 0L && !actorIsAdmin) {
                throw IllegalStateException("Only Admin can delete an assignment with completed dispatches.")
            }
            val batch = db.batch()
            batch.delete(ref)
            batch.delete(remRef)
            if (assignment.orderId.isNotBlank() && assignment.qtyAssigned > 0L) {
                val resolvedOrderOwner = orderOwnerUid.ifBlank { targetUid }
                val orderRef = ordersCol(resolvedOrderOwner).document(assignment.orderId)
                val order = orderRef.get().await().toObject(ToyOrder::class.java)
                if (order != null) {
                    val newAssigned = (order.assignedQty - assignment.qtyAssigned).coerceAtLeast(0L)
                    val newDispatched = (order.dispatchedQty - assignment.completedQty).coerceAtLeast(0L)
                    val newStatus = Validators.computeOrderStatus(order.quantity, newAssigned, newDispatched)
                    batch.update(
                        orderRef,
                        mapOf(
                            "assignedQty" to newAssigned,
                            "dispatchedQty" to newDispatched,
                            "status" to newStatus.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Artisan Payment Collections (Atomic Batch updating Assignments + Collection Log) ---
    override suspend fun getArtisanCollection(collectionId: String): Result<ArtisanPaymentCollection?> =
        getDocumentById("artisan_collections", collectionId) { artisanCollectionsCol(it) }

    override suspend fun recordArtisanCollection(
        artisan: Artisan,
        assignment: ArtisanAssignment,
        amount: Double,
        collectionDateMillis: Long,
        paymentMode: PaymentMode,
        remarks: String,
        currentPaidAmount: Double
    ): Result<String> {
        val uidSnapshot = auth.currentUser?.uid ?: "unauth"
        var path = "users/$uidSnapshot/artisan_collections"
        return try {
            val actorUid = requireUserId()
            val targetUid = assignment.userId.ifBlank { artisan.userId }.ifBlank { resolveWorkspaceUid() }
            val actor = resolveActorAudit(actorUid)
            val roundedAmount = Validators.roundCurrency(amount)
            require(roundedAmount > 0.0) { "Collection amount must be greater than 0" }
            require(collectionDateMillis > 0L) { "Collection date is required" }
            val cleanRemarks = remarks.trim().take(300)

            val batch = db.batch()
            val collectionRef = artisanCollectionsCol(targetUid).document()
            path = collectionRef.path
            batch.set(
                collectionRef,
                mapOf(
                    "userId" to targetUid,
                    "artisanId" to artisan.id,
                    "artisanName" to artisan.artisanName,
                    "assignmentId" to assignment.id,
                    "orderId" to assignment.orderId,
                    "orderCode" to assignment.orderCode,
                    "toyName" to assignment.toyName,
                    "amount" to roundedAmount,
                    "collectionDateMillis" to collectionDateMillis,
                    "paymentMode" to paymentMode.name,
                    "remarks" to cleanRemarks,
                    "verificationStatus" to "VERIFIED",
                    "submittedByRole" to actor.role,
                    "submittedByUid" to actor.uid,
                    "verifiedByUid" to actor.uid,
                    "verifiedAtMillis" to System.currentTimeMillis(),
                    "verificationNote" to "Recorded on Mother App by ${actor.name}",
                    "recordedByUid" to actor.uid,
                    "recordedByName" to actor.name,
                    "recordedByRole" to actor.role,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val newPaidTotal = Validators.roundCurrency(
                maxOf(currentPaidAmount, assignment.amountPaid) + roundedAmount
            )
            batch.update(
                assignmentsCol(targetUid).document(assignment.id),
                mapOf(
                    "amountPaid" to newPaidTotal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(collectionRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteArtisanCollection(collectionId: String, ownerUid: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/artisan_collections/$collectionId"
        return try {
            val targetUid = resolveWorkspaceUid(ownerUid)
            require(collectionId.isNotBlank()) { "Collection ID is required" }
            val ref = artisanCollectionsCol(targetUid).document(collectionId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Order Dispatch (Atomic Batch updating Assignments + Orders) ---
    override suspend fun getDispatch(dispatchId: String): Result<OrderDispatch?> =
        getDocumentById("dispatches", dispatchId) { dispatchesCol(it) }

    override suspend fun createDispatch(
        dispatchCode: String,
        dispatchDateMillis: Long,
        dispatchCity: String,
        dispatchedBy: String,
        bundleWeightKg: Double,
        courierCharges: Double,
        bundlePhotoUri: String?,
        receiptUri: String?,
        receiptName: String?,
        entries: List<DispatchEntryDraft>,
        allOrders: List<ToyOrder>
    ): Result<String> {
        val uidSnapshot = auth.currentUser?.uid ?: "unauth"
        var path = "users/$uidSnapshot/dispatches"
        return try {
            val actorUid = requireUserId()
            val workspaceUid = resolveWorkspaceUid()
            val actor = resolveActorAudit(actorUid)
            require(dispatchCity.trim().isNotEmpty()) { "Dispatch city is required" }
            require(dispatchedBy.trim().isNotEmpty()) { "Dispatched by name is required" }
            require(bundleWeightKg > 0.0) { "Bundle weight must be greater than 0" }
            require(courierCharges >= 0.0) { "Courier charges must be 0 or greater" }
            require(entries.isNotEmpty() && entries.size <= 30) { "Add between 1 and 30 dispatch entries" }

            // Aggregate quantities per assignment in case same assignment is picked twice
            val groupedByAssignment = entries.groupBy { it.assignment.id }
            groupedByAssignment.forEach { (_, list) ->
                val target = list.first().assignment
                val totalNow = list.sumOf { it.completedNowQty }
                require(totalNow > 0L) { "Completed quantity must be positive" }
                require(totalNow <= target.pendingBalanceQty) {
                    "Completed qty ($totalNow) exceeds balance (${target.pendingBalanceQty}) for ${target.orderCode}"
                }
            }

            val lineItems = entries.map { entry ->
                val remainingBefore = entry.assignment.pendingBalanceQty
                val balanceAfter = (remainingBefore - entry.completedNowQty).coerceAtLeast(0L)
                DispatchLineItem(
                    assignmentId = entry.assignment.id,
                    orderId = entry.assignment.orderId,
                    orderCode = entry.assignment.orderCode,
                    artisanId = entry.assignment.artisanId,
                    artisanName = entry.assignment.artisanName,
                    toyId = entry.assignment.toyId,
                    toyName = entry.assignment.toyName,
                    assignedQty = remainingBefore,
                    completedQty = entry.completedNowQty,
                    balanceQty = balanceAfter
                )
            }
            val totalCompletedQty = lineItems.sumOf { it.completedQty }

            val batch = db.batch()
            val dispatchRef = dispatchesCol(workspaceUid).document()
            path = dispatchRef.path
            val dispatchPayload = mapOf(
                "userId" to workspaceUid,
                "dispatchCode" to dispatchCode,
                "dispatchDateMillis" to dispatchDateMillis,
                "dispatchCity" to dispatchCity.trim(),
                "dispatchedBy" to dispatchedBy.trim(),
                "bundleWeightKg" to bundleWeightKg,
                "courierCharges" to Validators.roundCurrency(courierCharges),
                "bundlePhotoUri" to bundlePhotoUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
                "receiptUri" to receiptUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
                "receiptName" to receiptName?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                "items" to lineItems.map { it.toMap() },
                "totalCompletedQty" to totalCompletedQty,
                "recordedByUid" to actor.uid,
                "recordedByName" to actor.name,
                "recordedByRole" to actor.role,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(dispatchRef, dispatchPayload)

            // Update each assignment's completedQty + sync or remove its dispatch reminder
            val ordersById = allOrders.associateBy { it.id }
            for ((assignmentId, list) in groupedByAssignment) {
                val target = list.first().assignment
                val targetAsgUid = target.userId.ifBlank { workspaceUid }
                val addedQty = list.sumOf { it.completedNowQty }
                val newCompleted = target.completedQty + addedQty
                val newPending = (target.qtyAssigned - newCompleted).coerceAtLeast(0L)
                batch.update(
                    assignmentsCol(targetAsgUid).document(assignmentId),
                    mapOf(
                        "completedQty" to newCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val remRef = dispatchRemindersCol(targetAsgUid).document(assignmentId)
                if (newPending == 0L) {
                    batch.delete(remRef)
                } else {
                    val remSnap = remRef.get().await()
                    if (remSnap.exists()) {
                        batch.update(
                            remRef,
                            mapOf(
                                "pendingQty" to newPending,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        val dispatchDay = DispatchCalendarEngine.resolveDispatchDateMillis(
                            assignmentDesiredDispatchMillis = target.desiredDispatchDateMillis,
                            orderDesiredDispatchMillis = ordersById[target.orderId]?.desiredDispatchDateMillis ?: 0L,
                            artisanOrderDateMillis = target.artisanOrderDateMillis
                        )
                        val (activeFrom, activeUntil) = DispatchCalendarEngine.computeReminderWindow(dispatchDay)
                        batch.set(
                            remRef,
                            buildReminderPayload(
                                uid = targetAsgUid,
                                artisanId = target.artisanId,
                                artisanName = target.artisanName,
                                assignmentId = assignmentId,
                                orderId = target.orderId,
                                orderCode = target.orderCode,
                                toyName = target.toyName,
                                pendingQty = newPending,
                                dispatchDateMillis = dispatchDay,
                                activeFromMillis = activeFrom,
                                activeUntilMillis = activeUntil
                            )
                        )
                    }
                }
            }

            // Update each parent order's dispatchedQty & status
            val completedByOrder = entries.groupBy { it.assignment.orderId }
            completedByOrder.forEach { (orderId, list) ->
                val parentOrder = ordersById[orderId] ?: return@forEach
                val orderOwnerUid = parentOrder.userId.ifBlank { workspaceUid }
                val addedQty = list.sumOf { it.completedNowQty }
                val newDispatched = (parentOrder.dispatchedQty + addedQty).coerceAtMost(parentOrder.quantity)
                val newStatus = Validators.computeOrderStatus(
                    quantity = parentOrder.quantity,
                    assignedQty = parentOrder.assignedQty,
                    dispatchedQty = newDispatched
                )
                batch.update(
                    ordersCol(orderOwnerUid).document(orderId),
                    mapOf(
                        "dispatchedQty" to newDispatched,
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(dispatchCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateDispatch(dispatch: OrderDispatch): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/dispatches/${dispatch.id}"
        return try {
            val targetUid = resolveWorkspaceUid(dispatch.userId)
            require(dispatch.id.isNotBlank()) { "Dispatch ID is required" }
            require(dispatch.dispatchDateMillis > 0L) { "Dispatch date is required" }
            require(dispatch.dispatchCity.trim().isNotEmpty()) { "Dispatch city is required" }
            require(dispatch.dispatchedBy.trim().isNotEmpty()) { "Dispatched by name is required" }
            require(dispatch.bundleWeightKg > 0.0) { "Bundle weight must be greater than 0" }
            require(dispatch.courierCharges >= 0.0) { "Courier charges must be 0 or greater" }
            require(dispatch.items.isNotEmpty() && dispatch.items.size <= 30) {
                "Dispatch must contain 1 to 30 items"
            }
            val totalCompletedQty = dispatch.items.sumOf { it.completedQty }
            require(totalCompletedQty > 0L) { "Total completed quantity must be positive" }

            val ref = dispatchesCol(targetUid).document(dispatch.id)
            path = ref.path
            val updateMap = mutableMapOf<String, Any>(
                "dispatchDateMillis" to dispatch.dispatchDateMillis,
                "dispatchCity" to dispatch.dispatchCity.trim(),
                "dispatchedBy" to dispatch.dispatchedBy.trim(),
                "bundleWeightKg" to dispatch.bundleWeightKg,
                "courierCharges" to Validators.roundCurrency(dispatch.courierCharges),
                "items" to dispatch.items.map { it.toMap() },
                "totalCompletedQty" to totalCompletedQty,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            dispatch.bundlePhotoUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500)?.let {
                updateMap["bundlePhotoUri"] = it
            }
            dispatch.receiptUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500)?.let {
                updateMap["receiptUri"] = it
            }
            dispatch.receiptName?.trim()?.takeIf { it.isNotEmpty() }?.take(120)?.let {
                updateMap["receiptName"] = it
            }
            ref.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteDispatch(
        dispatchId: String,
        ownerUid: String,
        orderOwnerUids: Map<String, String>,
        assignmentOwnerUids: Map<String, String>
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/dispatches/$dispatchId"
        return try {
            val targetUid = resolveWorkspaceUid(ownerUid)
            require(dispatchId.isNotBlank()) { "Dispatch ID is required" }
            val ref = dispatchesCol(targetUid).document(dispatchId)
            path = ref.path
            val dispatch = ref.get().await().toObject(OrderDispatch::class.java)
            if (dispatch == null || dispatch.items.isEmpty()) {
                ref.delete().await()
                return Result.success(Unit)
            }

            val batch = db.batch()
            batch.delete(ref)

            val byAssignment = dispatch.items.groupBy { it.assignmentId }
            val byOrder = dispatch.items.groupBy { it.orderId }
            val revertedOrderMap = mutableMapOf<String, ToyOrder>()
            byOrder.forEach { (orderId, items) ->
                if (orderId.isBlank()) return@forEach
                val resolvedOrderOwner = orderOwnerUids[orderId]?.ifBlank { null } ?: targetUid
                val orderRef = ordersCol(resolvedOrderOwner).document(orderId)
                val order = orderRef.get().await().toObject(ToyOrder::class.java)
                if (order != null) {
                    revertedOrderMap[orderId] = order
                    val revertQty = items.sumOf { it.completedQty }
                    val newDispatched = (order.dispatchedQty - revertQty).coerceAtLeast(0L)
                    val newStatus = Validators.computeOrderStatus(
                        quantity = order.quantity,
                        assignedQty = order.assignedQty,
                        dispatchedQty = newDispatched
                    )
                    batch.update(
                        orderRef,
                        mapOf(
                            "dispatchedQty" to newDispatched,
                            "status" to newStatus.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            for ((assignmentId, items) in byAssignment) {
                if (assignmentId.isBlank()) continue
                val resolvedAsgOwner = assignmentOwnerUids[assignmentId]?.ifBlank { null } ?: targetUid
                val asgRef = assignmentsCol(resolvedAsgOwner).document(assignmentId)
                val asg = asgRef.get().await().toObject(ArtisanAssignment::class.java)
                if (asg != null) {
                    val revertQty = items.sumOf { it.completedQty }
                    val newCompleted = (asg.completedQty - revertQty).coerceAtLeast(0L)
                    val restoredPending = (asg.qtyAssigned - newCompleted).coerceAtLeast(0L)
                    batch.update(
                        asgRef,
                        mapOf(
                            "completedQty" to newCompleted,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val remRef = dispatchRemindersCol(resolvedAsgOwner).document(assignmentId)
                    if (restoredPending > 0L) {
                        val remSnap = remRef.get().await()
                        if (remSnap.exists()) {
                            batch.update(
                                remRef,
                                mapOf(
                                    "pendingQty" to restoredPending,
                                    "status" to "ACTIVE",
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        } else {
                            val dispatchDay = DispatchCalendarEngine.resolveDispatchDateMillis(
                                assignmentDesiredDispatchMillis = asg.desiredDispatchDateMillis,
                                orderDesiredDispatchMillis = revertedOrderMap[asg.orderId]?.desiredDispatchDateMillis ?: 0L,
                                artisanOrderDateMillis = asg.artisanOrderDateMillis
                            )
                            val (activeFrom, activeUntil) = DispatchCalendarEngine.computeReminderWindow(dispatchDay)
                            batch.set(
                                remRef,
                                buildReminderPayload(
                                    uid = resolvedAsgOwner,
                                    artisanId = asg.artisanId,
                                    artisanName = asg.artisanName,
                                    assignmentId = assignmentId,
                                    orderId = asg.orderId,
                                    orderCode = asg.orderCode,
                                    toyName = asg.toyName,
                                    pendingQty = restoredPending,
                                    dispatchDateMillis = dispatchDay,
                                    activeFromMillis = activeFrom,
                                    activeUntilMillis = activeUntil
                                )
                            )
                        }
                    }
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun buildReminderPayload(
        uid: String,
        artisanId: String,
        artisanName: String,
        assignmentId: String,
        orderId: String,
        orderCode: String,
        toyName: String,
        pendingQty: Long,
        dispatchDateMillis: Long,
        activeFromMillis: Long,
        activeUntilMillis: Long
    ): Map<String, Any> = mapOf(
        "userId" to uid,
        "artisanId" to artisanId,
        "artisanName" to artisanName,
        "assignmentId" to assignmentId,
        "orderId" to orderId,
        "orderCode" to orderCode,
        "toyName" to toyName,
        "pendingQty" to pendingQty,
        "dispatchDateMillis" to dispatchDateMillis,
        "activeFromMillis" to activeFromMillis,
        "activeUntilMillis" to activeUntilMillis,
        "status" to "ACTIVE",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    // --- Material Calculations ---
    override suspend fun saveMaterialCalculation(
        toy: Toy,
        toyQuantity: Long,
        items: List<MaterialCalculationLineItem>,
        calculatedAtMillis: Long
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/material_calculations"
        return try {
            val actorUid = requireUserId()
            require(toy.id.isNotBlank()) { "Selected toy ID is required" }
            require(toyQuantity > 0L) { "Toy quantity must be at least 1" }
            require(items.isNotEmpty() && items.size <= 30) { "1 to 30 material items required" }
            require(items.all { it.divisor > 0.0 }) { "All material divisors must be greater than 0" }
            val workspaceUid = resolveWorkspaceUid(toy.userId)
            val actor = resolveActorAudit(actorUid)
            val totalCumulativeGrams = com.example.model.MaterialCalculationEngine.roundTo4(
                items.sumOf { it.cumulativeTotalGrams }
            )
            val ref = materialCalculationsCol(workspaceUid).document()
            path = ref.path
            val payload = mapOf(
                "userId" to workspaceUid,
                "toyId" to toy.id,
                "toyName" to toy.toyName.trim().take(100),
                "toyCode" to toy.toyCode.trim().take(30),
                "categoryName" to toy.categoryName.trim().take(60),
                "toyQuantity" to toyQuantity,
                "items" to items.map { it.toMap() },
                "totalCumulativeGrams" to totalCumulativeGrams,
                "calculatedAtMillis" to calculatedAtMillis.coerceAtLeast(1L),
                "recordedByUid" to actor.uid,
                "recordedByName" to actor.name,
                "recordedByRole" to actor.role,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteMaterialCalculation(calculationId: String, ownerUid: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/material_calculations/$calculationId"
        return try {
            val targetUid = resolveWorkspaceUid(ownerUid)
            val ref = materialCalculationsCol(targetUid).document(calculationId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- HT Office Payments (PDF Import with Duplicate Prevention) ---
    override suspend fun saveHtOfficePayments(
        records: List<HtOfficePaymentDraft>,
        artisans: List<Artisan>
    ): Result<HtOfficePaymentSaveResult> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/ht_office_payments"
        return try {
            val actorUid = requireUserId()
            require(records.isNotEmpty()) { "No payment records to save" }
            val workspaceUid = resolveWorkspaceUid()
            path = "users/$workspaceUid/ht_office_payments"
            val actor = resolveActorAudit(actorUid)

            val artisanByAccountNo = artisans
                .filter { it.accountNo.isNotBlank() }
                .associateBy { HtOfficePaymentUtils.normalizeAccountNo(it.accountNo) }

            val existingSnap = htOfficePaymentsCol(workspaceUid).get().await()
            val existingKeys = existingSnap.documents.mapNotNullTo(mutableSetOf()) { doc ->
                val rId = doc.getString("refId").orEmpty()
                val acc = doc.getString("accountNoNormalized") ?: doc.getString("accountNo").orEmpty()
                if (rId.isNotBlank() && acc.isNotBlank()) HtOfficePaymentUtils.dedupKey(rId, acc) else null
            }
            val existingIds = existingSnap.documents.mapTo(mutableSetOf()) { it.id }

            val seenBatchKeys = mutableSetOf<String>()
            val newEntries = mutableListOf<Pair<String, Map<String, Any>>>()
            var duplicateSkipped = 0

            for (draft in records) {
                val cleanRef = HtOfficePaymentUtils.normalizeRefId(draft.refId).take(60)
                val cleanAcc = draft.accountNo.trim().take(40)
                val normAcc = HtOfficePaymentUtils.normalizeAccountNo(cleanAcc).take(40)
                val cleanName = draft.artisanName.trim().take(120)
                val cleanDateText = draft.paymentDateText.trim().take(30)
                val cleanMouze = draft.mouze.trim().take(150)
                val roundedAmount = Validators.roundCurrency(draft.amount)

                require(cleanRef.isNotEmpty()) { "Ref ID is required for every record" }
                require(cleanName.isNotEmpty()) { "Name is required for Ref ID $cleanRef" }
                require(normAcc.isNotEmpty()) { "A/C Number is required for Ref ID $cleanRef" }
                require(cleanDateText.isNotEmpty() && draft.paymentDateMillis >= 0L) {
                    "Valid Date is required for Ref ID $cleanRef"
                }
                require(roundedAmount > 0.0) { "Amount must be greater than 0 for Ref ID $cleanRef" }

                val key = HtOfficePaymentUtils.dedupKey(cleanRef, normAcc)
                val docId = HtOfficePaymentUtils.deterministicDocId(cleanRef, normAcc)
                if (key in existingKeys || key in seenBatchKeys || docId in existingIds) {
                    duplicateSkipped++
                    continue
                }
                seenBatchKeys += key

                val matchedArtisan = artisanByAccountNo[normAcc]
                val payload = buildMap<String, Any> {
                    put("userId", workspaceUid)
                    if (cleanMouze.isNotEmpty()) {
                        put("mouze", cleanMouze)
                    }
                    put("refId", cleanRef)
                    put("artisanName", cleanName)
                    put("accountNo", cleanAcc)
                    put("accountNoNormalized", normAcc)
                    put("artisanId", matchedArtisan?.id.orEmpty())
                    put("paymentDateText", cleanDateText)
                    put("paymentDateMillis", draft.paymentDateMillis)
                    put("amount", roundedAmount)
                    put("recordedByUid", actor.uid)
                    put("recordedByName", actor.name)
                    put("recordedByRole", actor.role)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                newEntries += docId to payload
            }

            // Firestore batches support up to 500 writes per commit
            newEntries.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (docId, payload) ->
                    val docRef = htOfficePaymentsCol(workspaceUid).document(docId)
                    batch.set(docRef, payload)
                }
                batch.commit().await()
            }

            Result.success(
                HtOfficePaymentSaveResult(
                    savedCount = newEntries.size,
                    duplicateSkippedCount = duplicateSkipped
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteHtOfficePayment(paymentId: String, ownerUid: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/ht_office_payments/$paymentId"
        return try {
            val targetUid = resolveWorkspaceUid(ownerUid)
            val ref = htOfficePaymentsCol(targetUid).document(paymentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun linkUnmatchedHtOfficePayments(
        workspaceUid: String,
        artisanId: String,
        accountNo: String
    ) {
        val normAcc = HtOfficePaymentUtils.normalizeAccountNo(accountNo)
        if (workspaceUid.isBlank() || artisanId.isBlank() || normAcc.isBlank()) return
        runCatching {
            val snap = htOfficePaymentsCol(workspaceUid)
                .whereEqualTo("accountNoNormalized", normAcc)
                .get()
                .await()
            val toLink = snap.documents.filter { it.getString("artisanId") != artisanId }
            if (toLink.isEmpty()) return
            toLink.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "artisanId" to artisanId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        }
    }
}
