package com.nexa.shield
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
class PermissionAuditWorker(context:Context,params:WorkerParameters):CoroutineWorker(context,params){
 override suspend fun doWork():Result=try{
  val apps=withContext(Dispatchers.IO){SecurityAuditEngine.scanLaunchableApps(applicationContext)}
  val flagged=apps.count{it.grantedSensitivePermissions.isNotEmpty()}
  val manager=applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
  if(Build.VERSION.SDK_INT>=26)manager.createNotificationChannel(NotificationChannel("nexa_audit","NEXA SHIELD audits",NotificationManager.IMPORTANCE_DEFAULT))
  val msg="بررسی روزانه: ${apps.size} برنامه بررسی شد؛ ${flagged} برنامه دارای مجوز حساس اعطاشده‌اند. برای جزئیات وارد برنامه شوید."
  val n=NotificationCompat.Builder(applicationContext,"nexa_audit").setSmallIcon(android.R.drawable.ic_lock_lock).setContentTitle("گزارش روزانه NEXA SHIELD").setContentText(msg).setStyle(NotificationCompat.BigTextStyle().bigText(msg)).setPriority(NotificationCompat.PRIORITY_DEFAULT).build()
  try{NotificationManagerCompat.from(applicationContext).notify(601,n)}catch(_:SecurityException){}
  Result.success()
 }catch(_:Exception){Result.retry()}
}