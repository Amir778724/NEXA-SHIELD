package com.nexa.shield
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class SecurityToolsActivity:FragmentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{SecurityToolsScreen()}}}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun SecurityToolsScreen(){
 val context=LocalContext.current;val scope=rememberCoroutineScope()
 var report by remember{mutableStateOf<List<AppRisk>>(emptyList())};var vaultItems by remember{mutableStateOf(EncryptedVault.items(context))}
 var status by remember{mutableStateOf("ابزارهای امنیتی آماده‌اند")};var usbResult by remember{mutableStateOf<UsbScanResult?>(null)}
 var network by remember{mutableStateOf<NetworkPosture?>(null)};var sensitivity by remember{mutableFloatStateOf(2f)}
 var motionAlert by remember{mutableStateOf(false)};var batteryText by remember{mutableStateOf("وضعیت باتری در حال دریافت…")}
 var unplugAlert by remember{mutableStateOf(false)};var restoreTarget by remember{mutableStateOf<File?>(null)}
 val dark=Color(0xFF07111F);val panel=Color(0xFF101F32);val blue=Color(0xFF18B7FF)
 val usbPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)scope.launch{status="در حال اسکن…";try{usbResult=withContext(Dispatchers.IO){UsbFileScanner.scan(context,uri)};status="اسکن فایل کامل شد"}catch(e:Exception){status="اسکن ناموفق: ${e.message}"}}}
 val importPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)scope.launch{try{withContext(Dispatchers.IO){EncryptedVault.save(context,uri)};vaultItems=EncryptedVault.items(context);status="فایل رمزگذاری شد؛ نسخه اصلی حذف نشد"}catch(e:Exception){status="خطای گاوصندوق: ${e.message}"}}}
 val exportPicker=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){uri->val item=restoreTarget;if(uri!=null&&item!=null)scope.launch{try{withContext(Dispatchers.IO){EncryptedVault.restore(context,item,uri)};status="فایل بازیابی شد"}catch(e:Exception){status="بازیابی ناموفق: ${e.message}"};restoreTarget=null}}
 val voicePicker=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){res->
  val words=res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
  if(words.contains("قفل شو",true)){if(!DeviceLock.lock(context)){status="ابتدا مجوز مدیر دستگاه را فعال کنید";DeviceLock.requestAdmin(context)}else status="فرمان صوتی اجرا شد"}else status="عبارت قفل شو تشخیص داده نشد"
 }
 DisposableEffect(context,sensitivity){
  val sm=context.getSystemService(Context.SENSOR_SERVICE) as SensorManager;val sensor=sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
  val listener=object:SensorEventListener{
   override fun onSensorChanged(e:SensorEvent){val m=kotlin.math.sqrt(e.values.sumOf{(it*it).toDouble()}).toFloat();val threshold=when(sensitivity.toInt()){1->16f;2->11f;else->7f};if(m>threshold&&!motionAlert){motionAlert=true;Toast.makeText(context,"NEXA: حرکت شدید تشخیص داده شد",Toast.LENGTH_SHORT).show()}}
   override fun onAccuracyChanged(s:Sensor?,a:Int){}
  };if(sensor!=null)sm.registerListener(listener,sensor,SensorManager.SENSOR_DELAY_NORMAL);onDispose{sm.unregisterListener(listener)}
 }
 DisposableEffect(context){
  val receiver=object:android.content.BroadcastReceiver(){override fun onReceive(c:Context?,i:Intent?){when(i?.action){
   Intent.ACTION_POWER_DISCONNECTED->{unplugAlert=true;Toast.makeText(context,"NEXA: شارژر جدا شد",Toast.LENGTH_LONG).show()}
   Intent.ACTION_BATTERY_CHANGED->{val level=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);val scale=i.getIntExtra(BatteryManager.EXTRA_SCALE,100).coerceAtLeast(1);val pct=level*100/scale;val plugged=i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0;batteryText="باتری: $pct٪ • "+if(plugged)"در حال شارژ" else "شارژ نمی‌شود";if(pct>=99&&plugged)Toast.makeText(context,"NEXA: شارژ به ۹۹٪ رسید؛ در صورت نیاز شارژر را جدا کنید",Toast.LENGTH_LONG).show()}
  }}}
  val filter=android.content.IntentFilter().apply{addAction(Intent.ACTION_POWER_DISCONNECTED);addAction(Intent.ACTION_BATTERY_CHANGED)}
  if(android.os.Build.VERSION.SDK_INT>=33)context.registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED)else @Suppress("DEPRECATION") context.registerReceiver(receiver,filter)
  onDispose{try{context.unregisterReceiver(receiver)}catch(_:Exception){}}
 }
 MaterialTheme(colorScheme=darkColorScheme(primary=blue,background=dark,surface=panel)){
  Scaffold(containerColor=dark,topBar={TopAppBar(title={Text("NEXA SHIELD • محافظت",color=Color.White)},navigationIcon={TextButton(onClick={(context as? ComponentActivity)?.finish()}){Text("بازگشت")}})}){pad->
   LazyColumn(Modifier.fillMaxSize().padding(pad).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
    item{
     Text("USB GUARD",color=Color.White,style=MaterialTheme.typography.titleLarge)
     Text("فایل USB یا مسیر دلخواه را انتخاب کن تا هش، نوع فایل و نشانه‌های مشکوک بررسی شود. این بررسی آنتی‌ویروس کامل یا تضمین پاک‌بودن نیست.",color=Color.LightGray)
     Button(onClick={usbPicker.launch(arrayOf("*/*"))},modifier=Modifier.fillMaxWidth()){Text("انتخاب و اسکن فایل")}
     usbResult?.let{r->Text("فایل: ${r.name} • ${r.size} بایت",color=Color.White);Text("SHA-256: ${r.sha256}",color=Color.Gray);Text(if(r.safe)"نشانه شناخته‌شده‌ای پیدا نشد" else "هشدارهای بررسی:",color=if(r.safe)Color(0xFF73D99A)else Color(0xFFFFB45C));r.findings.forEach{Text("• $it",color=Color(0xFFFFB45C))}}
    }
    item{
     Text("DATA GUARD / SPY DETECTOR",color=Color.White,style=MaterialTheme.typography.titleLarge)
     Text("بررسی مجوزهای حساس اعطاشده در برنامه‌های قابل مشاهده.",color=Color.LightGray)
     Button(onClick={scope.launch{status="در حال ممیزی…";report=withContext(Dispatchers.IO){SecurityAuditEngine.scanLaunchableApps(context)};status="گزارش آماده: ${report.size} برنامه بررسی شد"}},modifier=Modifier.fillMaxWidth()){Text("اجرای ممیزی مجوزها")}
    }
    items(report){app->Card(colors=CardDefaults.cardColors(containerColor=panel)){Column(Modifier.fillMaxWidth().padding(12.dp)){Text(app.name,color=Color.White);Text(app.packageName,color=Color.Gray,fontSize=11.sp);Text(if(app.grantedSensitivePermissions.isEmpty())"مجوز حساس شناخته‌شده‌ای در فهرست نیست" else "مجوزهای حساس: "+app.grantedSensitivePermissions.joinToString(),color=if(app.grantedSensitivePermissions.isEmpty())Color.LightGray else Color(0xFFFFC266))}}}
    item{
     Text("SECRET VAULT",color=Color.White,style=MaterialTheme.typography.titleLarge)
     Text("رمزگذاری AES-GCM با کلید Android Keystore؛ فایل اصلی حذف نمی‌شود.",color=Color.LightGray)
     Button(onClick={VaultBiometricGate.authenticate(context as FragmentActivity){importPicker.launch(arrayOf("*/*"))}},modifier=Modifier.fillMaxWidth()){Text("افزودن فایل امن")}
    }
    items(vaultItems){item->Card(colors=CardDefaults.cardColors(containerColor=panel)){Row(Modifier.fillMaxWidth().padding(10.dp),horizontalArrangement=Arrangement.SpaceBetween){Text("فایل امن • ${item.length()/1024} KB",color=Color.White);TextButton(onClick={VaultBiometricGate.authenticate(context as FragmentActivity){restoreTarget=item;exportPicker.launch("NEXA-restored-file")}}){Text("بازیابی")}}}}
    item{
     Text("NETWORK GUARD",color=Color.White,style=MaterialTheme.typography.titleLarge)
     Button(onClick={network=NetworkGuard.inspect(context)},modifier=Modifier.fillMaxWidth()){Text("بررسی اتصال شبکه")}
     network?.let{n->Text("شبکه: ${n.transport} • ${if(n.connected)"متصل" else "قطع"}",color=Color.White);Text("اینترنت تأییدشده: ${n.internetValidated} • VPN فعال: ${n.vpnActive} • شبکه حجیم: ${n.metered}",color=Color.LightGray);Text("DNS: ${n.dnsServers}",color=Color.LightGray);Text("Private DNS: ${n.privateDns} • Proxy: ${n.proxy}",color=Color.LightGray);Text("این ابزار وضعیت شبکه را گزارش می‌کند؛ فایروال نیست.",color=Color(0xFFFFC266))}
    }
    item{
     Text("ANTI-THEFT / MOTION GUARD",color=Color.White,style=MaterialTheme.typography.titleLarge)
     Text("حسگر حرکت و جداشدن شارژر هنگام بازبودن این صفحه پایش می‌شود؛ ممکن است هشدار اشتباه ایجاد شود.",color=Color.LightGray)
     Text("حساسیت: ${when(sensitivity.toInt()){1->"کم";2->"متوسط";else->"زیاد"}}",color=Color.White);Slider(value=sensitivity,onValueChange={sensitivity=it},valueRange=1f..3f,steps=1)
     Text(if(motionAlert)"هشدار حرکت ثبت شد"else"در انتظار حرکت شدید…",color=Color.LightGray);TextButton(onClick={motionAlert=false}){Text("پاک‌کردن هشدار حرکت")}
     Button(onClick={val i=Intent(context,AntiTheftService::class.java).putExtra(AntiTheftService.EXTRA_SENSITIVITY,sensitivity.toInt());androidx.core.content.ContextCompat.startForegroundService(context,i)},modifier=Modifier.fillMaxWidth()){Text("فعال‌سازی پایش ضدسرقت در پس‌زمینه")}
     OutlinedButton(onClick={context.stopService(Intent(context,AntiTheftService::class.java))},modifier=Modifier.fillMaxWidth()){Text("توقف پایش پس‌زمینه")}
     Text(if(unplugAlert)"شارژر جدا شده است"else"پایش جداشدن شارژر فعال است",color=Color.LightGray);TextButton(onClick={unplugAlert=false}){Text("پاک‌کردن هشدار شارژر")}
    }
    item{
     Text("VOICE LOCK / PANIC MODE",color=Color.White,style=MaterialTheme.typography.titleLarge)
     Text("فرمان صوتی فقط با شروع دستی اجرا می‌شود و همیشه‌شنوا نیست. برای قفل فوری باید مجوز مدیر دستگاه را فعال کنی.",color=Color.LightGray)
     Button(onClick={DeviceLock.requestAdmin(context)},modifier=Modifier.fillMaxWidth()){Text(if(DeviceLock.isAdminEnabled(context))"مدیر دستگاه فعال است"else"فعال‌سازی مجوز قفل دستگاه")}
     Button(onClick={val i=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);putExtra(RecognizerIntent.EXTRA_LANGUAGE,"fa-IR");putExtra(RecognizerIntent.EXTRA_PROMPT,"عبارت قفل شو را بگو")};try{voicePicker.launch(i)}catch(_:Exception){status="تشخیص گفتار در دسترس نیست"}},modifier=Modifier.fillMaxWidth()){Text("شنیدن فرمان «قفل شو»")}
     Button(onClick={if(!DeviceLock.lock(context)){status="ابتدا مجوز مدیر دستگاه را فعال کن";DeviceLock.requestAdmin(context)}},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF9D2946))){Text("PANIC • قفل فوری صفحه")}
    }
    item{
     Text("SMART CHARGE 99%",color=Color.White,style=MaterialTheme.typography.titleLarge);Text(batteryText,color=Color.LightGray)
     Text("در ۹۹٪ هشدار می‌دهد؛ برنامه عادی نمی‌تواند جریان شارژ سخت‌افزاری را قطع کند.",color=Color(0xFFFFC266))
    }
    item{Text(status,color=blue)}
   }
  }
 }
}

object VaultBiometricGate {
 fun authenticate(activity:FragmentActivity,onSuccess:()->Unit) {
  val authenticators=BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
  if(BiometricManager.from(activity).canAuthenticate(authenticators)!=BiometricManager.BIOMETRIC_SUCCESS){
   Toast.makeText(activity,"برای استفاده از گاوصندوق، قفل صفحه یا اثرانگشت گوشی را فعال کن.",Toast.LENGTH_LONG).show();return
  }
  val prompt=BiometricPrompt(activity,ContextCompat.getMainExecutor(activity),object:BiometricPrompt.AuthenticationCallback(){
   override fun onAuthenticationSucceeded(result:BiometricPrompt.AuthenticationResult){onSuccess()}
   override fun onAuthenticationError(code:Int,message:CharSequence){Toast.makeText(activity,message,Toast.LENGTH_SHORT).show()}
  })
  val info=BiometricPrompt.PromptInfo.Builder().setTitle("NEXA SHIELD • گاوصندوق").setSubtitle("برای دسترسی به فایل‌های رمزگذاری‌شده هویتت را تأیید کن").setAllowedAuthenticators(authenticators).build()
  prompt.authenticate(info)
 }
}
