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
 fun withClasses(row:CharacterRecord,classes:List<ClassChoice>,scores:List<Int>,edition:String):CharacterRecord {
  require(edition in listOf("2014","2024") && ClassRules.valid(classes,scores))
  val root=JSONObject(row.payload)
  val c=root.getJSONObject("character")
  val level=classes.sumOf{it.level}
  val hp=ClassRules.hp(classes,scores[2])
  c.put("level",level).put("nativeRuleset",edition).put("class",classes.joinToString(" / "){it.name})
   .put("nativeClasses",JSONArray(classes.map{JSONObject().put("name",it.name).put("level",it.level).put("subclass",if(it.level>=ClassRules.subclassLevel(it.name,edition))it.subclass else "")}))
   .put("saveProficiencies",JSONArray(ClassRules.saves(classes,edition))).put("hp",hp)
  root.getJSONObject("inventory").put("hp",JSONObject().put("current",hp).put("max",hp).put("temp",0))
  return row.copy(payload=root.toString())
 }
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
 var step by remember { mutableIntStateOf(draft.optInt("step").coerceIn(0,5)) }
 var name by remember { mutableStateOf(draft.optString("name")) }
 var race by remember { mutableStateOf(draft.optString("race")) }
 var customOrigin by remember { mutableStateOf(draft.optBoolean("customOrigin",draft.optString("race").isNotBlank() && OriginRules.find(draft.optString("edition","2014"),draft.optString("race"))==null)) }
 var extraLanguages by remember { mutableStateOf(draft.optString("extraLanguages")) }
 var skilled by remember { mutableStateOf(draft.optJSONArray("skilled")?.let{a->(0 until a.length()).map{a.optString(it)}.toSet()}?:emptySet()) }
 var miList by remember { mutableStateOf(draft.optString("miList","Wizard")) }
 var miA by remember { mutableStateOf(draft.optString("miA")) }
 var miB by remember { mutableStateOf(draft.optString("miB")) }
 var miSpell by remember { mutableStateOf(draft.optString("miSpell")) }
 var originFeat by remember { mutableStateOf(draft.optString("originFeat")) }
 var originAbility by remember { mutableStateOf(draft.optString("originAbility","CHA")) }
 var originCantrip by remember { mutableStateOf(draft.optString("originCantrip")) }
 var originTool by remember { mutableStateOf(draft.optString("originTool")) }
 var originOption by remember { mutableStateOf(draft.optString("originOption")) }
 var originSize by remember { mutableStateOf(draft.optString("originSize","Medium")) }
 var racialSkills by remember { mutableStateOf(draft.optJSONArray("racialSkills")?.let{a->(0 until a.length()).map{a.getString(it)}.toSet()}?:emptySet()) }
 var clazz by remember { mutableStateOf(draft.optString("class")) }
 var edition by remember { mutableStateOf(draft.optString("edition","2014")) }
 var primaryLevel by remember { mutableIntStateOf(draft.optInt("primaryLevel",1).coerceIn(1,20)) }
 var subclass by remember { mutableStateOf(draft.optString("subclass")) }
 var extra by remember { mutableStateOf(draft.optString("extra")) }
 var extraLevel by remember { mutableIntStateOf(draft.optInt("extraLevel",1).coerceIn(1,19)) }
 var extraSubclass by remember { mutableStateOf(draft.optString("extraSubclass")) }
 val classes=listOf(ClassChoice(clazz,primaryLevel,subclass)) + if(extra.isBlank()) emptyList() else listOf(ClassChoice(extra,extraLevel,extraSubclass))
 var background by remember { mutableStateOf(draft.optString("background")) }
 var mode by remember { mutableStateOf(draft.optString("mode","Standard")) }
 var scores by remember { mutableStateOf(draft.optJSONArray("scores")?.let { a -> List(a.length()) { a.optInt(it) } }?.takeIf { it.size==6 } ?: CharacterMath.standard) }
 var origin by remember { mutableStateOf(draft.optJSONArray("origin")?.let{a->List(a.length()){a.optInt(it)}}?.takeIf{it.size==6}?:List(6){0}) }
 fun readSet(key:String):Set<String> = draft.optJSONArray(key)?.let{a->(0 until a.length()).map{a.optString(it)}.toSet()}?:emptySet()
 var trained by remember { mutableStateOf(readSet("trained")) }
 var backgroundSkills by remember { mutableStateOf(readSet("backgroundSkills")) }
 var picks by remember { mutableStateOf<Map<String,String>>(draft.optJSONObject("picks")?.let{o->o.keys().asSequence().map{it.toString()}.associateWith{key->o.optString(key)}}?:emptyMap()) }
 val slots=AdvancementRules.slots(classes,edition)
 val activePicks=picks.filterKeys{it in slots}
 val rule=if(customOrigin)null else OriginRules.find(edition,race)
 val effectiveOrigin=OriginRules.bonuses(rule,edition,origin)
 val skillCount=when { rule?.name=="Half-Elf"&&edition=="2014"->2;edition=="2024"&&rule?.name in listOf("Elf","Human")->1;else->0 }
 val racialPool=if(edition=="2024"&&rule?.name=="Elf")listOf("Insight","Perception","Survival") else AdvancementRules.skills
 val validRacialSkills=racialSkills.size==skillCount&&racialPool.containsAll(racialSkills)&&racialSkills.none{it in trained||it in backgroundSkills}&&rule?.skills.orEmpty().none{it in trained||it in backgroundSkills}
 val finalScores=AdvancementRules.finalScores(scores,effectiveOrigin,activePicks)
 var weapon by remember { mutableStateOf(draft.optString("weapon")) }
 var shield by remember { mutableStateOf(draft.optBoolean("shield")) }
 var spellSearch by remember { mutableStateOf("") }
 var armor by remember { mutableStateOf(draft.optString("armor")) }
 var gold by remember { mutableStateOf(draft.optString("gold","0")) }
 var gear by remember { mutableStateOf(draft.optString("gear")) }
 var spellText by remember { mutableStateOf(draft.optString("spellText")) }
 val spellEntries=runCatching { spellText.lines().filter{it.isNotBlank()}.map{line->
  val parts=line.split("|").map{it.trim()};require(parts.size==3)
  val c=classes.first{it.name.equals(parts[0],true)}
  val level=parts[1].toInt();require(level in 0..StartingRules.maxSpell(c,edition)&&StartingRules.casting(c,edition).isNotEmpty()&&parts[2].isNotBlank())
  JSONObject().put("nativeSourceClass",c.name).put("level",level).put("name",parts[2]).put("prepared",true)
 }}.getOrNull()
 val validLoadout=gold.toIntOrNull()?.let{it in 0..999999}==true&&spellEntries!=null&&spellEntries.map{it.optString("nativeSourceClass")+":"+it.optString("name").lowercase()}.distinct().size==spellEntries.size&&classes.all{c->val a=StartingRules.casting(c,edition);val entries=spellEntries.filter{it.optString("nativeSourceClass")==c.name};val score=finalScores.getOrElse(CharacterMath.abilities.indexOf(a)){10};entries.count{it.optInt("level")==0}<=LoadoutRules.cantripLimit(c,edition)&&entries.count{it.optInt("level")>0}<=LoadoutRules.spellLimit(c,edition,score)}
 var confirmReset by remember { mutableStateOf(false) }
 var error by remember { mutableStateOf("") }
 fun persist() {
  val data = JSONObject().put("step",step).put("name",name).put("race",race).put("class",clazz)
   .put("background",background).put("mode",mode).put("scores",JSONArray(scores))
   .put("edition",edition).put("primaryLevel",primaryLevel).put("subclass",subclass).put("extra",extra).put("extraLevel",extraLevel).put("extraSubclass",extraSubclass)
  data.put("miList",miList).put("miA",miA).put("miB",miB).put("miSpell",miSpell)
  data.put("skilled",JSONArray(skilled.toList())).put("originFeat",originFeat).put("originAbility",originAbility).put("originCantrip",originCantrip)
  data.put("extraLanguages",extraLanguages).put("originTool",originTool)
  data.put("customOrigin",customOrigin).put("originOption",originOption).put("originSize",originSize).put("racialSkills",JSONArray(racialSkills.toList()))
  data.put("origin",JSONArray(origin)).put("trained",JSONArray(trained.toList())).put("backgroundSkills",JSONArray(backgroundSkills.toList())).put("picks",JSONObject(picks))
  data.put("shield",shield).put("weapon",weapon).put("armor",armor).put("gold",gold).put("gear",gear).put("spellText",spellText)
  prefs.edit().putString("draft",data.toString()).apply()
 }
 fun swap(index: Int) { scores=scores.toMutableList().apply { val old=this[index];this[index]=this[index+1];this[index+1]=old };persist() }
 val validIdentity=name.trim().length in 1..120
 val validProfile=(rule?.name!="Human"||edition!="2024"||originFeat!="Magic Initiate"||MagicInitiate.valid(miList,miA,miB,miSpell,originAbility))&&(rule?.name!="Human"||edition!="2024"||originFeat in OriginFeats.names)&&(rule?.name!="High Elf"||edition!="2014"||originCantrip.isNotBlank())&&(rule==null||OriginChoices.valid(rule.name,edition,extraLanguages,originTool))&&(customOrigin||rule!=null)&&(rule==null||rule.options.isEmpty()||originOption in rule.options)&&race.isNotBlank()&&clazz in ClassRules.rules&&background.isNotBlank()&&classes.sumOf{it.level}<=20&&classes.map{it.name}.distinct().size==classes.size
 val validClasses=ClassRules.valid(classes,finalScores)
 val validChoices=(rule?.name!="Human"||edition!="2024"||originFeat!="Skilled"||OriginFeats.skilledValid(skilled,trained+backgroundSkills+racialSkills))&&OriginRules.validBonus(rule,edition,effectiveOrigin)&&validRacialSkills&&AdvancementRules.valid(scores,effectiveOrigin,activePicks,classes,edition,trained,backgroundSkills,rule)
 val validStats=CreatorRules.validScores(mode,scores)
 Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
   TextButton(enabled=!busy,onClick={persist();onBack()}) { Text("Save draft & exit") }
   TextButton(enabled=!busy,onClick={confirmReset=true}) { Text("Reset draft") }
  }
  Text("Create adventurer",style=MaterialTheme.typography.headlineSmall)
  Text("Step ${step+1} of 6 · "+listOf("Identity","Origins","Ability scores","Advancement","Equipment & magic","Review")[step])
  LinearProgressIndicator(progress={ (step+1)/6f },modifier=Modifier.fillMaxWidth())
  when(step) {
   0 -> { OutlinedTextField(name,{name=it;persist()},label={Text("Character name")},singleLine=true,modifier=Modifier.fillMaxWidth()) }
   1 -> {
    Row { listOf("2014","2024").forEach { e -> FilterChip(selected=edition==e,onClick={if(edition!=e){edition=e;race="";originOption="";racialSkills=emptySet();origin=List(6){0};persist()}},label={Text(e)}) } }
    FilterChip(selected=customOrigin,onClick={customOrigin=!customOrigin;race="";originOption="";racialSkills=emptySet();origin=List(6){0};persist()},label={Text("Custom origin")})
    if(customOrigin) OutlinedTextField(race,{race=it;persist()},label={Text("Custom origin")})
    else {
     OriginRules.list(edition).forEach{r->FilterChip(selected=race==r.name,onClick={race=r.name;originOption="";originSize=if(r.size=="Choice")"Medium" else r.size;racialSkills=emptySet();origin=r.bonuses;persist()},label={Text(r.name)})}
     rule?.let{r->
      Text("SRD page "+r.page+" · Speed "+r.speed+" ft")
      r.traits.split("|").forEach{Text(it)}
      r.options.forEach{o->FilterChip(selected=originOption==o,onClick={originOption=o;persist()},label={Text(o)})}
      if(r.size=="Choice")listOf("Small","Medium").forEach{z->FilterChip(selected=originSize==z,onClick={originSize=z;persist()},label={Text(z)})}
      if(edition=="2024"&&r.name=="Human")OriginFeats.names.forEach{f->FilterChip(selected=originFeat==f,onClick={originFeat=f;persist()},label={Text(f)})}
      if(edition=="2024"&&r.name=="Human"&&originFeat=="Magic Initiate"){Text("Magic Initiate spell list");MagicInitiate.cantrips.keys.forEach{k->FilterChip(selected=miList==k,onClick={miList=k;miA="";miB="";miSpell="";persist()},label={Text(k)})};Text("Choose two cantrips");MagicInitiate.cantrips[miList].orEmpty().forEach{k->FilterChip(selected=k==miA||k==miB,onClick={when(k){miA->miA="";miB->miB="";else->if(miA.isBlank())miA=k else miB=k};persist()},label={Text(k)})};Text("Choose level 1 spell");MagicInitiate.spells[miList].orEmpty().forEach{k->FilterChip(selected=miSpell==k,onClick={miSpell=k;persist()},label={Text(k)})}}
      if(edition=="2024"&&(r.name in listOf("Elf","Gnome","Tiefling")||r.name=="Human"&&originFeat=="Magic Initiate"))listOf("INT","WIS","CHA").forEach{a->FilterChip(selected=originAbility==a,onClick={originAbility=a;persist()},label={Text("Innate $a")})}
      if(edition=="2014"&&r.name=="High Elf")OutlinedTextField(originCantrip,{originCantrip=it;persist()},label={Text("Wizard cantrip")})
      val languageCount=OriginChoices.languageCount(r.name,edition)
      if(languageCount>0)OutlinedTextField(extraLanguages,{extraLanguages=it;persist()},label={Text("Additional languages ($languageCount, comma separated)")})
      if(edition=="2014"&&r.name=="Hill Dwarf")OriginChoices.tools.forEach{t->FilterChip(selected=originTool==t,onClick={originTool=t;persist()},label={Text(t)})}
      Text("Special trait choices and effects not listed here require manual resolution.")
     }
    }
    Text("Starting class")
    ClassPicker(clazz){clazz=it;subclass="";persist()}
    Row { TextButton(enabled=primaryLevel>1,onClick={primaryLevel--;persist()}){Text("-")};Text("Level $primaryLevel");TextButton(enabled=primaryLevel<20,onClick={primaryLevel++;persist()}){Text("+")} }
    if(clazz in ClassRules.rules && primaryLevel>=ClassRules.subclassLevel(clazz,edition)) OutlinedTextField(subclass,{subclass=it;persist()},label={Text("Subclass (custom)")})
    Text("Optional second class")
    ClassPicker(extra,allowNone=true){extra=it;extraSubclass="";persist()}
    if(extra.isNotBlank()){
     Row { TextButton(enabled=extraLevel>1,onClick={extraLevel--;persist()}){Text("-")};Text("Level $extraLevel");TextButton(enabled=extraLevel<19,onClick={extraLevel++;persist()}){Text("+")} }
     if(extraLevel>=ClassRules.subclassLevel(extra,edition)) OutlinedTextField(extraSubclass,{extraSubclass=it;persist()},label={Text("Second subclass (custom)")})
    }
    OutlinedTextField(background,{background=it;persist()},label={Text("Background")},modifier=Modifier.fillMaxWidth())
    Text("Background and subclass names are custom. Total level must not exceed 20.")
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
    Text(if(edition=="2024")"Background ability bonuses" else "Custom ancestry ability bonuses")
    Text("Allocated: ${effectiveOrigin.sum()}")
    CharacterMath.abilities.forEachIndexed{i,key->
     Row { Text("$key +${effectiveOrigin[i]}",modifier=Modifier.weight(1f))
      TextButton(enabled=(rule==null||edition=="2024"||(rule.name=="Half-Elf"&&i<5))&&origin[i]>0,onClick={origin=origin.toMutableList().apply{this[i]--};persist()}){Text("-")}
      TextButton(enabled=if(rule?.name=="Half-Elf"&&edition=="2014")i<5&&origin[i]<1&&origin.sum()<4 else (rule==null||edition=="2024")&&origin[i]<2&&origin.sum()<3,onClick={origin=origin.toMutableList().apply{this[i]++};persist()}){Text("+")}
     }
    }
    if(rule?.name=="Human"&&edition=="2024"&&originFeat=="Skilled"){Text("Skilled: choose three skills or tools");(AdvancementRules.skills+OriginFeats.tools).forEach{k->FilterChip(selected=k in skilled,onClick={skilled=if(k in skilled)skilled-k else skilled+k;persist()},enabled=k in skilled||(skilled.size<3&&k !in trained&&k !in backgroundSkills&&k !in racialSkills),label={Text(k)})}}
    if(skillCount>0){Text("Origin skills (choose $skillCount)");racialPool.forEach{k->FilterChip(selected=k in racialSkills,onClick={racialSkills=if(k in racialSkills)racialSkills-k else racialSkills+k;persist()},enabled=k in racialSkills||(racialSkills.size<skillCount&&k !in trained&&k !in backgroundSkills),label={Text(k)})}}
    Text("Background skills (choose 2)")
    AdvancementRules.skills.forEach{skill->FilterChip(selected=skill in backgroundSkills,onClick={backgroundSkills=if(skill in backgroundSkills)backgroundSkills-skill else backgroundSkills+skill;trained=trained-skill;persist()},enabled=skill in backgroundSkills||(backgroundSkills.size<2&&skill !in racialSkills&&skill !in rule?.skills.orEmpty()),label={Text(skill)})}
    Text("Starting class skills (choose ${AdvancementRules.skillCount(clazz)})")
    (AdvancementRules.eligible(clazz,edition)+trained).distinct().forEach{skill->FilterChip(selected=skill in trained,onClick={trained=if(skill in trained)trained-skill else trained+skill;persist()},enabled=skill in trained||(skill !in backgroundSkills&&skill !in racialSkills&&skill !in rule?.skills.orEmpty()&&trained.size<AdvancementRules.skillCount(clazz)),label={Text(skill)})}
    slots.forEach{slot->
     Text(slot,style=MaterialTheme.typography.titleMedium)
     val pick=activePicks[slot].orEmpty()
     if(!(edition=="2024"&&slot.endsWith(":19"))) FilterChip(selected=pick.startsWith("ASI:"),onClick={picks=picks+(slot to "ASI:STR,STR");persist()},label={Text("Ability improvement")})
     FilterChip(selected=pick.startsWith("Feat:"),onClick={picks=picks+(slot to "Feat:");persist()},label={Text("Custom feat")})
     if(pick.startsWith("ASI:")){
      val parts=pick.removePrefix("ASI:").split(",")
      repeat(2){index->Text("Increase ${index+1}: ${parts.getOrElse(index){"STR"}}")
       CharacterMath.abilities.forEach{ability->FilterChip(selected=parts.getOrNull(index)==ability,onClick={val a=MutableList(2){parts.getOrElse(it){"STR"}};a[index]=ability;picks=picks+(slot to ("ASI:"+a.joinToString(",")));persist()},label={Text(ability)})}
      }
     }else if(pick.startsWith("Feat:"))OutlinedTextField(pick.removePrefix("Feat:"),{picks=picks+(slot to ("Feat:"+it));persist()},label={Text("Feat name")})
    }
    Text("Final scores: "+finalScores.joinToString())
    if(!validChoices)Text("Complete skill and advancement choices; final abilities cannot exceed 20.",color=MaterialTheme.colorScheme.error)
   }
   4 -> {
    Text("Starting equipment · suggested templates")
    LoadoutRules.bundles(clazz).forEachIndexed{i,b->OutlinedButton(onClick={weapon=b.weapon;armor=b.armor;shield=b.shield;gear=b.gear;persist()}){Text("Template ${i+1}: ${b.weapon} / ${b.armor.ifBlank{"No armor"}}")}}
    OutlinedButton(onClick={val b=LoadoutRules.background(background);gear=(gear.lines()+b.first.lines()).filter{it.isNotBlank()}.distinct().joinToString("\n");gold=b.second.toString();persist()}){Text("Apply background gear suggestion (2014-style)")}
    FilterChip(selected=shield,onClick={shield=!shield;persist()},label={Text("Shield")})
    Text("Estimated AC: ${LoadoutRules.armorBase(armor,CharacterMath.modifier(finalScores[1]))+if(shield||armor=="Shield")2 else 0}")
    OutlinedButton(onClick={weapon=StartingRules.suggestedWeapon(clazz);persist()}){Text("Suggest class weapon")}
    (listOf("")+StartingRules.weapons).forEach{w->FilterChip(selected=weapon==w,onClick={weapon=w;persist()},label={Text(w.ifBlank{"No weapon"})})}
    Text("Armor or shield")
    listOf("","Leather armor","Scale mail","Chain mail").forEach{a->FilterChip(selected=armor==a,onClick={armor=a;persist()},label={Text(a.ifBlank{"None"})})}
    OutlinedTextField(gold,{gold=it;persist()},label={Text("Starting gold (GP)")})
    OutlinedTextField(gear,{gear=it;persist()},label={Text("Additional gear, one item per line")},modifier=Modifier.fillMaxWidth())
    Text("Custom gear weights and equipment proficiency must be checked after creation.")
    Text("Spellcasting")
    classes.filter{StartingRules.casting(it,edition).isNotEmpty()}.forEach{c->
     val a=StartingRules.casting(c,edition);val score=finalScores[CharacterMath.abilities.indexOf(a)]
     Text("${c.name}: $a · attack ${CharacterMath.signed(StartingRules.attack(score,classes.sumOf{it.level}))} · DC ${StartingRules.dc(score,classes.sumOf{it.level})} · max spell level ${StartingRules.maxSpell(c,edition)}")
    }
    StartingRules.pools(classes,edition).forEach{p->Text("Level ${p.level} × ${p.max}"+if(p.pact)" · Pact Magic" else "")}
    OutlinedTextField(spellSearch,{spellSearch=it},label={Text("Search starter spell index")})
    classes.filter{StartingRules.casting(it,edition).isNotEmpty()}.forEach{c->
     val a=StartingRules.casting(c,edition);val score=finalScores[CharacterMath.abilities.indexOf(a)]
     Text("${c.name}: up to ${LoadoutRules.cantripLimit(c,edition)} cantrips / ${LoadoutRules.spellLimit(c,edition,score)} spells")
     LoadoutRules.catalog.filter{c.name in it.classes.split(" ")&&it.level<=StartingRules.maxSpell(c,edition)&&it.name.contains(spellSearch,true)}.forEach{spell->
      val line="${c.name} | ${spell.level} | ${spell.name}"
      FilterChip(selected=line in spellText.lines(),onClick={spellText=(if(line in spellText.lines())spellText.lines().filter{it!=line}else spellText.lines().filter{it.isNotBlank()}+line).joinToString("\n");persist()},label={Text("${spell.name} · ${spell.level}")})
     }
    }
    OutlinedTextField(spellText,{spellText=it;persist()},label={Text("Custom spells: Class | level | name")},modifier=Modifier.fillMaxWidth())
    Text("One spell per line; level 0 is a cantrip. Starter index is incomplete; custom entries allowed. Selection caps apply.")
    if(!validLoadout)Text("Check gold and spell entries.",color=MaterialTheme.colorScheme.error)
   }
   5 -> {
    Text(name,style=MaterialTheme.typography.titleLarge)
    Text("$race · $clazz · $background · Level ${classes.sumOf{it.level}}")
    if(validClasses){Text("Maximum HP: ${ClassRules.hp(classes,finalScores[2])+(rule?.hpPerLevel?:0)*classes.sumOf{it.level}}");Text("Saving throws: "+ClassRules.saves(classes,edition).joinToString())}else Text("Multiclass requirements not met. Return to ability scores or origins.",color=MaterialTheme.colorScheme.error)
    CharacterMath.abilities.forEachIndexed { i,key -> Text("$key: ${finalScores[i]}") }
    AdvancementRules.milestones(classes,edition).forEach{Text(it)}
    Text("Equipment: $weapon $armor · $gold GP")
    Text("Spells: ${spellEntries?.size?:0}")
    Text("Custom feats and subclass features require manual effects.")
   }
  }
  if(error.isNotEmpty()) Text(error,color=MaterialTheme.colorScheme.error)
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
   OutlinedButton(enabled=step>0&&!busy,onClick={step--;persist()}) { Text("Previous") }
   Button(enabled=!busy&&when(step){0->validIdentity;1->validProfile;2->validStats;3->validChoices;4->validLoadout;else->validIdentity&&validProfile&&validStats&&validClasses&&validChoices&&validLoadout},onClick={
    if(step<5){step++;persist()} else {
     try { val created=OriginFeats.apply(OriginChoices.apply(OriginRules.apply(StartingRules.apply(AdvancementRules.apply(CreatorRules.record(name,race,clazz,background,scores,mode),scores,effectiveOrigin,activePicks,classes,edition,trained,backgroundSkills,rule),classes,edition,weapon,armor,gold.toInt(),gear,spellEntries!!,shield),rule,edition,originOption,if(rule?.size=="Choice")originSize else rule?.size?:"Medium",racialSkills),extraLanguages,originTool),originFeat,originAbility,originCantrip,skilled);onCreate(if(rule?.name=="Human"&&edition=="2024"&&originFeat=="Magic Initiate")MagicInitiate.configure(created,miList,miA,miB,miSpell,originAbility)else created) { prefs.edit().remove("draft").apply() } }
     catch(e:Exception){error=e.message?:"Invalid character"}
    }
   }) { Text(if(step==5)"Create character" else "Next") }
  }
 }
 if(confirmReset) AlertDialog(onDismissRequest={confirmReset=false},title={Text("Discard draft?")},text={Text("All unfinished character choices will be cleared.")},confirmButton={TextButton(onClick={step=0;skilled=emptySet();originFeat="";name="";race="";customOrigin=false;extraLanguages="";originTool="";originOption="";originSize="Medium";racialSkills=emptySet();clazz="";edition="2014";primaryLevel=1;subclass="";extra="";extraLevel=1;extraSubclass="";background="";mode="Standard";scores=CharacterMath.standard;origin=List(6){0};trained=emptySet();backgroundSkills=emptySet();picks=emptyMap();weapon="";armor="";shield=false;gold="0";gear="";spellText="";persist();confirmReset=false}){Text("Discard")}},dismissButton={TextButton(onClick={confirmReset=false}){Text("Cancel")}})
}

@Composable private fun ClassPicker(value:String,allowNone:Boolean=false,onPick:(String)->Unit){
 var expanded by remember{mutableStateOf(false)}
 Box {
  OutlinedButton(onClick={expanded=true}){Text(value.ifBlank{if(allowNone)"None" else "Select class"})}
  DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}){
   if(allowNone)DropdownMenuItem(text={Text("None")},onClick={onPick("");expanded=false})
   ClassRules.rules.keys.forEach{key->DropdownMenuItem(text={Text(key)},onClick={onPick(key);expanded=false})}
  }
 }
}
