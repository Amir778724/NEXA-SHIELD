package com.nexa.shield

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class SecurityToolsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SecurityToolsScreen() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SecurityToolsScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var report by remember { mutableStateOf<List<AppRisk>>(emptyList()) }
    var vaultItems by remember { mutableStateOf(EncryptedVault.items(context)) }
    var status by remember { mutableStateOf("ابزارهای اجرایی امنیتی آماده‌اند") }
    val dark = Color(0xFF07111F)
    val panel = Color(0xFF101F32)
    val blue = Color(0xFF18B7FF)

    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            status = "در حال رمزگذاری فایل…"
            try {
                val saved = withContext(Dispatchers.IO) { EncryptedVault.save(context, uri) }
                vaultItems = EncryptedVault.items(context)
                status = "فایل با رمزگذاری AES-GCM ذخیره شد: ${saved.name}"
            } catch (e: Exception) { status = "خطا در ذخیره امن: ${e.message}" }
        }
    }
    var restoreTarget by remember { mutableStateOf<File?>(null) }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val item = restoreTarget
        if (uri != null && item != null) scope.launch {
            status = "در حال بازیابی و رمزگشایی…"
            try {
                withContext(Dispatchers.IO) { EncryptedVault.restore(context, item, uri) }
                status = "بازیابی فایل انجام شد"
            } catch (e: Exception) { status = "رمزگشایی ناموفق بود: ${e.message}" }
            restoreTarget = null
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = blue, background = dark, surface = panel)) {
        Scaffold(containerColor = dark, topBar = {
            TopAppBar(title = { Text("NEXA SHIELD • Security Tools", color = Color.White) },
                navigationIcon = { TextButton(onClick = { (context as? ComponentActivity)?.finish() }) { Text("بازگشت") } })
        }) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text("ممیزی امنیتی واقعی", color = Color.White, style = MaterialTheme.typography.titleLarge)
                    Text("فقط برنامه‌های قابل مشاهده در فهرست اجرا بررسی می‌شوند؛ اندروید دسترسی کامل به داده‌های خصوصی همه برنامه‌ها را نمی‌دهد.", color = Color.LightGray)
                    Button(onClick = {
                        scope.launch {
                            status = "در حال بررسی مجوزها…"
                            report = withContext(Dispatchers.IO) { SecurityAuditEngine.scanLaunchableApps(context) }
                            status = "بررسی تمام شد؛ ${report.size} برنامه قابل مشاهده بررسی شد."
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("اجرای ممیزی مجوزها") }
                }
                items(report) { app ->
                    Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(app.name, color = Color.White)
                            Text(app.packageName, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                            Text(if (app.grantedSensitivePermissions.isEmpty()) "مجوز حساس ثبت‌شده‌ای در فهرست درخواست‌ها ندارد" else "مجوزهای حساس اعطا‌شده: " + app.grantedSensitivePermissions.joinToString(), color = if (app.grantedSensitivePermissions.isEmpty()) Color.LightGray else Color(0xFFFFC266))
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(8.dp))
                    Text("گاوصندوق رمزگذاری‌شده", color = Color.White, style = MaterialTheme.typography.titleLarge)
                    Text("فایل انتخابی شما با AES-256-GCM و کلید نگهداری‌شده در Android Keystore رمزگذاری می‌شود. فایل اصلی حذف نمی‌شود.", color = Color.LightGray)
                    Button(onClick = { importPicker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) { Text("افزودن فایل به گاوصندوق") }
                }
                items(vaultItems) { item ->
                    Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("فایل رمزگذاری‌شده", color = Color.White)
                                Text("${item.length() / 1024} KB", color = Color.Gray)
                            }
                            TextButton(onClick = {
                                restoreTarget = item
                                exportPicker.launch("NEXA-restored-file")
                            }) { Text("بازیابی") }
                        }
                    }
                }
                item { Text(status, color = blue) }
            }
        }
    }
}
