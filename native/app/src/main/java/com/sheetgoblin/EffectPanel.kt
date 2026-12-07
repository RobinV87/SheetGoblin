package com.sheetgoblin
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import org.json.JSONObject
import org.json.JSONArray

internal object EffectRounds {
 fun next(inv:JSONObject){
  inv.remove("nativeSavageSpent")
  OriginTimed.next(inv)
  val concentration=inv.optJSONObject("concentration")
  val expires=concentration!=null&&!concentration.isNull("rounds")&&concentration.optInt("rounds")<=1
  if(expires)inv.remove("concentration") else if(concentration!=null&&!concentration.isNull("rounds"))concentration.put("rounds",concentration.optInt("rounds")-1)
  val keep=JSONArray()
  SheetOverviewRules.objects(inv.optJSONArray("activeEffects")).forEach{e->
   if(!(expires&&e.optBoolean("concentration"))&&(e.isNull("rounds")||e.optInt("rounds")>1)){
    if(!e.isNull("rounds"))e.put("rounds",e.optInt("rounds")-1)
    keep.put(e)
   }
  }
  inv.put("activeEffects",keep)
 }
}
@Composable internal fun EffectPanel(record:CharacterRecord,busy:Boolean,onChange:(CharacterRecord)->Unit){
 val inv=JSONObject(record.payload).getJSONObject("inventory")
 val effects=SheetOverviewRules.objects(inv.optJSONArray("activeEffects"))
 var open by remember(record.id){mutableStateOf(false)}
 var index by remember(record.id){mutableStateOf(-1)}
 var name by remember(record.id){mutableStateOf("")}
 var flat by remember(record.id){mutableStateOf("0")}
 var dice by remember(record.id){mutableStateOf("")}
 var rounds by remember(record.id){mutableStateOf("")}
 var targets by remember(record.id){mutableStateOf(setOf("attack"))}
 var concentration by remember(record.id){mutableStateOf(false)}
 fun mutate(action:(JSONObject)->Unit){val root=JSONObject(record.payload);action(root.getJSONObject("inventory"));onChange(record.copy(payload=root.toString()))}
 fun edit(i:Int){index=i;val e=effects.getOrNull(i);name=e?.optString("name").orEmpty();flat=(e?.optInt("flat")?:0).toString();dice=e?.optString("dice").orEmpty();rounds=if(e==null||e.isNull("rounds"))"" else e.optInt("rounds").toString();val a=e?.optJSONArray("targets");targets=if(e==null)setOf("attack") else (0 until (a?.length()?:0)).mapNotNull{a?.optString(it)}.toSet();concentration=e?.optBoolean("concentration")?:false;open=true}
 SectionTitle("Active effects")
 OriginTimed.ids.filter{OriginTimed.active(inv,it)}.forEach{id->Text(id.removePrefix("origin:")+" · "+inv.getJSONObject("nativeOriginTimed").optInt(id)+" rounds");TextButton(enabled=!busy,onClick={mutate{OriginTimed.end(it,id)}}){Text("End effect")}}
 effects.forEachIndexed{i,e->Text("${e.optString("name")} · ${e.optString("flat")} ${e.optString("dice")} · "+if(e.isNull("rounds"))"Manual" else "${e.optInt("rounds")} rounds");Row{TextButton(enabled=!busy,onClick={edit(i)}){Text("Edit")};TextButton(enabled=!busy,onClick={mutate{it.getJSONArray("activeEffects").remove(i)}}){Text("Remove")}}}
 Row{TextButton(enabled=!busy,onClick={edit(-1)}){Text("Add effect")};TextButton(enabled=!busy,onClick={mutate{EffectRounds.next(it)}}){Text("Next round")}}
 if(open)AlertDialog(onDismissRequest={open=false},title={Text("Effect")},text={Column{
  OutlinedTextField(name,{name=it},label={Text("Name")})
  OutlinedTextField(flat,{flat=it},label={Text("Flat bonus")})
  OutlinedTextField(dice,{dice=it},label={Text("Dice (e.g. 1d4)")})
  OutlinedTextField(rounds,{rounds=it},label={Text("Rounds (blank = manual)")})
  listOf("attack","save","check","initiative","ac").forEach{k->Row{Checkbox(k in targets,{targets=if(it)targets+k else targets-k});Text(k)}}
  Row{Checkbox(concentration,{concentration=it});Text("Ends with concentration")}
 }},confirmButton={TextButton(enabled=!busy&&name.isNotBlank()&&targets.isNotEmpty()&&flat.toIntOrNull()?.let{it in -99..99}==true&&(rounds.isBlank()||rounds.toIntOrNull()?.let{it in 1..999}==true)&&(dice.isBlank()||("ac" !in targets&&dice.matches(Regex("[+-]?[1-9][0-9]?d(4|6|8|10|12|20|100)")))),onClick={mutate{i->val a=i.optJSONArray("activeEffects")?:JSONArray().also{i.put("activeEffects",it)};val e=if(index<0)JSONObject() else a.getJSONObject(index);e.put("name",name.trim()).put("flat",flat.toInt()).put("dice",dice).put("rounds",rounds.toIntOrNull()?:JSONObject.NULL).put("targets",JSONArray(targets.toList())).put("concentration",concentration);if(index<0)a.put(e)};open=false}){Text("Save")}},dismissButton={TextButton(onClick={open=false}){Text("Cancel")}})
}
