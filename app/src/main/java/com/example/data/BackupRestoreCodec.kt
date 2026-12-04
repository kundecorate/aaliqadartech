package com.example.data

import com.example.model.AppColorPalette
import com.example.model.Artisan
import com.example.model.ArtisanAssignment
import com.example.model.ArtisanPaymentCollection
import com.example.model.ArtisanProgressEvent
import com.example.model.ArtisanScheduleConfig
import com.example.model.CollectionVerificationStatus
import com.example.model.DispatchLineItem
import com.example.model.DispatchReminder
import com.example.model.MaterialCalculationLineItem
import com.example.model.MaterialCalculationRecord
import com.example.model.MaterialItem
import com.example.model.OrderDispatch
import com.example.model.OrderStatus
import com.example.model.PaymentMode
import com.example.model.ProgressEventStatus
import com.example.model.ThemeMode
import com.example.model.Toy
import com.example.model.ToyCategory
import com.example.model.ToyMaterialEntry
import com.example.model.ToyOrder
import com.example.model.UserRole

enum class RestoreMode(val label: String, val description: String) {
    MERGE(
        label = "Merge (Safe Update & Add Missing)",
        description = "Adds missing records and updates matching IDs without deleting newer workspace data."
    ),
    REPLACE(
        label = "Replace All Workspace Data",
        description = "Permanently deletes all current catalog, artisan, order, dispatch, and calculation data, then restores this backup."
    )
}

data class BackupPreferencesSnapshot(
    val themeMode: String = ThemeMode.SYSTEM.name,
    val colorPalette: String = AppColorPalette.ARTISAN_TEAL.name,
    val activeStartMinute: Int = ArtisanScheduleConfig.DEFAULT_ACTIVE_START_MINUTE,
    val activeEndMinute: Int = ArtisanScheduleConfig.DEFAULT_ACTIVE_END_MINUTE,
    val defaultLeadTimeDays: Int = ArtisanScheduleConfig.DEFAULT_LEAD_TIME_DAYS
)

data class BackupArchive(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val appName: String = "Crochet Craft",
    val appVersionName: String = "",
    val appVersionCode: Int = 0,
    val exportedAtMillis: Long = 0L,
    val exportedByEmail: String = "",
    val workspaceUid: String = "",
    val preferences: BackupPreferencesSnapshot? = null,
    val categories: List<ToyCategory> = emptyList(),
    val materials: List<MaterialItem> = emptyList(),
    val toys: List<Toy> = emptyList(),
    val artisans: List<Artisan> = emptyList(),
    val orders: List<ToyOrder> = emptyList(),
    val assignments: List<ArtisanAssignment> = emptyList(),
    val dispatchReminders: List<DispatchReminder> = emptyList(),
    val artisanCollections: List<ArtisanPaymentCollection> = emptyList(),
    val progressEvents: List<ArtisanProgressEvent> = emptyList(),
    val dispatches: List<OrderDispatch> = emptyList(),
    val materialCalculations: List<MaterialCalculationRecord> = emptyList()
) {
    val totalRecords: Int
        get() = categories.size +
            materials.size +
            toys.size +
            artisans.size +
            orders.size +
            assignments.size +
            dispatchReminders.size +
            artisanCollections.size +
            progressEvents.size +
            dispatches.size +
            materialCalculations.size

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class BackupRestoreSummary(
    val mode: RestoreMode,
    val createdCount: Int,
    val updatedCount: Int,
    val skippedCount: Int,
    val deletedCount: Int,
    val restoredPreferences: Boolean
)

/**
 * Pure-Kotlin RFC 8259 JSON serializer/parser and strict Firestore-rule-aligned
 * validator for Crochet Craft workspace backups.
 *
 * Security & privacy guarantee:
 * Never exports or restores authentication credentials, PIN hashes, role activation
 * codes, activation rate limits, or device-link secrets.
 */
object BackupRestoreCodec {
    const val MAX_BACKUP_JSON_CHARS = 30_000_000
    private const val MAX_JSON_DEPTH = 32

    private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
    private val TOY_CODE_REGEX = Regex("^[A-Z0-9]{1,30}$")
    private val MOBILE_REGEX = Regex("^[0-9]{10}$")
    private val PAN_REGEX = Regex("^[A-Z]{5}[0-9]{4}[A-Z]$")
    private val AADHAR_REGEX = Regex("^[0-9]{12}$")
    private val IFSC_REGEX = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")
    private val ACCOUNT_NO_REGEX = Regex("^[0-9]{6,24}$")
    private val VALID_UNITS = setOf("cm", "in")
    private val VALID_REMINDER_STATUSES = setOf("ACTIVE", "COMPLETED", "CANCELLED")
    private val VALID_AUDIT_ROLES = setOf("ADMIN", "ORDER_MANAGER", "DISPATCHER", "ARTISAN")

    fun isValidFirestoreId(id: String): Boolean = VALID_ID_REGEX.matches(id)

    fun encode(archive: BackupArchive, pretty: Boolean = true): String {
        val root = linkedMapOf<String, Any?>(
            "schemaVersion" to archive.schemaVersion,
            "appName" to archive.appName,
            "appVersionName" to archive.appVersionName,
            "appVersionCode" to archive.appVersionCode,
            "exportedAtMillis" to archive.exportedAtMillis,
            "exportedByEmail" to archive.exportedByEmail,
            "workspaceUid" to archive.workspaceUid,
            "preferences" to archive.preferences?.let { prefs ->
                linkedMapOf<String, Any?>(
                    "themeMode" to prefs.themeMode,
                    "colorPalette" to prefs.colorPalette,
                    "activeStartMinute" to prefs.activeStartMinute,
                    "activeEndMinute" to prefs.activeEndMinute,
                    "defaultLeadTimeDays" to prefs.defaultLeadTimeDays
                )
            },
            "collections" to linkedMapOf<String, Any?>(
                "categories" to archive.categories.map { c ->
                    linkedMapOf<String, Any?>(
                        "id" to c.id,
                        "userId" to c.userId,
                        "name" to c.name,
                        "recordedByUid" to c.recordedByUid,
                        "recordedByName" to c.recordedByName,
                        "recordedByRole" to c.recordedByRole
                    )
                },
                "materials" to archive.materials.map { m ->
                    linkedMapOf<String, Any?>(
                        "id" to m.id,
                        "userId" to m.userId,
                        "colourName" to m.colourName,
                        "colourCode" to m.colourCode,
                        "gramsUsed" to m.gramsUsed,
                        "amountPerGram" to m.amountPerGram,
                        "totalCost" to m.totalCost,
                        "recordedByUid" to m.recordedByUid,
                        "recordedByName" to m.recordedByName,
                        "recordedByRole" to m.recordedByRole
                    )
                },
                "toys" to archive.toys.map { t ->
                    linkedMapOf<String, Any?>(
                        "id" to t.id,
                        "userId" to t.userId,
                        "toyName" to t.toyName,
                        "toyCode" to t.toyCode,
                        "price" to t.price,
                        "photoUri" to t.photoUri,
                        "height" to t.height,
                        "heightUnit" to t.heightUnit,
                        "width" to t.width,
                        "widthUnit" to t.widthUnit,
                        "categoryId" to t.categoryId,
                        "categoryName" to t.categoryName,
                        "materialsUsed" to t.materialsUsed.map { entry ->
                            linkedMapOf<String, Any?>(
                                "materialId" to entry.materialId,
                                "colourName" to entry.colourName,
                                "colourCode" to entry.colourCode,
                                "gramsUsed" to entry.gramsUsed,
                                "amountPerGram" to entry.amountPerGram,
                                "totalCost" to entry.totalCost
                            )
                        },
                        "totalMaterialCost" to t.totalMaterialCost,
                        "recordedByUid" to t.recordedByUid,
                        "recordedByName" to t.recordedByName,
                        "recordedByRole" to t.recordedByRole
                    )
                },
                "artisans" to archive.artisans.map { a ->
                    linkedMapOf<String, Any?>(
                        "id" to a.id,
                        "userId" to a.userId,
                        "photoUri" to a.photoUri,
                        "artisanName" to a.artisanName,
                        "mobileNo" to a.mobileNo,
                        "dobMillis" to a.dobMillis,
                        "warasMillis" to a.warasMillis,
                        "itsNo" to a.itsNo,
                        "panNo" to a.panNo,
                        "aadharNumber" to a.aadharNumber,
                        "accountHolderName" to a.accountHolderName,
                        "bankName" to a.bankName,
                        "accountNo" to a.accountNo,
                        "branch" to a.branch,
                        "ifscCode" to a.ifscCode,
                        "backupContactName" to a.backupContactName,
                        "backupContactNumber" to a.backupContactNumber,
                        "artisanEmail" to a.artisanEmail,
                        // Do not export live device link codes
                        "active" to a.active,
                        "recordedByUid" to a.recordedByUid,
                        "recordedByName" to a.recordedByName,
                        "recordedByRole" to a.recordedByRole
                    )
                },
                "orders" to archive.orders.map { o ->
                    linkedMapOf<String, Any?>(
                        "id" to o.id,
                        "userId" to o.userId,
                        "orderCode" to o.orderCode,
                        "orderDateMillis" to o.orderDateMillis,
                        "toyId" to o.toyId,
                        "toyName" to o.toyName,
                        "toyCode" to o.toyCode,
                        "categoryName" to o.categoryName,
                        "unitPrice" to o.unitPrice,
                        "quantity" to o.quantity,
                        "assignedQty" to o.assignedQty,
                        "dispatchedQty" to o.dispatchedQty,
                        "desiredDispatchDateMillis" to o.desiredDispatchDateMillis,
                        "status" to o.status,
                        "recordedByUid" to o.recordedByUid,
                        "recordedByName" to o.recordedByName,
                        "recordedByRole" to o.recordedByRole
                    )
                },
                "assignments" to archive.assignments.map { asg ->
                    linkedMapOf<String, Any?>(
                        "id" to asg.id,
                        "userId" to asg.userId,
                        "artisanOrderDateMillis" to asg.artisanOrderDateMillis,
                        "orderId" to asg.orderId,
                        "orderCode" to asg.orderCode,
                        "toyId" to asg.toyId,
                        "toyName" to asg.toyName,
                        "categoryName" to asg.categoryName,
                        "artisanId" to asg.artisanId,
                        "artisanName" to asg.artisanName,
                        "qtyAssigned" to asg.qtyAssigned,
                        "completedQty" to asg.completedQty,
                        "unitMaterialCost" to asg.unitMaterialCost,
                        "assignedMaterialCost" to asg.assignedMaterialCost,
                        "amountPaid" to asg.amountPaid,
                        "desiredDispatchDateMillis" to asg.desiredDispatchDateMillis,
                        "recordedByUid" to asg.recordedByUid,
                        "recordedByName" to asg.recordedByName,
                        "recordedByRole" to asg.recordedByRole
                    )
                },
                "dispatch_reminders" to archive.dispatchReminders.map { r ->
                    linkedMapOf<String, Any?>(
                        "id" to r.id,
                        "userId" to r.userId,
                        "artisanId" to r.artisanId,
                        "artisanName" to r.artisanName,
                        "assignmentId" to r.assignmentId,
                        "orderId" to r.orderId,
                        "orderCode" to r.orderCode,
                        "toyName" to r.toyName,
                        "pendingQty" to r.pendingQty,
                        "dispatchDateMillis" to r.dispatchDateMillis,
                        "activeFromMillis" to r.activeFromMillis,
                        "activeUntilMillis" to r.activeUntilMillis,
                        "status" to r.status
                    )
                },
                "artisan_collections" to archive.artisanCollections.map { col ->
                    linkedMapOf<String, Any?>(
                        "id" to col.id,
                        "userId" to col.userId,
                        "artisanId" to col.artisanId,
                        "artisanName" to col.artisanName,
                        "assignmentId" to col.assignmentId,
                        "orderId" to col.orderId,
                        "orderCode" to col.orderCode,
                        "toyName" to col.toyName,
                        "amount" to col.amount,
                        "collectionDateMillis" to col.collectionDateMillis,
                        "paymentMode" to col.paymentMode,
                        "remarks" to col.remarks,
                        "verificationStatus" to col.verificationStatus,
                        "submittedByRole" to col.submittedByRole,
                        "submittedByUid" to col.submittedByUid,
                        "verifiedByUid" to col.verifiedByUid,
                        "verifiedAtMillis" to col.verifiedAtMillis,
                        "verificationNote" to col.verificationNote,
                        "recordedByUid" to col.recordedByUid,
                        "recordedByName" to col.recordedByName,
                        "recordedByRole" to col.recordedByRole
                    )
                },
                "artisan_progress_events" to archive.progressEvents.map { ev ->
                    linkedMapOf<String, Any?>(
                        "id" to ev.id,
                        "userId" to ev.userId,
                        "artisanId" to ev.artisanId,
                        "artisanName" to ev.artisanName,
                        "assignmentId" to ev.assignmentId,
                        "orderId" to ev.orderId,
                        "orderCode" to ev.orderCode,
                        "toyName" to ev.toyName,
                        "qtyCompletedDelta" to ev.qtyCompletedDelta,
                        "note" to ev.note,
                        "status" to ev.status,
                        "submittedByUid" to ev.submittedByUid,
                        "reportedAtMillis" to ev.reportedAtMillis
                    )
                },
                "dispatches" to archive.dispatches.map { d ->
                    linkedMapOf<String, Any?>(
                        "id" to d.id,
                        "userId" to d.userId,
                        "dispatchCode" to d.dispatchCode,
                        "dispatchDateMillis" to d.dispatchDateMillis,
                        "dispatchCity" to d.dispatchCity,
                        "dispatchedBy" to d.dispatchedBy,
                        "bundleWeightKg" to d.bundleWeightKg,
                        "courierCharges" to d.courierCharges,
                        "bundlePhotoUri" to d.bundlePhotoUri,
                        "receiptUri" to d.receiptUri,
                        "receiptName" to d.receiptName,
                        "items" to d.items.map { item ->
                            linkedMapOf<String, Any?>(
                                "assignmentId" to item.assignmentId,
                                "orderId" to item.orderId,
                                "orderCode" to item.orderCode,
                                "artisanId" to item.artisanId,
                                "artisanName" to item.artisanName,
                                "toyId" to item.toyId,
                                "toyName" to item.toyName,
                                "assignedQty" to item.assignedQty,
                                "completedQty" to item.completedQty,
                                "balanceQty" to item.balanceQty
                            )
                        },
                        "totalCompletedQty" to d.totalCompletedQty,
                        "recordedByUid" to d.recordedByUid,
                        "recordedByName" to d.recordedByName,
                        "recordedByRole" to d.recordedByRole
                    )
                },
                "material_calculations" to archive.materialCalculations.map { calc ->
                    linkedMapOf<String, Any?>(
                        "id" to calc.id,
                        "userId" to calc.userId,
                        "toyId" to calc.toyId,
                        "toyName" to calc.toyName,
                        "toyCode" to calc.toyCode,
                        "categoryName" to calc.categoryName,
                        "toyQuantity" to calc.toyQuantity,
                        "items" to calc.items.map { item ->
                            linkedMapOf<String, Any?>(
                                "materialId" to item.materialId,
                                "colourName" to item.colourName,
                                "colourCode" to item.colourCode,
                                "qtyPerToyGrams" to item.qtyPerToyGrams,
                                "cumulativeTotalGrams" to item.cumulativeTotalGrams,
                                "divisor" to item.divisor,
                                "calculatedResult" to item.calculatedResult
                            )
                        },
                        "totalCumulativeGrams" to calc.totalCumulativeGrams,
                        "calculatedAtMillis" to calc.calculatedAtMillis,
                        "recordedByUid" to calc.recordedByUid,
                        "recordedByName" to calc.recordedByName,
                        "recordedByRole" to calc.recordedByRole
                    )
                }
            )
        )
        return JsonCodec.stringify(root, pretty = pretty)
    }

    fun decodeAndValidate(jsonText: String): Result<BackupArchive> = runCatching {
        require(jsonText.isNotBlank()) { "Backup file is empty." }
        require(jsonText.length <= MAX_BACKUP_JSON_CHARS) {
            "Backup file is too large to process safely."
        }
        val root = JsonCodec.parseObject(jsonText, maxDepth = MAX_JSON_DEPTH)

        val schemaVersion = root.optLong("schemaVersion", -1L).toInt()
        require(schemaVersion == BackupArchive.CURRENT_SCHEMA_VERSION) {
            if (schemaVersion <= 0) "Invalid backup file: missing or invalid schemaVersion."
            else "Unsupported backup schema version ($schemaVersion). Please update the app first."
        }

        val appName = root.optString("appName", "Crochet Craft").take(100)
        val appVersionName = root.optString("appVersionName", "").take(40)
        val appVersionCode = root.optLong("appVersionCode", 0L).toInt().coerceAtLeast(0)
        val exportedAtMillis = root.optLong("exportedAtMillis", 0L)
        require(exportedAtMillis > 0L) { "Invalid backup file: missing exportedAtMillis." }
        val exportedByEmail = root.optString("exportedByEmail", "").take(150)
        val workspaceUid = root.optString("workspaceUid", "").take(128)

        val prefsObj = root.optObjectOrNull("preferences")
        val preferences = prefsObj?.let { p ->
            val rawTheme = p.optString("themeMode", ThemeMode.SYSTEM.name)
            val theme = ThemeMode.entries.firstOrNull { it.name == rawTheme }?.name ?: ThemeMode.SYSTEM.name
            val palette = AppColorPalette.fromRaw(p.optString("colorPalette", AppColorPalette.ARTISAN_TEAL.name)).name
            val startMin = p.optLong("activeStartMinute", ArtisanScheduleConfig.DEFAULT_ACTIVE_START_MINUTE.toLong())
                .toInt().coerceIn(0, 22 * 60)
            val endMin = p.optLong("activeEndMinute", ArtisanScheduleConfig.DEFAULT_ACTIVE_END_MINUTE.toLong())
                .toInt().coerceIn(startMin + 60, 23 * 60 + 59)
            val leadDays = p.optLong("defaultLeadTimeDays", ArtisanScheduleConfig.DEFAULT_LEAD_TIME_DAYS.toLong())
                .toInt().coerceIn(1, 90)
            BackupPreferencesSnapshot(
                themeMode = theme,
                colorPalette = palette,
                activeStartMinute = startMin,
                activeEndMinute = endMin,
                defaultLeadTimeDays = leadDays
            )
        }

        val collectionsObj = root.optObjectOrNull("collections")
            ?: throw IllegalArgumentException("Invalid backup file: missing 'collections' section.")

        val categories = parseCategories(collectionsObj.optObjectList("categories"))
        val materials = parseMaterials(collectionsObj.optObjectList("materials"))
        val toys = parseToys(collectionsObj.optObjectList("toys"))
        val artisans = parseArtisans(collectionsObj.optObjectList("artisans"))
        val orders = parseOrders(collectionsObj.optObjectList("orders"))
        val assignments = parseAssignments(collectionsObj.optObjectList("assignments"))
        val dispatchReminders = parseDispatchReminders(collectionsObj.optObjectList("dispatch_reminders"))
        val artisanCollections = parseArtisanCollections(collectionsObj.optObjectList("artisan_collections"))
        val progressEvents = parseProgressEvents(collectionsObj.optObjectList("artisan_progress_events"))
        val dispatches = parseDispatches(collectionsObj.optObjectList("dispatches"))
        val materialCalculations = parseMaterialCalculations(collectionsObj.optObjectList("material_calculations"))

        val archive = BackupArchive(
            schemaVersion = schemaVersion,
            appName = appName,
            appVersionName = appVersionName,
            appVersionCode = appVersionCode,
            exportedAtMillis = exportedAtMillis,
            exportedByEmail = exportedByEmail,
            workspaceUid = workspaceUid,
            preferences = preferences,
            categories = categories,
            materials = materials,
            toys = toys,
            artisans = artisans,
            orders = orders,
            assignments = assignments,
            dispatchReminders = dispatchReminders,
            artisanCollections = artisanCollections,
            progressEvents = progressEvents,
            dispatches = dispatches,
            materialCalculations = materialCalculations
        )
        validateArchive(archive)
        archive
    }

    fun validateArchive(archive: BackupArchive) {
        require(archive.schemaVersion == BackupArchive.CURRENT_SCHEMA_VERSION) {
            "Unsupported backup schema version: ${archive.schemaVersion}"
        }
        checkUniqueValidIds("categories", archive.categories.map { it.id })
        archive.categories.forEachIndexed { idx, c ->
            require(c.name.trim().length in 1..60) { "Category #$idx has invalid name." }
        }

        checkUniqueValidIds("materials", archive.materials.map { it.id })
        archive.materials.forEachIndexed { idx, m ->
            require(m.colourName.trim().length in 1..80) { "Material #$idx has invalid colourName." }
            require(m.colourCode.trim().length in 1..30) { "Material #$idx has invalid colourCode." }
            require(m.gramsUsed.isFinite() && m.gramsUsed > 0.0) { "Material #$idx has invalid gramsUsed." }
            require(m.amountPerGram.isFinite() && m.amountPerGram >= 0.0) { "Material #$idx has invalid amountPerGram." }
            require(m.totalCost.isFinite() && m.totalCost >= 0.0) { "Material #$idx has invalid totalCost." }
        }

        checkUniqueValidIds("toys", archive.toys.map { it.id })
        archive.toys.forEachIndexed { idx, t ->
            require(t.toyName.trim().length in 1..100) { "Toy #$idx has invalid toyName." }
            require(TOY_CODE_REGEX.matches(t.toyCode.trim())) { "Toy #$idx has invalid toyCode (${t.toyCode})." }
            require(t.price.isFinite() && t.price > 0.0) { "Toy #$idx has invalid price." }
            require((t.photoUri?.length ?: 0) <= PhotoSyncCodec.MAX_FIRESTORE_PHOTO_LENGTH) {
                "Toy #$idx photo payload exceeds limit."
            }
            require(t.height.isFinite() && t.height > 0.0 && t.heightUnit in VALID_UNITS) {
                "Toy #$idx has invalid height."
            }
            require(t.width.isFinite() && t.width > 0.0 && t.widthUnit in VALID_UNITS) {
                "Toy #$idx has invalid width."
            }
            require(t.categoryId.isNotBlank() && t.categoryId.length <= 128) {
                "Toy #$idx has invalid categoryId."
            }
            require(t.categoryName.trim().length in 1..60) {
                "Toy #$idx has invalid categoryName."
            }
            require(t.materialsUsed.size <= 30) { "Toy #$idx exceeds 30 material entries." }
            require(t.totalMaterialCost.isFinite() && t.totalMaterialCost >= 0.0) {
                "Toy #$idx has invalid totalMaterialCost."
            }
        }

        checkUniqueValidIds("artisans", archive.artisans.map { it.id })
        archive.artisans.forEachIndexed { idx, a ->
            require(a.artisanName.trim().length in 1..100) { "Artisan #$idx has invalid artisanName." }
            require((a.photoUri?.length ?: 0) <= 500) { "Artisan #$idx photoUri exceeds 500 chars." }
            require(MOBILE_REGEX.matches(a.mobileNo.trim())) { "Artisan #$idx has invalid mobileNo." }
            require(com.example.model.BirthdayWishEngine.validateDobMillis(a.dobMillis) == null) {
                "Artisan #$idx has invalid dobMillis."
            }
            require(a.itsNo.trim().length in 1..40) { "Artisan #$idx has invalid itsNo." }
            require(PAN_REGEX.matches(a.panNo.trim())) { "Artisan #$idx has invalid panNo." }
            require(a.aadharNumber.isBlank() || AADHAR_REGEX.matches(a.aadharNumber.trim())) {
                "Artisan #$idx has invalid aadharNumber."
            }
            require(a.accountHolderName.trim().length in 1..100) { "Artisan #$idx has invalid accountHolderName." }
            require(a.bankName.trim().length in 1..100) { "Artisan #$idx has invalid bankName." }
            require(ACCOUNT_NO_REGEX.matches(a.accountNo.trim())) { "Artisan #$idx has invalid accountNo." }
            require(a.branch.trim().length in 1..100) { "Artisan #$idx has invalid branch." }
            require(IFSC_REGEX.matches(a.ifscCode.trim())) { "Artisan #$idx has invalid ifscCode." }
            require(a.backupContactName.trim().length in 1..100) { "Artisan #$idx has invalid backupContactName." }
            require(MOBILE_REGEX.matches(a.backupContactNumber.trim())) {
                "Artisan #$idx has invalid backupContactNumber."
            }
            require(a.artisanEmail.length <= 150) { "Artisan #$idx email exceeds 150 chars." }
        }

        checkUniqueValidIds("orders", archive.orders.map { it.id })
        archive.orders.forEachIndexed { idx, o ->
            require(o.orderCode.trim().length in 1..40) { "Order #$idx has invalid orderCode." }
            require(o.orderDateMillis > 0L) { "Order #$idx has invalid orderDateMillis." }
            require(o.toyId.isNotBlank() && o.toyId.length <= 128) { "Order #$idx has invalid toyId." }
            require(o.toyName.trim().length in 1..100) { "Order #$idx has invalid toyName." }
            require(o.toyCode.trim().length in 1..30) { "Order #$idx has invalid toyCode." }
            require(o.categoryName.trim().length in 1..60) { "Order #$idx has invalid categoryName." }
            require(o.unitPrice.isFinite() && o.unitPrice >= 0.0) { "Order #$idx has invalid unitPrice." }
            require(o.quantity > 0L) { "Order #$idx has invalid quantity." }
            require(o.assignedQty in 0L..o.quantity) { "Order #$idx assignedQty out of bounds." }
            require(o.dispatchedQty in 0L..o.quantity) { "Order #$idx dispatchedQty out of bounds." }
            require(o.desiredDispatchDateMillis >= o.orderDateMillis) {
                "Order #$idx desiredDispatchDateMillis precedes orderDateMillis."
            }
            require(OrderStatus.entries.any { it.name == o.status }) { "Order #$idx has invalid status (${o.status})." }
        }

        checkUniqueValidIds("assignments", archive.assignments.map { it.id })
        archive.assignments.forEachIndexed { idx, asg ->
            require(asg.artisanOrderDateMillis > 0L) { "Assignment #$idx has invalid artisanOrderDateMillis." }
            require(asg.orderId.isNotBlank() && asg.orderId.length <= 128) { "Assignment #$idx has invalid orderId." }
            require(asg.orderCode.trim().length in 1..40) { "Assignment #$idx has invalid orderCode." }
            require(asg.toyId.isNotBlank() && asg.toyId.length <= 128) { "Assignment #$idx has invalid toyId." }
            require(asg.toyName.trim().length in 1..100) { "Assignment #$idx has invalid toyName." }
            require(asg.categoryName.trim().length in 1..60) { "Assignment #$idx has invalid categoryName." }
            require(asg.artisanId.isNotBlank() && asg.artisanId.length <= 128) {
                "Assignment #$idx has invalid artisanId."
            }
            require(asg.artisanName.trim().length in 1..100) { "Assignment #$idx has invalid artisanName." }
            require(asg.qtyAssigned > 0L) { "Assignment #$idx has invalid qtyAssigned." }
            require(asg.completedQty in 0L..asg.qtyAssigned) { "Assignment #$idx completedQty out of bounds." }
            require(asg.unitMaterialCost.isFinite() && asg.unitMaterialCost >= 0.0) {
                "Assignment #$idx has invalid unitMaterialCost."
            }
            require(asg.assignedMaterialCost.isFinite() && asg.assignedMaterialCost >= 0.0) {
                "Assignment #$idx has invalid assignedMaterialCost."
            }
            require(asg.amountPaid.isFinite() && asg.amountPaid >= 0.0) {
                "Assignment #$idx has invalid amountPaid."
            }
            require(asg.desiredDispatchDateMillis >= 0L) {
                "Assignment #$idx has negative desiredDispatchDateMillis."
            }
        }

        checkUniqueValidIds("dispatch_reminders", archive.dispatchReminders.map { it.id })
        archive.dispatchReminders.forEachIndexed { idx, r ->
            require(r.artisanId.isNotBlank() && r.artisanId.length <= 128) { "Reminder #$idx invalid artisanId." }
            require(r.artisanName.trim().length in 1..100) { "Reminder #$idx invalid artisanName." }
            require(r.assignmentId.isNotBlank() && r.assignmentId.length <= 128) { "Reminder #$idx invalid assignmentId." }
            require(r.orderId.isNotBlank() && r.orderId.length <= 128) { "Reminder #$idx invalid orderId." }
            require(r.orderCode.trim().length in 1..40) { "Reminder #$idx invalid orderCode." }
            require(r.toyName.trim().length in 1..100) { "Reminder #$idx invalid toyName." }
            require(r.pendingQty > 0L) { "Reminder #$idx pendingQty must be positive." }
            require(r.dispatchDateMillis > 0L && r.activeFromMillis > 0L) { "Reminder #$idx invalid dates." }
            require(r.activeUntilMillis >= r.activeFromMillis) { "Reminder #$idx activeUntil precedes activeFrom." }
            require(r.status in VALID_REMINDER_STATUSES) { "Reminder #$idx invalid status (${r.status})." }
        }

        checkUniqueValidIds("artisan_collections", archive.artisanCollections.map { it.id })
        archive.artisanCollections.forEachIndexed { idx, c ->
            require(c.artisanId.isNotBlank() && c.artisanId.length <= 128) { "Collection #$idx invalid artisanId." }
            require(c.artisanName.trim().length in 1..100) { "Collection #$idx invalid artisanName." }
            require(c.assignmentId.isNotBlank() && c.assignmentId.length <= 128) { "Collection #$idx invalid assignmentId." }
            require(c.orderId.isNotBlank() && c.orderId.length <= 128) { "Collection #$idx invalid orderId." }
            require(c.orderCode.trim().length in 1..40) { "Collection #$idx invalid orderCode." }
            require(c.toyName.trim().length in 1..100) { "Collection #$idx invalid toyName." }
            require(c.amount.isFinite() && c.amount > 0.0) { "Collection #$idx amount must be positive." }
            require(c.collectionDateMillis > 0L) { "Collection #$idx invalid collectionDateMillis." }
            require(PaymentMode.entries.any { it.name == c.paymentMode }) {
                "Collection #$idx invalid paymentMode (${c.paymentMode})."
            }
            require(c.remarks.length <= 300) { "Collection #$idx remarks exceeds 300 chars." }
            require(CollectionVerificationStatus.entries.any { it.name == c.verificationStatus }) {
                "Collection #$idx invalid verificationStatus (${c.verificationStatus})."
            }
        }

        checkUniqueValidIds("artisan_progress_events", archive.progressEvents.map { it.id })
        archive.progressEvents.forEachIndexed { idx, ev ->
            require(ev.artisanId.isNotBlank() && ev.artisanId.length <= 128) { "ProgressEvent #$idx invalid artisanId." }
            require(ev.artisanName.trim().length in 1..100) { "ProgressEvent #$idx invalid artisanName." }
            require(ev.assignmentId.isNotBlank() && ev.assignmentId.length <= 128) {
                "ProgressEvent #$idx invalid assignmentId."
            }
            require(ev.orderId.isNotBlank() && ev.orderId.length <= 128) { "ProgressEvent #$idx invalid orderId." }
            require(ev.orderCode.trim().length in 1..40) { "ProgressEvent #$idx invalid orderCode." }
            require(ev.toyName.trim().length in 1..100) { "ProgressEvent #$idx invalid toyName." }
            require(ev.qtyCompletedDelta > 0L) { "ProgressEvent #$idx qtyCompletedDelta must be positive." }
            require(ev.note.length <= 300) { "ProgressEvent #$idx note exceeds 300 chars." }
            require(ProgressEventStatus.entries.any { it.name == ev.status }) {
                "ProgressEvent #$idx invalid status (${ev.status})."
            }
            require(ev.reportedAtMillis > 0L) { "ProgressEvent #$idx invalid reportedAtMillis." }
        }

        checkUniqueValidIds("dispatches", archive.dispatches.map { it.id })
        archive.dispatches.forEachIndexed { idx, d ->
            require(d.dispatchCode.trim().length in 1..40) { "Dispatch #$idx invalid dispatchCode." }
            require(d.dispatchDateMillis > 0L) { "Dispatch #$idx invalid dispatchDateMillis." }
            require(d.dispatchCity.trim().length in 1..80) { "Dispatch #$idx invalid dispatchCity." }
            require(d.dispatchedBy.trim().length in 1..100) { "Dispatch #$idx invalid dispatchedBy." }
            require(d.bundleWeightKg.isFinite() && d.bundleWeightKg > 0.0) {
                "Dispatch #$idx bundleWeightKg must be positive."
            }
            require(d.courierCharges.isFinite() && d.courierCharges >= 0.0) {
                "Dispatch #$idx courierCharges must be non-negative."
            }
            require((d.bundlePhotoUri?.length ?: 0) <= 500) { "Dispatch #$idx bundlePhotoUri exceeds 500 chars." }
            require((d.receiptUri?.length ?: 0) <= 500) { "Dispatch #$idx receiptUri exceeds 500 chars." }
            require((d.receiptName?.length ?: 0) <= 120) { "Dispatch #$idx receiptName exceeds 120 chars." }
            require(d.items.size in 1..30) { "Dispatch #$idx must contain 1 to 30 items." }
            require(d.totalCompletedQty > 0L) { "Dispatch #$idx totalCompletedQty must be positive." }
        }

        checkUniqueValidIds("material_calculations", archive.materialCalculations.map { it.id })
        archive.materialCalculations.forEachIndexed { idx, calc ->
            require(calc.toyId.isNotBlank() && calc.toyId.length <= 128) { "Calculation #$idx invalid toyId." }
            require(calc.toyName.trim().length in 1..100) { "Calculation #$idx invalid toyName." }
            require(calc.toyCode.trim().length in 1..30) { "Calculation #$idx invalid toyCode." }
            require(calc.categoryName.length <= 60) { "Calculation #$idx categoryName exceeds 60 chars." }
            require(calc.toyQuantity > 0L) { "Calculation #$idx toyQuantity must be positive." }
            require(calc.items.size in 1..30) { "Calculation #$idx must contain 1 to 30 items." }
            require(calc.totalCumulativeGrams.isFinite() && calc.totalCumulativeGrams >= 0.0) {
                "Calculation #$idx totalCumulativeGrams invalid."
            }
            require(calc.calculatedAtMillis > 0L) { "Calculation #$idx invalid calculatedAtMillis." }
        }
    }

    private fun checkUniqueValidIds(collectionName: String, ids: List<String>) {
        val seen = HashSet<String>(ids.size)
        ids.forEachIndexed { idx, id ->
            require(isValidFirestoreId(id)) {
                "Invalid document ID in '$collectionName' at index $idx."
            }
            require(seen.add(id)) {
                "Duplicate document ID '$id' in '$collectionName'."
            }
        }
    }

    private fun sanitizeAuditRole(raw: String): String =
        raw.takeIf { it in VALID_AUDIT_ROLES } ?: ""

    private fun parseCategories(list: List<Map<String, Any?>>): List<ToyCategory> =
        list.map { m ->
            ToyCategory(
                id = m.reqString("id"),
                userId = m.optString("userId", ""),
                name = m.reqString("name").trim(),
                recordedByUid = m.optString("recordedByUid", "").take(128),
                recordedByName = m.optString("recordedByName", "").take(100),
                recordedByRole = sanitizeAuditRole(m.optString("recordedByRole", ""))
            )
        }

    private fun parseMaterials(list: List<Map<String, Any?>>): List<MaterialItem> =
        list.map { m ->
            MaterialItem(
                id = m.reqString("id"),
                userId = m.optString("userId", ""),
                colourName = m.reqString("colourName").trim(),
                colourCode = m.reqString("colourCode").trim(),
                gramsUsed = m.reqDouble("gramsUsed"),
                amountPerGram = m.reqDouble("amountPerGram"),
                totalCost = m.reqDouble("totalCost"),
                recordedByUid = m.optString("recordedByUid", "").take(128),
                recordedByName = m.optString("recordedByName", "").take(100),
                recordedByRole = sanitizeAuditRole(m.optString("recordedByRole", ""))
            )
        }

    private fun parseToys(list: List<Map<String, Any?>>): List<Toy> =
        list.map { m ->
            val materialsUsed = m.optObjectList("materialsUsed").map { entry ->
                ToyMaterialEntry(
                    materialId = entry.optString("materialId", ""),
                    colourName = entry.optString("colourName", ""),
                    colourCode = entry.optString("colourCode", "#F97316"),
                    gramsUsed = entry.optDouble("gramsUsed", 0.0),
                    amountPerGram = entry.optDouble("amountPerGram", 0.0),
                    totalCost = entry.optDouble("totalCost", 0.0)
                )
            }
            Toy(
                id = m.reqString("id"),
                userId = m.optString("userId", ""),
                toyName = m.reqString("toyName").trim(),
                toyCode = m.reqString("toyCode").trim().uppercase(),
                price = m.reqDouble("price"),
                photoUri = m.optNullableString("photoUri")?.trim()?.takeIf { it.isNotEmpty() },
                height = m.reqDouble("height"),
                heightUnit = m.reqString("heightUnit").trim(),
                width = m.reqDouble("width"),
                widthUnit = m.reqString("widthUnit").trim(),
                categoryId = m.reqString("categoryId").trim(),
                categoryName = m.reqString("categoryName").trim(),
                materialsUsed = materialsUsed,
                totalMaterialCost = m.reqDouble("totalMaterialCost"),
                recordedByUid = m.optString("recordedByUid", "").take(128),
                recordedByName = m.optString("recordedByName", "").take(100),
                recordedByRole = sanitizeAuditRole(m.optString("recordedByRole", ""))
            )
        }

    private fun parseArtisans(list: List<Map<String, Any?>>): List<Artisan> =
        list.map { m ->
            Artisan(
                id = m.reqString("id"),
                userId = m.optString("userId", ""),
                photoUri = m.optNullableString("photoUri")?.trim()?.takeIf { it.isNotEmpty() },
                artisanName = m.reqString("artisanName").trim(),
                mobileNo = m.reqString("mobileNo").trim(),
                dobMillis = m.optNullableLong("dobMillis"),
                warasMillis = m.optNullableLong("warasMillis"),
                itsNo = m.reqString("itsNo").trim(),
                panNo = m.reqString("panNo").trim().uppercase(),
                aadharNumber = m.optString("aadharNumber", "").trim(),
                accountHolderName = m.reqString("accountHolderName").trim(),
                bankName = m.reqString("bankName").trim(),
                accountNo = m.reqString("accountNo").trim(),
                branch = m.reqString("branch").trim(),
                ifscCode = m.reqString("ifscCode").trim().uppercase(),
                backupContactName = m.reqString("backupContactName").trim(),
                backupContactNumber = m.reqString("backupContactNumber").trim(),
                artisanEmail = m.optString("artisanEmail", "").trim().take(150),
                activeLinkCode = "",
                active = m.optBoolean("active", true),
                recordedByUid = m.optString("recordedByUid", "").take(128),
                recordedByName = m.optString("recordedByName", "").take(100),
                recordedByRole = sanitizeAuditRole(m.optString("recordedByRole", ""))
            )
        }

    private fun parseOrders(list: List<Map<String, Any?>>): List<ToyOrder> =
        list.map { m ->
            ToyOrder(
                id = m.reqString("id"),
                userId = m.optString("userId", ""),
                orderCode = m.reqString("orderCode").trim(),
                orderDateMillis = m.reqLong("orderDateMillis"),
                toyId = m.reqString("toyId").trim(),
                toyName = m.reqString("toyName").trim(),
                toyCode = m.reqString("toyCode").trim(),
                categoryName = m.reqString("categoryName").trim(),
                unitPrice = m.reqDouble("unitPrice"),
                quantity = m.reqLong("quantity"),
                assignedQty = m.optLong("assignedQty", 0L),
                dispatchedQty = m.optLong("dispatchedQty", 0L),
                desiredDispatchDateMillis = m.reqLong("desiredDispatchDateMillis"),
                status = m.reqString("status").trim(),
                recordedByUid = m.optString("recordedByUid", "").take(128),
                recordedByName = m.optString("recordedByName", "").take(100),
                recordedByRole = sanitizeAuditRole(m.optString("recordedByRole", ""))
            )
        }

    private fun parseAssignments(list: List<Map<String, Any?>>): List<ArtisanAssignment> =
        list.map { m ->
            ArtisanAssignment(
                id = m.reqString("id"),
                userId = m.optString("userId", ""),
                artisanOrderDateMillis = m.reqLong("artisanOrderDateMillis"),
                orderId = m.reqString("orderId").trim(),
                orderCode = m.reqString("orderCode").trim(),
                toyId = m.reqString("toyId").trim(),
                toyName = m.reqString("toyName").trim(),
                categoryName = m.reqString("categoryName").trim(),
                artisanId = m.reqString("artisanId").trim(),
                artisanName = m.reqString("artisanName").trim(),
                qtyAssigned = m.reqLong("qtyAssigned"),
                completedQty = m.optLong("completedQty", 0L),
                unitMaterialCost = m.optDouble("unitMaterialCost", 0.0),
                assignedMaterialCost = m.optDouble("assignedMaterialCost", 0.0),
                amountPaid = m.optDouble("amountPaid", 0.0),
                desiredDispatchDateMillis = m.optLong("desiredDispatchDateMillis", 0L),
                recordedByUid = m.optString("recordedByUid", "").take(128),
                recordedByName = m.optString("recordedByName", "").take(100),
                recordedByRole = sanitizeAuditRole(m.optString("recordedByRole", ""))
            )
        }

    private fun parseDispatchReminders(list: List<Map<String, Any?>>): List<DispatchReminder> =
        list.map { m ->
            DispatchReminder(
                id = m.reqString("id"),
                userId = m.optString("userId", ""),
                artisanId = m.reqString("artisanId").trim(),
                artisanName = m.reqString("artisanName").trim(),
                assignmentId = m.reqString("assignmentId").trim(),
                orderId = m.reqString("orderId").trim(),
                orderCode = m.reqString("orderCode").trim(),
                toyName = m.reqString("toyName").trim(),
                pendingQty = m.reqLong("pendingQty"),
                dispatchDateMillis = m.reqLong("dispatchDateMillis"),
                activeFromMillis = m.reqLong("activeFromMillis"),
                activeUntilMillis = m.reqLong("activeUntilMillis"),
                status = m.optString("status", "ACTIVE").trim()
            )
        }

    private fun parseArtisanCollections(list: List<Map<String, Any?>>): List<ArtisanPaymentCollection> =
        list.map { m ->
            val rawVerStatus = m.optString("verificationStatus", CollectionVerificationStatus.VERIFIED.name)
            val rawSubRole = m.optString("submittedByRole", UserRole.ADMIN.name).let {
                if (it in VALID_AUDIT_ROLES) it else UserRole.ADMIN.name
            }
            ArtisanPaymentCollection(
                id = m.reqString("id"),
                userId = m.optString("userId", ""),
                artisanId = m.reqString("artisanId").trim(),
                artisanName = m.reqString("artisanName").trim(),
                assignmentId = m.reqString("assignmentId").trim(),
                orderId = m.reqString("orderId").trim(),
                orderCode = m.reqString("orderCode").trim(),
                toyName = m.reqString("toyName").trim(),
                amount = m.reqDouble("amount"),
                collectionDateMillis = m.reqLong("collectionDateMillis"),
                paymentMode = m.reqString("paymentMode").trim(),
                remarks = m.optString("remarks", "").take(300),
                verificationStatus = rawVerStatus,
                submittedByRole = rawSubRole,
                submittedByUid = m.optString("submittedByUid", "").take(128),
                verifiedByUid = m.optString("verifiedByUid", "").take(128),
                verifiedAtMillis = m.optLong("verifiedAtMillis", 0L).coerceAtLeast(0L),
                verificationNote = m.optString("verificationNote", "").take(300),
                recordedByUid = m.optString("recordedByUid", "").take(128),
                recordedByName = m.optString("recordedByName", "").take(100),
                recordedByRole = sanitizeAuditRole(m.optString("recordedByRole", ""))
            )
        }

    private fun parseProgressEvents(list: List<Map<String, Any?>>): List<ArtisanProgressEvent> =
        list.map { m ->
            ArtisanProgressEvent(
                id = m.reqString("id"),
                userId = m.optString("userId", ""),
                artisanId = m.reqString("artisanId").trim(),
                artisanName = m.reqString("artisanName").trim(),
                assignmentId = m.reqString("assignmentId").trim(),
                orderId = m.reqString("orderId").trim(),
                orderCode = m.reqString("orderCode").trim(),
                toyName = m.reqString("toyName").trim(),
                qtyCompletedDelta = m.reqLong("qtyCompletedDelta"),
                note = m.optString("note", "").take(300),
                status = m.optString("status", ProgressEventStatus.PENDING_REVIEW.name).trim(),
                submittedByUid = m.optString("submittedByUid", "").take(128),
                reportedAtMillis = m.reqLong("reportedAtMillis")
            )
        }

    private fun parseDispatches(list: List<Map<String, Any?>>): List<OrderDispatch> =
        list.map { m ->
            val items = m.optObjectList("items").map { item ->
                DispatchLineItem(
                    assignmentId = item.optString("assignmentId", ""),
                    orderId = item.optString("orderId", ""),
                    orderCode = item.optString("orderCode", ""),
                    artisanId = item.optString("artisanId", ""),
                    artisanName = item.optString("artisanName", ""),
                    toyId = item.optString("toyId", ""),
                    toyName = item.optString("toyName", ""),
                    assignedQty = item.optLong("assignedQty", 0L),
                    completedQty = item.optLong("completedQty", 0L),
                    balanceQty = item.optLong("balanceQty", 0L)
                )
            }
            OrderDispatch(
                id = m.reqString("id"),
                userId = m.optString("userId", ""),
                dispatchCode = m.reqString("dispatchCode").trim(),
                dispatchDateMillis = m.reqLong("dispatchDateMillis"),
                dispatchCity = m.reqString("dispatchCity").trim(),
                dispatchedBy = m.reqString("dispatchedBy").trim(),
                bundleWeightKg = m.reqDouble("bundleWeightKg"),
                courierCharges = m.optDouble("courierCharges", 0.0),
                bundlePhotoUri = m.optNullableString("bundlePhotoUri")?.trim()?.takeIf { it.isNotEmpty() },
                receiptUri = m.optNullableString("receiptUri")?.trim()?.takeIf { it.isNotEmpty() },
                receiptName = m.optNullableString("receiptName")?.trim()?.takeIf { it.isNotEmpty() },
                items = items,
                totalCompletedQty = m.reqLong("totalCompletedQty"),
                recordedByUid = m.optString("recordedByUid", "").take(128),
                recordedByName = m.optString("recordedByName", "").take(100),
                recordedByRole = sanitizeAuditRole(m.optString("recordedByRole", ""))
            )
        }

    private fun parseMaterialCalculations(list: List<Map<String, Any?>>): List<MaterialCalculationRecord> =
        list.map { m ->
            val items = m.optObjectList("items").map { item ->
                MaterialCalculationLineItem(
                    materialId = item.optString("materialId", ""),
                    colourName = item.optString("colourName", ""),
                    colourCode = item.optString("colourCode", "#F97316"),
                    qtyPerToyGrams = item.optDouble("qtyPerToyGrams", 0.0),
                    cumulativeTotalGrams = item.optDouble("cumulativeTotalGrams", 0.0),
                    divisor = item.optDouble("divisor", 0.0),
                    calculatedResult = item.optDouble("calculatedResult", 0.0)
                )
            }
            MaterialCalculationRecord(
                id = m.reqString("id"),
                userId = m.optString("userId", ""),
                toyId = m.reqString("toyId").trim(),
                toyName = m.reqString("toyName").trim(),
                toyCode = m.reqString("toyCode").trim(),
                categoryName = m.optString("categoryName", "").trim(),
                toyQuantity = m.reqLong("toyQuantity"),
                items = items,
                totalCumulativeGrams = m.reqDouble("totalCumulativeGrams"),
                calculatedAtMillis = m.reqLong("calculatedAtMillis"),
                recordedByUid = m.optString("recordedByUid", "").take(128),
                recordedByName = m.optString("recordedByName", "").take(100),
                recordedByRole = sanitizeAuditRole(m.optString("recordedByRole", ""))
            )
        }

    private fun Map<String, Any?>.reqString(key: String): String {
        val value = this[key] as? String
            ?: throw IllegalArgumentException("Missing or non-string field '$key'.")
        return value
    }

    private fun Map<String, Any?>.optString(key: String, default: String): String =
        (this[key] as? String) ?: default

    private fun Map<String, Any?>.optNullableString(key: String): String? =
        this[key] as? String

    private fun Map<String, Any?>.reqLong(key: String): Long {
        val value = this[key] ?: throw IllegalArgumentException("Missing numeric field '$key'.")
        return when (value) {
            is Long -> value
            is Int -> value.toLong()
            is Double -> value.toLong()
            is Float -> value.toLong()
            else -> throw IllegalArgumentException("Field '$key' must be an integer.")
        }
    }

    private fun Map<String, Any?>.optLong(key: String, default: Long): Long {
        val value = this[key] ?: return default
        return when (value) {
            is Long -> value
            is Int -> value.toLong()
            is Double -> value.toLong()
            is Float -> value.toLong()
            else -> default
        }
    }

    private fun Map<String, Any?>.optNullableLong(key: String): Long? {
        val value = this[key] ?: return null
        return when (value) {
            is Long -> value
            is Int -> value.toLong()
            is Double -> value.toLong()
            is Float -> value.toLong()
            else -> throw IllegalArgumentException("Field '$key' must be an integer or null.")
        }
    }

    private fun Map<String, Any?>.reqDouble(key: String): Double {
        val value = this[key] ?: throw IllegalArgumentException("Missing numeric field '$key'.")
        return when (value) {
            is Double -> value
            is Float -> value.toDouble()
            is Long -> value.toDouble()
            is Int -> value.toDouble()
            else -> throw IllegalArgumentException("Field '$key' must be a number.")
        }
    }

    private fun Map<String, Any?>.optDouble(key: String, default: Double): Double {
        val value = this[key] ?: return default
        return when (value) {
            is Double -> value
            is Float -> value.toDouble()
            is Long -> value.toDouble()
            is Int -> value.toDouble()
            else -> default
        }
    }

    private fun Map<String, Any?>.optBoolean(key: String, default: Boolean): Boolean =
        (this[key] as? Boolean) ?: default

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.optObjectOrNull(key: String): Map<String, Any?>? {
        val raw = this[key] ?: return null
        return raw as? Map<String, Any?>
            ?: throw IllegalArgumentException("Field '$key' must be a JSON object.")
    }

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.optObjectList(key: String): List<Map<String, Any?>> {
        val raw = this[key] ?: return emptyList()
        val list = raw as? List<*>
            ?: throw IllegalArgumentException("Field '$key' must be a JSON array.")
        return list.mapIndexed { idx, item ->
            item as? Map<String, Any?>
                ?: throw IllegalArgumentException("Element #$idx in '$key' must be a JSON object.")
        }
    }
}

private object JsonCodec {

    fun stringify(value: Any?, pretty: Boolean): String {
        val sb = StringBuilder(4096)
        writeValue(sb, value, pretty, indentLevel = 0)
        if (pretty) sb.append('\n')
        return sb.toString()
    }

    private fun writeValue(sb: StringBuilder, value: Any?, pretty: Boolean, indentLevel: Int) {
        when (value) {
            null -> sb.append("null")
            is Boolean -> sb.append(if (value) "true" else "false")
            is Int -> sb.append(value)
            is Long -> sb.append(value)
            is Float -> {
                if (value.isFinite()) sb.append(value) else sb.append("0.0")
            }
            is Double -> {
                if (value.isFinite()) sb.append(value) else sb.append("0.0")
            }
            is String -> writeEscapedString(sb, value)
            is Map<*, *> -> {
                if (value.isEmpty()) {
                    sb.append("{}")
                    return
                }
                sb.append('{')
                var first = true
                for ((k, v) in value) {
                    if (!first) sb.append(',')
                    first = false
                    if (pretty) {
                        sb.append('\n')
                        appendIndent(sb, indentLevel + 1)
                    }
                    writeEscapedString(sb, k.toString())
                    sb.append(if (pretty) ": " else ":")
                    writeValue(sb, v, pretty, indentLevel + 1)
                }
                if (pretty) {
                    sb.append('\n')
                    appendIndent(sb, indentLevel)
                }
                sb.append('}')
            }
            is Iterable<*> -> {
                val iter = value.iterator()
                if (!iter.hasNext()) {
                    sb.append("[]")
                    return
                }
                sb.append('[')
                var first = true
                while (iter.hasNext()) {
                    if (!first) sb.append(',')
                    first = false
                    if (pretty) {
                        sb.append('\n')
                        appendIndent(sb, indentLevel + 1)
                    }
                    writeValue(sb, iter.next(), pretty, indentLevel + 1)
                }
                if (pretty) {
                    sb.append('\n')
                    appendIndent(sb, indentLevel)
                }
                sb.append(']')
            }
            else -> writeEscapedString(sb, value.toString())
        }
    }

    private fun appendIndent(sb: StringBuilder, level: Int) {
        repeat(level) { sb.append("  ") }
    }

    private fun writeEscapedString(sb: StringBuilder, str: String) {
        sb.append('"')
        for (i in str.indices) {
            val ch = str[i]
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u")
                        sb.append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
    }

    @Suppress("UNCHECKED_CAST")
    fun parseObject(input: String, maxDepth: Int): Map<String, Any?> {
        val parser = Parser(input, maxDepth)
        val result = parser.parseRoot()
        return result as? Map<String, Any?>
            ?: throw IllegalArgumentException("Backup file root must be a JSON object.")
    }

    private class Parser(
        private val input: String,
        private val maxDepth: Int
    ) {
        private var pos = 0

        fun parseRoot(): Any? {
            skipWhitespace()
            val value = parseValue(0)
            skipWhitespace()
            if (pos < input.length) {
                throw IllegalArgumentException("Unexpected trailing content at position $pos.")
            }
            return value
        }

        private fun parseValue(depth: Int): Any? {
            if (depth > maxDepth) {
                throw IllegalArgumentException("JSON nesting exceeds maximum depth ($maxDepth).")
            }
            skipWhitespace()
            if (pos >= input.length) {
                throw IllegalArgumentException("Unexpected end of JSON input.")
            }
            return when (val ch = input[pos]) {
                '{' -> parseObject(depth)
                '[' -> parseArray(depth)
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected character '$ch' at position $pos.")
            }
        }

        private fun parseObject(depth: Int): Map<String, Any?> {
            pos++ // '{'
            skipWhitespace()
            val map = linkedMapOf<String, Any?>()
            if (pos < input.length && input[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                if (pos >= input.length || input[pos] != '"') {
                    throw IllegalArgumentException("Expected object key string at position $pos.")
                }
                val key = parseString()
                skipWhitespace()
                if (pos >= input.length || input[pos] != ':') {
                    throw IllegalArgumentException("Expected ':' after key '$key' at position $pos.")
                }
                pos++
                val value = parseValue(depth + 1)
                map[key] = value
                skipWhitespace()
                if (pos >= input.length) {
                    throw IllegalArgumentException("Unterminated JSON object.")
                }
                when (input[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at position $pos.")
                }
            }
        }

        private fun parseArray(depth: Int): List<Any?> {
            pos++ // '['
            skipWhitespace()
            val list = ArrayList<Any?>()
            if (pos < input.length && input[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue(depth + 1))
                skipWhitespace()
                if (pos >= input.length) {
                    throw IllegalArgumentException("Unterminated JSON array.")
                }
                when (input[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at position $pos.")
                }
            }
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) throw IllegalArgumentException("Unterminated escape sequence.")
                        val esc = input[pos++]
                        when (esc) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > input.length) {
                                    throw IllegalArgumentException("Invalid \\uXXXX escape at position $pos.")
                                }
                                val hex = input.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16)
                                    ?: throw IllegalArgumentException("Invalid unicode hex '$hex' at position $pos.")
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape '\\$esc' at position ${pos - 1}.")
                        }
                    }
                    else -> {
                        if (ch.code < 0x20) {
                            throw IllegalArgumentException("Unescaped control character in string at position ${pos - 1}.")
                        }
                        sb.append(ch)
                    }
                }
            }
            throw IllegalArgumentException("Unterminated JSON string.")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (input[pos] == '-') pos++
            if (pos >= input.length || input[pos] !in '0'..'9') {
                throw IllegalArgumentException("Invalid number at position $start.")
            }
            if (input[pos] == '0') {
                pos++
            } else {
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            var isFloating = false
            if (pos < input.length && input[pos] == '.') {
                isFloating = true
                pos++
                if (pos >= input.length || input[pos] !in '0'..'9') {
                    throw IllegalArgumentException("Invalid decimal number at position $start.")
                }
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
                isFloating = true
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                if (pos >= input.length || input[pos] !in '0'..'9') {
                    throw IllegalArgumentException("Invalid exponent in number at position $start.")
                }
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            val raw = input.substring(start, pos)
            return if (isFloating) {
                raw.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid floating number '$raw'.")
            } else {
                raw.toLongOrNull() ?: raw.toDoubleOrNull()
                    ?: throw IllegalArgumentException("Invalid number '$raw'.")
            }
        }

        private fun <T> parseLiteral(expected: String, result: T): T {
            if (!input.regionMatches(pos, expected, 0, expected.length)) {
                throw IllegalArgumentException("Unexpected token at position $pos.")
            }
            pos += expected.length
            return result
        }

        private fun skipWhitespace() {
            while (pos < input.length) {
                when (input[pos]) {
                    ' ', '\t', '\n', '\r' -> pos++
                    else -> return
                }
            }
        }
    }
}
