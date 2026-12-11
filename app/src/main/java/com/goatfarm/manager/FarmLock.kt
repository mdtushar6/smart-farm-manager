package com.goatfarm.manager
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable fun FarmLock(content:@Composable ()->Unit){
 val context=LocalContext.current
 val prefs=remember{context.getSharedPreferences("farm_security",0)}
 val manager=remember{context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager}
 var unlocked by remember{mutableStateOf(!prefs.getBoolean("lock",false))}
 val auth=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){result->if(result.resultCode==Activity.RESULT_OK)unlocked=true}
 fun unlock(){if(android.os.Build.VERSION.SDK_INT>=30){android.hardware.biometrics.BiometricPrompt.Builder(context).setTitle("Smart Farm Manager").setAllowedAuthenticators(32783).build().authenticate(android.os.CancellationSignal(),context.mainExecutor,object:android.hardware.biometrics.BiometricPrompt.AuthenticationCallback(){override fun onAuthenticationSucceeded(result:android.hardware.biometrics.BiometricPrompt.AuthenticationResult){unlocked=true}})}else manager.createConfirmDeviceCredentialIntent("Smart Farm Manager","Unlock farm records")?.let{auth.launch(it)}}
 if(unlocked)content() else MaterialTheme{Column(Modifier.fillMaxSize().padding(24.dp),verticalArrangement=Arrangement.Center){Text("Smart Farm Manager");Text("খামারের তথ্য দেখতে ফোনের নিরাপত্তা যাচাই করুন।");Button(onClick={unlock()}){Text("আনলক")}}}
}
@Composable fun FarmLockSettings(){
 val context=LocalContext.current
 val prefs=remember{context.getSharedPreferences("farm_security",0)}
 val manager=remember{context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager}
 var enabled by remember{mutableStateOf(prefs.getBoolean("lock",false))}
 var requested by remember{mutableStateOf(false)}
 val auth=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){result->if(result.resultCode==Activity.RESULT_OK){enabled=requested;prefs.edit().putBoolean("lock",enabled).apply()}}
 Row{Text("ফোনের PIN / পাসওয়ার্ড লক",Modifier.weight(1f));Switch(checked=enabled,onCheckedChange={next->requested=next;manager.createConfirmDeviceCredentialIntent("Smart Farm Manager","Confirm security setting")?.let{auth.launch(it)}},enabled=manager.isDeviceSecure)}
 Text("ফোনে স্ক্রিন লক সেট করা থাকতে হবে। অ্যাপ পুনরায় চালু করলে লক কার্যকর হবে।")
}
