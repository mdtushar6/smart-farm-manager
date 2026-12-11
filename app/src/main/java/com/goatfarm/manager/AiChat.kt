package com.goatfarm.manager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.json.JSONObject
import org.json.JSONArray
import java.net.URL
import javax.net.ssl.HttpsURLConnection

private fun requestAi(provider:String,key:String,model:String,prompt:String,image:String?=null):String{
 require(model.matches(Regex("[A-Za-z0-9._-]+")))
 val gem=provider=="Gemini"
 val url=if(gem)"https://generativelanguage.googleapis.com/v1beta/models/"+model+":generateContent" else "https://api.x.ai/v1/chat/completions"
 val message=if(gem)JSONObject().put("contents",JSONArray().put(JSONObject().put("parts",JSONArray().put(JSONObject().put("text",prompt))))) else JSONObject().put("model",model).put("messages",JSONArray().put(JSONObject().put("role","user").put("content",prompt)))
 if(image!=null){if(gem){message.getJSONArray("contents").getJSONObject(0).getJSONArray("parts").put(JSONObject().put("inline_data",JSONObject().put("mime_type","image/jpeg").put("data",image)))}else{message.getJSONArray("messages").getJSONObject(0).put("content",JSONArray().put(JSONObject().put("type","text").put("text",prompt)).put(JSONObject().put("type","image_url").put("image_url",JSONObject().put("url","data:image/jpeg;base64,"+image))))}}
 val c=URL(url).openConnection() as HttpsURLConnection
 try{
 c.requestMethod="POST";c.connectTimeout=20000;c.readTimeout=60000;c.instanceFollowRedirects=false;c.doOutput=true
 c.setRequestProperty("Content-Type","application/json")
 if(gem)c.setRequestProperty("x-goog-api-key",key) else c.setRequestProperty("Authorization","Bearer "+key)
 c.outputStream.use{it.write(message.toString().toByteArray(Charsets.UTF_8))}
 val code=c.responseCode
 if(code !in 200..299)return "API error: HTTP "+code
 val response=JSONObject(c.inputStream.bufferedReader().use{it.readText()})
 return if(gem)response.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text") else response.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
 }finally{c.disconnect()}
}
@Composable fun AiChat(){
 val context=LocalContext.current
 val scope=rememberCoroutineScope()
 val keys=remember{AiKeys(context)}
 var provider by remember{mutableStateOf("Gemini")}
 var model by remember{mutableStateOf("gemini-2.5-flash")}
 var prompt by remember{mutableStateOf("")}
 var answer by remember{mutableStateOf("")}
 val historyPrefs=remember{context.getSharedPreferences("ai_history",0)}
 val history=remember{mutableStateListOf<String>().apply{runCatching{val a=JSONArray(historyPrefs.getString("items","[]"));for(i in 0 until a.length())add(a.getString(i))}}}
 fun persistHistory(){historyPrefs.edit().putString("items",JSONArray(history.takeLast(50)).toString()).apply()}
 val voice=androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()){result->result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let{prompt=it}}
 var imageUri by remember{mutableStateOf<android.net.Uri?>(null)}
 val picker=androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()){imageUri=it}
 var busy by remember{mutableStateOf(false)}
 Text("AI সহকারী",style=MaterialTheme.typography.titleLarge)
 Row{listOf("Gemini","Grok").forEach{p->FilterChip(selected=provider==p,onClick={provider=p;model=if(p=="Gemini")"gemini-2.5-flash" else "grok-4-1-fast-non-reasoning"},label={Text(p)},enabled=!busy)}}
 OutlinedTextField(model,{model=it},label={Text("Model ID")},modifier=Modifier.fillMaxWidth(),enabled=!busy)
 OutlinedTextField(prompt,{prompt=it},label={Text("প্রশ্ন")},modifier=Modifier.fillMaxWidth(),enabled=!busy)
 Text("আপনার প্রশ্ন ও নির্বাচিত ছবি AI সেবায় পাঠানো হবে। API চার্জ প্রযোজ্য হতে পারে।")
 OutlinedButton(onClick={runCatching{voice.launch(android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE,"bn-BD"))}.onFailure{answer="ভয়েস সেবা পাওয়া যায়নি"}}){Text("ভয়েস প্রশ্ন")}
 OutlinedButton(enabled=!busy,onClick={picker.launch("image/*")}){Text("পশুর ছবি নির্বাচন")}
 if(imageUri!=null){Text("ছবি নির্বাচিত");TextButton(onClick={imageUri=null},enabled=!busy){Text("ছবি বাদ দিন")}}
 fun send(q:String,includeImage:Boolean=true){val p=provider;val m=model;val uri=if(includeImage)imageUri else null;busy=true;scope.launch{try{answer=withContext(Dispatchers.IO){val k=keys.read(p)?:error("API key missing");val image=uri?.let{u->val opts=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true};context.contentResolver.openInputStream(u)?.use{android.graphics.BitmapFactory.decodeStream(it,null,opts)};require(opts.outWidth>0&&opts.outHeight>0);opts.inJustDecodeBounds=false;opts.inSampleSize=1;while(maxOf(opts.outWidth,opts.outHeight)/opts.inSampleSize>1600)opts.inSampleSize*=2;val bmp=context.contentResolver.openInputStream(u)?.use{android.graphics.BitmapFactory.decodeStream(it,null,opts)}?:error("image");val bytes=java.io.ByteArrayOutputStream();try{bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG,80,bytes)}finally{bmp.recycle()};android.util.Base64.encodeToString(bytes.toByteArray(),android.util.Base64.NO_WRAP)};requestAi(p,k,m,q,image)};history.add(q+"\n"+answer);persistHistory()}catch(e:CancellationException){throw e}catch(e:Exception){answer="সংযোগ ব্যর্থ। API key, model ও ইন্টারনেট পরীক্ষা করুন।"}finally{busy=false}}}
 Row{Button(enabled=!busy&&prompt.isNotBlank(),onClick={send(prompt)}){Text("পাঠান")};TextButton(enabled=!busy,onClick={send("Reply with OK only.",false)}){Text("Test Connection")}}
 OutlinedButton(enabled=!busy,onClick={prompt="এই খামারের তথ্য বিশ্লেষণ করে বাংলা রিপোর্ট তৈরি করুন। চিকিৎসার সিদ্ধান্ত পশুচিকিৎসকের জন্য রাখুন।\n"+(context.getSharedPreferences("farm_records",0).getString("records","[]")?:"[]").take(20000)}){Text("খামার রিপোর্ট প্রস্তুত (পাঠানোর আগে যাচাই)")}
 Text("চ্যাট ইতিহাস (ফোনে সংরক্ষিত)")
 history.takeLast(10).forEach{Text(it)}
 TextButton(onClick={history.clear();persistHistory()}){Text("ইতিহাস মুছুন")}
 if(busy)CircularProgressIndicator()
 Text(answer)
 Text("পশুর চিকিৎসায় AI-এর উত্তর পশুচিকিৎসকের পরামর্শের বিকল্প নয়।")
}
