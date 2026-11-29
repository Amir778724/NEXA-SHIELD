package com.nexa.shield

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.os.Build
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.*
import java.util.concurrent.TimeUnit

private val Navy = Color(0xFF07111F)
private val Panel = Color(0xFF101F32)
private val Blue = Color(0xFF18B7FF)
private val Muted = Color(0xFF91A8C0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DailyScanScheduler.schedule(this)
        setContent { NexaApp() }
    }
}

@Composable
fun NexaApp() {
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) { if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
    var english by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf("home") }
    var message by remember { mutableStateOf("آماده بررسی امنیتی دستگاه") }
    val features = listOf(
        Triple("USB GUARD", "اسکن فایل‌های انتخاب‌شده از USB", Icons.Default.Usb),
        Triple("DATA GUARD", "بررسی مجوزها و ریسک حریم خصوصی", Icons.Default.Security),
        Triple("ANTI-THEFT", "هشدارهای ضدسرقت", Icons.Default.LocationOn),
        Triple("SPY DETECTOR", "بررسی دسترسی دوربین و میکروفون", Icons.Default.Visibility),
        Triple("SECRET VAULT", "فضای خصوصی فایل‌ها", Icons.Default.Lock),
        Triple("NETWORK GUARD", "بررسی امنیت شبکه", Icons.Default.Wifi),
        Triple("PANIC MODE", "حالت اضطراری", Icons.Default.Warning),
        Triple("SECURITY AUDIT", "ممیزی مجوز برنامه‌ها", Icons.Default.Assessment),
        Triple("VOICE LOCK", "عبارت فرمان: قفل شو", Icons.Default.Mic),
        Triple("MOTION GUARD", "هشدار حرکت غیرعادی", Icons.Default.Vibration),
        Triple("SMART CHARGE", "تنظیم محافظت شارژ باتری", Icons.Default.BatteryChargingFull),
        Triple("DAILY AUTO SCAN", "یادآوری بررسی روزانه", Icons.Default.Schedule)
    )
    MaterialTheme(colorScheme = darkColorScheme(primary = Blue, background = Navy, surface = Panel)) {
        Scaffold(containerColor = Navy, bottomBar = {
            NavigationBar(containerColor = Panel) {
                NavigationBarItem(selected == "home", { selected = "home" }, icon = { Icon(Icons.Default.Shield, null) }, label = { Text(if (english) "Home" else "خانه") })
                NavigationBarItem(selected == "audit", { selected = "audit" }, icon = { Icon(Icons.Default.Assessment, null) }, label = { Text(if (english) "Audit" else "بررسی") })
                NavigationBarItem(selected == "settings", { selected = "settings" }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text(if (english) "Settings" else "تنظیمات") })
            }
        }) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(18.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("NEXA", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                        Text("SHIELD  •  DEVICE SECURITY", color = Blue, fontSize = 10.sp, letterSpacing = 2.sp)
                    }
                    TextButton(onClick = { english = !english }) { Text(if (english) "فارسی" else "EN", color = Blue) }
                }
                Spacer(Modifier.height(18.dp))
                when (selected) {
                    "settings" -> {
                        Text(if (english) "Settings" else "تنظیمات", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(if (english) "Daily scan is scheduled around 06:00. Android may defer background work. Charge cutoff depends on manufacturer support." else "اسکن روزانه برای حدود ساعت ۰۶:۰۰ برنامه‌ریزی می‌شود؛ اندروید ممکن است اجرای پس‌زمینه را عقب بیندازد. توقف شارژ روی ۹۹٪ به پشتیبانی سازنده گوشی وابسته است.", color = Muted)
                    }
                    "audit" -> {
                        Text(if (english) "Security audit" else "بررسی امنیتی", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(if (english) "Open Settings → Privacy → Permission manager to review app access. Ordinary apps cannot inspect all private activity of other apps." else "برای بررسی دسترسی برنامه‌ها: تنظیمات ← حریم خصوصی ← مدیر مجوزها. برنامه‌های عادی نمی‌توانند تمام فعالیت‌های خصوصی سایر برنامه‌ها را ببینند.", color = Muted)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { message = if (english) "Review Android permission manager." else "مدیر مجوزهای اندروید را بررسی کنید." }) { Text(if (english) "Review permissions" else "راهنمای بررسی مجوزها") }
                    }
                    else -> {
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp)) {
                            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Shield, null, tint = Blue, modifier = Modifier.size(58.dp))
                                Text(if (english) "PROTECTION CENTER" else "مرکز محافظت", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text(if (english) "Ready to check" else "آماده بررسی", color = Blue)
                                Text(message, color = Muted, fontSize = 12.sp)
                                Button(onClick = { selected = "audit" }) { Text(if (english) "START SECURITY AUDIT" else "شروع بررسی امنیتی") }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(if (english) "SECURITY TOOLS" else "ابزارهای امنیتی", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Spacer(Modifier.height(8.dp))
                        LazyVerticalGrid(columns = GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(features) { item ->
                                Card(onClick = {
                                    message = item.second; context.startActivity(Intent(context, PermissionDetailActivity::class.java).putExtra("feature", item.first))
                                }, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                                    Column(Modifier.fillMaxWidth().height(116.dp).padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                        Icon(item.third, null, tint = Blue, modifier = Modifier.size(25.dp))
                                        Column {
                                            Text(item.first, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                            Text(item.second, color = Muted, fontSize = 9.sp, lineHeight = 12.sp, maxLines = 2)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

object DailyScanScheduler {
    fun schedule(context: android.content.Context) {
        val now = java.util.Calendar.getInstance()
        val next = (now.clone() as java.util.Calendar).apply {
            set(java.util.Calendar.HOUR_OF_DAY, 6); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0)
            if (timeInMillis <= now.timeInMillis) add(java.util.Calendar.DAY_OF_YEAR, 1)
        }
        val delay = next.timeInMillis - now.timeInMillis
        val request = PeriodicWorkRequestBuilder<PermissionAuditWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("nexa_daily_security_audit", ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
