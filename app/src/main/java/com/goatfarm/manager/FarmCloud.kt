package com.goatfarm.manager
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection
internal class FarmCloud(private val project:String,private val apiKey:String){
 init{require(project.matches(Regex("[a-z0-9-]+")))}
 private fun request(url:String,method:String,body:JSONObject?=null,token:String?=null):JSONObject{
 val c=URL(url).openConnection() as HttpsURLConnection
 try{c.requestMethod=method;c.connectTimeout=20000;c.readTimeout=30000;c.instanceFollowRedirects=false
 c.setRequestProperty("Content-Type","application/json")
 if(token!=null)c.setRequestProperty("Authorization","Bearer "+token)
 if(body!=null){c.doOutput=true;c.outputStream.use{it.write(body.toString().toByteArray(Charsets.UTF_8))}}
 check(c.responseCode in 200..299){"Firebase HTTP "+c.responseCode}
 return JSONObject(c.inputStream.bufferedReader().use{it.readText()}.ifBlank{"{}"})
 }finally{c.disconnect()}
 }
 fun login(email:String,password:String,register:Boolean=false):JSONObject{
 val action=if(register)"signUp" else "signInWithPassword"
 return request("https://identitytoolkit.googleapis.com/v1/accounts:"+action+"?key="+java.net.URLEncoder.encode(apiKey,"UTF-8"),"POST",JSONObject().put("email",email).put("password",password).put("returnSecureToken",true))
 }
 private fun base()="https://firestore.googleapis.com/v1/projects/"+project+"/databases/(default)/documents/"
 private fun segment(s:String):String{require(s.matches(Regex("[A-Za-z0-9_-]+")));return s}
 fun createFarm(farm:String,uid:String,token:String)=request(base()+"farms?documentId="+segment(farm),"POST",JSONObject().put("fields",JSONObject().put("owner",JSONObject().put("stringValue",uid))),token)
 fun records(farm:String,token:String,pageToken:String="")=request(base()+"farms/"+segment(farm)+"/records?pageSize=100"+if(pageToken.isBlank())"" else "&pageToken="+java.net.URLEncoder.encode(pageToken,"UTF-8"),"GET",token=token)
 fun addRecord(farm:String,id:String,record:JSONObject,token:String)=request(base()+"farms/"+segment(farm)+"/records?documentId="+segment(id),"POST",JSONObject().put("fields",JSONObject().put("record",JSONObject().put("stringValue",record.toString()))),token)
 fun grantRole(farm:String,uid:String,role:String,token:String):JSONObject{
 require(role in listOf("manager","employee"))
 val name="projects/"+project+"/databases/(default)/documents/farms/"+segment(farm)+"/members/"+segment(uid)
 val fields=JSONObject().put("role",JSONObject().put("stringValue",role))
 return request(base().trimEnd('/')+":commit","POST",JSONObject().put("writes",org.json.JSONArray().put(JSONObject().put("update",JSONObject().put("name",name).put("fields",fields)))),token)
 }
 fun uploadRecords(farm:String,records:org.json.JSONArray,token:String){
 for(i in 0 until records.length()){
 val record=records.getJSONObject(i)
 val id=record.optString("id").ifBlank{record.optString("uuid")}
 require(id.isNotBlank()){"Record ID missing"}
 val name="projects/"+project+"/databases/(default)/documents/farms/"+segment(farm)+"/records/"+segment(id)
 val fields=JSONObject().put("record",JSONObject().put("stringValue",record.toString()))
 request(base().trimEnd('/')+":commit","POST",JSONObject().put("writes",org.json.JSONArray().put(JSONObject().put("update",JSONObject().put("name",name).put("fields",fields)))),token)
 }
 }
 fun downloadRecords(farm:String,token:String):org.json.JSONArray{
 val out=org.json.JSONArray()
 var page=""
 do{
 val result=records(farm,token,page)
 val docs=result.optJSONArray("documents")?:org.json.JSONArray()
 for(i in 0 until docs.length())out.put(JSONObject(docs.getJSONObject(i).getJSONObject("fields").getJSONObject("record").getString("stringValue")))
 page=result.optString("nextPageToken")
 }while(page.isNotBlank())
 return out
 }
}
