package com.nexa.shield

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class PermissionAuditWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(
            NotificationChannel("nexa_audit", "NEXA SHIELD audits", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val notification = NotificationCompat.Builder(applicationContext, "nexa_audit")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("NEXA SHIELD")
            .setContentText("Daily security review reminder: check app permissions and device protection.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT).build()
        try { NotificationManagerCompat.from(applicationContext).notify(601, notification) } catch (_: SecurityException) { }
        return Result.success()
    }
}
