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
import kotlin.random.Random

internal data class Health(val current:Int,val max:Int,val temp:Int) {
 fun damage(n:Int):Health { require(n>=0); return copy(current=(current-(n-temp).coerceAtLeast(0)).coerceAtLeast(0),temp=(temp-n).coerceAtLeast(0)) }
 fun heal(n:Int):Health { require(n>=0); return copy(current=(current.toLong()+n).coerceAtMost(max.toLong()).toInt()) }
}
@Composable internal fun CombatDashboard(record:CharacterRecord,busy:Boolean,onChange:(CharacterRecord)->Unit,onEdit:()->Unit,onBack:()->Unit,onInventory:()->Unit,onSpellbook:()->Unit,onJournal:()->Unit) {
 val root=remember(record.payload){JSONObject(record.payload)}
 val character=root.getJSONObject("character")
 val profile=character.optJSONObject("sheet")?:character
 val inv=root.getJSONObject("inventory")
 val hp=inv.optJSONObject("hp")?:JSONObject()
 val max=hp.optInt("max",profile.optInt("hp",0)).coerceAtLeast(0)
 val health=Health(hp.optInt("current",max).coerceIn(0,max),max,hp.optInt("temp",0).coerceAtLeast(0))
 var amount by remember(record.id){mutableStateOf("1")}
 var condition by remember(record.id){mutableStateOf("")}
 var ac by remember(record.id){mutableStateOf(inv.optJSONObject("armorClass")?.optInt("value",profile.optInt("ac",10))?.toString()?:profile.optInt("ac",10).toString())}
 var speed by remember(record.id){mutableStateOf(profile.optString("speed","30"))}
 var mode by remember(record.id){mutableStateOf("Normal")}
 var roll by remember(record.id){mutableStateOf("")}
 var rest by remember(record.id){mutableStateOf("")}
 val stats=profile.optJSONObject("stats")
 val level=profile.optInt("level",1).coerceIn(1,20)
 val pb=CharacterMath.proficiency(level)
 fun mod(k:String)=CharacterMath.modifier(stats?.optInt(k,10)?:10)
 fun change(action:(JSONObject,JSONObject)->Unit){
  val copy=JSONObject(record.payload)
  action(copy.getJSONObject("character"),copy.getJSONObject("inventory"))
  onChange(record.copy(payload=copy.toString()))
 }
 fun setHealth(h:Health){change{_,i->val obj=i.optJSONObject("hp")?:JSONObject();obj.put("current",h.current).put("max",h.max).put("temp",h.temp);i.put("hp",obj)}}
 fun check(label:String,bonus:Int){
  val a=Random.nextInt(1,21);val b=if(mode=="Normal") a else Random.nextInt(1,21)
  val kept=when(mode){"Advantage"->maxOf(a,b);"Disadvantage"->minOf(a,b);else->a}
  val result="$label: ${kept+bonus} (d20: $a"+(if(mode=="Normal") "" else ", $b; kept $kept")+", modifier ${CharacterMath.signed(bonus)})"
  roll=result
  change{_,i->val old=i.optJSONArray("rollLog")?:JSONArray();val log=JSONArray().put(JSONObject().put("id",java.util.UUID.randomUUID().toString()).put("text",result).put("at",System.currentTimeMillis()));for(j in 0 until minOf(old.length(),99))log.put(old.get(j));i.put("rollLog",log)}
 }
 val n=amount.toIntOrNull()?.takeIf{it in 0..9999}
 val death=inv.optJSONObject("deathSaves")?:JSONObject()
 val conditions=inv.optJSONArray("conditions")?:JSONArray()
 val saves=profile.optJSONArray("saveProficiencies")?:JSONArray()
 val skills=profile.optJSONArray("skillProficiencies")?:JSONArray()
 fun contains(a:JSONArray,s:String)=(0 until a.length()).any{a.optString(it).equals(s,true)}
 Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("Combat",style=MaterialTheme.typography.headlineMedium);OutlinedButton(onClick=onEdit,enabled=!busy){Text("Edit sheet")}}
  Text("Level $level · ${profile.optString("class")} · PB +$pb")
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){StatTile("Armor class",LoadoutRules.effectiveAc(inv,mod("DEX"),inv.optJSONObject("armorClass")?.optInt("value",profile.optInt("ac",10))?:profile.optInt("ac",10)).toString(),Modifier.weight(1f));StatTile("Initiative",CharacterMath.signed(mod("DEX")),Modifier.weight(1f));StatTile("Speed",profile.optString("speed","30")+" ft",Modifier.weight(1f))}
  CharacterMath.abilities.chunked(3).forEach{group->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){group.forEach{k->StatTile(k,"${stats?.optInt(k,10)?:10} (${CharacterMath.signed(mod(k))})",Modifier.weight(1f))}}}
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(enabled=!busy,onClick={rest="short"}){Text("Short rest")};OutlinedButton(enabled=!busy,onClick={rest="long"}){Text("Long rest")}}
  Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text("Hit points",style=MaterialTheme.typography.titleMedium)
   Text("${health.current} / ${health.max}",style=MaterialTheme.typography.headlineLarge)
   LinearProgressIndicator(progress={if(max>0)health.current.toFloat()/max else 0f},modifier=Modifier.fillMaxWidth())
   Text("Temporary HP: ${health.temp}")
   OutlinedTextField(amount,{amount=it},label={Text("Amount")},singleLine=true)
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(enabled=!busy&&n!=null,onClick={setHealth(health.damage(n!!))}){Text("Damage")};Button(enabled=!busy&&n!=null,onClick={setHealth(health.heal(n!!))}){Text("Heal")}}
   OutlinedButton(enabled=!busy&&n!=null,onClick={setHealth(health.copy(temp=n!!))}){Text("Set temporary HP")}
  }}
  Text("Effective AC: ${LoadoutRules.effectiveAc(inv,mod("DEX"),ac.toIntOrNull()?:10)} (equipped armor and bonuses)")
  SectionTitle("Combat stats")
  OutlinedTextField(ac,{ac=it},label={Text("Base armor class")})
  OutlinedTextField(speed,{speed=it},label={Text("Speed (ft)")})
  OutlinedButton(enabled=!busy&&ac.toIntOrNull()?.let{it in 0..99}==true&&speed.toIntOrNull()?.let{it in 0..999}==true,onClick={change{c,i->val p=c.optJSONObject("sheet")?:c;p.put("speed",speed.toInt());val armor=i.optJSONObject("armorClass")?:JSONObject();armor.put("value",ac.toInt());i.put("armorClass",armor);i.put("nativeAutoAc",false)}}){Text("Save combat stats")}
  Text("Initiative ${CharacterMath.signed(mod("DEX"))}")
  SectionTitle("Death saves")
  for(k in listOf("successes","failures")){
   Row{Text("$k: ${death.optInt(k)} / 3",Modifier.weight(1f));TextButton(enabled=!busy,onClick={change{_,i->val d=i.optJSONObject("deathSaves")?:JSONObject();d.put(k,(d.optInt(k)+1).coerceAtMost(3));i.put("deathSaves",d)}}){Text("+")}}
  }
  OutlinedButton(enabled=!busy,onClick={change{_,i->val d=i.optJSONObject("deathSaves")?:JSONObject();d.put("successes",0).put("failures",0);i.put("deathSaves",d)}}){Text("Reset death saves")}
  SectionTitle("Conditions")
  for(j in 0 until conditions.length()){Row{Text(conditions.optString(j),Modifier.weight(1f));TextButton(enabled=!busy,onClick={change{_,i->i.optJSONArray("conditions")?.remove(j)}}){Text("Remove")}}}
  OutlinedTextField(condition,{condition=it},label={Text("Condition")})
  Button(enabled=!busy&&condition.isNotBlank()&&condition.length<=80,onClick={change{_,i->val a=i.optJSONArray("conditions")?:JSONArray();a.put(condition.trim());i.put("conditions",a)};condition=""}){Text("Add condition")}
  SectionTitle("Roll checks")
  Row{listOf("Normal","Advantage","Disadvantage").forEach{m->TextButton(onClick={mode=m}){Text(if(mode==m)"[$m]" else m)}}}
  if(roll.isNotEmpty())Text(roll,style=MaterialTheme.typography.titleMedium)
  OutlinedButton(enabled=!busy,onClick={check("Initiative",mod("DEX"))}){Text("Roll initiative")}
  CharacterMath.abilities.forEach{k->Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(enabled=!busy,onClick={check("$k check",mod(k))}){Text("$k check")};OutlinedButton(enabled=!busy,onClick={check("$k save",mod(k)+if(contains(saves,k))pb else 0)}){Text("$k save")}}}
  val skillMap=mapOf("Acrobatics" to "DEX","Animal Handling" to "WIS","Arcana" to "INT","Athletics" to "STR","Deception" to "CHA","History" to "INT","Insight" to "WIS","Intimidation" to "CHA","Investigation" to "INT","Medicine" to "WIS","Nature" to "INT","Perception" to "WIS","Performance" to "CHA","Persuasion" to "CHA","Religion" to "INT","Sleight of Hand" to "DEX","Stealth" to "DEX","Survival" to "WIS")
  var showSkills by remember { mutableStateOf(false) }
  OutlinedButton(onClick={showSkills=!showSkills}){Text(if(showSkills)"Hide skills" else "Show all skills")}
  if(showSkills)skillMap.forEach{(s,k)->OutlinedButton(enabled=!busy,onClick={check(s,mod(k)+if(contains(skills,s))pb else 0)}){Text(s)}}

  if(rest.isNotEmpty())AlertDialog(onDismissRequest={rest=""},title={Text("Confirm $rest rest")},text={Text(if(rest=="long")"Restore HP and eligible resources. Clear temporary HP." else "Recharge short-rest resources. Apply hit-die healing manually.")},confirmButton={TextButton(onClick={
   val long=rest=="long";change{_,i->
    if(long){val h=i.optJSONObject("hp")?:JSONObject();h.put("current",max).put("max",max).put("temp",0);i.put("hp",h);val d=i.optJSONObject("deathSaves")?:JSONObject();d.put("successes",0).put("failures",0);i.put("deathSaves",d)}
    val resources=i.optJSONArray("combatResources")?:JSONArray()
    for(j in 0 until resources.length()){val r=resources.optJSONObject(j)?:continue;val recharge=r.optString("recharge");if(!r.isNull("max")&&(recharge=="short"||(long&&recharge=="long"))){r.put("remaining",r.optInt("max")).put("canUndo",false)}}
    val slots=i.optJSONArray("spellSlots")?:JSONArray()
    for(j in 0 until slots.length()){val slot=slots.optJSONObject(j)?:continue;if(long||slot.optBoolean("regainOnShortRest"))slot.put("used",0)}
    i.remove("undoSpend")
   };rest=""
  }){Text("Confirm")}},dismissButton={TextButton(onClick={rest=""}){Text("Cancel")}})
  SectionTitle("Recent rolls")
  val log=inv.optJSONArray("rollLog")?:JSONArray()
  for(j in 0 until minOf(log.length(),10))Text(log.optJSONObject(j)?.optString("text")?:"")
 }
}
