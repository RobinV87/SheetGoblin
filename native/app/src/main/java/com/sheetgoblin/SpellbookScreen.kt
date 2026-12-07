package com.sheetgoblin
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import org.json.JSONArray
import java.util.UUID

internal object SpellMath {
 fun eligible(spell:Int,slot:Int,used:Int,max:Int)=spell in 1..9 && slot in spell..9 && used in 0 until max
 fun dc(mod:Int,pb:Int)=8+mod+pb
}
@Composable internal fun SpellbookScreen(record:CharacterRecord,busy:Boolean,onChange:(CharacterRecord)->Unit,onBack:()->Unit){
 val root=remember(record.payload){JSONObject(record.payload)}
 val inv=root.getJSONObject("inventory")
 val c=root.getJSONObject("character");val p=c.optJSONObject("sheet")?:c
 fun array(i:JSONObject,k:String)=i.optJSONArray(k)?:JSONArray().also{i.put(k,it)}
 fun list(k:String):List<JSONObject>{val a=inv.optJSONArray(k)?:JSONArray();return (0 until a.length()).map{a.getJSONObject(it)}}
 val spells=list("spells");val slots=list("spellSlots");val resources=list("combatResources")
 var error by remember{mutableStateOf("")}
 var query by remember{mutableStateOf("")};var preparedOnly by remember{mutableStateOf(false)}
 var name by remember{mutableStateOf("")};var description by remember{mutableStateOf("")};var level by remember{mutableStateOf("0")}
 var ritual by remember{mutableStateOf(false)};var concentration by remember{mutableStateOf(false)}
 var edit by remember{mutableStateOf<Int?>(null)}
 var slotLevel by remember{mutableStateOf("1")};var slotMax by remember{mutableStateOf("2")};var pact by remember{mutableStateOf(false)}
 var resourceName by remember{mutableStateOf("")};var resourceMax by remember{mutableStateOf("1")};var recharge by remember{mutableStateOf("long")}
 var pending by remember{mutableStateOf<Pair<Int,Int>?>(null)}
 var deletion by remember{mutableStateOf<Pair<String,Int>?>(null)}
 fun mutate(action:(JSONObject)->Unit){if(busy)return;try{val copy=JSONObject(record.payload);action(copy.getJSONObject("inventory"));onChange(record.copy(payload=copy.toString()));error=""}catch(e:Exception){error=e.message?:"Change failed"}}
 fun log(i:JSONObject,msg:String){val old=array(i,"rollLog");val next=JSONArray().put(JSONObject().put("id",UUID.randomUUID().toString()).put("text",msg).put("at",System.currentTimeMillis()));for(j in 0 until minOf(old.length(),99))next.put(old.get(j));i.put("rollLog",next)}
 fun end(i:JSONObject){i.remove("concentration");val effects=i.optJSONArray("activeEffects")?:return;val keep=JSONArray();for(j in 0 until effects.length()){val e=effects.getJSONObject(j);if(!e.optBoolean("concentration"))keep.put(e)};i.put("activeEffects",keep)}
 fun concentrating(s:JSONObject)=s.optBoolean("concentration")||s.optString("duration").startsWith("concentration",true)
 fun cast(index:Int,slotIndex:Int){mutate{i->
  val s=array(i,"spells").getJSONObject(index);val l=s.optInt("level")
  val method=when(slotIndex){-3->{val resource=OriginMagic.free(i,s)?:error("No innate use");require(resource.optInt("remaining")>0);resource.put("remaining",resource.optInt("remaining")-1);"innate free use"};-1->{require(l==0);"cantrip"};-2->{require(s.optBoolean("ritual")&&l>0);"ritual"};else->{val slot=array(i,"spellSlots").getJSONObject(slotIndex);require(OriginMagic.slotAllowed(s)&&!s.optBoolean("ritualOnly")&&SpellMath.eligible(l,slot.optInt("level"),slot.optInt("used"),slot.optInt("max"))){"Slot unavailable"};slot.put("used",slot.optInt("used")+1);"level ${slot.optInt("level")} slot"}}
  if(concentrating(s)){end(i);i.put("concentration",JSONObject().put("name",s.optString("name")).put("rounds",JSONObject.NULL))}
  i.remove("undoSpend");log(i,"Cast ${s.optString("name")} · $method")
 }}
 fun request(index:Int,slot:Int){if(concentrating(spells[index])&&inv.optJSONObject("concentration")!=null)pending=index to slot else cast(index,slot)}
 fun reset(){edit=null;name="";description="";level="0";ritual=false;concentration=false}
 val pb=CharacterMath.proficiency(p.optInt("level",1).coerceIn(1,20))
 var ability by remember{mutableStateOf(inv.optString("nativeCastingAbility","INT"))}
 val mod=CharacterMath.modifier(p.optJSONObject("stats")?.optInt(ability,10)?:10)
 Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
  OutlinedButton(enabled=!busy,onClick=onBack){Text("Combat dashboard")}
  Text("Spellbook & resources",style=MaterialTheme.typography.headlineMedium)
  if(error.isNotEmpty())Text(error,color=MaterialTheme.colorScheme.error)
  Row{listOf("INT","WIS","CHA").forEach{k->FilterChip(selected=ability==k,onClick={ability=k;mutate{it.put("nativeCastingAbility",k)}},enabled=!busy,label={Text(k)},modifier=Modifier.padding(end=4.dp))}}
  Text("Spell attack ${CharacterMath.signed(mod+pb)} · Save DC ${SpellMath.dc(mod,pb)}")
  inv.optJSONObject("concentration")?.let{active->Text("Concentrating: ${active.optString("name")}");OutlinedButton(enabled=!busy,onClick={mutate{end(it);log(it,"Ended concentration")}}){Text("End concentration")}}
  SectionTitle("Spell slots")
  slots.forEachIndexed{index,s->Card(Modifier.fillMaxWidth()){Column(Modifier.padding(10.dp)){
   Text("Level ${s.optInt("level")} · ${s.optInt("max")-s.optInt("used")} / ${s.optInt("max")} available"+if(s.optBoolean("regainOnShortRest"))" · Pact" else "")
   Row{TextButton(enabled=!busy&&s.optInt("used")<s.optInt("max"),onClick={mutate{val x=array(it,"spellSlots").getJSONObject(index);x.put("used",x.optInt("used")+1);it.remove("undoSpend")}}){Text("Spend")};TextButton(enabled=!busy&&s.optInt("used")>0,onClick={mutate{val x=array(it,"spellSlots").getJSONObject(index);x.put("used",x.optInt("used")-1);it.remove("undoSpend")}}){Text("Restore")};TextButton(enabled=!busy,onClick={deletion="spellSlots" to index}){Text("Remove")}}
  }}}
  OutlinedTextField(slotLevel,{slotLevel=it},label={Text("Slot level (1–9)")})
  OutlinedTextField(slotMax,{slotMax=it},label={Text("Maximum slots")})
  Row{Checkbox(pact,{pact=it});Text("Recharge on short rest",Modifier.padding(top=12.dp))}
  Button(enabled=!busy&&slotLevel.toIntOrNull()?.let{it in 1..9}==true&&slotMax.toIntOrNull()?.let{it in 1..99}==true,onClick={mutate{array(it,"spellSlots").put(JSONObject().put("level",slotLevel.toInt()).put("max",slotMax.toInt()).put("used",0).put("regainOnShortRest",pact))}}){Text("Add slot pool")}
  SectionTitle("Known spells")
  OutlinedTextField(query,{query=it},label={Text("Search spells")})
  Row{Checkbox(preparedOnly,{preparedOnly=it});Text("Prepared only",Modifier.padding(top=12.dp))}
  spells.forEachIndexed{index,s->if(s.optString("name").contains(query,true)&&(!preparedOnly||s.optBoolean("prepared"))){Card(Modifier.fillMaxWidth()){Column(Modifier.padding(10.dp)){
   Text(s.optString("name"),style=MaterialTheme.typography.titleMedium)
   val sourceAbility=LoadoutRules.spellAbility(s,ability)
   val sourceMod=CharacterMath.modifier(p.optJSONObject("stats")?.optInt(sourceAbility,10)?:10)
   Text("$sourceAbility · Attack ${CharacterMath.signed(sourceMod+pb)} · DC ${8+sourceMod+pb}")
   Text(if(s.optInt("level")==0)"Cantrip" else "Level ${s.optInt("level")}")
   Text(s.optString("description"))
   Row{TextButton(enabled=!busy,onClick={mutate{val x=array(it,"spells").getJSONObject(index);x.put("prepared",!x.optBoolean("prepared"))}}){Text(if(s.optBoolean("prepared"))"Unprepare" else "Prepare")};TextButton(enabled=!busy&&!s.optBoolean("nativeOriginSpell"),onClick={edit=index;name=s.optString("name");description=s.optString("description");level=s.optInt("level").toString();ritual=s.optBoolean("ritual");concentration=concentrating(s)}){Text("Edit")};TextButton(enabled=!busy&&!s.optBoolean("nativeOriginSpell"),onClick={deletion="spells" to index}){Text("Remove")}}
   if(s.optInt("level")==0)OutlinedButton(enabled=!busy,onClick={request(index,-1)}){Text("Cast cantrip")}
   if(s.optBoolean("ritual")&&s.optInt("level")>0)OutlinedButton(enabled=!busy,onClick={request(index,-2)}){Text("Cast ritual")}
   if((OriginMagic.free(inv,s)?.optInt("remaining")?:0)>0)OutlinedButton(enabled=!busy,onClick={request(index,-3)}){Text("Cast innate free use")}
   slots.forEachIndexed{j,slot->if(OriginMagic.slotAllowed(s)&&!s.optBoolean("ritualOnly")&&SpellMath.eligible(s.optInt("level"),slot.optInt("level"),slot.optInt("used"),slot.optInt("max")))OutlinedButton(enabled=!busy,onClick={request(index,j)}){Text("Cast using level ${slot.optInt("level")}"+if(slot.optBoolean("regainOnShortRest"))" pact slot" else " slot")}}
  }}}}
  Text(if(edit==null)"Add custom spell" else "Edit spell",style=MaterialTheme.typography.titleLarge)
  OutlinedTextField(name,{name=it},label={Text("Spell name")})
  OutlinedTextField(level,{level=it},label={Text("Level (0–9)")})
  OutlinedTextField(description,{description=it},label={Text("Description")})
  Row{Checkbox(ritual,{ritual=it});Text("Ritual",Modifier.padding(top=12.dp));Checkbox(concentration,{concentration=it});Text("Concentration",Modifier.padding(top=12.dp))}
  Button(enabled=!busy&&name.isNotBlank()&&level.toIntOrNull()?.let{it in 0..9}==true,onClick={mutate{val a=array(it,"spells");val index=edit;val s=if(index==null)JSONObject().put("prepared",false) else a.getJSONObject(index);s.put("name",name.trim()).put("level",level.toInt()).put("description",description).put("ritual",ritual).put("concentration",concentration);if(index==null)a.put(s)};if(error.isEmpty())reset()}){Text("Save spell")}
  if(edit!=null)TextButton(onClick={reset()}){Text("Cancel edit")}
  SectionTitle("Class & origin resources")
  resources.forEachIndexed{index,r->Card(Modifier.fillMaxWidth()){Column(Modifier.padding(10.dp)){
   val unlimited=r.isNull("max");Text("${r.optString("name")} · "+if(unlimited)"Unlimited" else "${r.optInt("remaining")} / ${r.optInt("max")}")
   Text("Recharge: ${r.optString("recharge")}")
   if(r.optString("description").isNotBlank())Text(r.optString("description"))
   if(r.optString("id") in OriginActions.supported)OutlinedButton(enabled=!busy&&r.optInt("remaining")>0,onClick={mutate{val c=JSONObject(record.payload).getJSONObject("character");log(it,OriginActions.use(it,r.optString("id"),CharacterMath.proficiency(c.optInt("level",1))))}}){Text("Resolve racial action")}
   Row{TextButton(enabled=!busy&&(unlimited||r.optInt("remaining")>0),onClick={mutate{val x=array(it,"combatResources").getJSONObject(index);if(!unlimited)x.put("remaining",x.optInt("remaining")-1).put("canUndo",false);it.remove("undoSpend");log(it,"Used ${x.optString("name")}")}}){Text("Use")};TextButton(enabled=!busy&&!unlimited&&r.optInt("remaining")<r.optInt("max"),onClick={mutate{val x=array(it,"combatResources").getJSONObject(index);x.put("remaining",x.optInt("remaining")+1).put("canUndo",false);it.remove("undoSpend")}}){Text("Restore")};TextButton(enabled=!busy&&!r.optString("id").startsWith("origin:"),onClick={deletion="combatResources" to index}){Text("Remove")}}
  }}}
  OutlinedTextField(resourceName,{resourceName=it},label={Text("Resource name")})
  OutlinedTextField(resourceMax,{resourceMax=it},label={Text("Maximum uses (blank = unlimited)")})
  Row{listOf("short","long","manual").forEach{k->FilterChip(selected=recharge==k,onClick={recharge=k},label={Text(k)},modifier=Modifier.padding(end=4.dp))}}
  Button(enabled=!busy&&resourceName.isNotBlank()&&(resourceMax.isBlank()||resourceMax.toIntOrNull()?.let{it in 1..999}==true),onClick={mutate{val max=resourceMax.toIntOrNull();array(it,"combatResources").put(JSONObject().put("id",UUID.randomUUID().toString()).put("name",resourceName.trim()).put("max",max?:JSONObject.NULL).put("remaining",max?:JSONObject.NULL).put("recharge",recharge).put("dice","").put("canUndo",false))};resourceName=""}){Text("Add resource")}
 }
 pending?.let{(index,slot)->AlertDialog(onDismissRequest={pending=null},title={Text("Replace concentration?")},text={Text("Your existing concentration and linked effects will end.")},confirmButton={TextButton(enabled=!busy,onClick={cast(index,slot);pending=null}){Text("Cast")}},dismissButton={TextButton(onClick={pending=null}){Text("Cancel")}})}
 deletion?.let{(key,index)->AlertDialog(onDismissRequest={deletion=null},title={Text("Remove entry?")},confirmButton={TextButton(enabled=!busy,onClick={mutate{array(it,key).remove(index);it.remove("undoSpend")};deletion=null;reset()}){Text("Remove")}},dismissButton={TextButton(onClick={deletion=null}){Text("Cancel")}})}
}
