package com.nexa.shield

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.app.KeyguardManager
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DetailNavy = Color(0xFF07111F)
private val DetailPanel = Color(0xFF101F32)
private val DetailBlue = Color(0xFF18B7FF)

private data class FeatureInfo(val title:String,val description:String,val permission:String,val action:String,val note:String)
private val featureInfo = mapOf(
 "USB GUARD" to FeatureInfo("محافظ USB","فایل را با انتخاب مستقیم از حافظه یا USB بررسی کن.","برای انتخاب فایل، مجوز دائمی لازم نیست؛ انتخاب‌گر امن اندروید دسترسی همان فایل را می‌دهد.","انتخاب و اسکن فایل","اسکن، بررسی کامل آنتی‌ویروس نیست."),
 "DATA GUARD" to FeatureInfo("محافظ داده","مجوزهای حساس برنامه‌های قابل مشاهده را بررسی کن.","مجوز ویژه‌ای برای اجرای ممیزی لازم نیست. اندروید دسترسی برنامه‌ها به اطلاعات سایر برنامه‌ها را محدود می‌کند.","اجرای ممیزی","فهرست برنامه‌های قابل مشاهده ممکن است به‌دلیل محدودیت اندروید کامل نباشد."),
 "ANTI-THEFT" to FeatureInfo("ضدسرقت","پایش حرکت دستگاه و جداشدن شارژر را با شروع دستی فعال کن.","برای هشدارها، اعلان‌ها را فعال کن. سرویس پایش فقط پس از انتخاب خودت اجرا می‌شود.","فعال‌سازی پایش","اندروید ممکن است اجرای پس‌زمینه را محدود کند."),
 "SPY DETECTOR" to FeatureInfo("ردیاب جاسوس‌افزار","دسترسی‌های حساس برنامه‌های قابل مشاهده را مرور کن.","مجوز ویژه‌ای برای ممیزی پایه لازم نیست؛ این ابزار نمی‌تواند همه جاسوس‌افزارها یا انتقال داده را تشخیص دهد.","اجرای بررسی","نتیجه، بررسی نشانه‌ها و مجوزهاست؛ تضمین کشف همه بدافزارها نیست."),
 "SECRET VAULT" to FeatureInfo("گاوصندوق مخفی","فایل‌ها را با کلید Android Keystore رمزگذاری کن.","قفل صفحه یا اثرانگشت گوشی باید در تنظیمات اندروید فعال باشد؛ مجوز جداگانه‌ای داخل برنامه لازم نیست.","بازکردن گاوصندوق","نسخه اصلی فایل پس از واردکردن حذف نمی‌شود."),
 "NETWORK GUARD" to FeatureInfo("محافظ شبکه","وضعیت اتصال، VPN، DNS و پراکسی را مشاهده کن.","مجوز ویژه‌ای برای بررسی وضعیت شبکه لازم نیست.","بررسی شبکه","این بخش گزارش‌گر وضعیت شبکه است، نه فایروال یا مسدودکننده ترافیک."),
 "PANIC MODE" to FeatureInfo("حالت اضطراری","با یک لمس صفحه گوشی را قفل کن.","برای قفل‌کردن صفحه باید مجوز مدیر دستگاه را در صفحه امن اندروید فعال کنی.","فعال‌سازی مدیر دستگاه","این مجوز فقط برای قابلیت قفل دستگاه استفاده می‌شود."),
 "SECURITY AUDIT" to FeatureInfo("ممیزی امنیتی","برنامه‌های قابل مشاهده و مجوزهای حساسشان را بررسی کن.","برای ممیزی پایه مجوز ویژه‌ای لازم نیست؛ محدودیت‌های حریم خصوصی اندروید پابرجاست.","اجرای ممیزی","ممیزی، فعالیت خصوصی همه برنامه‌ها را نمی‌خواند."),
 "VOICE LOCK" to FeatureInfo("قفل صوتی","تشخیص گفتار را با شروع دستی اجرا کن و عبارت «قفل شو» را بگو.","برای قفل نهایی دستگاه، مجوز مدیر دستگاه لازم است. تشخیص گفتار همیشه در پس‌زمینه گوش نمی‌دهد.","فعال‌سازی مدیر دستگاه","تشخیص گفتار با لمس دکمه آغاز می‌شود؛ قفل صوتی دائمی نیست."),
 "MOTION GUARD" to FeatureInfo("محافظ حرکت","حساسیت حسگر حرکت را تنظیم و پایش را شروع کن.","برای حسگر حرکت مجوز ویژه‌ای لازم نیست. برای هشدار پس‌زمینه، اعلان‌ها را فعال کن.","فعال‌سازی پایش حرکت","حساسیت زیاد ممکن است هشدار اشتباه ایجاد کند."),
 "SMART CHARGE" to FeatureInfo("محافظ شارژ هوشمند","هنگام رسیدن باتری به ۹۹٪ هشدار دریافت کن.","برای نمایش هشدار، اعلان‌ها را فعال کن. برنامه عادی نمی‌تواند شارژ را در همه گوشی‌ها سخت‌افزاری قطع کند.","فعال‌سازی اعلان‌ها","قطع خودکار شارژ فقط با پشتیبانی سازنده یا API سیستمی ممکن است."),
 "DAILY AUTO SCAN" to FeatureInfo("اسکن خودکار روزانه","ممیزی روزانه را در پس‌زمینه زمان‌بندی کن.","برای دریافت نتیجه اسکن، اعلان‌ها را فعال کن. اجرای دقیق ساعت را اندروید تضمین نمی‌کند.","فعال‌سازی اعلان‌ها","اسکن روزانه ممکن است به‌دلیل بهینه‌سازی باتری با تأخیر اجرا شود.")
)

class PermissionDetailActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);val key=intent.getStringExtra("feature")?: "SECURITY AUDIT";setContent{PermissionDetailScreen(key,onBack={finish()})}}
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun PermissionDetailScreen(key:String,onBack:()->Unit){
 val context= androidx.compose.ui.platform.LocalContext.current
 val info=featureInfo[key]?:featureInfo.getValue("SECURITY AUDIT")
 var refreshed by remember { mutableIntStateOf(0) }
 val notificationLauncher= rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){refreshed++}
 val isAdmin=remember(refreshed){(context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager).isAdminActive(ComponentName(context,NexaAdminReceiver::class.java))}
 val isDeviceSecure=remember(refreshed){(context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isDeviceSecure}
 val notificationGranted=remember(refreshed){Build.VERSION.SDK_INT<33 || androidx.core.content.ContextCompat.checkSelfPermission(context,Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED}
 val needsAdmin=key=="PANIC MODE"||key=="VOICE LOCK"
 val needsDeviceLock=key=="SECRET VAULT"
 val needsNotification=key in setOf("ANTI-THEFT","MOTION GUARD","SMART CHARGE","DAILY AUTO SCAN")
 val enabled=when{needsAdmin->isAdmin;needsDeviceLock->isDeviceSecure;needsNotification->notificationGranted;else->true}
 fun openSettingsOrGrant(){
  when{
   needsAdmin->context.startActivity(Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply{putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN,ComponentName(context,NexaAdminReceiver::class.java));putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,"این مجوز فقط برای قفل‌کردن صفحه توسط NEXA SHIELD استفاده می‌شود.")})
   needsDeviceLock->context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
   needsNotification&&Build.VERSION.SDK_INT>=33&&!notificationGranted->notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
   needsNotification&&!notificationGranted->context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,context.packageName))
   else->context.startActivity(Intent(context,SecurityToolsActivity::class.java))
  }
 }
 MaterialTheme(colorScheme=darkColorScheme(primary=DetailBlue,background=DetailNavy,surface=DetailPanel)){
  Scaffold(containerColor=DetailNavy,topBar={TopAppBar(title={Text(info.title,color=Color.White)},navigationIcon={IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"بازگشت",tint=Color.White)}})}){pad->
   Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
    Card(colors=CardDefaults.cardColors(containerColor=DetailPanel)){Column(Modifier.fillMaxWidth().padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
     Icon(Icons.Default.Security,null,tint=DetailBlue,modifier=Modifier.size(54.dp))
     Text(key,color=DetailBlue,style=MaterialTheme.typography.titleMedium)
     Text(info.description,color=Color.White,style=MaterialTheme.typography.bodyLarge)
    }}
    Text("مجوز و وضعیت",color=Color.White,style=MaterialTheme.typography.titleMedium)
    Card(colors=CardDefaults.cardColors(containerColor=DetailPanel)){Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
     Icon(if(enabled)Icons.Default.CheckCircle else Icons.Default.Security,null,tint=if(enabled)Color(0xFF73D99A)else Color(0xFFFFC266))
     Column(Modifier.weight(1f)){Text(if(enabled)"آماده استفاده" else "نیازمند فعال‌سازی",color=Color.White);Text(info.permission,color=Color.LightGray,fontSize=13.sp)}
    }}
    Text(info.note,color=Color(0xFFFFC266),fontSize=13.sp)
    Button(onClick={
      if(needsAdmin&&!isAdmin||needsDeviceLock&&!isDeviceSecure||needsNotification&&!notificationGranted)openSettingsOrGrant()
      else context.startActivity(Intent(context,SecurityToolsActivity::class.java))
    },modifier=Modifier.fillMaxWidth()){
      Text(if(needsAdmin&&!isAdmin)"فعال‌کردن مجوز مدیر دستگاه" else if(needsDeviceLock&&!isDeviceSecure)"تنظیم قفل صفحه گوشی" else if(needsNotification&&!notificationGranted)"فعال‌کردن اعلان‌ها" else info.action)
    }
    if(needsAdmin&&isAdmin)Text("مجوز مدیر دستگاه فعال است.",color=Color(0xFF73D99A))
    if(needsNotification&&notificationGranted)Text("اجازه اعلان‌ها فعال است.",color=Color(0xFF73D99A))
    if(needsDeviceLock&&isDeviceSecure)Text("قفل صفحه گوشی فعال است.",color=Color(0xFF73D99A))
    OutlinedButton(onClick={refreshed++},modifier=Modifier.fillMaxWidth()){Text("به‌روزرسانی وضعیت")}
   }
  }
 }
}
