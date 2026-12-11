package com.goatfarm.manager
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val modules = linkedMapOf(
 "পশু" to listOf("নাম","প্রজাতি","জন্ম তারিখ","ওজন","পরিচিতি"),
 "চিকিৎসা" to listOf("পশুর আইডি","রোগ","লক্ষণ","ওষুধ","ডোজ (চিকিৎসকের নির্দেশ)","শুরুর তারিখ","সুস্থ হওয়ার তারিখ","সুস্থ হতে দিন","চিকিৎসক"),
 "খাদ্য" to listOf("পশুর আইডি","খাদ্য","পরিমাণ","একক","তারিখ","খরচ"),
 "প্রজনন" to listOf("পশুর আইডি","প্রজননের তারিখ","সম্ভাব্য প্রসব","ফলাফল"),
 "আয়" to listOf("বিবরণ","টাকা","তারিখ"),
 "ব্যয়" to listOf("বিবরণ","টাকা","তারিখ"),
 "কাজ" to listOf("কাজের নাম","দায়িত্ব","তারিখ","অবস্থা")
)
@Composable fun FarmRecords(){
 val context=LocalContext.current
 val prefs=remember{context.getSharedPreferences("farm_records",0)}
 var data by remember{mutableStateOf(prefs.getString("records","[]") ?: "[]")}
 var section by remember{mutableStateOf("পশু")}
 var editing by remember{mutableStateOf<JSONObject?>(null)}
 var deleting by remember{mutableStateOf<JSONObject?>(null)}
 var show by remember{mutableStateOf(false)}
 val records=remember(data){val a=JSONArray(data); (0 until a.length()).map{a.getJSONObject(it)}}
 fun save(rows:List<JSONObject>){val a=JSONArray();rows.forEach{a.put(it)};data=a.toString();prefs.edit().putString("records",data).apply()}
 fun share(value:String){context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,value)},"শেয়ার করুন"))}
 val income=records.filter{it.optString("type")=="আয়"}.sumOf{it.optString("টাকা").toDoubleOrNull()?:0.0}
 val expense=records.filter{it.optString("type")=="ব্যয়"}.sumOf{it.optString("টাকা").toDoubleOrNull()?:0.0}
 LazyColumn(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
 item{Text("খামার ব্যবস্থাপনা",style=MaterialTheme.typography.headlineSmall);Text("পশু: "+records.count{it.optString("type")=="পশু"}+" | লাভ/ক্ষতি: ৳"+(income-expense))}
 items(modules.keys.chunked(3)){group->Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){group.forEach{key->FilterChip(selected=section==key,onClick={section=key},label={Text(key)})}}}
 item{Button(onClick={editing=null;show=true}){Text("নতুন "+section+" যোগ করুন")}}
 items(records.filter{it.optString("type")==section},key={it.optString("id")}){record->
 Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){
 Text("আইডি: "+record.optString("id"))
 modules[section].orEmpty().forEach{field->Text(field+": "+record.optString(field))}
 Row{TextButton(onClick={editing=record;show=true}){Text("সম্পাদনা")};TextButton(onClick={deleting=record}){Text("মুছুন")}}
 }}
 }
 item{OutlinedButton(onClick={share(data)}){Text("JSON ব্যাকআপ শেয়ার")};OutlinedButton(onClick={share("খামার রিপোর্ট\nআয়: ৳"+income+"\nব্যয়: ৳"+expense+"\nলাভ/ক্ষতি: ৳"+(income-expense))}){Text("রিপোর্ট শেয়ার")};OutlinedButton(onClick={share("খামার ব্যবস্থাপনা বিষয়ে সাধারণ পরামর্শ দিন। চিকিৎসার সিদ্ধান্ত পশুচিকিৎসক নেবেন।")}){Text("Gemini / Grok-এ প্রশ্ন শেয়ার")}}
 }
 if(show){
 val fields=modules[section].orEmpty()
 val values=remember(section,editing){mutableStateMapOf<String,String>().apply{fields.forEach{put(it,editing?.optString(it)?:"")}}}
 AlertDialog(onDismissRequest={show=false},title={Text(section)},text={LazyColumn(Modifier.heightIn(max=420.dp)){items(fields){field->OutlinedTextField(value=values[field]?:"",onValueChange={values[field]=it},label={Text(field)},modifier=Modifier.fillMaxWidth())}}},confirmButton={Button(enabled=fields.firstOrNull()?.let{!values[it].isNullOrBlank()}==true && (section !in listOf("আয়","ব্যয়") || (values["টাকা"]?.toDoubleOrNull()?.let{it.isFinite() && it>=0}==true)),onClick={
 val id=editing?.optString("id")?:UUID.randomUUID().toString()
 val row=JSONObject().put("id",id).put("type",section)
 fields.forEach{row.put(it,values[it]?:"")}
 save(records.filter{it.optString("id")!=id}+row);show=false
 }){Text("সংরক্ষণ")}},dismissButton={TextButton(onClick={show=false}){Text("বাতিল")}})
 }
 deleting?.let{record->AlertDialog(onDismissRequest={deleting=null},title={Text("রেকর্ড মুছবেন?")},confirmButton={TextButton(onClick={save(records.filter{it.optString("id")!=record.optString("id")});deleting=null}){Text("মুছুন")}},dismissButton={TextButton(onClick={deleting=null}){Text("বাতিল")}})}
}
