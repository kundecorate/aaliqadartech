package com.example

import com.example.model.ArtisanPaymentCollection
import com.example.model.ArtisanProgressEvent
import com.example.model.CollectionVerificationStatus
import com.example.model.PaymentMode
import com.example.model.ProgressEventStatus
import com.example.notifications.SubmissionNotificationKind
import com.example.notifications.SubmissionNotificationTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SubmissionNotificationTrackerTest {

    @Test
    fun motherCollections_initialLoadIsSilent_newPendingSubmissionAlertsOnce() {
        val tracker = SubmissionNotificationTracker()
        val initial = listOf(
            ArtisanPaymentCollection(
                id = "c1",
                artisanName = "Fatema",
                orderCode = "ORD-101",
                amount = 500.0,
                verificationStatus = CollectionVerificationStatus.PENDING_VERIFICATION.name
            )
        )
        assertTrue(tracker.onMotherCollectionsUpdated(initial, currentUserId = "admin1").isEmpty())

        val next = initial + ArtisanPaymentCollection(
            id = "c2",
            artisanName = "Zainab",
            orderCode = "ORD-102",
            amount = 750.0,
            paymentMode = PaymentMode.UPI.name,
            verificationStatus = CollectionVerificationStatus.PENDING_VERIFICATION.name
        )
        val alerts = tracker.onMotherCollectionsUpdated(next, currentUserId = "admin1")
        assertEquals(1, alerts.size)
        assertEquals(SubmissionNotificationKind.PAYMENT_SUBMITTED, alerts.first().kind)
        assertTrue(alerts.first().message.contains("Zainab"))
        assertTrue(alerts.first().message.contains("ORD-102"))

        // Re-emitting the same list should not duplicate the alert
        assertTrue(tracker.onMotherCollectionsUpdated(next, currentUserId = "admin1").isEmpty())
    }

    @Test
    fun motherCollections_suppressedSelfSubmissionIsSkipped() {
        val tracker = SubmissionNotificationTracker()
        assertTrue(tracker.onMotherCollectionsUpdated(emptyList(), currentUserId = "admin1").isEmpty())

        tracker.markSelfSubmittedCollection("c_self")
        val withSelf = listOf(
            ArtisanPaymentCollection(
                id = "c_self",
                artisanName = "Amina",
                orderCode = "ORD-105",
                amount = 400.0,
                verificationStatus = CollectionVerificationStatus.PENDING_VERIFICATION.name
            )
        )
        assertTrue(tracker.onMotherCollectionsUpdated(withSelf, currentUserId = "admin1").isEmpty())
    }

    @Test
    fun motherProgress_initialLoadIsSilent_newPendingProgressAlerts() {
        val tracker = SubmissionNotificationTracker()
        val initial = listOf(
            ArtisanProgressEvent(
                id = "p1",
                artisanName = "Fatema",
                orderCode = "ORD-201",
                toyName = "Bunny",
                qtyCompletedDelta = 3,
                status = ProgressEventStatus.PENDING_REVIEW.name,
                submittedByUid = "child1"
            )
        )
        assertTrue(tracker.onMotherProgressUpdated(initial, currentUserId = "admin1").isEmpty())

        val next = initial + ArtisanProgressEvent(
            id = "p2",
            artisanName = "Sakina",
            orderCode = "ORD-202",
            toyName = "Bear",
            qtyCompletedDelta = 5,
            status = ProgressEventStatus.PENDING_REVIEW.name,
            submittedByUid = "child2"
        )
        val alerts = tracker.onMotherProgressUpdated(next, currentUserId = "admin1")
        assertEquals(1, alerts.size)
        assertEquals(SubmissionNotificationKind.PROGRESS_SUBMITTED, alerts.first().kind)
        assertTrue(alerts.first().message.contains("Sakina"))
        assertTrue(alerts.first().message.contains("+5 pcs"))
        assertTrue(alerts.first().message.contains("ORD-202"))
    }

    @Test
    fun childUpdates_verificationAndProgressStatusChangesEmitAlerts() {
        val tracker = SubmissionNotificationTracker()
        val pendingCol = ArtisanPaymentCollection(
            id = "col1",
            orderCode = "ORD-301",
            amount = 900.0,
            verificationStatus = CollectionVerificationStatus.PENDING_VERIFICATION.name
        )
        val pendingProg = ArtisanProgressEvent(
            id = "prog1",
            orderCode = "ORD-301",
            qtyCompletedDelta = 4,
            status = ProgressEventStatus.PENDING_REVIEW.name
        )
        assertTrue(tracker.onChildCollectionsUpdated(listOf(pendingCol)).isEmpty())
        assertTrue(tracker.onChildProgressUpdated(listOf(pendingProg)).isEmpty())

        val verifiedAlerts = tracker.onChildCollectionsUpdated(
            listOf(pendingCol.copy(verificationStatus = CollectionVerificationStatus.VERIFIED.name))
        )
        assertEquals(1, verifiedAlerts.size)
        assertEquals(SubmissionNotificationKind.PAYMENT_VERIFIED, verifiedAlerts.first().kind)

        val progressAlerts = tracker.onChildProgressUpdated(
            listOf(pendingProg.copy(status = ProgressEventStatus.ACKNOWLEDGED.name))
        )
        assertEquals(1, progressAlerts.size)
        assertEquals(SubmissionNotificationKind.PROGRESS_ACKNOWLEDGED, progressAlerts.first().kind)
    }
}
