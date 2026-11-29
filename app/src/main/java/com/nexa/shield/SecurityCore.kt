package com.nexa.shield

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.content.pm.PackageManager
import android.content.Intent
import android.content.pm.PackageInfo
import android.os.Build
import java.io.*
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class AppRisk(val name: String, val packageName: String, val grantedSensitivePermissions: List<String>)

object SecurityAuditEngine {
    fun scanLaunchableApps(context: Context): List<AppRisk> {
        val pm = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(launcher, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcher, PackageManager.MATCH_ALL)
        }
        return apps.mapNotNull { info ->
            val packageName = info.activityInfo?.packageName ?: return@mapNotNull null
            try {
                val pkg = if (Build.VERSION.SDK_INT >= 33) {
                    pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
                }
                val requested = pkg.requestedPermissions ?: emptyArray()
                val flags = pkg.requestedPermissionsFlags ?: intArrayOf()
                val granted = requested.indices.filter { index ->
                    index < flags.size && (flags[index] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0 &&
                        (requested[index].contains("CAMERA") || requested[index].contains("RECORD_AUDIO") ||
                         requested[index].contains("ACCESS_FINE_LOCATION") || requested[index].contains("READ_CONTACTS") ||
                         requested[index].contains("READ_CALL_LOG") || requested[index].contains("SEND_SMS"))
                }.map { requested[it].substringAfterLast('.') }
                AppRisk(pm.getApplicationLabel(info.activityInfo.applicationInfo).toString(), packageName, granted)
            } catch (_: Exception) { null }
        }.distinctBy { it.packageName }.sortedByDescending { it.grantedSensitivePermissions.size }
    }
}

object EncryptedVault {
    private const val KEY_ALIAS = "nexa_shield_vault_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }

    fun save(context: Context, source: Uri): File {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val target = File(File(context.filesDir, "vault").apply { mkdirs() }, "${UUID.randomUUID()}.nxv")
        context.contentResolver.openInputStream(source).use { input ->
            requireNotNull(input) { "Cannot read selected file" }
            FileOutputStream(target).use { raw ->
                raw.write(cipher.iv)
                CipherOutputStream(raw, cipher).use { encrypted -> input.copyTo(encrypted) }
            }
        }
        return target
    }

    fun restore(context: Context, encryptedFile: File, destination: Uri) {
        FileInputStream(encryptedFile).use { raw ->
            val iv = ByteArray(12)
            require(raw.read(iv) == iv.size) { "Invalid vault item" }
            val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            }
            context.contentResolver.openOutputStream(destination).use { output ->
                requireNotNull(output) { "Cannot write destination" }
                CipherInputStream(raw, cipher).use { decrypted -> decrypted.copyTo(output) }
            }
        }
    }

    fun items(context: Context): List<File> =
        File(context.filesDir, "vault").listFiles()?.filter { it.isFile && it.extension == "nxv" }?.sortedByDescending { it.lastModified() } ?: emptyList()
}
