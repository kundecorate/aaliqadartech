package com.example.model

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object Validators {
    private val TOY_CODE_REGEX = Regex("^[A-Z0-9]+$")
    private val MOBILE_REGEX = Regex("^[0-9]{10}$")
    private val PAN_REGEX = Regex("^[A-Z]{5}[0-9]{4}[A-Z]$")
    private val AADHAR_REGEX = Regex("^[0-9]{12}$")
    private val IFSC_REGEX = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")
    private val ACCOUNT_NO_REGEX = Regex("^[0-9]{6,24}$")

    fun validateRequired(value: String, fieldName: String): String? =
        if (value.trim().isEmpty()) "$fieldName is required" else null

    fun validatePositiveDouble(raw: String, fieldName: String): String? {
        val parsed = raw.trim().toDoubleOrNull()
        return when {
            raw.trim().isEmpty() -> "$fieldName is required"
            parsed == null || parsed <= 0.0 -> "$fieldName must be greater than 0"
            else -> null
        }
    }

    fun validateNonNegativeDouble(raw: String, fieldName: String): String? {
        val parsed = raw.trim().toDoubleOrNull()
        return when {
            raw.trim().isEmpty() -> "$fieldName is required"
            parsed == null || parsed < 0.0 -> "$fieldName must be 0 or greater"
            else -> null
        }
    }

    fun validatePositiveInt(raw: String, fieldName: String): String? {
        val parsed = raw.trim().toLongOrNull()
        return when {
            raw.trim().isEmpty() -> "$fieldName is required"
            parsed == null || parsed <= 0L -> "$fieldName must be at least 1"
            else -> null
        }
    }

    fun validateToyCode(code: String, existingToys: List<Toy>, editingToyId: String?): String? {
        val trimmed = code.trim()
        return when {
            trimmed.isEmpty() -> "Toy Code is required"
            !TOY_CODE_REGEX.matches(trimmed) -> "Use uppercase letters and numbers only (e.g., TOY01A)"
            trimmed.length > 30 -> "Toy Code must be 30 characters or fewer"
            existingToys.any { it.toyCode.equals(trimmed, ignoreCase = true) && it.id != editingToyId } ->
                "Toy Code '$trimmed' already exists"
            else -> null
        }
    }

    fun validateMobileNo(mobile: String, label: String = "Mobile No."): String? {
        val trimmed = mobile.trim()
        return when {
            trimmed.isEmpty() -> "$label is required"
            !MOBILE_REGEX.matches(trimmed) -> "$label must be exactly 10 digits"
            else -> null
        }
    }

    fun validatePanNo(pan: String): String? {
        val trimmed = pan.trim().uppercase(Locale.US)
        return when {
            trimmed.isEmpty() -> "PAN No. is required"
            !PAN_REGEX.matches(trimmed) -> "Invalid PAN format (expected AAAAA9999A)"
            else -> null
        }
    }

    fun validateAadharNo(aadhar: String): String? {
        val trimmed = aadhar.trim()
        return when {
            trimmed.isEmpty() -> "Aadhar Number is required"
            !AADHAR_REGEX.matches(trimmed) -> "Aadhar Number must be exactly 12 digits"
            else -> null
        }
    }

    fun validateIfscCode(ifsc: String): String? {
        val trimmed = ifsc.trim().uppercase(Locale.US)
        return when {
            trimmed.isEmpty() -> "IFSC Code is required"
            !IFSC_REGEX.matches(trimmed) -> "Invalid IFSC format (expected e.g. SBIN0001234)"
            else -> null
        }
    }

    fun validateAccountNo(accountNo: String): String? {
        val trimmed = accountNo.trim()
        return when {
            trimmed.isEmpty() -> "Account No. is required"
            !ACCOUNT_NO_REGEX.matches(trimmed) -> "Account No. must be 6 to 24 digits"
            else -> null
        }
    }

    fun roundCurrency(value: Double): Double =
        (value * 100.0).roundToInt() / 100.0

    fun calculateMaterialTotal(gramsUsed: Double, amountPerGram: Double): Double =
        roundCurrency(gramsUsed * amountPerGram)

    fun calculateToyMaterialsTotal(entries: List<ToyMaterialEntry>): Double =
        roundCurrency(entries.sumOf { it.totalCost })

    fun computeArtisanFinancialSummary(
        artisanId: String,
        assignments: List<ArtisanAssignment>,
        collections: List<ArtisanPaymentCollection>,
        toys: List<Toy>
    ): ArtisanFinancialSummary {
        val toyCostLookup = toys.associate { it.id to it.totalMaterialCost }
        val artisanAssignments = assignments.filter { it.artisanId == artisanId }
        val perOrder = artisanAssignments.map { asg ->
            val assignedCost = if (asg.assignedMaterialCost > 0.0) {
                roundCurrency(asg.assignedMaterialCost)
            } else {
                val unitCost = if (asg.unitMaterialCost > 0.0) asg.unitMaterialCost else (toyCostLookup[asg.toyId] ?: 0.0)
                roundCurrency(unitCost * asg.qtyAssigned)
            }
            val orderCollections = collections.filter { it.assignmentId == asg.id }
            val verifiedSum = roundCurrency(
                orderCollections
                    .filter { it.verificationStatusEnum == CollectionVerificationStatus.VERIFIED }
                    .sumOf { it.amount }
            )
            val pendingSum = roundCurrency(
                orderCollections
                    .filter { it.verificationStatusEnum == CollectionVerificationStatus.PENDING_VERIFICATION }
                    .sumOf { it.amount }
            )
            val paid = if (orderCollections.isNotEmpty()) verifiedSum else roundCurrency(asg.amountPaid)
            val unpaid = roundCurrency((assignedCost - paid).coerceAtLeast(0.0))
            AssignmentFinancialStatus(
                assignment = asg,
                assignedMaterialCost = assignedCost,
                amountPaid = paid,
                unpaidBalance = unpaid,
                pendingVerificationAmount = pendingSum
            )
        }
        val totalAssigned = roundCurrency(perOrder.sumOf { it.assignedMaterialCost })
        val totalPaid = roundCurrency(perOrder.sumOf { it.amountPaid })
        val totalPending = roundCurrency(perOrder.sumOf { it.pendingVerificationAmount })
        val totalUnpaid = roundCurrency((totalAssigned - totalPaid).coerceAtLeast(0.0))
        return ArtisanFinancialSummary(
            totalAssignedMaterialCost = totalAssigned,
            totalPaid = totalPaid,
            totalUnpaidToCollect = totalUnpaid,
            totalPendingVerification = totalPending,
            perOrder = perOrder
        )
    }

    data class AssignmentProductionProgress(
        val completedQty: Long,
        val verifiedProgressQty: Long,
        val dispatchedQty: Long,
        val pendingPiecesQty: Long,
        val readyToDispatchQty: Long = (verifiedProgressQty - dispatchedQty).coerceAtLeast(0L)
    )

    fun computeAssignmentProductionProgress(
        assignment: ArtisanAssignment,
        progressEvents: List<ArtisanProgressEvent>
    ): AssignmentProductionProgress {
        val assigned = assignment.qtyAssigned.coerceAtLeast(0L)
        val dispatched = assignment.completedQty.coerceIn(0L, assigned)
        val verifiedReady = progressEvents
            .asSequence()
            .filter { it.assignmentId == assignment.id && it.statusEnum == ProgressEventStatus.ACKNOWLEDGED }
            .sumOf { it.qtyCompletedDelta.coerceAtLeast(0L) }
        val effectiveCompleted = maxOf(dispatched, verifiedReady).coerceIn(0L, assigned)
        val pendingPieces = (assigned - effectiveCompleted).coerceAtLeast(0L)
        val readyToDispatch = (verifiedReady - dispatched).coerceIn(0L, (assigned - dispatched).coerceAtLeast(0L))
        return AssignmentProductionProgress(
            completedQty = effectiveCompleted,
            verifiedProgressQty = verifiedReady,
            dispatchedQty = dispatched,
            pendingPiecesQty = pendingPieces,
            readyToDispatchQty = readyToDispatch
        )
    }

    fun generateArtisanLinkCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = java.security.SecureRandom()
        val suffix = (1..6).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
        return "CC$suffix"
    }

    fun computeOrderStatus(quantity: Long, assignedQty: Long, dispatchedQty: Long): OrderStatus = when {
        dispatchedQty >= quantity && quantity > 0 -> OrderStatus.DISPATCHED
        dispatchedQty > 0 -> OrderStatus.PARTIALLY_DISPATCHED
        assignedQty >= quantity && quantity > 0 -> OrderStatus.IN_PRODUCTION
        assignedQty > 0 -> OrderStatus.PARTIALLY_ASSIGNED
        else -> OrderStatus.PENDING
    }

    fun generateUniqueOrderCode(orderDateMillis: Long, existingOrders: List<ToyOrder>): String {
        val datePart = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(orderDateMillis))
        val prefix = "ORD-$datePart-"
        var seq = existingOrders.count { it.orderCode.startsWith(prefix) } + 1
        var candidate = "$prefix${seq.toString().padStart(3, '0')}"
        val existingSet = existingOrders.map { it.orderCode }.toSet()
        while (candidate in existingSet) {
            seq++
            candidate = "$prefix${seq.toString().padStart(3, '0')}"
        }
        return candidate
    }

    fun generateDispatchCode(dispatchDateMillis: Long, existingDispatches: List<OrderDispatch>): String {
        val datePart = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(dispatchDateMillis))
        val prefix = "DSP-$datePart-"
        var seq = existingDispatches.count { it.dispatchCode.startsWith(prefix) } + 1
        var candidate = "$prefix${seq.toString().padStart(3, '0')}"
        val existingSet = existingDispatches.map { it.dispatchCode }.toSet()
        while (candidate in existingSet) {
            seq++
            candidate = "$prefix${seq.toString().padStart(3, '0')}"
        }
        return candidate
    }

    fun validateAdminOrderEdit(
        original: ToyOrder,
        newOrderDateMillis: Long,
        newToyId: String,
        newQuantityRaw: String,
        newDesiredDispatchMillis: Long
    ): String? {
        if (newOrderDateMillis <= 0L) return "Order date is required"
        if (newDesiredDispatchMillis < newOrderDateMillis) {
            return "Desired dispatch date cannot be before Order date"
        }
        val parsedQty = newQuantityRaw.trim().toLongOrNull()
            ?: return validatePositiveInt(newQuantityRaw, "Order Quantity")
        if (parsedQty <= 0L) return "Order Quantity must be at least 1"
        if (parsedQty < original.assignedQty) {
            return "Quantity ($parsedQty) cannot be less than already assigned (${original.assignedQty})"
        }
        if (parsedQty < original.dispatchedQty) {
            return "Quantity ($parsedQty) cannot be less than already dispatched (${original.dispatchedQty})"
        }
        if ((original.assignedQty > 0L || original.dispatchedQty > 0L) && newToyId != original.toyId) {
            return "Toy cannot be changed once artisan placements or dispatches exist"
        }
        return null
    }

    fun evaluateAdminOrderDeleteImpact(
        order: ToyOrder,
        assignments: List<ArtisanAssignment>,
        dispatches: List<OrderDispatch>,
        collections: List<ArtisanPaymentCollection>
    ): OrderDeleteImpact {
        val linkedAssignments = assignments.filter { it.orderId == order.id }
        val linkedDispatches = dispatches.filter { d -> d.items.any { it.orderId == order.id } }
        val linkedCollections = collections.filter { it.orderId == order.id }
        val hasDispatched = order.dispatchedQty > 0L || linkedDispatches.isNotEmpty()
        val hasCollections = linkedCollections.isNotEmpty()
        return OrderDeleteImpact(
            assignmentsCount = linkedAssignments.size,
            dispatchesCount = linkedDispatches.size,
            collectionsCount = linkedCollections.size,
            hasDispatchedQty = hasDispatched,
            hasCollections = hasCollections,
            requiresForceOverride = hasDispatched || hasCollections
        )
    }
}

data class OrderDeleteImpact(
    val assignmentsCount: Int,
    val dispatchesCount: Int,
    val collectionsCount: Int,
    val hasDispatchedQty: Boolean,
    val hasCollections: Boolean,
    val requiresForceOverride: Boolean
)

enum class ReportPeriodFilter(val label: String) {
    DAY("Day"),
    MONTH("Month"),
    QUARTER("Quarter"),
    YEAR("Year"),
    CUSTOM("Custom Range")
}

enum class ReportGroupBy(val label: String) {
    ARTISAN("Artisan-wise"),
    CATEGORY("Category-wise"),
    TOY("Toy-wise")
}

data class ReportRow(
    val groupName: String,
    val orderedQty: Long,
    val dispatchedQty: Long,
    val pendingQty: Long,
    val fulfillmentPercent: Float,
    val estimatedValueInr: Double
)

data class ArtisanCompletionMetric(
    val artisanId: String,
    val artisanName: String,
    val completedToysQty: Long,
    val dispatchEntriesCount: Int,
    val averageCompletionDays: Double,
    val fastestDays: Double,
    val slowestDays: Double
)

data class ReportSummary(
    val totalOrderedQty: Long,
    val totalDispatchedQty: Long,
    val totalPendingQty: Long,
    val fulfillmentPercent: Float,
    val totalOrderedValueInr: Double,
    val totalCourierChargesInr: Double = 0.0,
    val rows: List<ReportRow>,
    val artisanCompletionTimes: List<ArtisanCompletionMetric> = emptyList(),
    val periodStartMillis: Long,
    val periodEndMillis: Long
) {
    val overallAvgCompletionDays: Double
        get() {
            val totalQty = artisanCompletionTimes.sumOf { it.completedToysQty }
            if (totalQty <= 0L) return 0.0
            val weighted = artisanCompletionTimes.sumOf { it.averageCompletionDays * it.completedToysQty.toDouble() }
            return kotlin.math.round((weighted / totalQty.toDouble()) * 10.0) / 10.0
        }
}

object ReportAggregator {
    fun getPeriodRange(
        filter: ReportPeriodFilter,
        customStartMillis: Long?,
        customEndMillis: Long?,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val endOfToday = (cal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        return when (filter) {
            ReportPeriodFilter.DAY -> {
                val start = (cal.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                start to endOfToday
            }
            ReportPeriodFilter.MONTH -> {
                val start = (cal.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                start to endOfToday
            }
            ReportPeriodFilter.QUARTER -> {
                val currentMonth = cal.get(Calendar.MONTH)
                val quarterStartMonth = (currentMonth / 3) * 3
                val start = (cal.clone() as Calendar).apply {
                    set(Calendar.MONTH, quarterStartMonth)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                start to endOfToday
            }
            ReportPeriodFilter.YEAR -> {
                val start = (cal.clone() as Calendar).apply {
                    set(Calendar.MONTH, Calendar.JANUARY)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                start to endOfToday
            }
            ReportPeriodFilter.CUSTOM -> {
                val s = startOfDayMillis(customStartMillis ?: (nowMillis - 30L * 86400_000L))
                val e = endOfDayMillis(customEndMillis ?: nowMillis)
                if (s <= e) s to e else e to s
            }
        }
    }

    fun aggregate(
        orders: List<ToyOrder>,
        assignments: List<ArtisanAssignment>,
        dispatches: List<OrderDispatch>,
        toys: List<Toy>,
        periodFilter: ReportPeriodFilter,
        groupBy: ReportGroupBy,
        customStartMillis: Long?,
        customEndMillis: Long?,
        nowMillis: Long = System.currentTimeMillis()
    ): ReportSummary {
        val (startMillis, endMillis) = getPeriodRange(periodFilter, customStartMillis, customEndMillis, nowMillis)
        val filteredOrders = orders.filter { it.orderDateMillis in startMillis..endMillis }
        val filteredAssignments = assignments.filter { it.artisanOrderDateMillis in startMillis..endMillis }
        val filteredDispatches = dispatches.filter { it.dispatchDateMillis in startMillis..endMillis }
        val toyPriceById = toys.associate { it.id to it.price }

        val rows: List<ReportRow> = when (groupBy) {
            ReportGroupBy.CATEGORY -> {
                val orderedByCat = filteredOrders.groupBy { it.categoryName.ifBlank { "Uncategorized" } }
                val orderCategoryLookup = orders.associate { it.id to it.categoryName.ifBlank { "Uncategorized" } }
                val dispatchedByCat = mutableMapOf<String, Long>()
                filteredDispatches.forEach { dispatch ->
                    dispatch.items.forEach { item ->
                        val cat = orderCategoryLookup[item.orderId]
                            ?: toys.firstOrNull { it.id == item.toyId }?.categoryName
                            ?: "Uncategorized"
                        dispatchedByCat[cat] = (dispatchedByCat[cat] ?: 0L) + item.completedQty
                    }
                }
                val keys = (orderedByCat.keys + dispatchedByCat.keys).distinct().sorted()
                keys.map { cat ->
                    val catOrders = orderedByCat[cat].orEmpty()
                    val ordered = catOrders.sumOf { it.quantity }
                    val dispatched = dispatchedByCat[cat] ?: 0L
                    val value = catOrders.sumOf { it.quantity * it.unitPrice }
                    buildRow(cat, ordered, dispatched, value)
                }
            }
            ReportGroupBy.TOY -> {
                val orderedByToy = filteredOrders.groupBy { it.toyName.ifBlank { "Unknown Toy" } }
                val dispatchedByToy = mutableMapOf<String, Long>()
                filteredDispatches.forEach { dispatch ->
                    dispatch.items.forEach { item ->
                        val toyName = item.toyName.ifBlank { "Unknown Toy" }
                        dispatchedByToy[toyName] = (dispatchedByToy[toyName] ?: 0L) + item.completedQty
                    }
                }
                val keys = (orderedByToy.keys + dispatchedByToy.keys).distinct().sorted()
                keys.map { toyName ->
                    val tOrders = orderedByToy[toyName].orEmpty()
                    val ordered = tOrders.sumOf { it.quantity }
                    val dispatched = dispatchedByToy[toyName] ?: 0L
                    val value = tOrders.sumOf { it.quantity * it.unitPrice }
                    buildRow(toyName, ordered, dispatched, value)
                }
            }
            ReportGroupBy.ARTISAN -> {
                val assignedByArtisan = filteredAssignments.groupBy { it.artisanName.ifBlank { "Unassigned" } }
                val dispatchedByArtisan = mutableMapOf<String, Long>()
                filteredDispatches.forEach { dispatch ->
                    dispatch.items.forEach { item ->
                        val name = item.artisanName.ifBlank { "Unknown Artisan" }
                        dispatchedByArtisan[name] = (dispatchedByArtisan[name] ?: 0L) + item.completedQty
                    }
                }
                val keys = (assignedByArtisan.keys + dispatchedByArtisan.keys).distinct().sorted()
                keys.map { artisanName ->
                    val aList = assignedByArtisan[artisanName].orEmpty()
                    val ordered = aList.sumOf { it.qtyAssigned }
                    val dispatched = dispatchedByArtisan[artisanName] ?: 0L
                    val value = aList.sumOf { it.qtyAssigned * (toyPriceById[it.toyId] ?: 0.0) }
                    buildRow(artisanName, ordered, dispatched, value)
                }
            }
        }

        val totalOrdered = when (groupBy) {
            ReportGroupBy.ARTISAN -> rows.sumOf { it.orderedQty }
            else -> filteredOrders.sumOf { it.quantity }
        }
        val totalDispatched = filteredDispatches.sumOf { it.totalCompletedQty }
        val pending = (totalOrdered - totalDispatched).coerceAtLeast(0L)
        val pct = if (totalOrdered > 0L) (totalDispatched.toFloat() / totalOrdered.toFloat()) * 100f else 0f
        val totalVal = filteredOrders.sumOf { it.quantity * it.unitPrice }
        val totalCourier = Validators.roundCurrency(filteredDispatches.sumOf { it.courierCharges })
        val completionMetrics = computeArtisanCompletionMetrics(
            allAssignments = assignments,
            dispatches = filteredDispatches
        )

        return ReportSummary(
            totalOrderedQty = totalOrdered,
            totalDispatchedQty = totalDispatched,
            totalPendingQty = pending,
            fulfillmentPercent = pct.coerceIn(0f, 100f),
            totalOrderedValueInr = totalVal,
            totalCourierChargesInr = totalCourier,
            rows = rows,
            artisanCompletionTimes = completionMetrics,
            periodStartMillis = startMillis,
            periodEndMillis = endMillis
        )
    }

    private data class CompletionAccumulator(
        val artisanId: String,
        val artisanName: String,
        var weightedDaysSum: Double = 0.0,
        var completedToysQty: Long = 0L,
        var entriesCount: Int = 0,
        var minDays: Double = Double.MAX_VALUE,
        var maxDays: Double = 0.0
    )

    private fun computeArtisanCompletionMetrics(
        allAssignments: List<ArtisanAssignment>,
        dispatches: List<OrderDispatch>
    ): List<ArtisanCompletionMetric> {
        val assignmentById = allAssignments.associateBy { it.id }
        val accByArtisan = linkedMapOf<String, CompletionAccumulator>()

        dispatches.forEach { dispatch ->
            if (dispatch.dispatchDateMillis <= 0L) return@forEach
            dispatch.items.forEach { item ->
                if (item.completedQty <= 0L) return@forEach
                val assignment = assignmentById[item.assignmentId] ?: return@forEach
                val startMillis = assignment.artisanOrderDateMillis
                if (startMillis <= 0L) return@forEach

                val elapsedDays = ((dispatch.dispatchDateMillis - startMillis).coerceAtLeast(0L)).toDouble() / 86_400_000.0
                val key = item.artisanId.ifBlank { item.artisanName.ifBlank { "unknown" } }
                val name = item.artisanName.ifBlank { assignment.artisanName.ifBlank { "Unknown Artisan" } }
                val acc = accByArtisan.getOrPut(key) {
                    CompletionAccumulator(artisanId = item.artisanId, artisanName = name)
                }
                acc.weightedDaysSum += elapsedDays * item.completedQty.toDouble()
                acc.completedToysQty += item.completedQty
                acc.entriesCount += 1
                if (elapsedDays < acc.minDays) acc.minDays = elapsedDays
                if (elapsedDays > acc.maxDays) acc.maxDays = elapsedDays
            }
        }

        return accByArtisan.values
            .filter { it.completedToysQty > 0L }
            .map { acc ->
                val avg = kotlin.math.round((acc.weightedDaysSum / acc.completedToysQty.toDouble()) * 10.0) / 10.0
                val minRounded = kotlin.math.round(acc.minDays * 10.0) / 10.0
                val maxRounded = kotlin.math.round(acc.maxDays * 10.0) / 10.0
                ArtisanCompletionMetric(
                    artisanId = acc.artisanId,
                    artisanName = acc.artisanName,
                    completedToysQty = acc.completedToysQty,
                    dispatchEntriesCount = acc.entriesCount,
                    averageCompletionDays = avg,
                    fastestDays = minRounded,
                    slowestDays = maxRounded
                )
            }
            .sortedWith(compareBy<ArtisanCompletionMetric> { it.averageCompletionDays }.thenBy { it.artisanName })
    }

    private fun buildRow(name: String, ordered: Long, dispatched: Long, value: Double): ReportRow {
        val pending = (ordered - dispatched).coerceAtLeast(0L)
        val pct = if (ordered > 0L) ((dispatched.toFloat() / ordered.toFloat()) * 100f).coerceIn(0f, 100f) else 0f
        return ReportRow(
            groupName = name,
            orderedQty = ordered,
            dispatchedQty = dispatched,
            pendingQty = pending,
            fulfillmentPercent = pct,
            estimatedValueInr = value
        )
    }
}

fun formatInr(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    return formatter.format(amount)
}

fun formatDate(millis: Long): String {
    if (millis <= 0L) return "-"
    return SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(millis))
}

fun formatDobDate(dobMillis: Long?): String = BirthdayWishEngine.formatDobDate(dobMillis)

fun formatShortDate(millis: Long): String {
    if (millis <= 0L) return "-"
    return SimpleDateFormat("dd/MM/yy", Locale.US).format(Date(millis))
}

fun startOfDayMillis(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

fun endOfDayMillis(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    return cal.timeInMillis
}

fun resolveDaytimeGreeting(hourOfDay: Int): String = when {
    hourOfDay < 12 -> "Good Morning"
    hourOfDay < 17 -> "Good Afternoon"
    else -> "Good Evening"
}

fun currentLocalDaytimeGreeting(nowMillis: Long = System.currentTimeMillis()): String {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    return resolveDaytimeGreeting(cal.get(Calendar.HOUR_OF_DAY))
}
