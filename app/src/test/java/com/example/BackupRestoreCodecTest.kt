package com.example

import com.example.data.BackupArchive
import com.example.data.BackupPayloadMapper
import com.example.data.BackupPreferencesSnapshot
import com.example.data.BackupRestoreCodec
import com.example.model.AppColorPalette
import com.example.model.Artisan
import com.example.model.ArtisanAssignment
import com.example.model.ArtisanPaymentCollection
import com.example.model.ArtisanProgressEvent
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupRestoreCodecTest {

    private fun sampleArchive(): BackupArchive {
        val now = 1_764_000_000_000L
        return BackupArchive(
            schemaVersion = BackupArchive.CURRENT_SCHEMA_VERSION,
            appName = "Crochet Craft",
            appVersionName = "1.0.3",
            appVersionCode = 4,
            exportedAtMillis = now,
            exportedByEmail = "admin@crochet.test",
            workspaceUid = "workspace_uid_1",
            preferences = BackupPreferencesSnapshot(
                themeMode = ThemeMode.DARK.name,
                colorPalette = AppColorPalette.TERRACOTTA_CLAY.name,
                activeStartMinute = 9 * 60,
                activeEndMinute = 20 * 60,
                defaultLeadTimeDays = 10
            ),
            categories = listOf(
                ToyCategory(
                    id = "cat_1",
                    userId = "workspace_uid_1",
                    name = "Dolls & \"Bunnies\" \\ Studio",
                    recordedByUid = "admin_1",
                    recordedByName = "Lead Admin",
                    recordedByRole = UserRole.ADMIN.name
                )
            ),
            materials = listOf(
                MaterialItem(
                    id = "mat_1",
                    userId = "workspace_uid_1",
                    colourName = "Crimson\nYarn\tRed",
                    colourCode = "#DC2626",
                    gramsUsed = 125.5,
                    amountPerGram = 1.75,
                    totalCost = 219.63,
                    recordedByUid = "admin_1",
                    recordedByName = "Lead Admin",
                    recordedByRole = UserRole.ADMIN.name
                )
            ),
            toys = listOf(
                Toy(
                    id = "toy_1",
                    userId = "workspace_uid_1",
                    toyName = "Bunny \u001F Classic",
                    toyCode = "BUN01A",
                    price = 750.0,
                    photoUri = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/",
                    height = 24.5,
                    heightUnit = "cm",
                    width = 6.0,
                    widthUnit = "in",
                    categoryId = "cat_1",
                    categoryName = "Dolls & \"Bunnies\" \\ Studio",
                    materialsUsed = listOf(
                        ToyMaterialEntry(
                            materialId = "mat_1",
                            colourName = "Crimson",
                            colourCode = "#DC2626",
                            gramsUsed = 80.0,
                            amountPerGram = 1.75,
                            totalCost = 140.0
                        )
                    ),
                    totalMaterialCost = 140.0,
                    recordedByUid = "admin_1",
                    recordedByName = "Lead Admin",
                    recordedByRole = UserRole.ADMIN.name
                )
            ),
            artisans = listOf(
                Artisan(
                    id = "art_1",
                    userId = "workspace_uid_1",
                    photoUri = "https://example.com/artisan.jpg",
                    artisanName = "Fatima Noor",
                    mobileNo = "9876543210",
                    dobMillis = -146188800_000L, // 1965-05-15T00:00:00Z (pre-1970 negative millis)
                    itsNo = "ITS90123",
                    panNo = "ABCDE1234F",
                    aadharNumber = "123456789012",
                    accountHolderName = "Fatima Noor",
                    bankName = "State Bank",
                    accountNo = "123456789012",
                    branch = "Pune Main",
                    ifscCode = "SBIN0001234",
                    backupContactName = "Zainab Noor",
                    backupContactNumber = "9876501234",
                    artisanEmail = "fatima@example.com",
                    activeLinkCode = "CCSECRET", // Must be stripped!
                    active = true,
                    recordedByUid = "admin_1",
                    recordedByName = "Lead Admin",
                    recordedByRole = UserRole.ADMIN.name
                )
            ),
            orders = listOf(
                ToyOrder(
                    id = "ord_1",
                    userId = "workspace_uid_1",
                    orderCode = "ORD-2026-01",
                    orderDateMillis = now - 5 * 86_400_000L,
                    toyId = "toy_1",
                    toyName = "Bunny Classic",
                    toyCode = "BUN01A",
                    categoryName = "Dolls",
                    unitPrice = 750.0,
                    quantity = 20L,
                    assignedQty = 15L,
                    dispatchedQty = 10L,
                    desiredDispatchDateMillis = now + 5 * 86_400_000L,
                    status = OrderStatus.PARTIALLY_DISPATCHED.name,
                    recordedByUid = "om_1",
                    recordedByName = "Order Manager",
                    recordedByRole = UserRole.ORDER_MANAGER.name
                )
            ),
            assignments = listOf(
                ArtisanAssignment(
                    id = "asg_1",
                    userId = "workspace_uid_1",
                    artisanOrderDateMillis = now - 4 * 86_400_000L,
                    orderId = "ord_1",
                    orderCode = "ORD-2026-01",
                    toyId = "toy_1",
                    toyName = "Bunny Classic",
                    categoryName = "Dolls",
                    artisanId = "art_1",
                    artisanName = "Fatima Noor",
                    qtyAssigned = 15L,
                    completedQty = 10L,
                    unitMaterialCost = 140.0,
                    assignedMaterialCost = 2100.0,
                    amountPaid = 1000.0,
                    desiredDispatchDateMillis = now + 5 * 86_400_000L,
                    recordedByUid = "om_1",
                    recordedByName = "Order Manager",
                    recordedByRole = UserRole.ORDER_MANAGER.name
                )
            ),
            dispatchReminders = listOf(
                DispatchReminder(
                    id = "rem_1",
                    userId = "workspace_uid_1",
                    artisanId = "art_1",
                    artisanName = "Fatima Noor",
                    assignmentId = "asg_1",
                    orderId = "ord_1",
                    orderCode = "ORD-2026-01",
                    toyName = "Bunny Classic",
                    pendingQty = 5L,
                    dispatchDateMillis = now + 5 * 86_400_000L,
                    activeFromMillis = now,
                    activeUntilMillis = now + 5 * 86_400_000L,
                    status = "ACTIVE"
                )
            ),
            artisanCollections = listOf(
                ArtisanPaymentCollection(
                    id = "col_1",
                    userId = "workspace_uid_1",
                    artisanId = "art_1",
                    artisanName = "Fatima Noor",
                    assignmentId = "asg_1",
                    orderId = "ord_1",
                    orderCode = "ORD-2026-01",
                    toyName = "Bunny Classic",
                    amount = 1000.0,
                    collectionDateMillis = now - 86_400_000L,
                    paymentMode = PaymentMode.UPI.name,
                    remarks = "Part payment via UPI",
                    verificationStatus = CollectionVerificationStatus.VERIFIED.name,
                    submittedByRole = UserRole.ORDER_MANAGER.name,
                    submittedByUid = "om_1",
                    verifiedByUid = "admin_1",
                    verifiedAtMillis = now,
                    verificationNote = "Confirmed in bank statement",
                    recordedByUid = "om_1",
                    recordedByName = "Order Manager",
                    recordedByRole = UserRole.ORDER_MANAGER.name
                )
            ),
            progressEvents = listOf(
                ArtisanProgressEvent(
                    id = "pev_1",
                    userId = "workspace_uid_1",
                    artisanId = "art_1",
                    artisanName = "Fatima Noor",
                    assignmentId = "asg_1",
                    orderId = "ord_1",
                    orderCode = "ORD-2026-01",
                    toyName = "Bunny Classic",
                    qtyCompletedDelta = 5L,
                    note = "First batch stitched",
                    status = ProgressEventStatus.ACKNOWLEDGED.name,
                    submittedByUid = "artisan_child_1",
                    reportedAtMillis = now - 3_600_000L
                )
            ),
            dispatches = listOf(
                OrderDispatch(
                    id = "dsp_1",
                    userId = "workspace_uid_1",
                    dispatchCode = "DSP-001",
                    dispatchDateMillis = now - 1_800_000L,
                    dispatchCity = "Mumbai",
                    dispatchedBy = "Dispatcher One",
                    bundleWeightKg = 3.25,
                    courierCharges = 240.0,
                    bundlePhotoUri = "https://example.com/bundle.jpg",
                    receiptUri = "https://example.com/receipt.pdf",
                    receiptName = "courier_receipt.pdf",
                    items = listOf(
                        DispatchLineItem(
                            assignmentId = "asg_1",
                            orderId = "ord_1",
                            orderCode = "ORD-2026-01",
                            artisanId = "art_1",
                            artisanName = "Fatima Noor",
                            toyId = "toy_1",
                            toyName = "Bunny Classic",
                            assignedQty = 15L,
                            completedQty = 10L,
                            balanceQty = 5L
                        )
                    ),
                    totalCompletedQty = 10L,
                    recordedByUid = "disp_1",
                    recordedByName = "Dispatcher One",
                    recordedByRole = UserRole.DISPATCHER.name
                )
            ),
            materialCalculations = listOf(
                MaterialCalculationRecord(
                    id = "calc_1",
                    userId = "workspace_uid_1",
                    toyId = "toy_1",
                    toyName = "Bunny Classic",
                    toyCode = "BUN01A",
                    categoryName = "Dolls",
                    toyQuantity = 10L,
                    items = listOf(
                        MaterialCalculationLineItem(
                            materialId = "mat_1",
                            colourName = "Crimson",
                            colourCode = "#DC2626",
                            qtyPerToyGrams = 80.0,
                            cumulativeTotalGrams = 800.0,
                            divisor = 100.0,
                            calculatedResult = 8.0
                        )
                    ),
                    totalCumulativeGrams = 800.0,
                    calculatedAtMillis = now - 7_200_000L,
                    recordedByUid = "admin_1",
                    recordedByName = "Lead Admin",
                    recordedByRole = UserRole.ADMIN.name
                )
            )
        )
    }

    @Test
    fun `encode and decodeAndValidate round trips all collections, escapes, and preferences while stripping activeLinkCode`() {
        val original = sampleArchive()
        val json = BackupRestoreCodec.encode(original, pretty = true)

        // Security invariants: secrets & link codes must not appear in backup JSON
        assertFalse(json.contains("CCSECRET"))
        assertFalse(json.contains("activeLinkCode"))
        assertFalse(json.contains("role_activation_codes"))
        assertFalse(json.contains("activation_attempts"))
        assertFalse(json.contains("artisan_sessions"))
        assertFalse(json.contains("link_codes"))

        val parsed = BackupRestoreCodec.decodeAndValidate(json).getOrThrow()
        assertEquals(11, parsed.totalRecords)
        assertEquals(original.appVersionName, parsed.appVersionName)
        assertEquals(original.appVersionCode, parsed.appVersionCode)
        assertEquals(original.exportedAtMillis, parsed.exportedAtMillis)
        assertEquals(original.exportedByEmail, parsed.exportedByEmail)
        assertEquals(original.preferences, parsed.preferences)

        assertEquals(original.categories, parsed.categories)
        assertEquals(original.materials, parsed.materials)
        assertEquals(original.toys, parsed.toys)
        assertEquals("", parsed.artisans.first().activeLinkCode)
        assertEquals(original.artisans.first().copy(activeLinkCode = ""), parsed.artisans.first())
        assertEquals(original.orders, parsed.orders)
        assertEquals(original.assignments, parsed.assignments)
        assertEquals(original.dispatchReminders, parsed.dispatchReminders)
        assertEquals(original.artisanCollections, parsed.artisanCollections)
        assertEquals(original.progressEvents, parsed.progressEvents)
        assertEquals(original.dispatches, parsed.dispatches)
        assertEquals(original.materialCalculations, parsed.materialCalculations)
    }

    @Test
    fun `decodeAndValidate handles compact JSON without preferences`() {
        val archive = sampleArchive().copy(preferences = null)
        val compact = BackupRestoreCodec.encode(archive, pretty = false)
        val decoded = BackupRestoreCodec.decodeAndValidate(compact).getOrThrow()
        assertNull(decoded.preferences)
        assertEquals(11, decoded.totalRecords)
    }

    @Test
    fun `decodeAndValidate rejects empty, malformed, unsupported schema, or excessive nesting`() {
        assertTrue(BackupRestoreCodec.decodeAndValidate("").isFailure)
        assertTrue(BackupRestoreCodec.decodeAndValidate("{not valid json").isFailure)
        assertTrue(BackupRestoreCodec.decodeAndValidate("""{"schemaVersion":99,"exportedAtMillis":1,"collections":{}}""").isFailure)
        assertTrue(BackupRestoreCodec.decodeAndValidate("""{"schemaVersion":1,"exportedAtMillis":1}""").isFailure)

        val deepOpen = "{".repeat(40) + "\"a\":1" + "}".repeat(40)
        assertTrue(BackupRestoreCodec.decodeAndValidate(deepOpen).isFailure)
    }

    @Test
    fun `validateArchive rejects duplicate or invalid IDs and rule-violating field values`() {
        val base = sampleArchive()

        val dupCategories = base.copy(categories = listOf(base.categories.first(), base.categories.first()))
        assertTrue(runCatching { BackupRestoreCodec.validateArchive(dupCategories) }.isFailure)

        val badId = base.copy(categories = listOf(base.categories.first().copy(id = "bad/id")))
        assertTrue(runCatching { BackupRestoreCodec.validateArchive(badId) }.isFailure)

        val badPan = base.copy(artisans = listOf(base.artisans.first().copy(panNo = "BADPAN")))
        assertTrue(runCatching { BackupRestoreCodec.validateArchive(badPan) }.isFailure)

        val badAadhar = base.copy(artisans = listOf(base.artisans.first().copy(aadharNumber = "12345")))
        assertTrue(runCatching { BackupRestoreCodec.validateArchive(badAadhar) }.isFailure)

        // Blank aadharNumber is valid because Aadhar is optional
        val blankAadhar = base.copy(artisans = listOf(base.artisans.first().copy(aadharNumber = "")))
        BackupRestoreCodec.validateArchive(blankAadhar)

        val futureDob = base.copy(artisans = listOf(base.artisans.first().copy(dobMillis = System.currentTimeMillis() + 5 * 86_400_000L)))
        assertTrue(runCatching { BackupRestoreCodec.validateArchive(futureDob) }.isFailure)

        val badOrderDates = base.copy(
            orders = listOf(
                base.orders.first().copy(desiredDispatchDateMillis = base.orders.first().orderDateMillis - 1L)
            )
        )
        assertTrue(runCatching { BackupRestoreCodec.validateArchive(badOrderDates) }.isFailure)

        val badOrderQty = base.copy(
            orders = listOf(base.orders.first().copy(assignedQty = base.orders.first().quantity + 1L))
        )
        assertTrue(runCatching { BackupRestoreCodec.validateArchive(badOrderQty) }.isFailure)
    }

    @Test
    fun `BackupPayloadMapper enforces firestore rules constraints on create and update payloads`() {
        val ts = "SERVER_TS"
        val sample = sampleArchive()

        // Artisan with blank aadhar and blank recordedByRole must omit both keys to satisfy firestore.rules regex & enum checks
        val artisanNoOptional = sample.artisans.first().copy(
            aadharNumber = "",
            recordedByRole = "",
            recordedByUid = "",
            recordedByName = ""
        )
        val artisanCreate = BackupPayloadMapper.artisanCreatePayload(artisanNoOptional, "target_ws", ts)
        assertFalse(artisanCreate.containsKey("aadharNumber"))
        assertFalse(artisanCreate.containsKey("recordedByRole"))
        assertEquals("", artisanCreate["activeLinkCode"])

        val artisanWithAadhar = sample.artisans.first()
        val artisanCreateValid = BackupPayloadMapper.artisanCreatePayload(artisanWithAadhar, "target_ws", ts)
        assertEquals("123456789012", artisanCreateValid["aadharNumber"])
        assertEquals("ADMIN", artisanCreateValid["recordedByRole"])
        assertEquals(-146188800_000L, artisanCreateValid["dobMillis"])

        // ProgressEvent create must start PENDING_REVIEW and use currentAdminUid as submittedByUid
        val ev = sample.progressEvents.first()
        val evCreate = BackupPayloadMapper.progressEventCreatePayload(ev, "target_ws", "current_admin_uid", ts)
        assertEquals(ProgressEventStatus.PENDING_REVIEW.name, evCreate["status"])
        assertEquals("current_admin_uid", evCreate["submittedByUid"])
        assertEquals("target_ws", evCreate["userId"])

        val evStatusUpdate = BackupPayloadMapper.progressEventStatusUpdatePayload(ProgressEventStatus.ACKNOWLEDGED, ts)
        assertEquals(setOf("status", "updatedAt"), evStatusUpdate.keys)

        // Update payloads must not touch immutable keys (e.g., userId, orderCode, orderId, artisanId, dispatchCode)
        val catUpdate = BackupPayloadMapper.categoryUpdatePayload(sample.categories.first(), ts)
        assertEquals(setOf("name", "updatedAt"), catUpdate.keys)

        val ordUpdate = BackupPayloadMapper.orderUpdatePayload(sample.orders.first(), ts)
        assertFalse(ordUpdate.containsKey("userId"))
        assertFalse(ordUpdate.containsKey("orderCode"))

        val asgUpdate = BackupPayloadMapper.assignmentUpdatePayload(sample.assignments.first(), ts)
        assertFalse(asgUpdate.containsKey("userId"))
        assertFalse(asgUpdate.containsKey("orderId"))
        assertFalse(asgUpdate.containsKey("artisanId"))

        val remUpdate = BackupPayloadMapper.dispatchReminderUpdatePayload(sample.dispatchReminders.first(), ts)
        assertEquals(
            setOf("toyName", "pendingQty", "dispatchDateMillis", "activeFromMillis", "activeUntilMillis", "status", "updatedAt"),
            remUpdate.keys
        )

        val colUpdate = BackupPayloadMapper.collectionUpdatePayload(sample.artisanCollections.first(), ts)
        assertFalse(colUpdate.containsKey("userId"))
        assertFalse(colUpdate.containsKey("artisanId"))
        assertFalse(colUpdate.containsKey("assignmentId"))
        assertFalse(colUpdate.containsKey("orderId"))

        val dspUpdate = BackupPayloadMapper.dispatchUpdatePayload(sample.dispatches.first(), ts)
        assertFalse(dspUpdate.containsKey("userId"))
        assertFalse(dspUpdate.containsKey("dispatchCode"))

        // Material calculation create payload includes all required fields
        val calcCreate = BackupPayloadMapper.materialCalculationCreatePayload(sample.materialCalculations.first(), "target_ws", ts)
        assertNotNull(calcCreate["items"])
        assertEquals("target_ws", calcCreate["userId"])
    }
}
