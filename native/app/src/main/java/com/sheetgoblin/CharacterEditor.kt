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

internal object CharacterMath {
 val abilities = listOf("STR","DEX","CON","INT","WIS","CHA")
 val standard = listOf(15,14,13,12,10,8)
 fun modifier(score: Int) = Math.floorDiv(score-10,2)
 fun proficiency(level: Int) = 2+(level-1)/4
 fun cost(score: Int) = listOf(0,1,2,3,4,5,7,9)[score-8]
 fun signed(value: Int) = if(value>=0) "+$value" else "$value"
}
private val skills = linkedMapOf("Acrobatics" to "DEX","Animal Handling" to "WIS","Arcana" to "INT","Athletics" to "STR","Deception" to "CHA","History" to "INT","Insight" to "WIS","Intimidation" to "CHA","Investigation" to "INT","Medicine" to "WIS","Nature" to "INT","Perception" to "WIS","Performance" to "CHA","Persuasion" to "CHA","Religion" to "INT","Sleight of Hand" to "DEX","Stealth" to "DEX","Survival" to "WIS")
private fun strings(array: JSONArray?) = (0 until (array?.length() ?: 0)).map { array!!.getString(it) }.toSet()

@Composable
internal fun CharacterEditor(record: CharacterRecord, onSave: (CharacterRecord)->Unit, onBack: ()->Unit) {
 val root = remember(record.id) { JSONObject(record.payload) }
 val character = root.getJSONObject("character")
 val sheet = character.optJSONObject("sheet") ?: character
 fun field(key: String) = sheet.optString(key,character.optString(key,""))
 var name by remember(record.id) { mutableStateOf(record.name) }
 var race by remember(record.id) { mutableStateOf(field("race")) }
 var clazz by remember(record.id) { mutableStateOf(field("class")) }
 var background by remember(record.id) { mutableStateOf(field("background")) }
 var level by remember(record.id) { mutableIntStateOf(sheet.optInt("level",character.optInt("level",1)).coerceIn(1,20)) }
 val stats = remember(record.id) { mutableStateListOf<Int>().apply { addAll(CharacterMath.abilities.map { sheet.optJSONObject("stats")?.optInt(it,10) ?: 10 }) } }
 var mode by remember(record.id) { mutableStateOf("Manual") }
 var saves by remember(record.id) { mutableStateOf(strings(sheet.optJSONArray("saveProficiencies"))) }
 var trained by remember(record.id) { mutableStateOf(strings(sheet.optJSONArray("skillProficiencies"))) }
 val inventory = root.getJSONObject("inventory")
 val oldHp = inventory.optJSONObject("hp")
 var hpMax by remember(record.id) { mutableStateOf((oldHp?.optInt("max") ?: sheet.optInt("hp",0)).toString()) }
 var hitDie by remember(record.id) { mutableIntStateOf(8) }
 val con = CharacterMath.modifier(stats[2])
 val suggestedHp = (hitDie+con).coerceAtLeast(1)+(level-1)*(hitDie/2+1+con).coerceAtLeast(1)
 val points = if(stats.all { it in 8..15 }) stats.sumOf { CharacterMath.cost(it) } else 99
 val valid = name.trim().length in 1..120 && stats.all { it in 1..30 } && hpMax.toIntOrNull()?.let { it in 0..9999 } == true && when(mode) { "Point buy" -> points<=27; "Standard" -> stats.sorted()==CharacterMath.standard.sorted(); else -> true }
 Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
   OutlinedButton(onClick=onBack) { Text("Back") }
   Button(enabled=valid,onClick={
    val copy=JSONObject(record.payload)
    val c=copy.getJSONObject("character")
    val p=c.optJSONObject("sheet") ?: c
    c.put("name",name.trim())
    p.put("name",name.trim()).put("race",race).put("class",clazz).put("background",background).put("level",level)
    val scores=p.optJSONObject("stats") ?: JSONObject()
    CharacterMath.abilities.forEachIndexed { i,k -> scores.put(k,stats[i]) }
    p.put("stats",scores).put("skillProficiencies",JSONArray(trained.toList())).put("saveProficiencies",JSONArray(saves.toList()))
    val inv=copy.getJSONObject("inventory")
    val hp=inv.optJSONObject("hp") ?: JSONObject()
    val max=hpMax.toInt()
    hp.put("current",if(hp.has("current")) hp.optInt("current").coerceIn(0,max) else max).put("max",max)
    inv.put("hp",hp)
    onSave(record.copy(name=name.trim(),payload=copy.toString()))
   }) { Text("Save character") }
  }
  Text("Identity",style=MaterialTheme.typography.headlineSmall)
  OutlinedTextField(name,{name=it},label={Text("Name")},modifier=Modifier.fillMaxWidth())
  OutlinedTextField(race,{race=it},label={Text("Ancestry / race")},modifier=Modifier.fillMaxWidth())
  OutlinedTextField(clazz,{clazz=it},label={Text("Class")},modifier=Modifier.fillMaxWidth())
  OutlinedTextField(background,{background=it},label={Text("Background")},modifier=Modifier.fillMaxWidth())
  Row { TextButton(onClick={level=(level-1).coerceAtLeast(1)}) {Text("-")}; Text("Level $level · PB "+CharacterMath.signed(CharacterMath.proficiency(level)),Modifier.padding(12.dp)); TextButton(onClick={level=(level+1).coerceAtMost(20)}) {Text("+")} }
  Text("Ability scores",style=MaterialTheme.typography.headlineSmall)
  Row { listOf("Manual","Standard","Point buy").forEach { m -> TextButton(onClick={mode=m;if(m=="Standard") CharacterMath.standard.forEachIndexed {i,v->stats[i]=v};if(m=="Point buy") stats.indices.forEach {stats[it]=8} }) {Text(m)} } }
  if(mode=="Point buy") Text("Points spent: $points / 27")
  if(mode=="Standard") Text("Swap adjacent scores to assign the standard array.")
  CharacterMath.abilities.forEachIndexed { i,k ->
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
    Text(k,Modifier.padding(12.dp))
    if(mode=="Standard") TextButton(onClick={val j=(i+1)%6;val v=stats[i];stats[i]=stats[j];stats[j]=v}) {Text("Swap")}
    else TextButton(onClick={stats[i]=(stats[i]-1).coerceAtLeast(if(mode=="Point buy") 8 else 1)}) {Text("-")}
    Text("${stats[i]} (${CharacterMath.signed(CharacterMath.modifier(stats[i]))})",Modifier.padding(12.dp))
    if(mode!="Standard") TextButton(onClick={stats[i]=(stats[i]+1).coerceAtMost(if(mode=="Point buy") 15 else 30)}) {Text("+")}
   }
  }
  Text("Combat",style=MaterialTheme.typography.headlineSmall)
  Text("Initiative: "+CharacterMath.signed(CharacterMath.modifier(stats[1])))
  Row { listOf(6,8,10,12).forEach { die -> FilterChip(selected=hitDie==die,onClick={hitDie=die},label={Text("d$die")},modifier=Modifier.padding(end=4.dp)) } }
  Text("Suggested HP (single class, fixed average): $suggestedHp")
  TextButton(onClick={hpMax=suggestedHp.toString()}) {Text("Use suggested HP")}
  OutlinedTextField(hpMax,{hpMax=it},label={Text("Maximum HP")})
  Text("Saving throws",style=MaterialTheme.typography.headlineSmall)
  CharacterMath.abilities.forEachIndexed { i,k -> Row { Checkbox(k in saves,{ checked -> saves=if(checked) saves+k else saves-k });Text("$k  "+CharacterMath.signed(CharacterMath.modifier(stats[i])+if(k in saves) CharacterMath.proficiency(level) else 0),Modifier.padding(top=12.dp)) } }
  Text("Skills",style=MaterialTheme.typography.headlineSmall)
  skills.forEach { (skill,ability) -> Row { Checkbox(skill in trained,{checked->trained=if(checked) trained+skill else trained-skill});Text("$skill  "+CharacterMath.signed(CharacterMath.modifier(stats[CharacterMath.abilities.indexOf(ability)])+if(skill in trained) CharacterMath.proficiency(level) else 0),Modifier.padding(top=12.dp)) } }
 }
}
