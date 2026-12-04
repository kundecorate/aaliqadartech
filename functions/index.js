const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");
admin.initializeApp();

/**
 * Cloud Function triggered when a new artisan payment collection is submitted.
 * Sends an FCM push notification to admin/mother devices.
 */
exports.notifyOnPaymentSubmission = onDocumentCreated("users/{motherUid}/artisan_collections/{collectionId}", async (event) => {
    const snapshot = event.data;
    if (!snapshot) {
        console.log("No data associated with the event");
        return;
    }
    const data = snapshot.data();
    const artisanName = data.artisanName || "Artisan";
    const amount = data.amount || 0;
    const orderCode = data.orderCode || "";

    const payload = {
        notification: {
            title: "New Payment Submission",
            body: `${artisanName} submitted ₹${amount} (${orderCode}) for verification.`
        },
        data: {
            recordId: event.params.collectionId,
            kind: "PAYMENT_SUBMITTED"
        },
        topic: `admin_${event.params.motherUid}`
    };

    try {
        await admin.messaging().send(payload);
        console.log("Payment submission push notification sent successfully.");
    } catch (error) {
        console.error("Error sending payment push notification:", error);
    }
});

/**
 * Cloud Function triggered when a new artisan progress event is submitted.
 */
exports.notifyOnProgressSubmission = onDocumentCreated("users/{motherUid}/artisan_progress_events/{eventId}", async (event) => {
    const snapshot = event.data;
    if (!snapshot) {
        return;
    }
    const data = snapshot.data();
    const artisanName = data.artisanName || "Artisan";
    const qty = data.qtyCompletedDelta || 0;
    const orderCode = data.orderCode || "order";

    const payload = {
        notification: {
            title: "New Progress Submission",
            body: `${artisanName} reported +${qty} pcs on ${orderCode}.`
        },
        data: {
            recordId: event.params.eventId,
            kind: "PROGRESS_SUBMITTED"
        },
        topic: `admin_${event.params.motherUid}`
    };

    try {
        await admin.messaging().send(payload);
        console.log("Progress submission push notification sent successfully.");
    } catch (error) {
        console.error("Error sending progress push notification:", error);
    }
});
