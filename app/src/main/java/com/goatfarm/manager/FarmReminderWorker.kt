package com.goatfarm.manager
import android.app.*
import android.content.Context
import android.os.Build
import androidx.work.*
import org.json.JSONArray
import java.time.LocalDate
import java.util.concurrent.TimeUnit
class FarmReminderWorker(context:Context,params:WorkerParameters):Worker(context,params){
 override fun doWork():Result{
 return try{
 val prefs=applicationContext.getSharedPreferences("farm_records",0)
 val raw=FarmVault.read(applicationContext)
 val file=java.io.File(applicationContext.filesDir,"daily-farm-backup.json")
 val atomic=android.util.AtomicFile(file)
 val stream=atomic.startWrite()
 try{stream.write(FarmVault.encrypt(raw).toByteArray(Charsets.UTF_8));atomic.finishWrite(stream)}catch(e:Exception){atomic.failWrite(stream);throw e}
 val rows=JSONArray(raw)
 val today=LocalDate.now()
 var count=0
 for(i in 0 until rows.length()){
 val r=rows.getJSONObject(i)
 val field=when(r.optString("type")){"টিকা","কৃমিনাশক"->"পরবর্তী তারিখ";"ওষুধ স্টক"->"মেয়াদ";"প্রজনন"->"সম্ভাব্য প্রসব";"ঋণ"->"পরিশোধের তারিখ";else->continue}
 val date=runCatching{LocalDate.parse(r.optString(field))}.getOrNull()?:continue
 if(date<=today.plusDays(7))count++
 }
 val manager=applicationContext.getSystemService(NotificationManager::class.java)
 manager.createNotificationChannel(NotificationChannel("farm_due","খামার রিমাইন্ডার",NotificationManager.IMPORTANCE_DEFAULT))
 if(count>0&&manager.areNotificationsEnabled()){
 val intent=PendingIntent.getActivity(applicationContext,0,android.content.Intent(applicationContext,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
 manager.notify(101,Notification.Builder(applicationContext,"farm_due").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("খামারের জরুরি কাজ").setContentText("$count টি রেকর্ডের সময়সীমা কাছাকাছি বা অতিক্রান্ত").setContentIntent(intent).setAutoCancel(true).build())
 }
 Result.success()
 }catch(e:Exception){Result.retry()}
 }
 companion object{fun schedule(context:Context){WorkManager.getInstance(context).enqueueUniquePeriodicWork("farm_daily",ExistingPeriodicWorkPolicy.KEEP,PeriodicWorkRequestBuilder<FarmReminderWorker>(24,TimeUnit.HOURS).build())}}
}
