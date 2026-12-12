package com.goatfarm.manager
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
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
 "পশু" to listOf("নাম","প্রজাতি","জন্ম তারিখ","ওজন","পরিচিতি","জাত","লিঙ্গ","রং","ক্রয় তারিখ","ক্রয়মূল্য","বর্তমান মূল্য","অবস্থান","অবস্থা","মায়ের আইডি","বাবার আইডি","খামারের আইডি"),
 "চিকিৎসা" to listOf("পশুর আইডি","রোগ","লক্ষণ","ওষুধ","ডোজ (চিকিৎসকের নির্দেশ)","শুরুর তারিখ","সুস্থ হওয়ার তারিখ","সুস্থ হতে দিন","চিকিৎসক","খরচ"),
 "খাদ্য" to listOf("পশুর আইডি","খাদ্য","পরিমাণ","একক","তারিখ","খরচ"),
 "প্রজনন" to listOf("পশুর আইডি","প্রজননের তারিখ","সম্ভাব্য প্রসব","ফলাফল"),
 "আয়" to listOf("বিবরণ","টাকা","তারিখ"),
 "ব্যয়" to listOf("বিবরণ","টাকা","তারিখ"),
 "কাজ" to listOf("কাজের নাম","দায়িত্ব","তারিখ","অবস্থা"),
 "ওজন" to listOf("পশুর আইডি","ওজন","তারিখ"),
 "টিকা" to listOf("পশুর আইডি","টিকা","তারিখ","পরবর্তী তারিখ"),
 "কৃমিনাশক" to listOf("পশুর আইডি","ওষুধ","তারিখ","পরবর্তী তারিখ"),
 "ওষুধ স্টক" to listOf("ওষুধ","পরিমাণ","মেয়াদ","খরচ"),
 "খাদ্য স্টক" to listOf("খাদ্য","পরিমাণ","একক","তারিখ","খরচ"),
 "দুধ" to listOf("পশুর আইডি","লিটার","তারিখ"),
 "জন্ম" to listOf("মায়ের আইডি","বাচ্চার আইডি","তারিখ"),
 "মৃত্যু" to listOf("পশুর আইডি","কারণ","তারিখ"),
 "ক্রয়-বিক্রয়" to listOf("পশুর আইডি","ধরন","টাকা","তারিখ","পক্ষ"),
 "কর্মচারী" to listOf("নাম","ফোন","বেতন","পদ"),
 "হাজিরা" to listOf("কর্মচারী আইডি","তারিখ","অবস্থা"),
 "সরবরাহকারী" to listOf("নাম","ফোন","ঠিকানা"),
 "ক্রেতা" to listOf("নাম","ফোন","ঠিকানা"),
 "ঋণ" to listOf("পক্ষ","টাকা","পরিশোধের তারিখ","অবস্থা"),
 "যন্ত্রপাতি" to listOf("নাম","ক্রয় তারিখ","সার্ভিস তারিখ","অবস্থা"),
 "খামার" to listOf("নাম","ঠিকানা","মালিক"),
 "পুষ্টি" to listOf("খাদ্য","প্রোটিন শতাংশ","শক্তি","একক"),
 "রসিদ" to listOf("বিবরণ","পক্ষ","টাকা","তারিখ"),
 "পোলট্রি ব্যাচ" to listOf("ব্যাচ","প্রজাতি","জাত","শুরুর তারিখ","প্রাথমিক সংখ্যা","বর্তমান সংখ্যা","খাদ্য কেজি","ওজন বৃদ্ধি কেজি","মৃত সংখ্যা"),
 "ডিম" to listOf("ব্যাচ আইডি","তারিখ","ডিম সংখ্যা","ভাঙা ডিম","বিক্রয় মূল্য","খরচ"),
 "ইনকিউবেটর" to listOf("ব্যাচ আইডি","ডিম সংখ্যা","শুরুর তারিখ","সম্ভাব্য হ্যাচিং","ফোটা সংখ্যা"),
 "ঘাস চাষ" to listOf("প্লট","ঘাসের জাত","জমি শতক","রোপণের তারিখ","পরবর্তী কাটার তারিখ","উৎপাদন কেজি","খরচ"),
 "সেচ ও সার" to listOf("প্লট","তারিখ","উপকরণ","পরিমাণ","খরচ"),
 "সাইলেজ" to listOf("ব্যাচ","তারিখ","পরিমাণ কেজি","মেয়াদ","খরচ"),
 "খাদ্য অপচয়" to listOf("খাদ্য","তারিখ","পরিমাণ কেজি","কারণ","খরচ"),
 "বাজারদর" to listOf("প্রজাতি","বাজার","তারিখ","টাকা","একক"),
 "জীবাণু নিরাপত্তা" to listOf("কাজ","তারিখ","দায়িত্ব","অবস্থা"),
 "হিট সাইকেল" to listOf("পশুর আইডি","তারিখ","পরবর্তী তারিখ","লক্ষণ"),
 "স্থানান্তর" to listOf("পশুর আইডি","তারিখ","পুরোনো অবস্থান","নতুন অবস্থান"),
 "প্রজাতি" to listOf("নাম","বিবরণ")
)
@Composable fun FarmRecords(){
 val context=LocalContext.current
 val prefs=remember{context.getSharedPreferences("farm_records",0)}
 var data by remember{mutableStateOf(FarmVault.read(context))}
 var section by remember{mutableStateOf("পশু")}
 var editing by remember{mutableStateOf<JSONObject?>(null)}
 var deleting by remember{mutableStateOf<JSONObject?>(null)}
 var qr by remember{mutableStateOf<String?>(null)}
 var pending by remember{mutableStateOf<List<JSONObject>?>(null)}
 var notice by remember{mutableStateOf("")}
 var search by remember{mutableStateOf("")}
 var farm by remember{mutableStateOf("")}
 var photoTarget by remember{mutableStateOf("")}
 var show by remember{mutableStateOf(false)}
 val records=remember(data){val a=JSONArray(data); (0 until a.length()).map{a.getJSONObject(it)}}
 fun save(rows:List<JSONObject>){val a=JSONArray();rows.forEach{a.put(it)};val previous=data;val next=a.toString();check(prefs.edit().putString("records",FarmVault.encrypt(next)).putString("previous_backup",FarmVault.encrypt(previous)).commit());data=next}
 fun share(value:String){context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,value)},"শেয়ার করুন"))}
 val restore=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
 if(uri!=null)try{
 val raw=context.contentResolver.openInputStream(uri)?.bufferedReader()?.use{reader->val buffer=CharArray(2000001);var n=0;while(n<buffer.size){val count=reader.read(buffer,n,buffer.size-n);if(count<0)break;n+=count};require(n<buffer.size);String(buffer,0,n)}?:error("read")
 val arr=JSONArray(raw);val rows=(0 until arr.length()).map{arr.getJSONObject(it)}
 require(rows.all{it.optString("type") in modules && it.optString("id").isNotBlank()} && rows.map{it.optString("id")}.distinct().size==rows.size)
 pending=rows
 }catch(e:Exception){notice="ব্যাকআপ গ্রহণ করা যায়নি"}
 }
 val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
 if(uri!=null)try{context.contentResolver.openOutputStream(uri)?.use{it.write(data.toByteArray(Charsets.UTF_8))}?:error("write");notice="ব্যাকআপ সংরক্ষিত"}catch(e:Exception){notice="ব্যাকআপ ব্যর্থ"}
 }
 val scoped=records.filter{farm.isBlank() || it.optString("খামারের আইডি")==farm}
 val camera=rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()){bitmap->
 if(bitmap!=null)try{val pixels=IntArray(bitmap.width*bitmap.height);bitmap.getPixels(pixels,0,bitmap.width,0,0,bitmap.width,bitmap.height);val source=com.google.zxing.RGBLuminanceSource(bitmap.width,bitmap.height,pixels);search=com.google.zxing.MultiFormatReader().decode(com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(source))).text;section="পশু"}catch(e:Exception){notice="QR পড়া যায়নি"}
 }
 val photo=rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()){bitmap->
 if(bitmap!=null&&photoTarget.isNotBlank())try{val file=java.io.File(context.filesDir,"animal-"+UUID.randomUUID()+".jpg");file.outputStream().use{bitmap.compress(Bitmap.CompressFormat.JPEG,90,it)};save(records.map{if(it.optString("id")==photoTarget)JSONObject(it.toString()).put("photo",file.name) else it})}catch(e:Exception){notice="ছবি সংরক্ষণ ব্যর্থ"}
 }
 val scan=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->
 if(uri!=null)try{val bitmap=context.contentResolver.openInputStream(uri)?.use{android.graphics.BitmapFactory.decodeStream(it)}?:error("image");require(bitmap.width.toLong()*bitmap.height<=16000000);val pixels=IntArray(bitmap.width*bitmap.height);bitmap.getPixels(pixels,0,bitmap.width,0,0,bitmap.width,bitmap.height);val source=com.google.zxing.RGBLuminanceSource(bitmap.width,bitmap.height,pixels);val result=com.google.zxing.MultiFormatReader().decode(com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(source)));section="পশু";search=result.text;notice="QR পাওয়া গেছে"}catch(e:Exception){notice="QR পড়া যায়নি"}
 }
 val income=scoped.filter{it.optString("type")=="আয়"}.sumOf{it.optString("টাকা").toDoubleOrNull()?:0.0}
 val expense=scoped.filter{it.optString("type")=="ব্যয়"}.sumOf{it.optString("টাকা").toDoubleOrNull()?:0.0}
 LazyColumn(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
 item{Text("Tushar Agro Farm",style=MaterialTheme.typography.headlineSmall);Text("পশু: "+records.count{it.optString("type")=="পশু"}+" | লাভ/ক্ষতি: ৳"+(income-expense))}
 item{var expanded by remember{mutableStateOf(false)};Box{OutlinedButton(onClick={expanded=true}){Text("বিভাগ: "+section)};DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}){modules.keys.forEach{key->DropdownMenuItem(text={Text(key)},onClick={section=key;expanded=false})}}}}
 item{OutlinedTextField(farm,{farm=it},label={Text("খামারের আইডি (খালি রাখলে সব)")},modifier=Modifier.fillMaxWidth());OutlinedButton(onClick={scan.launch("image/*")}){Text("QR ছবির মাধ্যমে স্ক্যান")};OutlinedButton(onClick={runCatching{camera.launch(null)}.onFailure{notice="ক্যামেরা পাওয়া যায়নি"}}){Text("ক্যামেরায় QR স্ক্যান")};FarmAlerts(scoped);FarmInsights(scoped)}
 item{OutlinedTextField(search,{search=it},label={Text("সার্চ")},modifier=Modifier.fillMaxWidth())}
 item{Button(onClick={editing=null;show=true}){Text("নতুন "+section+" যোগ করুন")}}
 items(scoped.filter{it.optString("type")==section && it.toString().contains(search,ignoreCase=true)},key={it.optString("id")}){record->
 Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){
 Text("আইডি: "+record.optString("id"))
 modules[section].orEmpty().forEach{field->Text(field+": "+record.optString(field))}
 if(section=="পশু"){TextButton(onClick={qr=record.optString("id")}){Text("QR কোড")};TextButton(onClick={photoTarget=record.optString("id");runCatching{photo.launch(null)}.onFailure{notice="ক্যামেরা পাওয়া যায়নি"}}){Text("ছবি তুলুন")};val name=record.optString("photo");val bitmap=remember(name){if(name.matches(Regex("animal-[a-f0-9-]+[.]jpg")))android.graphics.BitmapFactory.decodeFile(java.io.File(context.filesDir,name).path) else null};if(bitmap!=null)Image(bitmap.asImageBitmap(),contentDescription="পশুর ছবি",modifier=Modifier.height(120.dp))}
 if(section in listOf("ক্রয়-বিক্রয়","রসিদ","আয়","ব্যয়")){OutlinedButton(onClick={share(listOf("Tushar Agro Farm","বিল / রসিদ","রসিদ নম্বর: "+record.optString("id"),"তারিখ: "+record.optString("তারিখ"),"পক্ষ: "+record.optString("পক্ষ"),"বিবরণ: "+record.optString("বিবরণ",record.optString("ধরন",section)),"পশুর আইডি: "+record.optString("পশুর আইডি"),"মোট: ৳"+record.optString("টাকা")).joinToString("\n"))}){Text("বিল / রসিদ তৈরি ও শেয়ার")}}
 Row{TextButton(onClick={editing=record;show=true}){Text("সম্পাদনা")};TextButton(onClick={deleting=record}){Text("মুছুন")}}
 }}
 }
 item{FarmReports(scoped);Text(notice);OutlinedButton(onClick={runCatching{val a=JSONArray(FarmVault.read(context,"previous_backup"));pending=(0 until a.length()).map{a.getJSONObject(it)}}}){Text("আগের স্থানীয় ব্যাকআপ")};OutlinedButton(onClick={export.launch("farm-backup.json")}){Text("ব্যাকআপ ফাইল")};OutlinedButton(onClick={restore.launch(arrayOf("application/json","text/plain"))}){Text("রিস্টোর")};OutlinedButton(onClick={share(data)}){Text("JSON ব্যাকআপ শেয়ার")};OutlinedButton(onClick={share("খামার রিপোর্ট\nআয়: ৳"+income+"\nব্যয়: ৳"+expense+"\nলাভ/ক্ষতি: ৳"+(income-expense))}){Text("রিপোর্ট শেয়ার")};OutlinedButton(onClick={share("খামার ব্যবস্থাপনা বিষয়ে সাধারণ পরামর্শ দিন। চিকিৎসার সিদ্ধান্ত পশুচিকিৎসক নেবেন।")}){Text("Gemini / Grok-এ প্রশ্ন শেয়ার")}}
 }
 qr?.let{id->
 val bitmap=remember(id){val matrix=QRCodeWriter().encode(id,BarcodeFormat.QR_CODE,320,320);Bitmap.createBitmap(320,320,Bitmap.Config.ARGB_8888).apply{for(y in 0 until 320)for(x in 0 until 320)setPixel(x,y,if(matrix[x,y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)}}
 AlertDialog(onDismissRequest={qr=null},title={Text("পশুর QR")},text={Image(bitmap.asImageBitmap(),contentDescription=id,modifier=Modifier.fillMaxWidth())},confirmButton={TextButton(onClick={qr=null}){Text("বন্ধ")}})
 }
 pending?.let{rows->AlertDialog(onDismissRequest={pending=null},title={Text("বর্তমান সব রেকর্ড প্রতিস্থাপন করবেন?")},confirmButton={Button(onClick={save(rows);pending=null;notice="রিস্টোর সম্পন্ন"}){Text("রিস্টোর")}},dismissButton={TextButton(onClick={pending=null}){Text("বাতিল")}})}
 if(show){
 val fields=(modules[section].orEmpty()+if(section!="খামার")listOf("খামারের আইডি") else emptyList()).distinct()
 val values=remember(section,editing){mutableStateMapOf<String,String>().apply{fields.forEach{put(it,editing?.optString(it)?:if(it=="খামারের আইডি")farm else "")}}}
 AlertDialog(onDismissRequest={show=false},title={Text(section)},text={LazyColumn(Modifier.heightIn(max=420.dp)){items(fields){field->OutlinedTextField(value=values[field]?:"",onValueChange={values[field]=it},label={Text(field)},modifier=Modifier.fillMaxWidth())}}},confirmButton={Button(enabled=fields.firstOrNull()?.let{!values[it].isNullOrBlank()}==true && (section !in listOf("আয়","ব্যয়","রসিদ","ক্রয়-বিক্রয়") || (values["টাকা"]?.toDoubleOrNull()?.let{it.isFinite() && it>=0}==true)),onClick={
 val id=editing?.optString("id")?:UUID.randomUUID().toString()
 val row=JSONObject(editing?.toString()?:"{}").put("id",id).put("type",section)
 fields.forEach{row.put(it,values[it]?:"")}
 if(section=="চিকিৎসা")runCatching{val days=java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.parse(values["শুরুর তারিখ"].orEmpty()),java.time.LocalDate.parse(values["সুস্থ হওয়ার তারিখ"].orEmpty()));if(days>=0)row.put("সুস্থ হতে দিন",days.toString())}
 save(records.filter{it.optString("id")!=id}+row);show=false
 }){Text("সংরক্ষণ")}},dismissButton={TextButton(onClick={show=false}){Text("বাতিল")}})
 }
 deleting?.let{record->AlertDialog(onDismissRequest={deleting=null},title={Text("রেকর্ড মুছবেন?")},confirmButton={TextButton(onClick={save(records.filter{it.optString("id")!=record.optString("id")});deleting=null}){Text("মুছুন")}},dismissButton={TextButton(onClick={deleting=null}){Text("বাতিল")}})}
}
