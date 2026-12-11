package com.goatfarm.manager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
@Composable fun FarmCloudSettings(){
 val context=androidx.compose.ui.platform.LocalContext.current
 val scope=rememberCoroutineScope()
 var email by remember { mutableStateOf("") }
 var password by remember { mutableStateOf("") }
 val key = "AIzaSyBxykNvF_b-6-CVi-nIKh4iqWosDzFQ5BU"
 var token by remember { mutableStateOf("") }
 var uid by remember { mutableStateOf("") }
 var farmId by remember { mutableStateOf("") }
 var confirmRestore by remember { mutableStateOf(false) }
 var memberUid by remember { mutableStateOf("") }
 var status by remember { mutableStateOf("") }
 var busy by remember { mutableStateOf(false) }
 Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
 Text("ক্লাউড অ্যাকাউন্ট",style=MaterialTheme.typography.titleLarge)
 if(uid.isBlank()){
 OutlinedTextField(email,{email=it},label={Text("ইমেইল")},singleLine=true)
 OutlinedTextField(password,{password=it},label={Text("পাসওয়ার্ড")},visualTransformation=PasswordVisualTransformation(),singleLine=true)
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
 listOf(false,true).forEach{register->
 Button(enabled=!busy && email.isNotBlank() && password.length>=6 && key.isNotBlank(),onClick={
 busy=true
 scope.launch{
 try{
 val result=withContext(Dispatchers.IO){FarmCloud("smart-farm-manager-f5cea",key.trim()).login(email.trim(),password,register)}
 token=result.getString("idToken");uid=result.getString("localId");password="";status="অ্যাকাউন্ট সংযুক্ত হয়েছে"
 }catch(e:Exception){status="সংযোগ ব্যর্থ: "+(e.message?:"")}
 finally{busy=false}
 }
 }){Text(if(register)"নিবন্ধন" else "লগইন")}
 }
 }
 }else{
 Text(email)
 Text("UID: "+uid)
 OutlinedTextField(farmId,{farmId=it},label={Text("খামার ID (নিজের হলে খালি রাখুন)")},singleLine=true)
 Button(enabled=!busy,onClick={busy=true;scope.launch{try{withContext(Dispatchers.IO){FarmCloud("smart-farm-manager-f5cea",key).uploadRecords(farmId.ifBlank{uid}.trim(),org.json.JSONArray(FarmVault.read(context)),token)};status="ক্লাউড আপলোড সম্পন্ন"}catch(e:Exception){status="আপলোড ব্যর্থ: "+e.message}finally{busy=false}}}){Text("ক্লাউডে আপলোড")}
 Button(enabled=!busy,onClick={busy=true;scope.launch{try{val data=withContext(Dispatchers.IO){FarmCloud("smart-farm-manager-f5cea",key).downloadRecords(farmId.ifBlank{uid}.trim(),token)};withContext(Dispatchers.IO){check(context.getSharedPreferences("farm_records",0).edit().putString("cloud_download",FarmVault.encrypt(data.toString())).commit())};status="ক্লাউড থেকে "+data.length()+" টি রেকর্ড আলাদা ব্যাকআপে সংরক্ষিত"}catch(e:Exception){status="ডাউনলোড ব্যর্থ: "+e.message}finally{busy=false}}}){Text("ক্লাউড ব্যাকআপ ডাউনলোড")}
 Button(enabled=!busy,onClick={busy=true;scope.launch{try{withContext(Dispatchers.IO){FarmCloud("smart-farm-manager-f5cea",key).createFarm(uid,uid,token)};status="অনলাইন খামার তৈরি হয়েছে"}catch(e:Exception){status="খামার তৈরি ব্যর্থ: "+e.message}finally{busy=false}}}){Text("অনলাইন খামার তৈরি")}
 OutlinedTextField(memberUid,{memberUid=it},label={Text("কর্মীর অ্যাকাউন্ট UID")},singleLine=true)
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
 listOf("manager" to "ম্যানেজার","employee" to "কর্মচারী").forEach{(role,label)->
 Button(enabled=!busy && memberUid.isNotBlank(),onClick={busy=true;scope.launch{try{withContext(Dispatchers.IO){FarmCloud("smart-farm-manager-f5cea",key).grantRole(uid,memberUid.trim(),role,token)};status="অনুমতি দেওয়া হয়েছে"}catch(e:Exception){status="অনুমতি ব্যর্থ: "+e.message}finally{busy=false}}}){Text(label)}
 }
 }
 Button(enabled=!busy,onClick={token="";uid="";password="";status=""}){Text("লগআউট")}
 }
 if(uid.isNotBlank()){
 OutlinedButton(enabled=!busy,onClick={confirmRestore=true}){Text("ক্লাউড ব্যাকআপ পুনরুদ্ধার")}
 }
 if(confirmRestore)AlertDialog(onDismissRequest={confirmRestore=false},title={Text("ব্যাকআপ পুনরুদ্ধার")},text={Text("বর্তমান তথ্যের আলাদা ব্যাকআপ রেখে ডাউনলোড করা তথ্য বসানো হবে।")},dismissButton={TextButton(onClick={confirmRestore=false}){Text("বাতিল")}},confirmButton={TextButton(onClick={
 confirmRestore=false;busy=true
 scope.launch{try{withContext(Dispatchers.IO){
 val prefs=context.getSharedPreferences("farm_records",0)
 val raw=prefs.getString("cloud_download",null)?:error("আগে ক্লাউড ব্যাকআপ ডাউনলোড করুন")
 val data=org.json.JSONArray(FarmVault.decrypt(raw))
 val previous=FarmVault.read(context)
 check(prefs.edit().putString("previous_backup",FarmVault.encrypt(previous)).putString("records",FarmVault.encrypt(data.toString())).commit())
 };status="পুনরুদ্ধার সম্পন্ন। খামারের তথ্য দেখতে হোমে যান।"}catch(e:Exception){status="পুনরুদ্ধার ব্যর্থ: "+e.message}finally{busy=false}}
 }){Text("পুনরুদ্ধার")}})
 if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
 Text(status)
 }
}
