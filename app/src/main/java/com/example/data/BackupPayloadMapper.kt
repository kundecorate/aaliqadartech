package com.example.data

import com.example.model.Artisan
import com.example.model.ArtisanAssignment
import com.example.model.ArtisanPaymentCollection
import com.example.model.ArtisanProgressEvent
import com.example.model.CollectionVerificationStatus
import com.example.model.DispatchReminder
import com.example.model.MaterialCalculationRecord
import com.example.model.MaterialItem
import com.example.model.OrderDispatch
import com.example.model.PaymentMode
import com.example.model.ProgressEventStatus
import com.example.model.Toy
import com.example.model.ToyCategory
import com.example.model.ToyOrder
import com.example.model.UserRole
import com.example.model.Validators

/**
 * Pure-Kotlin Firestore payload builder aligned with every create/update rule in firestore.rules.
 */
object BackupPayloadMapper {
    private val AADHAR_REGEX = Regex("^[0-9]{12}$")
    private val VALID_AUDIT_ROLES = setOf("ADMIN", "ORDER_MANAGER", "DISPATCHER", "ARTISAN")

    private fun MutableMap<String, Any>.putAuditMetadata(
        uid: String,
        name: String,
        role: String
    ) {
        val cleanUid = uid.trim().take(128)
        val cleanName = name.trim().take(100)
        val cleanRole = role.trim()
        if (cleanUid.isNotEmpty()) put("recordedByUid", cleanUid)
        if (cleanName.isNotEmpty()) put("recordedByName", cleanName)
        if (cleanRole in VALID_AUDIT_ROLES) put("recordedByRole", cleanRole)
    }

    fun categoryCreatePayload(
        item: ToyCategory,
        targetUserId: String,
        serverTimestamp: Any
    ): Map<String, Any> = buildMap {
        put("userId", targetUserId)
        put("name", item.name.trim().take(60))
        putAuditMetadata(item.recordedByUid, item.recordedByName, item.recordedByRole)
        put("createdAt", serverTimestamp)
        put("updatedAt", serverTimestamp)
    }

    fun categoryUpdatePayload(
        item: ToyCategory,
        serverTimestamp: Any
    ): Map<String, Any> = mapOf(
        "name" to item.name.trim().take(60),
        "updatedAt" to serverTimestamp
    )

    fun materialCreatePayload(
        item: MaterialItem,
        targetUserId: String,
        serverTimestamp: Any
    ): Map<String, Any> = buildMap {
        put("userId", targetUserId)
        put("colourName", item.colourName.trim().take(80))
        put("colourCode", item.colourCode.trim().take(30))
        put("gramsUsed", item.gramsUsed)
        put("amountPerGram", item.amountPerGram)
        put("totalCost", Validators.roundCurrency(item.totalCost))
        putAuditMetadata(item.recordedByUid, item.recordedByName, item.recordedByRole)
        put("createdAt", serverTimestamp)
        put("updatedAt", serverTimestamp)
    }

    fun materialUpdatePayload(
        item: MaterialItem,
        serverTimestamp: Any
    ): Map<String, Any> = mapOf(
        "colourName" to item.colourName.trim().take(80),
        "colourCode" to item.colourCode.trim().take(30),
        "gramsUsed" to item.gramsUsed,
        "amountPerGram" to item.amountPerGram,
        "totalCost" to Validators.roundCurrency(item.totalCost),
        "updatedAt" to serverTimestamp
    )

    fun toyCreatePayload(
        item: Toy,
        targetUserId: String,
        serverTimestamp: Any
    ): Map<String, Any> = buildMap {
        put("userId", targetUserId)
        put("toyName", item.toyName.trim().take(100))
        put("toyCode", item.toyCode.trim().uppercase().take(30))
        put("price", item.price)
        item.photoUri?.trim()?.takeIf { it.isNotEmpty() && it.length <= PhotoSyncCodec.MAX_FIRESTORE_PHOTO_LENGTH }?.let {
            put("photoUri", it)
        }
        put("height", item.height)
        put("heightUnit", item.heightUnit)
        put("width", item.width)
        put("widthUnit", item.widthUnit)
        put("categoryId", item.categoryId.trim().take(128))
        put("categoryName", item.categoryName.trim().take(60))
        put("materialsUsed", item.materialsUsed.take(30).map { it.toMap() })
        put("totalMaterialCost", Validators.roundCurrency(item.totalMaterialCost))
        putAuditMetadata(item.recordedByUid, item.recordedByName, item.recordedByRole)
        put("createdAt", serverTimestamp)
        put("updatedAt", serverTimestamp)
    }

    fun toyUpdatePayload(
        item: Toy,
        serverTimestamp: Any
    ): Map<String, Any> = buildMap {
        put("toyName", item.toyName.trim().take(100))
        put("toyCode", item.toyCode.trim().uppercase().take(30))
        put("price", item.price)
        item.photoUri?.trim()?.takeIf { it.isNotEmpty() && it.length <= PhotoSyncCodec.MAX_FIRESTORE_PHOTO_LENGTH }?.let {
            put("photoUri", it)
        }
        put("height", item.height)
        put("heightUnit", item.heightUnit)
        put("width", item.width)
        put("widthUnit", item.widthUnit)
        put("categoryId", item.categoryId.trim().take(128))
        put("categoryName", item.categoryName.trim().take(60))
        put("materialsUsed", item.materialsUsed.take(30).map { it.toMap() })
        put("totalMaterialCost", Validators.roundCurrency(item.totalMaterialCost))
        put("updatedAt", serverTimestamp)
    }

    fun artisanCreatePayload(
        item: Artisan,
        targetUserId: String,
        serverTimestamp: Any
    ): Map<String, Any> = buildMap {
        put("userId", targetUserId)
        item.photoUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500)?.let { put("photoUri", it) }
        put("artisanName", item.artisanName.trim().take(100))
        put("mobileNo", item.mobileNo.trim())
        item.dobMillis?.let { put("dobMillis", it) }
        item.warasMillis?.let { put("warasMillis", it) }
        put("itsNo", item.itsNo.trim().take(40))
        put("panNo", item.panNo.trim().uppercase())
        val aadhar = item.aadharNumber.trim()
        if (AADHAR_REGEX.matches(aadhar)) {
            put("aadharNumber", aadhar)
        }
        put("accountHolderName", item.accountHolderName.trim().take(100))
        put("bankName", item.bankName.trim().take(100))
        put("accountNo", item.accountNo.trim())
        put("branch", item.branch.trim().take(100))
        put("ifscCode", item.ifscCode.trim().uppercase())
        put("backupContactName", item.backupContactName.trim().take(100))
        put("backupContactNumber", item.backupContactNumber.trim())
        put("artisanEmail", item.artisanEmail.trim().take(150))
        put("activeLinkCode", "")
        put("active", item.active)
        putAuditMetadata(item.recordedByUid, item.recordedByName, item.recordedByRole)
        put("createdAt", serverTimestamp)
        put("updatedAt", serverTimestamp)
    }

    fun artisanUpdatePayload(
        item: Artisan,
        serverTimestamp: Any
    ): Map<String, Any> = buildMap {
        item.photoUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500)?.let { put("photoUri", it) }
        put("artisanName", item.artisanName.trim().take(100))
        put("mobileNo", item.mobileNo.trim())
        item.dobMillis?.let { put("dobMillis", it) }
        item.warasMillis?.let { put("warasMillis", it) }
        put("itsNo", item.itsNo.trim().take(40))
        put("panNo", item.panNo.trim().uppercase())
        val aadhar = item.aadharNumber.trim()
        if (AADHAR_REGEX.matches(aadhar)) {
            put("aadharNumber", aadhar)
        }
        put("accountHolderName", item.accountHolderName.trim().take(100))
        put("bankName", item.bankName.trim().take(100))
        put("accountNo", item.accountNo.trim())
        put("branch", item.branch.trim().take(100))
        put("ifscCode", item.ifscCode.trim().uppercase())
        put("backupContactName", item.backupContactName.trim().take(100))
        put("backupContactNumber", item.backupContactNumber.trim())
        put("artisanEmail", item.artisanEmail.trim().take(150))
        put("active", item.active)
        put("updatedAt", serverTimestamp)
    }

    fun orderCreatePayload(
        item: ToyOrder,
        targetUserId: String,
        serverTimestamp: Any
    ): Map<String, Any> = buildMap {
        put("userId", targetUserId)
        put("orderCode", item.orderCode.trim().take(40))
        put("orderDateMillis", item.orderDateMillis)
        put("toyId", item.toyId.trim().take(128))
        put("toyName", item.toyName.trim().take(100))
        put("toyCode", item.toyCode.trim().take(30))
        put("categoryName", item.categoryName.trim().take(60))
        put("unitPrice", item.unitPrice)
        put("quantity", item.quantity)
        put("assignedQty", item.assignedQty.coerceIn(0L, item.quantity))
        put("dispatchedQty", item.dispatchedQty.coerceIn(0L, item.quantity))
        put("desiredDispatchDateMillis", item.desiredDispatchDateMillis.coerceAtLeast(item.orderDateMillis))
        put("status", item.statusEnum.name)
        putAuditMetadata(item.recordedByUid, item.recordedByName, item.recordedByRole)
        put("createdAt", serverTimestamp)
        put("updatedAt", serverTimestamp)
    }

    fun orderUpdatePayload(
        item: ToyOrder,
        serverTimestamp: Any
    ): Map<String, Any> = mapOf(
        "orderDateMillis" to item.orderDateMillis,
        "toyId" to item.toyId.trim().take(128),
        "toyName" to item.toyName.trim().take(100),
        "toyCode" to item.toyCode.trim().take(30),
        "categoryName" to item.categoryName.trim().take(60),
        "unitPrice" to item.unitPrice,
        "quantity" to item.quantity,
        "assignedQty" to item.assignedQty.coerceIn(0L, item.quantity),
        "dispatchedQty" to item.dispatchedQty.coerceIn(0L, item.quantity),
        "desiredDispatchDateMillis" to item.desiredDispatchDateMillis.coerceAtLeast(item.orderDateMillis),
        "status" to item.statusEnum.name,
        "updatedAt" to serverTimestamp
    )

    fun assignmentCreatePayload(
        item: ArtisanAssignment,
        targetUserId: String,
        serverTimestamp: Any
    ): Map<String, Any> = buildMap {
        put("userId", targetUserId)
        put("artisanOrderDateMillis", item.artisanOrderDateMillis)
        put("orderId", item.orderId.trim().take(128))
        put("orderCode", item.orderCode.trim().take(40))
        put("toyId", item.toyId.trim().take(128))
        put("toyName", item.toyName.trim().take(100))
        put("categoryName", item.categoryName.trim().take(60))
        put("artisanId", item.artisanId.trim().take(128))
        put("artisanName", item.artisanName.trim().take(100))
        put("qtyAssigned", item.qtyAssigned)
        put("completedQty", item.completedQty.coerceIn(0L, item.qtyAssigned))
        put("unitMaterialCost", Validators.roundCurrency(item.unitMaterialCost.coerceAtLeast(0.0)))
        put("assignedMaterialCost", Validators.roundCurrency(item.assignedMaterialCost.coerceAtLeast(0.0)))
        put("amountPaid", Validators.roundCurrency(item.amountPaid.coerceAtLeast(0.0)))
        put("desiredDispatchDateMillis", item.desiredDispatchDateMillis.coerceAtLeast(0L))
        putAuditMetadata(item.recordedByUid, item.recordedByName, item.recordedByRole)
        put("createdAt", serverTimestamp)
        put("updatedAt", serverTimestamp)
    }

    fun assignmentUpdatePayload(
        item: ArtisanAssignment,
        serverTimestamp: Any
    ): Map<String, Any> = mapOf(
        "artisanOrderDateMillis" to item.artisanOrderDateMillis,
        "orderCode" to item.orderCode.trim().take(40),
        "toyId" to item.toyId.trim().take(128),
        "toyName" to item.toyName.trim().take(100),
        "categoryName" to item.categoryName.trim().take(60),
        "artisanName" to item.artisanName.trim().take(100),
        "qtyAssigned" to item.qtyAssigned,
        "completedQty" to item.completedQty.coerceIn(0L, item.qtyAssigned),
        "unitMaterialCost" to Validators.roundCurrency(item.unitMaterialCost.coerceAtLeast(0.0)),
        "assignedMaterialCost" to Validators.roundCurrency(item.assignedMaterialCost.coerceAtLeast(0.0)),
        "amountPaid" to Validators.roundCurrency(item.amountPaid.coerceAtLeast(0.0)),
        "desiredDispatchDateMillis" to item.desiredDispatchDateMillis.coerceAtLeast(0L),
        "updatedAt" to serverTimestamp
    )

    fun dispatchReminderCreatePayload(
        item: DispatchReminder,
        targetUserId: String,
        serverTimestamp: Any
    ): Map<String, Any> = mapOf(
        "userId" to targetUserId,
        "artisanId" to item.artisanId.trim().take(128),
        "artisanName" to item.artisanName.trim().take(100),
        "assignmentId" to item.assignmentId.trim().take(128),
        "orderId" to item.orderId.trim().take(128),
        "orderCode" to item.orderCode.trim().take(40),
        "toyName" to item.toyName.trim().take(100),
        "pendingQty" to item.pendingQty,
        "dispatchDateMillis" to item.dispatchDateMillis,
        "activeFromMillis" to item.activeFromMillis,
        "activeUntilMillis" to item.activeUntilMillis.coerceAtLeast(item.activeFromMillis),
        "status" to item.status,
        "createdAt" to serverTimestamp,
        "updatedAt" to serverTimestamp
    )

    fun dispatchReminderUpdatePayload(
        item: DispatchReminder,
        serverTimestamp: Any
    ): Map<String, Any> = mapOf(
        "toyName" to item.toyName.trim().take(100),
        "pendingQty" to item.pendingQty,
        "dispatchDateMillis" to item.dispatchDateMillis,
        "activeFromMillis" to item.activeFromMillis,
        "activeUntilMillis" to item.activeUntilMillis.coerceAtLeast(item.activeFromMillis),
        "status" to item.status,
        "updatedAt" to serverTimestamp
    )

    fun collectionCreatePayload(
        item: ArtisanPaymentCollection,
        targetUserId: String,
        serverTimestamp: Any
    ): Map<String, Any> = buildMap {
        put("userId", targetUserId)
        put("artisanId", item.artisanId.trim().take(128))
        put("artisanName", item.artisanName.trim().take(100))
        put("assignmentId", item.assignmentId.trim().take(128))
        put("orderId", item.orderId.trim().take(128))
        put("orderCode", item.orderCode.trim().take(40))
        put("toyName", item.toyName.trim().take(100))
        put("amount", Validators.roundCurrency(item.amount))
        put("collectionDateMillis", item.collectionDateMillis)
        put("paymentMode", PaymentMode.fromRaw(item.paymentMode).name)
        put("remarks", item.remarks.trim().take(300))
        put("verificationStatus", CollectionVerificationStatus.fromRaw(item.verificationStatus).name)
        val subRole = item.submittedByRole.takeIf { it in VALID_AUDIT_ROLES } ?: UserRole.ADMIN.name
        put("submittedByRole", subRole)
        put("submittedByUid", item.submittedByUid.trim().take(128))
        put("verifiedByUid", item.verifiedByUid.trim().take(128))
        put("verifiedAtMillis", item.verifiedAtMillis.coerceAtLeast(0L))
        put("verificationNote", item.verificationNote.trim().take(300))
        putAuditMetadata(item.recordedByUid, item.recordedByName, item.recordedByRole)
        put("createdAt", serverTimestamp)
        put("updatedAt", serverTimestamp)
    }

    fun collectionUpdatePayload(
        item: ArtisanPaymentCollection,
        serverTimestamp: Any
    ): Map<String, Any> = buildMap {
        put("artisanName", item.artisanName.trim().take(100))
        put("orderCode", item.orderCode.trim().take(40))
        put("toyName", item.toyName.trim().take(100))
        put("amount", Validators.roundCurrency(item.amount))
        put("collectionDateMillis", item.collectionDateMillis)
        put("paymentMode", PaymentMode.fromRaw(item.paymentMode).name)
        put("remarks", item.remarks.trim().take(300))
        put("verificationStatus", CollectionVerificationStatus.fromRaw(item.verificationStatus).name)
        val subRole = item.submittedByRole.takeIf { it in VALID_AUDIT_ROLES } ?: UserRole.ADMIN.name
        put("submittedByRole", subRole)
        put("submittedByUid", item.submittedByUid.trim().take(128))
        put("verifiedByUid", item.verifiedByUid.trim().take(128))
        put("verifiedAtMillis", item.verifiedAtMillis.coerceAtLeast(0L))
        put("verificationNote", item.verificationNote.trim().take(300))
        put("updatedAt", serverTimestamp)
    }

    fun progressEventCreatePayload(
        item: ArtisanProgressEvent,
        targetUserId: String,
        currentAdminUid: String,
        serverTimestamp: Any
    ): Map<String, Any> = mapOf(
        "userId" to targetUserId,
        "artisanId" to item.artisanId.trim().take(128),
        "artisanName" to item.artisanName.trim().take(100),
        "assignmentId" to item.assignmentId.trim().take(128),
        "orderId" to item.orderId.trim().take(128),
        "orderCode" to item.orderCode.trim().take(40),
        "toyName" to item.toyName.trim().take(100),
        "qtyCompletedDelta" to item.qtyCompletedDelta,
        "note" to item.note.trim().take(300),
        // firestore.rules requires create to start as PENDING_REVIEW and submittedByUid == request.auth.uid
        "status" to ProgressEventStatus.PENDING_REVIEW.name,
        "submittedByUid" to currentAdminUid,
        "reportedAtMillis" to item.reportedAtMillis,
        "createdAt" to serverTimestamp,
        "updatedAt" to serverTimestamp
    )

    fun progressEventStatusUpdatePayload(
        targetStatus: ProgressEventStatus,
        serverTimestamp: Any
    ): Map<String, Any> = mapOf(
        "status" to targetStatus.name,
        "updatedAt" to serverTimestamp
    )

    fun dispatchCreatePayload(
        item: OrderDispatch,
        targetUserId: String,
        serverTimestamp: Any
    ): Map<String, Any> = buildMap {
        put("userId", targetUserId)
        put("dispatchCode", item.dispatchCode.trim().take(40))
        put("dispatchDateMillis", item.dispatchDateMillis)
        put("dispatchCity", item.dispatchCity.trim().take(80))
        put("dispatchedBy", item.dispatchedBy.trim().take(100))
        put("bundleWeightKg", item.bundleWeightKg)
        put("courierCharges", Validators.roundCurrency(item.courierCharges.coerceAtLeast(0.0)))
        item.bundlePhotoUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500)?.let { put("bundlePhotoUri", it) }
        item.receiptUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500)?.let { put("receiptUri", it) }
        item.receiptName?.trim()?.takeIf { it.isNotEmpty() }?.take(120)?.let { put("receiptName", it) }
        put("items", item.items.take(30).map { it.toMap() })
        put("totalCompletedQty", item.totalCompletedQty)
        putAuditMetadata(item.recordedByUid, item.recordedByName, item.recordedByRole)
        put("createdAt", serverTimestamp)
        put("updatedAt", serverTimestamp)
    }

    fun dispatchUpdatePayload(
        item: OrderDispatch,
        serverTimestamp: Any
    ): Map<String, Any> = buildMap {
        put("dispatchDateMillis", item.dispatchDateMillis)
        put("dispatchCity", item.dispatchCity.trim().take(80))
        put("dispatchedBy", item.dispatchedBy.trim().take(100))
        put("bundleWeightKg", item.bundleWeightKg)
        put("courierCharges", Validators.roundCurrency(item.courierCharges.coerceAtLeast(0.0)))
        item.bundlePhotoUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500)?.let { put("bundlePhotoUri", it) }
        item.receiptUri?.trim()?.takeIf { it.isNotEmpty() }?.take(500)?.let { put("receiptUri", it) }
        item.receiptName?.trim()?.takeIf { it.isNotEmpty() }?.take(120)?.let { put("receiptName", it) }
        put("items", item.items.take(30).map { it.toMap() })
        put("totalCompletedQty", item.totalCompletedQty)
        put("updatedAt", serverTimestamp)
    }

    fun materialCalculationCreatePayload(
        item: MaterialCalculationRecord,
        targetUserId: String,
        serverTimestamp: Any
    ): Map<String, Any> = buildMap {
        put("userId", targetUserId)
        put("toyId", item.toyId.trim().take(128))
        put("toyName", item.toyName.trim().take(100))
        put("toyCode", item.toyCode.trim().take(30))
        put("categoryName", item.categoryName.trim().take(60))
        put("toyQuantity", item.toyQuantity)
        put("items", item.items.take(30).map { it.toMap() })
        put("totalCumulativeGrams", item.totalCumulativeGrams)
        put("calculatedAtMillis", item.calculatedAtMillis)
        putAuditMetadata(item.recordedByUid, item.recordedByName, item.recordedByRole)
        put("createdAt", serverTimestamp)
        put("updatedAt", serverTimestamp)
    }
}
