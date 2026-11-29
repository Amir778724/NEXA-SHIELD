package com.nexa.shield
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.provider.OpenableColumns
import java.security.MessageDigest

data class UsbScanResult(val name:String,val size:Long,val sha256:String,val findings:List<String>){val safe:Boolean get()=findings.isEmpty()}
object UsbFileScanner {
 fun scan(context:Context,uri:Uri):UsbScanResult {
  val name=context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0)?:"selected-file" else "selected-file"}?:"selected-file"
  val size=context.contentResolver.query(uri,arrayOf(OpenableColumns.SIZE),null,null,null)?.use{if(it.moveToFirst())it.getLong(0) else -1L}?:-1L
  val digest=MessageDigest.getInstance("SHA-256");val prefix=ByteArray(16);var prefixCount=0;val markers=mutableSetOf<String>()
  context.contentResolver.openInputStream(uri).use{stream->
   requireNotNull(stream){"Cannot open file"};val buffer=ByteArray(64*1024);var read:Int;var total=0L
   while(stream.read(buffer).also{read=it}!=-1){
    digest.update(buffer,0,read)
    if(prefixCount<prefix.size){val n=minOf(read,prefix.size-prefixCount);System.arraycopy(buffer,0,prefix,prefixCount,n);prefixCount+=n}
    val sample=String(buffer,0,read,Charsets.ISO_8859_1)
    listOf("powershell -enc","cmd.exe /c","/system/bin/sh","chmod 777").forEach{if(sample.contains(it,true))markers.add(it)}
    total+=read;require(total<=150L*1024*1024){"File exceeds 150 MB scan limit"}
   }
  }
  val ext=name.substringAfterLast('.', "").lowercase();val findings=mutableListOf<String>()
  if(ext in setOf("exe","bat","cmd","scr","ps1","sh","dex","jar"))findings+="Executable or script file type ($ext)"
  if(prefixCount>=2&&prefix[0]==0x4D.toByte()&&prefix[1]==0x5A.toByte())findings+="Windows executable signature (MZ)"
  if(prefixCount>=4&&prefix[0]==0x7F.toByte()&&prefix[1]==0x45.toByte()&&prefix[2]==0x4C.toByte()&&prefix[3]==0x46.toByte())findings+="Linux executable signature (ELF)"
  if(markers.isNotEmpty())findings+="Potentially risky command indicators: "+markers.joinToString()
  if(ext=="apk")findings+="APK package: inspect its source and requested permissions before installing"
  return UsbScanResult(name,size,digest.digest().joinToString(""){"%02x".format(it)},findings.distinct())
 }
}
data class NetworkPosture(val connected:Boolean,val internetValidated:Boolean,val vpnActive:Boolean,val metered:Boolean,val transport:String,val dnsServers:String,val privateDns:String,val proxy:String)
object NetworkGuard {
 fun inspect(context:Context):NetworkPosture{
  val cm=context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
  val net=cm.activeNetwork?:return NetworkPosture(false,false,false,true,"No network","—","Unknown","—")
  val c=cm.getNetworkCapabilities(net)?:return NetworkPosture(false,false,false,true,"Unknown","—","Unknown","—")
  val t=when{c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)->"Wi-Fi";c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)->"Mobile data";c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)->"Ethernet";else->"Other"}
  val lp=cm.getLinkProperties(net)
  val dns=lp?.dnsServers?.joinToString { it.hostAddress ?: "?" } ?: "Unavailable"
  val privateDns=if(android.os.Build.VERSION.SDK_INT>=28 && lp!=null) if(lp.isPrivateDnsActive) "Active" else "Inactive" else "Unsupported"
  val proxy=lp?.httpProxy?.let { it.host + ":" + it.port } ?: "None detected"
  return NetworkPosture(true,c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),c.hasTransport(NetworkCapabilities.TRANSPORT_VPN),!c.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),t,dns,privateDns,proxy)
 }
}
object DeviceLock {
 fun isAdminEnabled(context:Context)= (context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager).isAdminActive(ComponentName(context,NexaAdminReceiver::class.java))
 fun requestAdmin(context:Context){val c=ComponentName(context,NexaAdminReceiver::class.java);context.startActivity(Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply{putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN,c);putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,"اجازه لازم برای قفل فوری صفحه در حالت اضطراری.");addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)})}
 fun lock(context:Context):Boolean{val d=context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager;if(!d.isAdminActive(ComponentName(context,NexaAdminReceiver::class.java)))return false;d.lockNow();return true}
}
