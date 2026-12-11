package com.goatfarm.manager
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

internal class AiKeys(context:Context){
 private val prefs=context.getSharedPreferences("ai_keys",Context.MODE_PRIVATE)
 private fun key():SecretKey{
 val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
 return (store.getKey("farm_ai_v1",null) as? SecretKey) ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{init(KeyGenParameterSpec.Builder("farm_ai_v1",KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())}.generateKey()
 }
 fun save(provider:String,value:String){
 val cipher=Cipher.getInstance("AES/GCM/NoPadding")
 cipher.init(Cipher.ENCRYPT_MODE,key())
 val bytes=cipher.iv+cipher.doFinal(value.toByteArray(Charsets.UTF_8))
 check(prefs.edit().putString(provider,Base64.encodeToString(bytes,Base64.NO_WRAP)).commit())
 }
 fun read(provider:String):String?{
 val bytes=Base64.decode(prefs.getString(provider,null)?:return null,Base64.NO_WRAP)
 val cipher=Cipher.getInstance("AES/GCM/NoPadding")
 cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,bytes.copyOfRange(0,12)))
 return String(cipher.doFinal(bytes.copyOfRange(12,bytes.size)),Charsets.UTF_8)
 }
 fun remove(provider:String){check(prefs.edit().remove(provider).commit())}
}
@Composable fun AiSettings(){
 val context=LocalContext.current
 val keys=remember{AiKeys(context)}
 Text("AI Configuration",style=MaterialTheme.typography.titleLarge)
 Text("API key ফোনে এনক্রিপ্ট করে রাখা হবে।")
 listOf("Gemini","Grok").forEach{provider->
 var input by remember{mutableStateOf("")}
 var saved by remember{mutableStateOf(runCatching{!keys.read(provider).isNullOrBlank()}.getOrDefault(false))}
 var status by remember{mutableStateOf("")}
 OutlinedTextField(value=input,onValueChange={input=it},label={Text(provider+" API key")},visualTransformation=PasswordVisualTransformation(),singleLine=true,modifier=Modifier.fillMaxWidth())
 Text(if(saved)"Key সংরক্ষিত" else "Key দেওয়া হয়নি")
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
 Button(enabled=input.isNotBlank(),onClick={runCatching{keys.save(provider,input.trim())}.onSuccess{saved=true;input="";status="সংরক্ষিত"}.onFailure{status="সংরক্ষণ ব্যর্থ"}}){Text("সংরক্ষণ")}
 OutlinedButton(onClick={runCatching{keys.remove(provider)}.onSuccess{saved=false;input="";status="মুছে ফেলা হয়েছে"}.onFailure{status="মুছতে ব্যর্থ"}}){Text("মুছুন")}
 }
 Text(status)
 }
 Text("API ব্যবহার সংশ্লিষ্ট সেবার মূল্য ও সীমার ওপর নির্ভরশীল।")
}
