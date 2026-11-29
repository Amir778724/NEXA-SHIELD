package com.nexa.shield
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
class AntiTheftService:Service(),SensorEventListener{
 companion object{const val EXTRA_SENSITIVITY="sensitivity";private const val CHANNEL="nexa_antitheft";private const val ID=622}
 private var threshold=11f
 private lateinit var sensors:SensorManager
 private var receiver:BroadcastReceiver?=null
 override fun onBind(intent:Intent?):IBinder?=null
 override fun onCreate(){
  super.onCreate()
  val nm=getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
  if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(NotificationChannel(CHANNEL,"NEXA anti-theft monitor",NotificationManager.IMPORTANCE_HIGH))
  sensors=getSystemService(Context.SENSOR_SERVICE) as SensorManager
  val f=IntentFilter(Intent.ACTION_POWER_DISCONNECTED)
  receiver=object:BroadcastReceiver(){override fun onReceive(c:Context?,i:Intent?){alert("شارژر گوشی جدا شد")}}
  if(Build.VERSION.SDK_INT>=33)registerReceiver(receiver,f,Context.RECEIVER_NOT_EXPORTED)else @Suppress("DEPRECATION") registerReceiver(receiver,f)
 }
 override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
  threshold=when(intent?.getIntExtra(EXTRA_SENSITIVITY,2)){1->16f;2->11f;else->7f}
  startForeground(ID,notification("پایش حرکت و جداشدن شارژر فعال است"))
  sensors.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)?.let{sensors.registerListener(this,it,SensorManager.SENSOR_DELAY_NORMAL)}
  return START_STICKY
 }
 override fun onSensorChanged(e:SensorEvent){val magnitude=kotlin.math.sqrt(e.values.sumOf{(it*it).toDouble()}).toFloat();if(magnitude>threshold){alert("حرکت شدید دستگاه تشخیص داده شد");sensors.unregisterListener(this)}}
 override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int){}
 private fun notification(message:String):Notification=NotificationCompat.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_lock_lock).setContentTitle("NEXA SHIELD • ضدسرقت").setContentText(message).setOngoing(true).setPriority(NotificationCompat.PRIORITY_HIGH).build()
 private fun alert(message:String){val nm=getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager;nm.notify(ID+1,notification(message))}
 override fun onDestroy(){sensors.unregisterListener(this);receiver?.let{try{unregisterReceiver(it)}catch(_:Exception){}};super.onDestroy()}
}