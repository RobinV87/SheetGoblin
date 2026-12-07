package com.sheetgoblin
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import org.json.JSONArray

internal object LevelRules {
 fun advance(row:CharacterRecord,index:Int,gain:Int,subclass:String):CharacterRecord{
  val root=JSONObject(row.payload);val c=root.getJSONObject("character");val p=c.optJSONObject("sheet")?:c;val inv=root.getJSONObject("inventory")
  val classes=c.optJSONArray("nativeClasses")?:error("Native class progression required")
  val level=p.optInt("level",1);require(level in 1..19&&gain in 1..30)
  val selected=classes.getJSONObject(index);val next=selected.optInt("level")+1
  val edition=c.optString("nativeRuleset","2014")
  if(next>=ClassRules.subclassLevel(selected.optString("name"),edition)&&selected.optString("subclass").isBlank()){require(subclass.isNotBlank());selected.put("subclass",subclass.trim())}
  selected.put("level",next)
  val choices=SheetOverviewRules.objects(classes).map{ClassChoice(it.optString("name"),it.optInt("level"),it.optString("subclass"))}
  require(choices.sumOf{it.level}==level+1)
  c.put("level",level+1);p.put("level",level+1)
  val hp=inv.optJSONObject("hp")?:JSONObject();val max=hp.optInt("max",p.optInt("hp",0));val current=hp.optInt("current",max)
  hp.put("max",max+gain).put("current",if(current==0)0 else (current+gain).coerceAtMost(max+gain));inv.put("hp",hp)
  val old=SheetOverviewRules.objects(inv.optJSONArray("spellSlots"))
  val pools=StartingRules.pools(choices,edition)
  inv.put("spellSlots",JSONArray(pools.map{s->val previous=old.firstOrNull{it.optBoolean("regainOnShortRest")==s.pact&&(s.pact||it.optInt("level")==s.level)};JSONObject().put("level",s.level).put("max",s.max).put("used",(previous?.optInt("used")?:0).coerceIn(0,s.max)).put("regainOnShortRest",s.pact)}))
  inv.remove("undoSpend")
  return SheetOverviewRules.log(row.copy(payload=root.toString()),"Advanced ${selected.optString("name")} to $next · HP +$gain")
 }
}
@Composable internal fun LevelPanel(record:CharacterRecord,busy:Boolean,onChange:(CharacterRecord)->Unit){
 val c=JSONObject(record.payload).getJSONObject("character");val p=c.optJSONObject("sheet")?:c
 val classes=SheetOverviewRules.objects(c.optJSONArray("nativeClasses"))
 var open by remember(record.id){mutableStateOf(false)}
 var index by remember(record.id){mutableStateOf(0)}
 var gain by remember(record.id){mutableStateOf("1")}
 var subclass by remember(record.id){mutableStateOf("")}
 var error by remember(record.id){mutableStateOf("")}
 OutlinedButton(enabled=!busy&&classes.isNotEmpty()&&p.optInt("level",1)<20,onClick={open=true}){Text("Guided level advancement")}
 if(classes.isEmpty())Text("Imported characters without native class data require manual advancement.")
 if(open)AlertDialog(onDismissRequest={open=false},title={Text("Advance one level")},text={Column{
  classes.forEachIndexed{i,cl->FilterChip(selected=index==i,onClick={index=i;subclass=""},label={Text("${cl.optString("name")} ${cl.optInt("level")}")})}
  OutlinedTextField(gain,{gain=it},label={Text("HP gain including CON")})
  OutlinedTextField(subclass,{subclass=it},label={Text("Subclass if newly eligible")})
  Text("Slot pools recalculate. ASI, feats, new spells and class features require manual review. Confirm milestone or XP eligibility with your DM.")
  if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
 }},confirmButton={TextButton(enabled=!busy&&gain.toIntOrNull()?.let{it in 1..30}==true,onClick={runCatching{LevelRules.advance(record,index,gain.toInt(),subclass)}.onSuccess{onChange(it);open=false}.onFailure{error=it.message?:"Cannot advance"}}){Text("Advance")}},dismissButton={TextButton(onClick={open=false}){Text("Cancel")}})
}
@Composable internal fun PortraitPanel(record:CharacterRecord,busy:Boolean,onChange:(CharacterRecord)->Unit){
 val context=LocalContext.current
 val c=JSONObject(record.payload).getJSONObject("character")
 val encoded=c.optString("nativePortrait")
 var error by remember(record.id){mutableStateOf("")}
 val bitmap=remember(encoded){runCatching{if(encoded.isBlank()||encoded.length>350000)null else {val bytes=Base64.decode(encoded,Base64.DEFAULT);val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true};BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts);if(opts.outWidth !in 1..1024||opts.outHeight !in 1..1024)null else BitmapFactory.decodeByteArray(bytes,0,bytes.size)}}.getOrNull()}
 fun save(value:String?){val root=JSONObject(record.payload);val ch=root.getJSONObject("character");if(value==null)ch.remove("nativePortrait") else ch.put("nativePortrait",value);onChange(record.copy(payload=root.toString()))}
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->
  if(uri!=null&&!busy)runCatching{
   val bytes=context.contentResolver.openInputStream(uri)?.use{input->val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192);while(true){val n=input.read(buffer);if(n<0)break;require(out.size()+n<=262144){"Portrait must be 256 KiB or smaller"};out.write(buffer,0,n)};out.toByteArray()}?:error("Cannot read portrait")
   val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true};BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts);require(opts.outWidth in 1..1024&&opts.outHeight in 1..1024){"Portrait must be at most 1024 × 1024"}
   save(Base64.encodeToString(bytes,Base64.NO_WRAP));error=""
  }.onFailure{error=it.message?:"Portrait failed"}
 }
 SectionTitle("Portrait")
 bitmap?.let{Image(it.asImageBitmap(),contentDescription="Character portrait",modifier=Modifier.size(120.dp))}
 Row{TextButton(enabled=!busy,onClick={picker.launch("image/*")}){Text("Choose portrait")};if(encoded.isNotBlank())TextButton(enabled=!busy,onClick={save(null)}){Text("Remove")}}
 if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
}
