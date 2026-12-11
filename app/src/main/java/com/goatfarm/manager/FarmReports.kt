package com.goatfarm.manager
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONObject
@Composable fun FarmReports(records:List<JSONObject>){
 val context=LocalContext.current
 var status by remember{mutableStateOf("")}
 val months=records.filter{it.optString("type") in listOf("আয়","ব্যয়")}.groupBy{it.optString("তারিখ").take(7)}.toSortedMap()
 val totals=months.map{(month,rows)->Triple(month,rows.filter{it.optString("type")=="আয়"}.sumOf{it.optString("টাকা").toDoubleOrNull()?:0.0},rows.filter{it.optString("type")=="ব্যয়"}.sumOf{it.optString("টাকা").toDoubleOrNull()?:0.0})}
 val csv=remember(records){buildString{append("\uFEFF");append("id,type,record\n");fun quote(s:String):String{val safe=if(s.firstOrNull() in listOf('=','+','-','@','\t','\r'))"'"+s else s;return "\""+safe.replace("\"","\"\"")+"\""};records.forEach{append(listOf(it.optString("id"),it.optString("type"),it.toString()).joinToString(","){v->quote(v)});append("\n")}}}
 val csvExport=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->if(uri!=null)status=runCatching{context.contentResolver.openOutputStream(uri)?.use{it.write(csv.toByteArray(Charsets.UTF_8))}?:error("write");"CSV saved"}.getOrDefault("Export failed")}
 val xlsxExport=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")){uri->if(uri!=null)status=runCatching{context.contentResolver.openOutputStream(uri)?.use{writeFarmXlsx(it,records)}?:error("write");"Excel saved"}.getOrDefault("Export failed")}
 val pdfExport=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){uri->if(uri!=null)status=runCatching{val doc=PdfDocument();try{val rows=listOf("Smart Farm Manager - Financial Report","Month | Income BDT | Expense BDT | Net BDT")+totals.map{(m,i,e)->"$m | $i | $e | ${i-e}"};rows.chunked(35).forEachIndexed{index,lines->val page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,index+1).create());val paint=Paint().apply{textSize=12f};lines.forEachIndexed{n,line->page.canvas.drawText(line,36f,40f+n*20f,paint)};doc.finishPage(page)};context.contentResolver.openOutputStream(uri)?.use{doc.writeTo(it)}?:error("write")}finally{doc.close()};"PDF saved"}.getOrDefault("Export failed")}
 val annual=totals.groupBy{it.first.take(4)}.map{(year,rs)->Triple(year,rs.sumOf{it.second},rs.sumOf{it.third})}
 Text("বার্ষিক আর্থিক গ্রাফ")
 val annualMax=annual.maxOfOrNull{maxOf(it.second,it.third)}?.coerceAtLeast(1.0)?:1.0
 annual.forEach{(y,i,e)->Text("$y | লাভ/ক্ষতি ৳"+(i-e));LinearProgressIndicator(progress={(i/annualMax).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth());LinearProgressIndicator(progress={(e/annualMax).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=MaterialTheme.colorScheme.error)}
 Text("মাসিক আর্থিক রিপোর্ট",style=MaterialTheme.typography.titleMedium)
 val max=totals.maxOfOrNull{maxOf(it.second,it.third)}?.coerceAtLeast(1.0)?:1.0
 totals.forEach{(m,i,e)->Text("$m | আয় ৳$i | ব্যয় ৳$e");LinearProgressIndicator(progress={(i/max).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth());LinearProgressIndicator(progress={(e/max).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=MaterialTheme.colorScheme.error)}
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(onClick={csvExport.launch("farm-records.csv")}){Text("Excel CSV")};OutlinedButton(onClick={pdfExport.launch("farm-report.pdf")}){Text("PDF")}}
 OutlinedButton(onClick={xlsxExport.launch("farm-records.xlsx")}){Text("Excel XLSX")}
 Text(status)
}

private fun writeFarmXlsx(out:java.io.OutputStream,records:List<JSONObject>){
 val keys=(listOf("id","type")+records.flatMap{it.keys().asSequence().toList()}).distinct()
 fun xml(s:String)=s.filter{it=='\n'||it=='\r'||it=='\t'||it.code>=32}.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
 java.util.zip.ZipOutputStream(out).use{zip->
 fun entry(name:String,body:String){zip.putNextEntry(java.util.zip.ZipEntry(name));zip.write(body.toByteArray(Charsets.UTF_8));zip.closeEntry()}
 entry("[Content_Types].xml","""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>""")
 entry("_rels/.rels","""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
 entry("xl/workbook.xml","""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Farm records" sheetId="1" r:id="rId1"/></sheets></workbook>""")
 entry("xl/_rels/workbook.xml.rels","""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""")
 entry("xl/worksheets/sheet1.xml",buildString{append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""");(listOf(keys)+records.map{r->keys.map{r.optString(it)}}).forEach{row->append("<row>");row.forEach{v->append("""<c t="inlineStr"><is><t xml:space="preserve">""");append(xml(v));append("</t></is></c>")};append("</row>")};append("</sheetData></worksheet>")})
 }
}
