package com.example

import com.example.model.ArtisanAssignment
import com.example.model.ArtisanPaymentCollection
import com.example.model.ArtisanProgressEvent
import com.example.model.CollectionVerificationStatus
import com.example.model.DispatchLineItem
import com.example.model.OrderDispatch
import com.example.model.OrderStatus
import com.example.model.PaymentMode
import com.example.model.ProgressEventStatus
import com.example.model.ReportAggregator
import com.example.model.ReportGroupBy
import com.example.model.ReportPeriodFilter
import com.example.model.Toy
import com.example.model.ToyMaterialEntry
import com.example.model.ToyOrder
import com.example.model.UserRole
import com.example.model.Validators
import com.example.model.resolveDaytimeGreeting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsAndReportTest {

    @Test
    fun `toy code validation enforces uppercase alphanumeric and uniqueness`() {
        val existing = listOf(Toy(id = "t1", toyCode = "TOY01A"))
        assertNull(Validators.validateToyCode("TOY02B", existing, null))
        assertNull(Validators.validateToyCode("TOY01A", existing, "t1"))
        assertNotNull(Validators.validateToyCode("TOY01A", existing, null))
        assertNotNull(Validators.validateToyCode("toy01a", existing, null))
        assertNotNull(Validators.validateToyCode("TOY-01", existing, null))
    }

    @Test
    fun `artisan kyc and bank regex validators enforce strict formats`() {
        assertNull(Validators.validateMobileNo("9876543210"))
        assertNotNull(Validators.validateMobileNo("98765"))
        assertNull(Validators.validatePanNo("ABCDE1234F"))
        assertNotNull(Validators.validatePanNo("ABC1234567"))
        assertNull(Validators.validateAadharNo("123456789012"))
        assertNotNull(Validators.validateAadharNo(""))
        assertNotNull(Validators.validateAadharNo("12345678901"))
        assertNotNull(Validators.validateAadharNo("1234567890123"))
        assertNotNull(Validators.validateAadharNo("12345678901A"))
        assertNull(Validators.validateIfscCode("SBIN0001234"))
        assertNotNull(Validators.validateIfscCode("SBIN1001234"))
    }

    @Test
    fun `material auto total and order status calculations`() {
        assertEquals(91.0, Validators.calculateMaterialTotal(45.5, 2.0), 0.001)
        assertEquals(OrderStatus.PENDING, Validators.computeOrderStatus(10, 0, 0))
        assertEquals(OrderStatus.PARTIALLY_ASSIGNED, Validators.computeOrderStatus(10, 4, 0))
        assertEquals(OrderStatus.IN_PRODUCTION, Validators.computeOrderStatus(10, 10, 0))
        assertEquals(OrderStatus.PARTIALLY_DISPATCHED, Validators.computeOrderStatus(10, 10, 6))
        assertEquals(OrderStatus.DISPATCHED, Validators.computeOrderStatus(10, 10, 10))
    }

    @Test
    fun `report aggregator groups ordered vs dispatched across category and artisan`() {
        val now = 1_764_000_000_000L
        val toys = listOf(Toy(id = "t1", toyName = "Bunny", toyCode = "BUN01", price = 500.0, categoryName = "Dolls"))
        val orders = listOf(
            ToyOrder(
                id = "o1", orderCode = "ORD-1", orderDateMillis = now,
                toyId = "t1", toyName = "Bunny", toyCode = "BUN01",
                categoryName = "Dolls", unitPrice = 500.0, quantity = 20, assignedQty = 20, dispatchedQty = 12
            )
        )
        val assignments = listOf(
            ArtisanAssignment(
                id = "a1", artisanOrderDateMillis = now, orderId = "o1", orderCode = "ORD-1",
                toyId = "t1", toyName = "Bunny", categoryName = "Dolls",
                artisanId = "art1", artisanName = "Fatima", qtyAssigned = 20, completedQty = 12
            )
        )
        val dispatches = listOf(
            OrderDispatch(
                id = "d1", dispatchCode = "DSP-1", dispatchDateMillis = now,
                dispatchCity = "Pune", dispatchedBy = "Admin", bundleWeightKg = 2.0,
                courierCharges = 175.50,
                items = listOf(
                    DispatchLineItem(
                        assignmentId = "a1", orderId = "o1", orderCode = "ORD-1",
                        artisanId = "art1", artisanName = "Fatima", toyId = "t1", toyName = "Bunny",
                        assignedQty = 20, completedQty = 12, balanceQty = 8
                    )
                ),
                totalCompletedQty = 12
            )
        )

        val catReport = ReportAggregator.aggregate(
            orders, assignments, dispatches, toys,
            ReportPeriodFilter.DAY, ReportGroupBy.CATEGORY, null, null, now
        )
        assertEquals(20L, catReport.totalOrderedQty)
        assertEquals(12L, catReport.totalDispatchedQty)
        assertEquals(8L, catReport.totalPendingQty)
        assertEquals(175.50, catReport.totalCourierChargesInr, 0.001)
        assertEquals(1, catReport.rows.size)
        assertEquals("Dolls", catReport.rows.first().groupName)

        val artReport = ReportAggregator.aggregate(
            orders, assignments, dispatches, toys,
            ReportPeriodFilter.DAY, ReportGroupBy.ARTISAN, null, null, now
        )
        assertEquals(1, artReport.rows.size)
        assertEquals("Fatima", artReport.rows.first().groupName)
        assertEquals(8L, artReport.rows.first().pendingQty)
    }

    @Test
    fun `admin role grants full rights across all action gates`() {
        val admin = UserRole.ADMIN
        assertTrue(admin.isFullAdmin())
        assertTrue(admin.canManageMasterData())
        assertTrue(admin.canManageOrders())
        assertTrue(admin.canDispatch())
        assertTrue(admin.canCollectPayments())
        assertTrue(admin.canExportReports())
        assertTrue(admin.canDeleteRecords())
        assertTrue(admin.canEditOrders())
        assertTrue(admin.canDeleteOrders())
        assertTrue(admin.canOverrideDispatchedOrders())
        assertTrue(UserRole.ORDER_MANAGER.canEditOrders())
        assertTrue(UserRole.ORDER_MANAGER.canDeleteOrders())
        assertFalse(UserRole.ORDER_MANAGER.canOverrideDispatchedOrders())
        assertFalse(UserRole.DISPATCHER.canEditOrders())
        assertFalse(UserRole.DISPATCHER.canDeleteOrders())
        assertFalse(UserRole.DISPATCHER.canOverrideDispatchedOrders())
        assertTrue(admin.canManageConfiguration())
        assertTrue(admin.canVerifyCollections())
        assertFalse(UserRole.ORDER_MANAGER.canVerifyCollections())
        assertFalse(UserRole.DISPATCHER.canVerifyCollections())
        assertTrue(UserRole.ORDER_MANAGER.canDispatch())
        assertTrue(UserRole.DISPATCHER.canDispatch())
    }

    @Test
    fun `artisan financial summary computes per-order and total material cost, paid, and unpaid`() {
        val toys = listOf(
            Toy(
                id = "t1",
                toyName = "Teddy",
                materialsUsed = listOf(ToyMaterialEntry(materialId = "m1", gramsUsed = 50.0, amountPerGram = 2.0, totalCost = 100.0)),
                totalMaterialCost = 100.0
            )
        )
        val assignments = listOf(
            ArtisanAssignment(
                id = "a1", orderId = "o1", orderCode = "ORD-1", toyId = "t1", toyName = "Teddy",
                artisanId = "art1", artisanName = "Zainab", qtyAssigned = 5,
                unitMaterialCost = 100.0, assignedMaterialCost = 500.0, amountPaid = 200.0
            ),
            // Legacy assignment with 0 assignedMaterialCost falls back to toy.totalMaterialCost * qtyAssigned
            ArtisanAssignment(
                id = "a2", orderId = "o2", orderCode = "ORD-2", toyId = "t1", toyName = "Teddy",
                artisanId = "art1", artisanName = "Zainab", qtyAssigned = 3,
                unitMaterialCost = 0.0, assignedMaterialCost = 0.0, amountPaid = 0.0
            )
        )
        val collections = listOf(
            ArtisanPaymentCollection(
                id = "c1", artisanId = "art1", artisanName = "Zainab",
                assignmentId = "a1", orderId = "o1", orderCode = "ORD-1",
                amount = 350.0, paymentMode = PaymentMode.UPI.name
            ),
            ArtisanPaymentCollection(
                id = "c2", artisanId = "art1", artisanName = "Zainab",
                assignmentId = "a2", orderId = "o2", orderCode = "ORD-2",
                amount = 100.0, paymentMode = PaymentMode.CASH.name
            )
        )

        val summary = Validators.computeArtisanFinancialSummary("art1", assignments, collections, toys)
        assertEquals(800.0, summary.totalAssignedMaterialCost, 0.001)
        assertEquals(450.0, summary.totalPaid, 0.001)
        assertEquals(350.0, summary.totalUnpaidToCollect, 0.001)
        assertEquals(2, summary.perOrder.size)
        assertEquals(500.0, summary.perOrder[0].assignedMaterialCost, 0.001)
        assertEquals(350.0, summary.perOrder[0].amountPaid, 0.001)
        assertEquals(150.0, summary.perOrder[0].unpaidBalance, 0.001)
        assertEquals(300.0, summary.perOrder[1].assignedMaterialCost, 0.001)
        assertEquals(100.0, summary.perOrder[1].amountPaid, 0.001)
        assertEquals(200.0, summary.perOrder[1].unpaidBalance, 0.001)
    }

    @Test
    fun `pending verification and rejected collections do not reduce unpaid balance until verified`() {
        val assignments = listOf(
            ArtisanAssignment(
                id = "a1", orderId = "o1", orderCode = "ORD-1", toyId = "t1", toyName = "Bunny",
                artisanId = "art1", artisanName = "Amina", qtyAssigned = 5,
                unitMaterialCost = 100.0, assignedMaterialCost = 500.0, amountPaid = 100.0
            )
        )
        val collections = listOf(
            ArtisanPaymentCollection(
                id = "c1", artisanId = "art1", assignmentId = "a1", orderId = "o1", orderCode = "ORD-1",
                amount = 100.0, paymentMode = PaymentMode.CASH.name,
                verificationStatus = CollectionVerificationStatus.VERIFIED.name
            ),
            ArtisanPaymentCollection(
                id = "c2", artisanId = "art1", assignmentId = "a1", orderId = "o1", orderCode = "ORD-1",
                amount = 150.0, paymentMode = PaymentMode.UPI.name,
                verificationStatus = CollectionVerificationStatus.PENDING_VERIFICATION.name
            ),
            ArtisanPaymentCollection(
                id = "c3", artisanId = "art1", assignmentId = "a1", orderId = "o1", orderCode = "ORD-1",
                amount = 200.0, paymentMode = PaymentMode.CASH.name,
                verificationStatus = CollectionVerificationStatus.REJECTED.name
            )
        )

        val summary = Validators.computeArtisanFinancialSummary("art1", assignments, collections, emptyList())
        assertEquals(500.0, summary.totalAssignedMaterialCost, 0.001)
        assertEquals(100.0, summary.totalPaid, 0.001)
        assertEquals(400.0, summary.totalUnpaidToCollect, 0.001)
        assertEquals(150.0, summary.totalPendingVerification, 0.001)
        assertEquals(150.0, summary.perOrder[0].pendingVerificationAmount, 0.001)
    }

    @Test
    fun `generated artisan link code matches pairing format`() {
        repeat(10) {
            val code = Validators.generateArtisanLinkCode()
            assertTrue("Unexpected code format: $code", Regex("^CC[A-Z2-9]{6}$").matches(code))
        }
    }

    @Test
    fun `report aggregator calculates average toy completion time per artisan`() {
        val dayMs = 86_400_000L
        val base = 1_764_000_000_000L
        val toys = listOf(Toy(id = "t1", toyName = "Bunny", toyCode = "BUN01", price = 500.0, categoryName = "Dolls"))
        val orders = listOf(
            ToyOrder(
                id = "o1", orderCode = "ORD-1", orderDateMillis = base - 10 * dayMs,
                toyId = "t1", toyName = "Bunny", toyCode = "BUN01",
                categoryName = "Dolls", unitPrice = 500.0, quantity = 10, assignedQty = 10, dispatchedQty = 10
            )
        )
        val assignments = listOf(
            ArtisanAssignment(
                id = "a1", artisanOrderDateMillis = base - 4 * dayMs, orderId = "o1", orderCode = "ORD-1",
                toyId = "t1", toyName = "Bunny", categoryName = "Dolls",
                artisanId = "art1", artisanName = "Fatima", qtyAssigned = 5, completedQty = 5
            ),
            ArtisanAssignment(
                id = "a2", artisanOrderDateMillis = base - 8 * dayMs, orderId = "o1", orderCode = "ORD-1",
                toyId = "t1", toyName = "Bunny", categoryName = "Dolls",
                artisanId = "art2", artisanName = "Zainab", qtyAssigned = 5, completedQty = 5
            )
        )
        val dispatches = listOf(
            // Fatima completes 2 pcs in 2 days and 3 pcs in 4 days -> weighted avg (2*2 + 3*4)/5 = 3.2 days
            OrderDispatch(
                id = "d1", dispatchCode = "DSP-1", dispatchDateMillis = base - 2 * dayMs,
                dispatchCity = "Pune", dispatchedBy = "Admin", bundleWeightKg = 1.0,
                items = listOf(
                    DispatchLineItem(
                        assignmentId = "a1", orderId = "o1", orderCode = "ORD-1",
                        artisanId = "art1", artisanName = "Fatima", toyId = "t1", toyName = "Bunny",
                        assignedQty = 5, completedQty = 2, balanceQty = 3
                    )
                ),
                totalCompletedQty = 2
            ),
            OrderDispatch(
                id = "d2", dispatchCode = "DSP-2", dispatchDateMillis = base,
                dispatchCity = "Pune", dispatchedBy = "Admin", bundleWeightKg = 2.0,
                items = listOf(
                    DispatchLineItem(
                        assignmentId = "a1", orderId = "o1", orderCode = "ORD-1",
                        artisanId = "art1", artisanName = "Fatima", toyId = "t1", toyName = "Bunny",
                        assignedQty = 3, completedQty = 3, balanceQty = 0
                    ),
                    // Zainab completes 5 pcs in 8 days
                    DispatchLineItem(
                        assignmentId = "a2", orderId = "o1", orderCode = "ORD-1",
                        artisanId = "art2", artisanName = "Zainab", toyId = "t1", toyName = "Bunny",
                        assignedQty = 5, completedQty = 5, balanceQty = 0
                    )
                ),
                totalCompletedQty = 8
            )
        )

        val summary = ReportAggregator.aggregate(
            orders = orders,
            assignments = assignments,
            dispatches = dispatches,
            toys = toys,
            periodFilter = ReportPeriodFilter.MONTH,
            groupBy = ReportGroupBy.ARTISAN,
            customStartMillis = null,
            customEndMillis = null,
            nowMillis = base
        )

        assertEquals(2, summary.artisanCompletionTimes.size)
        val fatima = summary.artisanCompletionTimes[0]
        val zainab = summary.artisanCompletionTimes[1]
        assertEquals("Fatima", fatima.artisanName)
        assertEquals(5L, fatima.completedToysQty)
        assertEquals(3.2, fatima.averageCompletionDays, 0.01)
        assertEquals(2.0, fatima.fastestDays, 0.01)
        assertEquals(4.0, fatima.slowestDays, 0.01)

        assertEquals("Zainab", zainab.artisanName)
        assertEquals(8.0, zainab.averageCompletionDays, 0.01)
        assertEquals(5.6, summary.overallAvgCompletionDays, 0.01)
    }

    @Test
    fun `admin order edit validation and delete impact enforce Mother App safeguards`() {
        val day = 86_400_000L
        val orderDate = 100 * day
        val dispatchDate = 107 * day

        val unassignedOrder = ToyOrder(
            id = "o1",
            orderCode = "ORD-1",
            orderDateMillis = orderDate,
            toyId = "t1",
            toyName = "Bunny",
            quantity = 10,
            assignedQty = 0,
            dispatchedQty = 0,
            desiredDispatchDateMillis = dispatchDate
        )
        // Unassigned order allows changing toy, qty, and dates
        assertNull(Validators.validateAdminOrderEdit(unassignedOrder, orderDate, "t2", "15", dispatchDate + day))
        // Dispatch date before order date rejected
        assertNotNull(Validators.validateAdminOrderEdit(unassignedOrder, orderDate, "t1", "10", orderDate - day))

        val assignedOrder = unassignedOrder.copy(assignedQty = 6, dispatchedQty = 4)
        // Toy cannot be switched once assigned or dispatched
        assertNotNull(Validators.validateAdminOrderEdit(assignedOrder, orderDate, "t2", "10", dispatchDate))
        // Quantity cannot drop below assignedQty (6) or dispatchedQty (4)
        assertNotNull(Validators.validateAdminOrderEdit(assignedOrder, orderDate, "t1", "5", dispatchDate))
        assertNull(Validators.validateAdminOrderEdit(assignedOrder, orderDate, "t1", "6", dispatchDate))

        // Delete impact evaluates cascade counts and force-override requirement
        val noImpact = Validators.evaluateAdminOrderDeleteImpact(unassignedOrder, emptyList(), emptyList(), emptyList())
        assertFalse(noImpact.requiresForceOverride)
        assertEquals(0, noImpact.assignmentsCount)

        val heavyImpact = Validators.evaluateAdminOrderDeleteImpact(
            order = assignedOrder,
            assignments = listOf(ArtisanAssignment(id = "a1", orderId = "o1")),
            dispatches = listOf(
                OrderDispatch(
                    id = "d1",
                    items = listOf(DispatchLineItem(assignmentId = "a1", orderId = "o1", completedQty = 4))
                )
            ),
            collections = listOf(ArtisanPaymentCollection(id = "c1", orderId = "o1"))
        )
        assertTrue(heavyImpact.requiresForceOverride)
        assertTrue(heavyImpact.hasDispatchedQty)
        assertTrue(heavyImpact.hasCollections)
        assertEquals(1, heavyImpact.assignmentsCount)
        assertEquals(1, heavyImpact.dispatchesCount)
        assertEquals(1, heavyImpact.collectionsCount)
    }

    @Test
    fun `daytime greeting resolves morning, afternoon, and evening boundaries`() {
        assertEquals("Good Morning", resolveDaytimeGreeting(0))
        assertEquals("Good Morning", resolveDaytimeGreeting(8))
        assertEquals("Good Morning", resolveDaytimeGreeting(11))
        assertEquals("Good Afternoon", resolveDaytimeGreeting(12))
        assertEquals("Good Afternoon", resolveDaytimeGreeting(16))
        assertEquals("Good Evening", resolveDaytimeGreeting(17))
        assertEquals("Good Evening", resolveDaytimeGreeting(22))
    }

    @Test
    fun `verified progress updates reduce pending pieces without double counting dispatches`() {
        val assignment = ArtisanAssignment(
            id = "a1", orderId = "o1", orderCode = "ORD-1", toyId = "t1", toyName = "Bunny",
            artisanId = "art1", artisanName = "Amina", qtyAssigned = 20, completedQty = 0
        )
        val events = listOf(
            ArtisanProgressEvent(
                id = "e1", artisanId = "art1", assignmentId = "a1", orderId = "o1",
                qtyCompletedDelta = 6, status = ProgressEventStatus.ACKNOWLEDGED.name
            ),
            ArtisanProgressEvent(
                id = "e2", artisanId = "art1", assignmentId = "a1", orderId = "o1",
                qtyCompletedDelta = 4, status = ProgressEventStatus.PENDING_REVIEW.name
            ),
            ArtisanProgressEvent(
                id = "e3", artisanId = "art1", assignmentId = "a1", orderId = "o1",
                qtyCompletedDelta = 3, status = ProgressEventStatus.DISMISSED.name
            )
        )

        val beforeDispatch = Validators.computeAssignmentProductionProgress(assignment, events)
        assertEquals(6L, beforeDispatch.completedQty)
        assertEquals(14L, beforeDispatch.pendingPiecesQty)

        // When those 6 ready pcs are dispatched (completedQty = 6), pending stays 14 (not double-counted)
        val afterPartialDispatch = Validators.computeAssignmentProductionProgress(
            assignment.copy(completedQty = 6),
            events
        )
        assertEquals(6L, afterPartialDispatch.completedQty)
        assertEquals(14L, afterPartialDispatch.pendingPiecesQty)

        // When more pcs are dispatched directly beyond verified progress (completedQty = 15), pending is 5
        val afterExtraDispatch = Validators.computeAssignmentProductionProgress(
            assignment.copy(completedQty = 15),
            events
        )
        assertEquals(15L, afterExtraDispatch.completedQty)
        assertEquals(5L, afterExtraDispatch.pendingPiecesQty)
    }
}
