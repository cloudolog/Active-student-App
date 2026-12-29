package com.anurag.activestudent.data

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
import com.anurag.activestudent.MainActivity
import com.anurag.activestudent.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.ListenerRegistration

/**
 * In-app notifications: notifications/{id} documents addressed to a student. The recipient's app pops
 * each one up once as an Android notification ("shown"); the bell inbox tracks "read" separately.
 * ponytail: delivered only while the recipient's app is running; push with the app closed needs
 * Firebase Cloud Messaging plus a Cloud Function (Blaze plan) to send it.
 */
object Notifications {
    private const val CHANNEL = "activity"

    fun send(toUid: String, fromUid: String, type: String, title: String, body: String) {
        if (toUid.isBlank() || toUid == fromUid) return
        FirebaseRepo.db.collection("notifications").add(
            mapOf(
                "toUid" to toUid, "fromUid" to fromUid, "type" to type,
                "title" to title, "body" to body, "read" to false, "shown" to false, "createdAt" to Timestamp.now()
            )
        )
    }

    fun listen(context: Context, uid: String): ListenerRegistration {
        val app = context.applicationContext
        if (Build.VERSION.SDK_INT >= 26) {
            app.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "Activity", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "New followers, post applications and canteen orders"
                }
            )
        }
        // Not `shown == false`: notifications from older app versions have no "shown" field at all.
        return FirebaseRepo.db.collection("notifications")
            .whereEqualTo("toUid", uid)
            .addSnapshotListener { snap, _ ->
                val since = System.currentTimeMillis() - 2 * 24 * 60 * 60 * 1000L // don't pop up old ones
                snap?.documentChanges.orEmpty().filter { it.type == DocumentChange.Type.ADDED }.map { it.document }.filter {
                    it.getBoolean("shown") != true && it.getBoolean("read") != true &&
                        (it.getTimestamp("createdAt")?.toDate()?.time ?: 0L) > since
                }.forEach { doc ->
                    show(app, doc.id.hashCode(), doc.safeString("title"), doc.safeString("body"))
                    doc.reference.update("shown", true)
                }
            }
    }

    private fun show(context: Context, id: Int, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        NotificationManagerCompat.from(context).notify(
            id,
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_logo)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        )
    }
}
