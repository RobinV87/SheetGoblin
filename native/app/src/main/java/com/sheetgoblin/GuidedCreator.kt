package com.sheetgoblin

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import org.json.JSONArray
import kotlin.random.Random

internal object CreatorRules {
 fun roll(random: Random = Random.Default): Int = List(4) { random.nextInt(1,7) }.sorted().drop(1).sum()
 fun validScores(mode: String, scores: List<Int>): Boolean = scores.size == 6 && when(mode) {
  "Standard" -> scores.sorted() == CharacterMath.standard.sorted()
  "Point buy" -> scores.all { it in 8..15 } && scores.sumOf { CharacterMath.cost(it) } <= 27
  "Rolled" -> scores.all { it in 3..18 }
  else -> false
 }
 fun record(name: String, race: String, clazz: String, background: String, scores: List<Int>, mode: String): CharacterRecord {
  require(name.trim().length in 1..120 && race.isNotBlank() && clazz.isNotBlank() && background.isNotBlank())
  require(validScores(mode,scores))
  val stats = JSONObject()
  CharacterMath.abilities.forEachIndexed { index, key -> stats.put(key,scores[index]) }
  val character = JSONObject().put("name",name.trim()).put("race",race.trim()).put("class",clazz.trim())
   .put("background",background.trim()).put("level",1).put("xp",0).put("stats",stats)
   .put("nativeAbilityMode",mode)
  return CharacterRecord(name=name.trim(),payload=JSONObject().put("character",character).put("inventory",JSONObject()).toString())
 }
}

@Composable
internal fun GuidedCreator(busy: Boolean, onCreate: (CharacterRecord, () -> Unit) -> Unit, onBack: () -> Unit) {
 val context = LocalContext.current
 val prefs = remember { context.getSharedPreferences("creator_draft",Context.MODE_PRIVATE) }
 val draft = remember { runCatching { JSONObject(prefs.getString("draft","{}") ?: "{}") }.getOrDefault(JSONObject()) }
 var step by remember { mutableIntStateOf(draft.optInt("step").coerceIn(0,3)) }
 var name by remember { mutableStateOf(draft.optString("name")) }
 var race by remember { mutableStateOf(draft.optString("race")) }
 var clazz by remember { mutableStateOf(draft.optString("class")) }
 var background by remember { mutableStateOf(draft.optString("background")) }
 var mode by remember { mutableStateOf(draft.optString("mode","Standard")) }
 var scores by remember { mutableStateOf(draft.optJSONArray("scores")?.let { a -> List(a.length()) { a.optInt(it) } }?.takeIf { it.size==6 } ?: CharacterMath.standard) }
 var confirmReset by remember { mutableStateOf(false) }
 var error by remember { mutableStateOf("") }
 fun persist() {
  val data = JSONObject().put("step",step).put("name",name).put("race",race).put("class",clazz)
   .put("background",background).put("mode",mode).put("scores",JSONArray(scores))
  prefs.edit().putString("draft",data.toString()).apply()
 }
 fun swap(index: Int) { scores=scores.toMutableList().apply { val old=this[index];this[index]=this[index+1];this[index+1]=old };persist() }
 val validIdentity=name.trim().length in 1..120
 val validProfile=race.isNotBlank()&&clazz.isNotBlank()&&background.isNotBlank()
 val validStats=CreatorRules.validScores(mode,scores)
 Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
   TextButton(enabled=!busy,onClick={persist();onBack()}) { Text("Save draft & exit") }
   TextButton(enabled=!busy,onClick={confirmReset=true}) { Text("Reset draft") }
  }
  Text("Create adventurer",style=MaterialTheme.typography.headlineSmall)
  Text("Step ${step+1} of 4 · "+listOf("Identity","Origins","Ability scores","Review")[step])
  LinearProgressIndicator(progress={ (step+1)/4f },modifier=Modifier.fillMaxWidth())
  when(step) {
   0 -> { OutlinedTextField(name,{name=it;persist()},label={Text("Character name")},singleLine=true,modifier=Modifier.fillMaxWidth()) }
   1 -> {
    OutlinedTextField(race,{race=it;persist()},label={Text("Ancestry / race")},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(clazz,{clazz=it;persist()},label={Text("Class")},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(background,{background=it;persist()},label={Text("Background")},modifier=Modifier.fillMaxWidth())
    Text("Custom entries for now. Class rules and catalogs arrive in the next stage.")
   }
   2 -> {
    listOf("Standard","Point buy","Rolled").forEach { option ->
     FilterChip(selected=mode==option,onClick={if(mode!=option){mode=option;scores=when(option){"Standard"->CharacterMath.standard;"Point buy"->List(6){8};else->List(6){CreatorRules.roll()}};persist()}},label={Text(option)})
    }
    if(mode=="Rolled") OutlinedButton(onClick={scores=List(6){CreatorRules.roll()};persist()}) { Text("Roll 4d6, drop lowest") }
    if(mode=="Point buy") Text("Points spent: ${scores.sumOf { CharacterMath.cost(it.coerceIn(8,15)) }} / 27")
    CharacterMath.abilities.forEachIndexed { i, key ->
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
      Text("$key  ${scores[i]} (${CharacterMath.signed(CharacterMath.modifier(scores[i]))})")
      if(mode=="Point buy") Row {
       TextButton(enabled=scores[i]>8,onClick={scores=scores.toMutableList().apply{this[i]--};persist()}) { Text("-") }
       TextButton(enabled=scores[i]<15 && scores.sumOf{CharacterMath.cost(it)}-CharacterMath.cost(scores[i])+CharacterMath.cost(scores[i]+1)<=27,onClick={scores=scores.toMutableList().apply{this[i]++};persist()}) { Text("+") }
      } else if(i<5) TextButton(onClick={swap(i)}) { Text("Swap below") }
     }
    }
   }
   3 -> {
    Text(name,style=MaterialTheme.typography.titleLarge)
    Text("$race · $clazz · $background · Level 1")
    CharacterMath.abilities.forEachIndexed { i,key -> Text("$key: ${scores[i]}") }
    Text("HP, proficiencies, equipment and spells must be configured manually until the next stages.")
   }
  }
  if(error.isNotEmpty()) Text(error,color=MaterialTheme.colorScheme.error)
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
   OutlinedButton(enabled=step>0&&!busy,onClick={step--;persist()}) { Text("Previous") }
   Button(enabled=!busy&&when(step){0->validIdentity;1->validProfile;2->validStats;else->validIdentity&&validProfile&&validStats},onClick={
    if(step<3){step++;persist()} else {
     try { onCreate(CreatorRules.record(name,race,clazz,background,scores,mode)) { prefs.edit().remove("draft").apply() } }
     catch(e:Exception){error=e.message?:"Invalid character"}
    }
   }) { Text(if(step==3)"Create character" else "Next") }
  }
 }
 if(confirmReset) AlertDialog(onDismissRequest={confirmReset=false},title={Text("Discard draft?")},text={Text("All unfinished character choices will be cleared.")},confirmButton={TextButton(onClick={step=0;name="";race="";clazz="";background="";mode="Standard";scores=CharacterMath.standard;persist();confirmReset=false}){Text("Discard")}},dismissButton={TextButton(onClick={confirmReset=false}){Text("Cancel")}})
}
