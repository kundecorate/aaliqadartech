package com.example.notifications

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class CrochetMessagingService : FirebaseMessagingService() {
    companion object {
        const val TAG = "CrochetMessagingSvc"
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Refreshed FCM device token: $token")
        // Optionally save or sync token to Firestore user profile / device tokens subcollection
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "Crochet Craft Alert"
        val body = message.notification?.body ?: message.data["body"] ?: "You have a new production or payment update."
        val recordId = message.data["recordId"].orEmpty()

        val helper = SubmissionNotificationHelper(applicationContext)
        helper.showNotification(
            SubmissionNotificationPayload(
                notificationId = System.currentTimeMillis().toInt(),
                kind = SubmissionNotificationKind.PAYMENT_SUBMITTED,
                title = title,
                message = body,
                recordId = recordId
            )
        )
    }
}
