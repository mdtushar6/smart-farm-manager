package com.goatfarm.manager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONObject
@Composable fun FarmInsights(rows:List<JSONObject>){
 var expanded by remember{mutableStateOf(false)}
 OutlinedButton(onClick={expanded=!expanded}){Text("উন্নত খামার ড্যাশবোর্ড")}
 if(!expanded)return
 fun number(r:JSONObject,k:String)=r.optString(k).toDoubleOrNull()?.takeIf{it.isFinite()}?:0.0
 fun type(t:String)=rows.filter{it.optString("type")==t}
 Text("বার্ষিক আয় ব্যয়")
 (type("আয়")+type("ব্যয়")).groupBy{it.optString("তারিখ").take(4)}.toSortedMap().forEach{(year,rs)->Text(year+" : ৳"+rs.sumOf{number(it,"টাকা")*(if(it.optString("type")=="আয়")1 else -1)})}
 Text("মাসিক নির্ধারিত বেতন: ৳"+type("কর্মচারী").sumOf{number(it,"বেতন")})
 Text("অসুস্থ পশু")
 type("চিকিৎসা").filter{it.optString("সুস্থ হওয়ার তারিখ").isBlank()}.forEach{Text(it.optString("পশুর আইডি")+" : "+it.optString("রোগ"))}
 Text("ওজনের ইতিহাস")
 type("ওজন").groupBy{it.optString("পশুর আইডি")}.forEach{(id,rs)->Text(id);val max=rs.maxOfOrNull{number(it,"ওজন")}?.coerceAtLeast(1.0)?:1.0;rs.sortedBy{it.optString("তারিখ")}.takeLast(12).forEach{r->Text(r.optString("তারিখ")+" : "+r.optString("ওজন"));LinearProgressIndicator(progress={(number(r,"ওজন")/max).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())}}
 Text("খাদ্য গ্রহণ (তারিখ ও একক অনুযায়ী)")
 type("খাদ্য").groupBy{it.optString("তারিখ")+" | "+it.optString("খাদ্য")+" | "+it.optString("একক")}.toSortedMap().forEach{(k,rs)->Text(k+" : "+rs.sumOf{number(it,"পরিমাণ")})}
 Text("খাদ্য স্টক (প্রাপ্তি বাদে ব্যবহার)")
 (type("খাদ্য স্টক")+type("খাদ্য")).groupBy{it.optString("খাদ্য")+" | "+it.optString("একক")}.forEach{(name,rs)->val remaining=rs.sumOf{number(it,"পরিমাণ")*(if(it.optString("type")=="খাদ্য স্টক")1 else -1)};Text(name+" : "+remaining);if(remaining<=0)Text("স্টক শেষ বা ঘাটতি",color=MaterialTheme.colorScheme.error)}
 Text("আনুমানিক প্রোটিন গ্রহণ")
 type("খাদ্য").filter{it.optString("একক")=="kg" || it.optString("একক")=="কেজি"}.groupBy{it.optString("পশুর আইডি")+" | "+it.optString("তারিখ")}.forEach{(id,rs)->val matched=rs.mapNotNull{r->type("পুষ্টি").lastOrNull{it.optString("খাদ্য")==r.optString("খাদ্য")}?.let{number(r,"পরিমাণ")*number(it,"প্রোটিন শতাংশ")/100}};Text(id+" : "+matched.sum()+" kg (তথ্য "+matched.size+"/"+rs.size+")")}
 Text("বংশতালিকা")
 val animals=type("পশু").associateBy{it.optString("id")}
 animals.values.forEach{r->Text(r.optString("নাম")+" | মা: "+(animals[r.optString("মায়ের আইডি")]?.optString("নাম")?:r.optString("মায়ের আইডি"))+" | বাবা: "+(animals[r.optString("বাবার আইডি")]?.optString("নাম")?:r.optString("বাবার আইডি")))}
}
