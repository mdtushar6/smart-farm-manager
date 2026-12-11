package com.goatfarm.manager
import androidx.compose.material3.*
import androidx.compose.runtime.*
import org.json.JSONObject
import java.time.LocalDate
@Composable fun FarmAlerts(records:List<JSONObject>){
 val today=LocalDate.now()
 val due=records.mapNotNull{r->val field=when(r.optString("type")){"টিকা","কৃমিনাশক"->"পরবর্তী তারিখ";"ওষুধ স্টক"->"মেয়াদ";"ঋণ"->"পরিশোধের তারিখ";"যন্ত্রপাতি"->"সার্ভিস তারিখ";else->return@mapNotNull null};val date=runCatching{LocalDate.parse(r.optString(field))}.getOrNull()?:return@mapNotNull null;if(date<=today.plusDays(7))r.optString("type")+" | "+date+" | "+r.optString("পশুর আইডি",r.optString("id")) else null}
 Text("সতর্কতা: "+due.size)
 due.take(20).forEach{Text(it)}
 Text("চলমান চিকিৎসা: "+records.count{it.optString("type")=="চিকিৎসা"&&it.optString("সুস্থ হওয়ার তারিখ").isBlank()})
 Text("তারিখ YYYY-MM-DD লিখুন।")
}
