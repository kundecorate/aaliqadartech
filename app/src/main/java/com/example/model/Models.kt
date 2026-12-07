package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppColorPalette(val label: String) {
    ARTISAN_TEAL("Artisan Teal"),
    INDIGO_LOOM("Indigo Loom"),
    TERRACOTTA_CLAY("Terracotta Clay"),
    FOREST_MOSS("Forest Moss"),
    CRIMSON_THREAD("Crimson Thread"),
    ROYAL_PLUM("Royal Plum"),
    COBALT_CRAFT("Cobalt Craft"),
    OCHRE_HARVEST("Ochre Harvest"),
    EMERALD_NEEDLE("Emerald Needle"),
    SLATE_CHARCOAL("Slate Charcoal"),
    ROSEWOOD_YARN("Rosewood Yarn"),
    MIDNIGHT_ESPRESSO("Midnight Espresso");

    companion object {
        fun fromRaw(raw: String?): AppColorPalette =
            entries.firstOrNull { it.name == raw } ?: ARTISAN_TEAL
    }
}

enum class UserRole(val displayName: String, val description: String) {
    ADMIN("Admin", "Full access: all modules, records (CRUD), export, collections, and role configuration"),
    ORDER_MANAGER("Order Manager", "Manage toys, materials, artisans, orders, placement, collections, and dispatches"),
    DISPATCHER("Dispatcher", "Record dispatches, bundle details, receipts, and view/export reports");

    fun canManageMasterData(): Boolean = this == ADMIN || this == ORDER_MANAGER
    fun canManageOrders(): Boolean = this == ADMIN || this == ORDER_MANAGER
    fun canEditOrders(): Boolean = this == ADMIN || this == ORDER_MANAGER
    fun canDeleteOrders(): Boolean = this == ADMIN || this == ORDER_MANAGER
    fun canOverrideDispatchedOrders(): Boolean = this == ADMIN
    fun canDispatch(): Boolean = true
    fun canCollectPayments(): Boolean = this == ADMIN || this == ORDER_MANAGER
    fun canVerifyCollections(): Boolean = this == ADMIN
    fun canExportReports(): Boolean = this == ADMIN || this == ORDER_MANAGER || this == DISPATCHER
    fun canDeleteRecords(): Boolean = this == ADMIN
    fun canManageConfiguration(): Boolean = this == ADMIN
    fun isFullAdmin(): Boolean = this == ADMIN

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: ORDER_MANAGER
    }
}

enum class PaymentMode(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    CHEQUE("Cheque");

    companion object {
        fun fromRaw(raw: String?): PaymentMode =
            entries.firstOrNull { it.name == raw || it.label.equals(raw, ignoreCase = true) } ?: CASH
    }
}

enum class CollectionVerificationStatus(val label: String) {
    VERIFIED("Verified"),
    PENDING_VERIFICATION("Pending Verification"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): CollectionVerificationStatus =
            entries.firstOrNull { it.name == raw } ?: VERIFIED
    }
}

enum class ProgressEventStatus(val label: String) {
    PENDING_REVIEW("Pending Review"),
    ACKNOWLEDGED("Acknowledged"),
    DISMISSED("Dismissed");

    companion object {
        fun fromRaw(raw: String?): ProgressEventStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_REVIEW
    }
}

enum class OrderStatus(val label: String) {
    PENDING("Pending"),
    PARTIALLY_ASSIGNED("Partially Assigned"),
    IN_PRODUCTION("In Production"),
    PARTIALLY_DISPATCHED("Partially Dispatched"),
    DISPATCHED("Dispatched");

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = UserRole.ORDER_MANAGER.name,
    val activationCodeHash: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val roleEnum: UserRole get() = UserRole.fromRaw(role)
}

enum class ActivationCodeStatus(val label: String) {
    ACTIVE("Active"),
    USED("Used"),
    REVOKED("Revoked"),
    EXPIRED("Expired");

    companion object {
        fun fromRaw(raw: String?): ActivationCodeStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

@Keep
@IgnoreExtraProperties
data class RoleActivationCode(
    @DocumentId val id: String = "",
    val codeHash: String = "",
    val codePreview: String = "",
    val role: String = UserRole.ORDER_MANAGER.name,
    val status: String = ActivationCodeStatus.ACTIVE.name,
    val assignedEmail: String = "",
    val issuedByUid: String = "",
    val issuedByName: String = "",
    val usedByUid: String = "",
    val usedByEmail: String = "",
    val usedAtMillis: Long = 0L,
    val expiresAtMillis: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val roleEnum: UserRole get() = UserRole.fromRaw(role)

    @get:Exclude
    val isDeletable: Boolean
        get() = status != ActivationCodeStatus.USED.name

    fun effectiveStatus(nowMillis: Long = System.currentTimeMillis()): ActivationCodeStatus {
        return when {
            status == ActivationCodeStatus.REVOKED.name -> ActivationCodeStatus.REVOKED
            status == ActivationCodeStatus.USED.name -> ActivationCodeStatus.USED
            expiresAtMillis > 0L && expiresAtMillis <= nowMillis -> ActivationCodeStatus.EXPIRED
            else -> ActivationCodeStatus.ACTIVE
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ToyCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val recordedByUid: String = "",
    val recordedByName: String = "",
    val recordedByRole: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MaterialItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val colourName: String = "",
    val colourCode: String = "#F97316",
    val gramsUsed: Double = 0.0,
    val amountPerGram: Double = 0.0,
    val totalCost: Double = 0.0,
    val recordedByUid: String = "",
    val recordedByName: String = "",
    val recordedByRole: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ToyMaterialEntry(
    val materialId: String = "",
    val colourName: String = "",
    val colourCode: String = "#F97316",
    val gramsUsed: Double = 0.0,
    val amountPerGram: Double = 0.0,
    val totalCost: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "materialId" to materialId,
        "colourName" to colourName,
        "colourCode" to colourCode,
        "gramsUsed" to gramsUsed,
        "amountPerGram" to amountPerGram,
        "totalCost" to totalCost
    )
}

@Keep
@IgnoreExtraProperties
data class Toy(
    @DocumentId val id: String = "",
    val userId: String = "",
    val toyName: String = "",
    val toyCode: String = "",
    val price: Double = 0.0,
    val photoUri: String? = null,
    val height: Double = 0.0,
    val heightUnit: String = "cm",
    val width: Double = 0.0,
    val widthUnit: String = "cm",
    val categoryId: String = "",
    val categoryName: String = "",
    val materialsUsed: List<ToyMaterialEntry> = emptyList(),
    val totalMaterialCost: Double = 0.0,
    val recordedByUid: String = "",
    val recordedByName: String = "",
    val recordedByRole: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Artisan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val photoUri: String? = null,
    val artisanName: String = "",
    val mobileNo: String = "",
    val dobMillis: Long? = null,
    val warasMillis: Long? = null,
    val itsNo: String = "",
    val panNo: String = "",
    val aadharNumber: String = "",
    val accountHolderName: String = "",
    val bankName: String = "",
    val accountNo: String = "",
    val branch: String = "",
    val ifscCode: String = "",
    val backupContactName: String = "",
    val backupContactNumber: String = "",
    val artisanEmail: String = "",
    val activeLinkCode: String = "",
    val active: Boolean = true,
    val recordedByUid: String = "",
    val recordedByName: String = "",
    val recordedByRole: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val effectiveWarasMillis: Long? get() = warasMillis ?: dobMillis
}

@Keep
@IgnoreExtraProperties
data class ArtisanBirthdayEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val artisanId: String = "",
    val artisanName: String = "",
    val dobMillis: Long? = null,
    val warasMillis: Long? = null,
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val asCelebrationArtisan: Artisan
        get() = Artisan(
            id = artisanId.ifBlank { id },
            userId = userId,
            artisanName = artisanName,
            dobMillis = dobMillis,
            warasMillis = warasMillis,
            active = active
        )
}

@Keep
@IgnoreExtraProperties
data class ToyOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderCode: String = "",
    val orderDateMillis: Long = 0L,
    val toyId: String = "",
    val toyName: String = "",
    val toyCode: String = "",
    val categoryName: String = "",
    val unitPrice: Double = 0.0,
    val quantity: Long = 0L,
    val assignedQty: Long = 0L,
    val dispatchedQty: Long = 0L,
    val desiredDispatchDateMillis: Long = 0L,
    val status: String = OrderStatus.PENDING.name,
    val recordedByUid: String = "",
    val recordedByName: String = "",
    val recordedByRole: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val pendingToAssignQty: Long get() = (quantity - assignedQty).coerceAtLeast(0L)
    @get:Exclude
    val pendingToDispatchQty: Long get() = (quantity - dispatchedQty).coerceAtLeast(0L)
    @get:Exclude
    val statusEnum: OrderStatus get() = OrderStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class ArtisanAssignment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val artisanOrderDateMillis: Long = 0L,
    val orderId: String = "",
    val orderCode: String = "",
    val toyId: String = "",
    val toyName: String = "",
    val categoryName: String = "",
    val artisanId: String = "",
    val artisanName: String = "",
    val qtyAssigned: Long = 0L,
    val completedQty: Long = 0L,
    val unitMaterialCost: Double = 0.0,
    val assignedMaterialCost: Double = 0.0,
    val amountPaid: Double = 0.0,
    val desiredDispatchDateMillis: Long = 0L,
    val recordedByUid: String = "",
    val recordedByName: String = "",
    val recordedByRole: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val pendingBalanceQty: Long get() = (qtyAssigned - completedQty).coerceAtLeast(0L)
    @get:Exclude
    val unpaidAmount: Double get() = (assignedMaterialCost - amountPaid).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class ArtisanPaymentCollection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val artisanId: String = "",
    val artisanName: String = "",
    val assignmentId: String = "",
    val orderId: String = "",
    val orderCode: String = "",
    val toyName: String = "",
    val amount: Double = 0.0,
    val collectionDateMillis: Long = 0L,
    val paymentMode: String = PaymentMode.CASH.name,
    val remarks: String = "",
    val verificationStatus: String = CollectionVerificationStatus.VERIFIED.name,
    val submittedByRole: String = UserRole.ADMIN.name,
    val submittedByUid: String = "",
    val verifiedByUid: String = "",
    val verifiedAtMillis: Long = 0L,
    val verificationNote: String = "",
    val recordedByUid: String = "",
    val recordedByName: String = "",
    val recordedByRole: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val paymentModeEnum: PaymentMode get() = PaymentMode.fromRaw(paymentMode)
    @get:Exclude
    val verificationStatusEnum: CollectionVerificationStatus
        get() = CollectionVerificationStatus.fromRaw(verificationStatus)
}

@Keep
@IgnoreExtraProperties
data class ArtisanLinkCode(
    @DocumentId val id: String = "",
    val code: String = "",
    val motherUid: String = "",
    val artisanId: String = "",
    val artisanName: String = "",
    val artisanEmail: String = "",
    val claimedByUid: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ArtisanChildSession(
    @DocumentId val id: String = "",
    val childUid: String = "",
    val motherUid: String = "",
    val artisanId: String = "",
    val artisanName: String = "",
    val linkCode: String = "",
    val childEmail: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ArtisanProgressEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val artisanId: String = "",
    val artisanName: String = "",
    val assignmentId: String = "",
    val orderId: String = "",
    val orderCode: String = "",
    val toyName: String = "",
    val qtyCompletedDelta: Long = 0L,
    val note: String = "",
    val status: String = ProgressEventStatus.PENDING_REVIEW.name,
    val submittedByUid: String = "",
    val reportedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val statusEnum: ProgressEventStatus get() = ProgressEventStatus.fromRaw(status)
}

data class AssignmentFinancialStatus(
    val assignment: ArtisanAssignment,
    val assignedMaterialCost: Double,
    val amountPaid: Double,
    val unpaidBalance: Double,
    val pendingVerificationAmount: Double = 0.0
)

data class ArtisanFinancialSummary(
    val totalAssignedMaterialCost: Double,
    val totalPaid: Double,
    val totalUnpaidToCollect: Double,
    val totalPendingVerification: Double = 0.0,
    val perOrder: List<AssignmentFinancialStatus>
)

@Keep
@IgnoreExtraProperties
data class DispatchLineItem(
    val assignmentId: String = "",
    val orderId: String = "",
    val orderCode: String = "",
    val artisanId: String = "",
    val artisanName: String = "",
    val toyId: String = "",
    val toyName: String = "",
    val assignedQty: Long = 0L,
    val completedQty: Long = 0L,
    val balanceQty: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "assignmentId" to assignmentId,
        "orderId" to orderId,
        "orderCode" to orderCode,
        "artisanId" to artisanId,
        "artisanName" to artisanName,
        "toyId" to toyId,
        "toyName" to toyName,
        "assignedQty" to assignedQty,
        "completedQty" to completedQty,
        "balanceQty" to balanceQty
    )
}

@Keep
@IgnoreExtraProperties
data class OrderDispatch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dispatchCode: String = "",
    val dispatchDateMillis: Long = 0L,
    val dispatchCity: String = "",
    val dispatchedBy: String = "",
    val bundleWeightKg: Double = 0.0,
    val courierCharges: Double = 0.0,
    val bundlePhotoUri: String? = null,
    val receiptUri: String? = null,
    val receiptName: String? = null,
    val items: List<DispatchLineItem> = emptyList(),
    val totalCompletedQty: Long = 0L,
    val recordedByUid: String = "",
    val recordedByName: String = "",
    val recordedByRole: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MaterialCalculationLineItem(
    val materialId: String = "",
    val colourName: String = "",
    val colourCode: String = "#F97316",
    val qtyPerToyGrams: Double = 0.0,
    val cumulativeTotalGrams: Double = 0.0,
    val divisor: Double = 0.0,
    val calculatedResult: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "materialId" to materialId,
        "colourName" to colourName,
        "colourCode" to colourCode,
        "qtyPerToyGrams" to qtyPerToyGrams,
        "cumulativeTotalGrams" to cumulativeTotalGrams,
        "divisor" to divisor,
        "calculatedResult" to calculatedResult
    )
}

@Keep
@IgnoreExtraProperties
data class MaterialCalculationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val toyId: String = "",
    val toyName: String = "",
    val toyCode: String = "",
    val categoryName: String = "",
    val toyQuantity: Long = 0L,
    val items: List<MaterialCalculationLineItem> = emptyList(),
    val totalCumulativeGrams: Double = 0.0,
    val calculatedAtMillis: Long = 0L,
    val recordedByUid: String = "",
    val recordedByName: String = "",
    val recordedByRole: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HtOfficePayment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mouze: String = "",
    val refId: String = "",
    val artisanName: String = "",
    val accountNo: String = "",
    val accountNoNormalized: String = "",
    val artisanId: String = "",
    val paymentDateText: String = "",
    val paymentDateMillis: Long = 0L,
    val amount: Double = 0.0,
    val recordedByUid: String = "",
    val recordedByName: String = "",
    val recordedByRole: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object HtOfficePaymentUtils {
    fun normalizeAccountNo(raw: String): String =
        raw.trim().replace(Regex("[\\s\\-]+"), "").uppercase()

    fun normalizeRefId(raw: String): String =
        raw.trim().replace(Regex("\\s+"), "")

    fun dedupKey(refId: String, accountNo: String): String =
        "${normalizeRefId(refId).uppercase()}|${normalizeAccountNo(accountNo)}"

    fun deterministicDocId(refId: String, accountNo: String): String {
        val cleanRef = normalizeRefId(refId).replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val cleanAcc = normalizeAccountNo(accountNo).replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val candidate = "htpay_${cleanRef}_${cleanAcc}"
        if (candidate.length in 8..120) return candidate
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(dedupKey(refId, accountNo).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return "htpay_${digest.take(48)}"
    }

    fun sortDescending(items: List<HtOfficePayment>): List<HtOfficePayment> =
        items.sortedWith(
            compareByDescending<HtOfficePayment> { it.paymentDateMillis }
                .thenByDescending { it.refId.toLongOrNull() ?: Long.MIN_VALUE }
                .thenByDescending { it.refId }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        )
}


