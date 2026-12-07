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
 fun classes(c:JSONObject):JSONArray {
  val p=c.optJSONObject("sheet")?:c
  val source=c.optJSONArray("nativeClasses")?:c.optJSONObject("progression")?.optJSONArray("classes")?:p.optJSONObject("progression")?.optJSONArray("classes")
  val result=if(source!=null)JSONArray(source.toString()) else {
   val label=p.optString("class")
   JSONArray().put(JSONObject().put("name",label.substringBefore(" (")).put("level",p.optInt("level",1)).put("subclass",label.substringAfter(" (","").removeSuffix(")")))
  }
  val entries=SheetOverviewRules.objects(result)
  require(entries.size==result.length()&&entries.isNotEmpty()&&entries.all{it.optString("name") in ClassRules.rules&&it.optInt("level") in 1..20}&&entries.map{it.optString("name")}.distinct().size==entries.size&&entries.sumOf{it.optInt("level")}==p.optInt("level",1)){"Unsupported or inconsistent class progression"}
  return result
 }
 fun advance(row:CharacterRecord,index:Int,gain:Int,subclass:String,newClass:String="",choice:String=""):CharacterRecord{
  val root=JSONObject(row.payload);val c=root.getJSONObject("character");val p=c.optJSONObject("sheet")?:c;val inv=root.getJSONObject("inventory")
  val classes=classes(c)
  c.put("nativeClasses",classes)
  val level=p.optInt("level",1);require(level in 1..19&&gain in 1..30)
  val stats=p.optJSONObject("stats")?:JSONObject()
  val scores=CharacterMath.abilities.map{SheetOverviewRules.score(p,it)}
  val adding=newClass.isNotBlank()
  if(adding){require(newClass in ClassRules.rules&&SheetOverviewRules.objects(classes).none{it.optString("name")==newClass});classes.put(JSONObject().put("name",newClass).put("level",0))}
  val selected=classes.getJSONObject(if(adding)classes.length()-1 else index);val next=selected.optInt("level")+1
  val edition=c.optString("nativeRuleset","2014")
  if(next>=ClassRules.subclassLevel(selected.optString("name"),edition)&&selected.optString("subclass").isBlank()){require(subclass.isNotBlank());selected.put("subclass",subclass.trim())}
  selected.put("level",next)
  val choices=SheetOverviewRules.objects(classes).map{ClassChoice(it.optString("name"),it.optInt("level"),it.optString("subclass"))}
  require(choices.sumOf{it.level}==level+1)
  if(adding)require(ClassRules.valid(choices,scores)){"Multiclass prerequisites not met"}
  val key="${selected.optString("name")}:$next"
  val needs=key in AdvancementRules.slots(choices,edition)
  val oldCon=CharacterMath.modifier(scores[2])
  if(needs){
   require(choice.startsWith("Feat:")&&choice.removePrefix("Feat:").isNotBlank()||choice.startsWith("ASI:")&&!(edition=="2024"&&next==19)){"Choose ASI or feat"}
   if(choice.startsWith("ASI:")){
    val keys=choice.removePrefix("ASI:").split(",");require(keys.size==2&&keys.all{it in CharacterMath.abilities})
    keys.forEach{k->val value=SheetOverviewRules.score(JSONObject().put("stats",stats),k)+1;require(value<=20);stats.put(k,value)}
   }
   val picks=c.optJSONObject("nativeAdvancement")?:JSONObject();picks.put(key,choice);c.put("nativeAdvancement",picks);p.put("nativeAdvancement",picks)
  }
  c.put("stats",stats);p.put("stats",stats)
  val label=choices.joinToString(" / "){it.name+if(it.subclass.isBlank())"" else " (${it.subclass})"}
  c.put("class",label);p.put("class",label)
  val milestones=JSONArray(AdvancementRules.milestones(choices,edition));c.put("nativeClassMilestones",milestones);p.put("nativeClassMilestones",milestones)
  val progression=c.optJSONObject("progression")?:JSONObject();progression.put("classes",JSONArray(classes.toString()));c.put("progression",progression);p.put("progression",progression)
  val delta=CharacterMath.modifier(SheetOverviewRules.score(p,"CON"))-oldCon
  val hpGain=(gain+delta).coerceAtLeast(1)+delta*level+(p.optJSONObject("nativeOrigin")?.optInt("hpPerLevel")?:0)
  c.put("level",level+1);p.put("level",level+1)
  val hp=inv.optJSONObject("hp")?:JSONObject();val max=hp.optInt("max",p.optInt("hp",0));val current=hp.optInt("current",max)
  val newMax=(max+hpGain).coerceAtLeast(level+1)
  hp.put("max",newMax).put("current",if(current==0)0 else (current+hpGain).coerceIn(0,newMax));inv.put("hp",hp).put("hpMax",newMax)
  val old=SheetOverviewRules.objects(inv.optJSONArray("spellSlots"))
  val pools=StartingRules.pools(choices,edition)
  inv.put("spellSlots",JSONArray(pools.map{s->val previous=old.firstOrNull{it.optBoolean("regainOnShortRest")==s.pact&&(s.pact||it.optInt("level")==s.level)};JSONObject().put("level",s.level).put("max",s.max).put("used",(previous?.optInt("used")?:0).coerceIn(0,s.max)).put("regainOnShortRest",s.pact)}))
  inv.remove("undoSpend")
  return SheetOverviewRules.log(OriginTraits.sync(row.copy(payload=root.toString())),"Advanced ${selected.optString("name")} to $next · HP change $hpGain")
 }
}
@Composable internal fun LevelPanel(record:CharacterRecord,busy:Boolean,onChange:(CharacterRecord)->Unit){
 val c=JSONObject(record.payload).getJSONObject("character");val p=c.optJSONObject("sheet")?:c
 val classes=runCatching{SheetOverviewRules.objects(LevelRules.classes(c))}.getOrDefault(emptyList())
 var open by remember(record.id){mutableStateOf(false)}
 var index by remember(record.id){mutableStateOf(0)}
 var gain by remember(record.id){mutableStateOf("1")}
 var newClass by remember(record.id){mutableStateOf("")}
 var choice by remember(record.id){mutableStateOf("")}
 var subclass by remember(record.id){mutableStateOf("")}
 var error by remember(record.id){mutableStateOf("")}
 OutlinedButton(enabled=!busy&&classes.isNotEmpty()&&p.optInt("level",1)<20,onClick={open=true}){Text("Guided level advancement")}
 if(classes.isEmpty())Text("Imported characters without native class data require manual advancement.")
 if(open)AlertDialog(onDismissRequest={open=false},title={Text("Advance one level")},text={Column{
  classes.forEachIndexed{i,cl->FilterChip(selected=index==i,onClick={index=i;subclass="";newClass="";gain=(ClassRules.rules.getValue(cl.optString("name")).die/2+1+CharacterMath.modifier(SheetOverviewRules.score(p,"CON"))).coerceAtLeast(1).toString()},label={Text("${cl.optString("name")} ${cl.optInt("level")}")})}
  OutlinedTextField(newClass,{newClass=it},label={Text("New class (optional, exact name)")})
  OutlinedTextField(choice,{choice=it},label={Text("ASI:STR,STR or Feat:name when eligible")})
  OutlinedTextField(gain,{gain=it},label={Text("HP gain including CON")})
  OutlinedTextField(subclass,{subclass=it},label={Text("Subclass if newly eligible")})
  Text("Slot pools recalculate. Custom feat effects and new spells require manual review. Confirm milestone or XP eligibility with your DM.")
  if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
 }},confirmButton={TextButton(enabled=!busy&&gain.toIntOrNull()?.let{it in 1..30}==true,onClick={runCatching{LevelRules.advance(record,index,gain.toInt(),subclass,newClass.trim(),choice.trim())}.onSuccess{onChange(it);open=false}.onFailure{error=it.message?:"Cannot advance"}}){Text("Advance")}},dismissButton={TextButton(onClick={open=false}){Text("Cancel")}})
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
   val bytes=context.contentResolver.openInputStream(uri)?.use{input->val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192);while(true){val n=input.read(buffer);if(n<0)break;require(out.size()+n<=16777216){"Source image exceeds 16 MiB"};out.write(buffer,0,n)};out.toByteArray()}?:error("Cannot read portrait")
   val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true};BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts);require(opts.outWidth>0&&opts.outHeight>0){"Invalid image"}
   var sample=1;while(maxOf(opts.outWidth,opts.outHeight)/sample>1024)sample*=2
   val image=BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply{inSampleSize=sample})?:error("Cannot decode image")
   val out=java.io.ByteArrayOutputStream();var quality=90;do{out.reset();require(image.compress(android.graphics.Bitmap.CompressFormat.JPEG,quality,out));quality-=10}while(out.size()>262144&&quality>=10)
   image.recycle();require(out.size()<=262144){"Cannot compress portrait"}
   save(Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP));error=""
  }.onFailure{error=it.message?:"Portrait failed"}
 }
 SectionTitle("Portrait")
 bitmap?.let{Image(it.asImageBitmap(),contentDescription="Character portrait",modifier=Modifier.size(120.dp))}
 Row{TextButton(enabled=!busy,onClick={picker.launch("image/*")}){Text("Choose portrait")};if(encoded.isNotBlank())TextButton(enabled=!busy,onClick={save(null)}){Text("Remove")}}
 if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
}
