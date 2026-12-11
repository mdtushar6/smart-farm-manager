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

private fun requestAi(provider:String,key:String,model:String,prompt:String):String{
 require(model.matches(Regex("[A-Za-z0-9._-]+")))
 val gem=provider=="Gemini"
 val url=if(gem)"https://generativelanguage.googleapis.com/v1beta/models/"+model+":generateContent" else "https://api.x.ai/v1/chat/completions"
 val message=if(gem)JSONObject().put("contents",JSONArray().put(JSONObject().put("parts",JSONArray().put(JSONObject().put("text",prompt))))) else JSONObject().put("model",model).put("messages",JSONArray().put(JSONObject().put("role","user").put("content",prompt)))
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
 var busy by remember{mutableStateOf(false)}
 Text("AI সহকারী",style=MaterialTheme.typography.titleLarge)
 Row{listOf("Gemini","Grok").forEach{p->FilterChip(selected=provider==p,onClick={provider=p;model=if(p=="Gemini")"gemini-2.5-flash" else "grok-3-mini"},label={Text(p)},enabled=!busy)}}
 OutlinedTextField(model,{model=it},label={Text("Model ID")},modifier=Modifier.fillMaxWidth(),enabled=!busy)
 OutlinedTextField(prompt,{prompt=it},label={Text("প্রশ্ন")},modifier=Modifier.fillMaxWidth(),enabled=!busy)
 Text("শুধু আপনার লেখা প্রশ্ন নির্বাচিত AI সেবায় পাঠানো হবে। API চার্জ প্রযোজ্য হতে পারে।")
 fun send(q:String){val p=provider;val m=model;busy=true;scope.launch{try{answer=withContext(Dispatchers.IO){val k=keys.read(p)?:error("API key missing");requestAi(p,k,m,q)}}catch(e:CancellationException){throw e}catch(e:Exception){answer="সংযোগ ব্যর্থ। API key, model ও ইন্টারনেট পরীক্ষা করুন।"}finally{busy=false}}}
 Row{Button(enabled=!busy&&prompt.isNotBlank(),onClick={send(prompt)}){Text("পাঠান")};TextButton(enabled=!busy,onClick={send("Reply with OK only.")}){Text("Test Connection")}}
 if(busy)CircularProgressIndicator()
 Text(answer)
 Text("পশুর চিকিৎসায় AI-এর উত্তর পশুচিকিৎসকের পরামর্শের বিকল্প নয়।")
}
