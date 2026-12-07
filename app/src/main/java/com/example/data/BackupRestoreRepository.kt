package com.example.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.R
import com.example.model.AppColorPalette
import com.example.model.Artisan
import com.example.model.ArtisanAssignment
import com.example.model.ArtisanPaymentCollection
import com.example.model.ArtisanProgressEvent
import com.example.model.DispatchReminder
import com.example.model.MaterialCalculationRecord
import com.example.model.MaterialItem
import com.example.model.OrderDispatch
import com.example.model.ProgressEventStatus
import com.example.model.ThemeMode
import com.example.model.Toy
import com.example.model.ToyCategory
import com.example.model.ToyOrder
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RestoreProgress(
    val stage: String,
    val processedOps: Int,
    val totalOps: Int
)

class BackupRestoreRepository(
    context: Context,
    private val auth: FirebaseAuth = Firebase.auth,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    ),
    private val themePreferences: ThemePreferences = ThemePreferences(context.applicationContext)
) {
    private val appContext = context.applicationContext

    companion object {
        private const val ADMIN_EMAIL = "kundecorate@gmail.com"
        private const val MAX_BATCH_OPS = 150
        private const val MAX_BATCH_BYTES = 1_800_000
        private const val MAX_READ_BYTES = 30L * 1024L * 1024L
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun workspaceDoc() = db.collection("app_config").document("workspace")

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google before using Backup & Restore.")

    private suspend fun requireAdminActor(): String {
        val uid = requireUserId()
        val currentUser = auth.currentUser
        val isBootstrapped = currentUser != null &&
            currentUser.email.equals(ADMIN_EMAIL, ignoreCase = true) &&
            currentUser.isEmailVerified
        if (isBootstrapped) return uid

        val profileRole = try {
            userDoc(uid).get().await().getString("role")
        } catch (_: Exception) {
            null
        }
        if (profileRole == UserRole.ADMIN.name) return uid

        val isAdminDoc = try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
        check(isAdminDoc) { "Only an Admin can export or restore workspace backups." }
        return uid
    }

    private suspend fun resolveAndEnsureWorkspaceUid(adminUid: String): String {
        return try {
            val snap = workspaceDoc().get().await()
            val owner = snap.getString("ownerUid")?.takeIf { it.isNotBlank() }
            if (owner != null) {
                owner
            } else {
                val email = (auth.currentUser?.email ?: "").take(150)
                workspaceDoc().set(
                    mapOf(
                        "ownerUid" to adminUid,
                        "ownerEmail" to email,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                adminUid
            }
        } catch (_: Exception) {
            adminUid
        }
    }

    suspend fun exportBackupArchive(includePreferences: Boolean = true): Result<BackupArchive> {
        return try {
            val adminUid = requireAdminActor()
            val workspaceUid = resolveAndEnsureWorkspaceUid(adminUid)
            val userEmail = (auth.currentUser?.email ?: "").take(150)

            val categories = queryAll<ToyCategory>("categories")
                .sortedBy { it.name.lowercase(Locale.US) }
            val materials = queryAll<MaterialItem>("materials")
                .sortedBy { it.colourName.lowercase(Locale.US) }
            val toys = queryAll<Toy>("toys")
                .sortedBy { it.toyName.lowercase(Locale.US) }
            val artisans = queryAll<Artisan>("artisans")
                .map { it.copy(activeLinkCode = "") }
                .sortedBy { it.artisanName.lowercase(Locale.US) }
            val orders = queryAll<ToyOrder>("orders")
                .sortedByDescending { it.orderDateMillis }
            val assignments = queryAll<ArtisanAssignment>("assignments")
                .sortedByDescending { it.artisanOrderDateMillis }
            val dispatchReminders = queryAll<DispatchReminder>("dispatch_reminders")
                .sortedBy { it.dispatchDateMillis }
            val artisanCollections = queryAll<ArtisanPaymentCollection>("artisan_collections")
                .sortedByDescending { it.collectionDateMillis }
            val progressEvents = queryAll<ArtisanProgressEvent>("artisan_progress_events")
                .sortedByDescending { it.reportedAtMillis }
            val dispatches = queryAll<OrderDispatch>("dispatches")
                .sortedByDescending { it.dispatchDateMillis }
            val materialCalculations = queryAll<MaterialCalculationRecord>("material_calculations")
                .sortedByDescending { it.calculatedAtMillis }

            val prefsSnapshot = if (includePreferences) {
                val theme = themePreferences.themeMode.first()
                val palette = themePreferences.colorPalette.first()
                val schedule = themePreferences.artisanScheduleConfig.first()
                BackupPreferencesSnapshot(
                    themeMode = theme.name,
                    colorPalette = palette.name,
                    activeStartMinute = schedule.activeStartMinute,
                    activeEndMinute = schedule.activeEndMinute,
                    defaultLeadTimeDays = schedule.defaultLeadTimeDays
                )
            } else {
                null
            }

            val archive = BackupArchive(
                schemaVersion = BackupArchive.CURRENT_SCHEMA_VERSION,
                appName = appContext.getString(R.string.app_name),
                appVersionName = BuildConfig.VERSION_NAME,
                appVersionCode = BuildConfig.VERSION_CODE,
                exportedAtMillis = System.currentTimeMillis(),
                exportedByEmail = userEmail,
                workspaceUid = workspaceUid,
                preferences = prefsSnapshot,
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
            BackupRestoreCodec.validateArchive(archive)
            Result.success(archive)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun defaultBackupFileName(nowMillis: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(nowMillis))
        return "crochet_craft_backup_$stamp.json"
    }

    fun writeBackupToDocumentUri(uri: Uri, jsonText: String): Result<Unit> = runCatching {
        appContext.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(jsonText.toByteArray(Charsets.UTF_8))
            out.flush()
        } ?: throw IllegalStateException("Could not open destination file for writing.")
    }

    fun writeBackupToShareableCache(fileName: String, jsonText: String): Result<Uri> = runCatching {
        val exportDir = File(appContext.cacheDir, "exports").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(exportDir, safeName)
        file.writeText(jsonText, Charsets.UTF_8)
        FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
    }

    fun readBackupFromDocumentUri(uri: Uri): Result<BackupArchive> = runCatching {
        val bytes = appContext.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(8192)
            val out = java.io.ByteArrayOutputStream()
            var total = 0L
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                require(total <= MAX_READ_BYTES) {
                    "Selected file is too large (max 30 MB). Choose a valid Crochet Craft JSON backup."
                }
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        } ?: throw IllegalStateException("Unable to read the selected backup file.")
        val jsonText = bytes.toString(Charsets.UTF_8)
        BackupRestoreCodec.decodeAndValidate(jsonText).getOrThrow()
    }

    suspend fun restoreBackupArchive(
        archive: BackupArchive,
        mode: RestoreMode,
        restorePreferences: Boolean,
        onProgress: (RestoreProgress) -> Unit = {}
    ): Result<BackupRestoreSummary> {
        return try {
            val adminUid = requireAdminActor()
            BackupRestoreCodec.validateArchive(archive)
            val workspaceUid = resolveAndEnsureWorkspaceUid(adminUid)
            val serverTs = FieldValue.serverTimestamp()

            val totalRecords = archive.totalRecords.coerceAtLeast(1)
            var processedOps = 0
            var createdCount = 0
            var updatedCount = 0
            var skippedCount = 0
            var deletedCount = 0

            val batcher = ChunkedBatchWriter(db)

            if (mode == RestoreMode.REPLACE) {
                onProgress(RestoreProgress("Clearing existing workspace records...", 0, totalRecords))
                val deleteOrder = listOf(
                    "material_calculations",
                    "dispatches",
                    "artisan_progress_events",
                    "artisan_collections",
                    "dispatch_reminders",
                    "assignments",
                    "orders",
                    "artisan_birthdays",
                    "artisans",
                    "toys",
                    "materials",
                    "categories"
                )
                for (colName in deleteOrder) {
                    val snap = db.collectionGroup(colName).get().await()
                    for (doc in snap.documents) {
                        batcher.delete(doc.reference)
                        deletedCount++
                    }
                    batcher.flush()
                }
            }

            fun reportProgress(stage: String) {
                onProgress(RestoreProgress(stage, processedOps.coerceAtMost(totalRecords), totalRecords))
            }

            // 1. Categories
            reportProgress("Restoring categories...")
            val existingCategories = if (mode == RestoreMode.MERGE) existingDocsMap("categories") else emptyMap()
            for (item in archive.categories) {
                val existing = existingCategories[item.id]
                if (existing != null) {
                    batcher.update(existing.ref, BackupPayloadMapper.categoryUpdatePayload(item, serverTs), approxBytes = 256)
                    updatedCount++
                } else {
                    val ref = userDoc(workspaceUid).collection("categories").document(item.id)
                    batcher.set(ref, BackupPayloadMapper.categoryCreatePayload(item, workspaceUid, serverTs), approxBytes = 384)
                    createdCount++
                }
                processedOps++
            }

            // 2. Materials
            reportProgress("Restoring materials...")
            val existingMaterials = if (mode == RestoreMode.MERGE) existingDocsMap("materials") else emptyMap()
            for (item in archive.materials) {
                val existing = existingMaterials[item.id]
                if (existing != null) {
                    batcher.update(existing.ref, BackupPayloadMapper.materialUpdatePayload(item, serverTs), approxBytes = 384)
                    updatedCount++
                } else {
                    val ref = userDoc(workspaceUid).collection("materials").document(item.id)
                    batcher.set(ref, BackupPayloadMapper.materialCreatePayload(item, workspaceUid, serverTs), approxBytes = 512)
                    createdCount++
                }
                processedOps++
            }

            // 3. Toys
            reportProgress("Restoring toys & photos...")
            val existingToys = if (mode == RestoreMode.MERGE) existingDocsMap("toys") else emptyMap()
            for (item in archive.toys) {
                val photoBytes = item.photoUri?.length ?: 0
                val estBytes = 1024 + photoBytes
                val existing = existingToys[item.id]
                if (existing != null) {
                    batcher.update(existing.ref, BackupPayloadMapper.toyUpdatePayload(item, serverTs), approxBytes = estBytes)
                    updatedCount++
                } else {
                    val ref = userDoc(workspaceUid).collection("toys").document(item.id)
                    batcher.set(ref, BackupPayloadMapper.toyCreatePayload(item, workspaceUid, serverTs), approxBytes = estBytes)
                    createdCount++
                }
                processedOps++
            }

            // 4. Artisans
            reportProgress("Restoring artisan profiles...")
            val existingArtisans = if (mode == RestoreMode.MERGE) existingDocsMap("artisans") else emptyMap()
            for (item in archive.artisans) {
                val estBytes = 1024 + (item.photoUri?.length ?: 0)
                val existing = existingArtisans[item.id]
                if (existing != null) {
                    batcher.update(existing.ref, BackupPayloadMapper.artisanUpdatePayload(item, serverTs), approxBytes = estBytes)
                    updatedCount++
                } else {
                    val ref = userDoc(workspaceUid).collection("artisans").document(item.id)
                    batcher.set(ref, BackupPayloadMapper.artisanCreatePayload(item, workspaceUid, serverTs), approxBytes = estBytes)
                    createdCount++
                }
                if (item.dobMillis != null || item.warasMillis != null) {
                    val targetOwner = existing?.ownerUid?.ifBlank { workspaceUid } ?: workspaceUid
                    val bdayRef = userDoc(targetOwner).collection("artisan_birthdays").document(item.id)
                    val bdayPayload = mutableMapOf<String, Any>(
                        "userId" to targetOwner,
                        "artisanId" to item.id,
                        "artisanName" to item.artisanName.trim().take(100).ifBlank { "Artisan" },
                        "active" to item.active,
                        "updatedAt" to serverTs
                    )
                    if (item.dobMillis != null) {
                        bdayPayload["dobMillis"] = item.dobMillis
                    }
                    if (item.warasMillis != null) {
                        bdayPayload["warasMillis"] = item.warasMillis
                    }
                    batcher.set(
                        bdayRef,
                        bdayPayload,
                        approxBytes = 256
                    )
                }
                processedOps++
            }

            // 5. Orders
            reportProgress("Restoring orders...")
            val existingOrders = if (mode == RestoreMode.MERGE) existingDocsMap("orders") else emptyMap()
            for (item in archive.orders) {
                val existing = existingOrders[item.id]
                if (existing != null) {
                    val existingAssigned = existing.snap.getLong("assignedQty") ?: 0L
                    val existingDispatched = existing.snap.getLong("dispatchedQty") ?: 0L
                    val existingToyId = existing.snap.getString("toyId").orEmpty()
                    if ((existingAssigned > 0L || existingDispatched > 0L) && existingToyId != item.toyId.trim()) {
                        skippedCount++
                    } else {
                        batcher.update(existing.ref, BackupPayloadMapper.orderUpdatePayload(item, serverTs), approxBytes = 640)
                        updatedCount++
                    }
                } else {
                    val ref = userDoc(workspaceUid).collection("orders").document(item.id)
                    batcher.set(ref, BackupPayloadMapper.orderCreatePayload(item, workspaceUid, serverTs), approxBytes = 768)
                    createdCount++
                }
                processedOps++
            }

            // 6. Assignments (flush before progressEvents so exists(.../assignments/...) succeeds)
            reportProgress("Restoring artisan assignments...")
            val existingAssignments = if (mode == RestoreMode.MERGE) existingDocsMap("assignments") else emptyMap()
            val assignmentInfoById = mutableMapOf<String, Pair<String, String>>()
            existingAssignments.forEach { (id, info) ->
                val owner = info.ownerUid
                val artId = info.snap.getString("artisanId").orEmpty()
                assignmentInfoById[id] = owner to artId
            }
            for (item in archive.assignments) {
                val existing = existingAssignments[item.id]
                if (existing != null) {
                    val existingOrderId = existing.snap.getString("orderId").orEmpty()
                    val existingArtisanId = existing.snap.getString("artisanId").orEmpty()
                    if (existingOrderId != item.orderId.trim() || existingArtisanId != item.artisanId.trim()) {
                        skippedCount++
                    } else {
                        batcher.update(existing.ref, BackupPayloadMapper.assignmentUpdatePayload(item, serverTs), approxBytes = 768)
                        updatedCount++
                    }
                } else {
                    val ref = userDoc(workspaceUid).collection("assignments").document(item.id)
                    batcher.set(ref, BackupPayloadMapper.assignmentCreatePayload(item, workspaceUid, serverTs), approxBytes = 896)
                    assignmentInfoById[item.id] = workspaceUid to item.artisanId.trim()
                    createdCount++
                }
                processedOps++
            }
            batcher.flush()

            // 7. Dispatch Reminders
            reportProgress("Restoring dispatch reminders...")
            val existingReminders = if (mode == RestoreMode.MERGE) existingDocsMap("dispatch_reminders") else emptyMap()
            for (item in archive.dispatchReminders) {
                val existing = existingReminders[item.id]
                if (existing != null) {
                    batcher.update(existing.ref, BackupPayloadMapper.dispatchReminderUpdatePayload(item, serverTs), approxBytes = 512)
                    updatedCount++
                } else {
                    val ref = userDoc(workspaceUid).collection("dispatch_reminders").document(item.id)
                    batcher.set(ref, BackupPayloadMapper.dispatchReminderCreatePayload(item, workspaceUid, serverTs), approxBytes = 640)
                    createdCount++
                }
                processedOps++
            }

            // 8. Artisan Payment Collections
            reportProgress("Restoring payment collections...")
            val existingCollections = if (mode == RestoreMode.MERGE) existingDocsMap("artisan_collections") else emptyMap()
            for (item in archive.artisanCollections) {
                val existing = existingCollections[item.id]
                if (existing != null) {
                    val sameParent = existing.snap.getString("artisanId") == item.artisanId.trim() &&
                        existing.snap.getString("assignmentId") == item.assignmentId.trim() &&
                        existing.snap.getString("orderId") == item.orderId.trim()
                    if (!sameParent) {
                        skippedCount++
                    } else {
                        batcher.update(existing.ref, BackupPayloadMapper.collectionUpdatePayload(item, serverTs), approxBytes = 768)
                        updatedCount++
                    }
                } else {
                    val ref = userDoc(workspaceUid).collection("artisan_collections").document(item.id)
                    batcher.set(ref, BackupPayloadMapper.collectionCreatePayload(item, workspaceUid, serverTs), approxBytes = 896)
                    createdCount++
                }
                processedOps++
            }

            // 9. Artisan Progress Events (2-step rule-compliant status handling)
            reportProgress("Restoring artisan progress history...")
            val existingProgress = if (mode == RestoreMode.MERGE) existingDocsMap("artisan_progress_events") else emptyMap()
            val pendingStatusTransitions = mutableListOf<Pair<DocumentReference, ProgressEventStatus>>()
            for (item in archive.progressEvents) {
                val existing = existingProgress[item.id]
                val targetStatus = ProgressEventStatus.fromRaw(item.status)
                if (existing != null) {
                    val existingStatus = existing.snap.getString("status")
                    if (existingStatus != targetStatus.name) {
                        batcher.update(
                            existing.ref,
                            BackupPayloadMapper.progressEventStatusUpdatePayload(targetStatus, serverTs),
                            approxBytes = 128
                        )
                        updatedCount++
                    } else {
                        skippedCount++
                    }
                } else {
                    val assignmentInfo = assignmentInfoById[item.assignmentId.trim()]
                    if (assignmentInfo == null || assignmentInfo.second != item.artisanId.trim()) {
                        // Assignment does not exist or mismatches artisan; skip to satisfy firestore.rules integrity check
                        skippedCount++
                    } else {
                        val targetOwnerUid = assignmentInfo.first.ifBlank { workspaceUid }
                        val ref = userDoc(targetOwnerUid).collection("artisan_progress_events").document(item.id)
                        batcher.set(
                            ref,
                            BackupPayloadMapper.progressEventCreatePayload(item, targetOwnerUid, adminUid, serverTs),
                            approxBytes = 640
                        )
                        if (targetStatus != ProgressEventStatus.PENDING_REVIEW) {
                            pendingStatusTransitions.add(ref to targetStatus)
                        }
                        createdCount++
                    }
                }
                processedOps++
            }
            if (pendingStatusTransitions.isNotEmpty()) {
                batcher.flush()
                for ((ref, targetStatus) in pendingStatusTransitions) {
                    batcher.update(
                        ref,
                        BackupPayloadMapper.progressEventStatusUpdatePayload(targetStatus, serverTs),
                        approxBytes = 128
                    )
                }
            }

            // 10. Dispatches
            reportProgress("Restoring dispatches...")
            val existingDispatches = if (mode == RestoreMode.MERGE) existingDocsMap("dispatches") else emptyMap()
            for (item in archive.dispatches) {
                val estBytes = 1024 + item.items.size * 256
                val existing = existingDispatches[item.id]
                if (existing != null) {
                    batcher.update(existing.ref, BackupPayloadMapper.dispatchUpdatePayload(item, serverTs), approxBytes = estBytes)
                    updatedCount++
                } else {
                    val ref = userDoc(workspaceUid).collection("dispatches").document(item.id)
                    batcher.set(ref, BackupPayloadMapper.dispatchCreatePayload(item, workspaceUid, serverTs), approxBytes = estBytes)
                    createdCount++
                }
                processedOps++
            }

            // 11. Saved Material Calculations (create-only per firestore.rules)
            reportProgress("Restoring material calculations...")
            val existingCalcs = if (mode == RestoreMode.MERGE) existingDocsMap("material_calculations") else emptyMap()
            for (item in archive.materialCalculations) {
                val existing = existingCalcs[item.id]
                if (existing != null) {
                    skippedCount++
                } else {
                    val ref = userDoc(workspaceUid).collection("material_calculations").document(item.id)
                    val estBytes = 768 + item.items.size * 192
                    batcher.set(ref, BackupPayloadMapper.materialCalculationCreatePayload(item, workspaceUid, serverTs), approxBytes = estBytes)
                    createdCount++
                }
                processedOps++
            }

            batcher.flush()

            var restoredPreferences = false
            if (restorePreferences && archive.preferences != null) {
                reportProgress("Restoring appearance & schedule settings...")
                val prefs = archive.preferences
                val theme = ThemeMode.entries.firstOrNull { it.name == prefs.themeMode } ?: ThemeMode.SYSTEM
                val palette = AppColorPalette.fromRaw(prefs.colorPalette)
                themePreferences.setThemeMode(theme)
                themePreferences.setColorPalette(palette)
                themePreferences.setArtisanActiveHours(prefs.activeStartMinute, prefs.activeEndMinute)
                themePreferences.setDefaultLeadTimeDays(prefs.defaultLeadTimeDays)
                restoredPreferences = true
            }

            onProgress(RestoreProgress("Restore complete", totalRecords, totalRecords))

            Result.success(
                BackupRestoreSummary(
                    mode = mode,
                    createdCount = createdCount,
                    updatedCount = updatedCount,
                    skippedCount = skippedCount,
                    deletedCount = deletedCount,
                    restoredPreferences = restoredPreferences
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend inline fun <reified T> queryAll(collectionName: String): List<T> {
        val snap = db.collectionGroup(collectionName).get().await()
        return snap.documents.mapNotNull { doc ->
            doc.toObject(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    private data class ExistingDocInfo(
        val ref: DocumentReference,
        val ownerUid: String,
        val snap: DocumentSnapshot
    )

    private suspend fun existingDocsMap(collectionName: String): Map<String, ExistingDocInfo> {
        val snap = db.collectionGroup(collectionName).get().await()
        val result = linkedMapOf<String, ExistingDocInfo>()
        for (doc in snap.documents) {
            val ownerUid = doc.reference.parent.parent?.id.orEmpty()
            result[doc.id] = ExistingDocInfo(
                ref = doc.reference,
                ownerUid = ownerUid,
                snap = doc
            )
        }
        return result
    }

    private class ChunkedBatchWriter(
        private val db: FirebaseFirestore
    ) {
        private var batch: WriteBatch = db.batch()
        private var opCount: Int = 0
        private var byteEstimate: Int = 0

        suspend fun set(ref: DocumentReference, data: Map<String, Any>, approxBytes: Int = 512) {
            ensureCapacity(approxBytes)
            batch.set(ref, data)
            opCount++
            byteEstimate += approxBytes
        }

        suspend fun update(ref: DocumentReference, data: Map<String, Any>, approxBytes: Int = 512) {
            ensureCapacity(approxBytes)
            batch.update(ref, data)
            opCount++
            byteEstimate += approxBytes
        }

        suspend fun delete(ref: DocumentReference) {
            ensureCapacity(128)
            batch.delete(ref)
            opCount++
            byteEstimate += 128
        }

        private suspend fun ensureCapacity(nextBytes: Int) {
            if (opCount >= MAX_BATCH_OPS || (opCount > 0 && byteEstimate + nextBytes >= MAX_BATCH_BYTES)) {
                flush()
            }
        }

        suspend fun flush() {
            if (opCount == 0) return
            batch.commit().await()
            batch = db.batch()
            opCount = 0
            byteEstimate = 0
        }
    }
}
