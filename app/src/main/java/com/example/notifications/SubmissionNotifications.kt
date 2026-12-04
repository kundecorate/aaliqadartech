package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.ArtisanPaymentCollection
import com.example.model.ArtisanProgressEvent
import com.example.model.CollectionVerificationStatus
import com.example.model.PaymentMode
import com.example.model.ProgressEventStatus
import com.example.model.formatInr
import kotlin.math.abs

enum class SubmissionNotificationKind {
    PAYMENT_SUBMITTED,
    PAYMENT_RECORDED,
    PAYMENT_VERIFIED,
    PAYMENT_REJECTED,
    PROGRESS_SUBMITTED,
    PROGRESS_ACKNOWLEDGED,
    PROGRESS_DISMISSED
}

data class SubmissionNotificationPayload(
    val notificationId: Int,
    val kind: SubmissionNotificationKind,
    val title: String,
    val message: String,
    val recordId: String
)

/**
 * Pure JVM tracker that establishes a baseline on initial Firestore snapshot load
 * so startup does not emit backlog notifications, then emits payloads whenever new
 * payment or progress submissions (or verification status changes) arrive live.
 */
class SubmissionNotificationTracker {
    private var motherCollectionsSeeded = false
    private val motherCollectionStatuses = mutableMapOf<String, CollectionVerificationStatus>()

    private var motherProgressSeeded = false
    private val motherProgressStatuses = mutableMapOf<String, ProgressEventStatus>()

    private var childCollectionsSeeded = false
    private val childCollectionStatuses = mutableMapOf<String, CollectionVerificationStatus>()

    private var childProgressSeeded = false
    private val childProgressStatuses = mutableMapOf<String, ProgressEventStatus>()

    private val suppressedSelfCollectionIds = mutableSetOf<String>()
    private val suppressedSelfProgressIds = mutableSetOf<String>()

    @Synchronized
    fun resetMotherCollectionsTracking() {
        motherCollectionsSeeded = false
        motherCollectionStatuses.clear()
    }

    @Synchronized
    fun resetMotherProgressTracking() {
        motherProgressSeeded = false
        motherProgressStatuses.clear()
    }

    @Synchronized
    fun resetMotherTracking() {
        resetMotherCollectionsTracking()
        resetMotherProgressTracking()
    }

    @Synchronized
    fun resetChildCollectionsTracking() {
        childCollectionsSeeded = false
        childCollectionStatuses.clear()
    }

    @Synchronized
    fun resetChildProgressTracking() {
        childProgressSeeded = false
        childProgressStatuses.clear()
    }

    @Synchronized
    fun resetChildTracking() {
        resetChildCollectionsTracking()
        resetChildProgressTracking()
    }

    @Synchronized
    fun markSelfSubmittedCollection(id: String) {
        if (id.isNotBlank()) {
            suppressedSelfCollectionIds.add(id)
        }
    }

    @Synchronized
    fun markSelfSubmittedProgress(id: String) {
        if (id.isNotBlank()) {
            suppressedSelfProgressIds.add(id)
        }
    }

    @Synchronized
    fun onMotherCollectionsUpdated(
        items: List<ArtisanPaymentCollection>,
        currentUserId: String
    ): List<SubmissionNotificationPayload> {
        val validItems = items.filter { it.id.isNotBlank() }
        if (!motherCollectionsSeeded) {
            motherCollectionStatuses.clear()
            validItems.forEach { motherCollectionStatuses[it.id] = it.verificationStatusEnum }
            motherCollectionsSeeded = true
            return emptyList()
        }

        val alerts = mutableListOf<SubmissionNotificationPayload>()
        val latestMap = mutableMapOf<String, CollectionVerificationStatus>()
        for (item in validItems) {
            val prevStatus = motherCollectionStatuses[item.id]
            val currentStatus = item.verificationStatusEnum
            latestMap[item.id] = currentStatus

            if (prevStatus == null) {
                if (suppressedSelfCollectionIds.remove(item.id)) {
                    continue
                }
                when {
                    currentStatus == CollectionVerificationStatus.PENDING_VERIFICATION -> {
                        val artisan = item.artisanName.ifBlank { "Artisan" }
                        val orderSuffix = item.orderCode.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                        alerts += SubmissionNotificationPayload(
                            notificationId = stableId("mother_pay_${item.id}"),
                            kind = SubmissionNotificationKind.PAYMENT_SUBMITTED,
                            title = "New Payment Submission",
                            message = "$artisan submitted ${formatInr(item.amount)} (${item.paymentModeEnum.label})$orderSuffix for verification.",
                            recordId = item.id
                        )
                    }

                    currentStatus == CollectionVerificationStatus.VERIFIED &&
                        item.recordedByUid.isNotBlank() &&
                        item.recordedByUid != currentUserId -> {
                        val artisan = item.artisanName.ifBlank { "Artisan" }
                        val orderSuffix = item.orderCode.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                        alerts += SubmissionNotificationPayload(
                            notificationId = stableId("mother_pay_${item.id}"),
                            kind = SubmissionNotificationKind.PAYMENT_RECORDED,
                            title = "Payment Collection Recorded",
                            message = "${formatInr(item.amount)} collected from $artisan$orderSuffix.",
                            recordId = item.id
                        )
                    }
                }
            }
        }
        motherCollectionStatuses.clear()
        motherCollectionStatuses.putAll(latestMap)
        return alerts
    }

    @Synchronized
    fun onMotherProgressUpdated(
        items: List<ArtisanProgressEvent>,
        currentUserId: String
    ): List<SubmissionNotificationPayload> {
        val validItems = items.filter { it.id.isNotBlank() }
        if (!motherProgressSeeded) {
            motherProgressStatuses.clear()
            validItems.forEach { motherProgressStatuses[it.id] = it.statusEnum }
            motherProgressSeeded = true
            return emptyList()
        }

        val alerts = mutableListOf<SubmissionNotificationPayload>()
        val latestMap = mutableMapOf<String, ProgressEventStatus>()
        for (item in validItems) {
            val prevStatus = motherProgressStatuses[item.id]
            val currentStatus = item.statusEnum
            latestMap[item.id] = currentStatus

            if (prevStatus == null) {
                if (suppressedSelfProgressIds.remove(item.id)) {
                    continue
                }
                if (currentStatus == ProgressEventStatus.PENDING_REVIEW &&
                    (item.submittedByUid.isBlank() || item.submittedByUid != currentUserId)
                ) {
                    val artisan = item.artisanName.ifBlank { "Artisan" }
                    val toyInfo = item.toyName.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    val orderInfo = item.orderCode.takeIf { it.isNotBlank() } ?: "assigned order"
                    alerts += SubmissionNotificationPayload(
                        notificationId = stableId("mother_prog_${item.id}"),
                        kind = SubmissionNotificationKind.PROGRESS_SUBMITTED,
                        title = "New Progress Submission",
                        message = "$artisan reported +${item.qtyCompletedDelta} pcs on $orderInfo$toyInfo.",
                        recordId = item.id
                    )
                }
            }
        }
        motherProgressStatuses.clear()
        motherProgressStatuses.putAll(latestMap)
        return alerts
    }

    @Synchronized
    fun onChildCollectionsUpdated(
        items: List<ArtisanPaymentCollection>
    ): List<SubmissionNotificationPayload> {
        val validItems = items.filter { it.id.isNotBlank() }
        if (!childCollectionsSeeded) {
            childCollectionStatuses.clear()
            validItems.forEach { childCollectionStatuses[it.id] = it.verificationStatusEnum }
            childCollectionsSeeded = true
            return emptyList()
        }

        val alerts = mutableListOf<SubmissionNotificationPayload>()
        val latestMap = mutableMapOf<String, CollectionVerificationStatus>()
        for (item in validItems) {
            val prevStatus = childCollectionStatuses[item.id]
            val currentStatus = item.verificationStatusEnum
            latestMap[item.id] = currentStatus

            if (prevStatus == CollectionVerificationStatus.PENDING_VERIFICATION) {
                val orderInfo = item.orderCode.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                when (currentStatus) {
                    CollectionVerificationStatus.VERIFIED -> {
                        alerts += SubmissionNotificationPayload(
                            notificationId = stableId("child_pay_${item.id}_verified"),
                            kind = SubmissionNotificationKind.PAYMENT_VERIFIED,
                            title = "Payment Verified",
                            message = "Admin verified ${formatInr(item.amount)}$orderInfo.",
                            recordId = item.id
                        )
                    }

                    CollectionVerificationStatus.REJECTED -> {
                        val noteSuffix = item.verificationNote.takeIf { it.isNotBlank() }
                            ?.let { " Note: $it" }
                            .orEmpty()
                        alerts += SubmissionNotificationPayload(
                            notificationId = stableId("child_pay_${item.id}_rejected"),
                            kind = SubmissionNotificationKind.PAYMENT_REJECTED,
                            title = "Payment Rejected",
                            message = "${formatInr(item.amount)}$orderInfo was rejected.$noteSuffix",
                            recordId = item.id
                        )
                    }

                    CollectionVerificationStatus.PENDING_VERIFICATION -> Unit
                }
            }
        }
        childCollectionStatuses.clear()
        childCollectionStatuses.putAll(latestMap)
        return alerts
    }

    @Synchronized
    fun onChildProgressUpdated(
        items: List<ArtisanProgressEvent>
    ): List<SubmissionNotificationPayload> {
        val validItems = items.filter { it.id.isNotBlank() }
        if (!childProgressSeeded) {
            childProgressStatuses.clear()
            validItems.forEach { childProgressStatuses[it.id] = it.statusEnum }
            childProgressSeeded = true
            return emptyList()
        }

        val alerts = mutableListOf<SubmissionNotificationPayload>()
        val latestMap = mutableMapOf<String, ProgressEventStatus>()
        for (item in validItems) {
            val prevStatus = childProgressStatuses[item.id]
            val currentStatus = item.statusEnum
            latestMap[item.id] = currentStatus

            if (prevStatus == ProgressEventStatus.PENDING_REVIEW) {
                val orderInfo = item.orderCode.takeIf { it.isNotBlank() } ?: "your order"
                when (currentStatus) {
                    ProgressEventStatus.ACKNOWLEDGED -> {
                        alerts += SubmissionNotificationPayload(
                            notificationId = stableId("child_prog_${item.id}_ack"),
                            kind = SubmissionNotificationKind.PROGRESS_ACKNOWLEDGED,
                            title = "Progress Update Verified",
                            message = "Admin verified +${item.qtyCompletedDelta} pcs on $orderInfo.",
                            recordId = item.id
                        )
                    }

                    ProgressEventStatus.DISMISSED -> {
                        alerts += SubmissionNotificationPayload(
                            notificationId = stableId("child_prog_${item.id}_dismissed"),
                            kind = SubmissionNotificationKind.PROGRESS_DISMISSED,
                            title = "Progress Update Dismissed",
                            message = "+${item.qtyCompletedDelta} pcs on $orderInfo was dismissed by Admin.",
                            recordId = item.id
                        )
                    }

                    ProgressEventStatus.PENDING_REVIEW -> Unit
                }
            }
        }
        childProgressStatuses.clear()
        childProgressStatuses.putAll(latestMap)
        return alerts
    }

    fun buildSelfPaymentNotification(
        recordId: String,
        artisanName: String,
        amount: Double,
        orderCode: String,
        paymentMode: PaymentMode,
        requiresVerification: Boolean
    ): SubmissionNotificationPayload {
        val cleanArtisan = artisanName.ifBlank { "Artisan" }
        val orderSuffix = orderCode.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
        return if (requiresVerification) {
            SubmissionNotificationPayload(
                notificationId = stableId("self_pay_$recordId"),
                kind = SubmissionNotificationKind.PAYMENT_SUBMITTED,
                title = "Payment Submission Sent",
                message = "Submitted ${formatInr(amount)} (${paymentMode.label})$orderSuffix for Admin verification.",
                recordId = recordId
            )
        } else {
            SubmissionNotificationPayload(
                notificationId = stableId("self_pay_rec_${recordId.ifBlank { System.currentTimeMillis().toString() }}"),
                kind = SubmissionNotificationKind.PAYMENT_RECORDED,
                title = "Payment Submission Recorded",
                message = "Recorded ${formatInr(amount)} (${paymentMode.label}) for $cleanArtisan$orderSuffix.",
                recordId = recordId
            )
        }
    }

    fun buildSelfProgressNotification(
        recordId: String,
        qtyDelta: Long,
        orderCode: String,
        toyName: String
    ): SubmissionNotificationPayload {
        val toyInfo = toyName.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
        val orderInfo = orderCode.takeIf { it.isNotBlank() } ?: "assigned order"
        return SubmissionNotificationPayload(
            notificationId = stableId("self_prog_$recordId"),
            kind = SubmissionNotificationKind.PROGRESS_SUBMITTED,
            title = "Progress Submission Sent",
            message = "Submitted +$qtyDelta pcs on $orderInfo$toyInfo for Admin review.",
            recordId = recordId
        )
    }

    private fun stableId(key: String): Int = (abs(key.hashCode()) % 900_000) + 10_000
}

class SubmissionNotificationHelper(private val context: Context) {
    companion object {
        const val CHANNEL_ID = "submission_alerts"
        const val CHANNEL_NAME = "Payment & Progress Submissions"
        const val EXTRA_SUBMISSION_KIND = "extra_submission_kind"
        const val EXTRA_RECORD_ID = "extra_record_id"
    }

    init {
        ensureChannel()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts for artisan payment collections and production progress submissions."
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(payload: SubmissionNotificationPayload) {
        if (!hasNotificationPermission()) return
        ensureChannel()

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_SUBMISSION_KIND, payload.kind.name)
            putExtra(EXTRA_RECORD_ID, payload.recordId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            payload.notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_submission)
            .setContentTitle(payload.title)
            .setContentText(payload.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(payload.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(payload.notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked mid-flight; fail safely without crashing UI
        }
    }
}
