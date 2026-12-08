package com.sheetgoblin

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
  "Rolled", "Manual" -> scores.all { it in 3..18 }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GuidedCreator(busy: Boolean, onCreate: (CharacterRecord, () -> Unit) -> Unit, onBack: () -> Unit) {
 val context = LocalContext.current
 val prefs = remember { context.getSharedPreferences("creator_draft",Context.MODE_PRIVATE) }
 val draft = remember { runCatching { JSONObject(prefs.getString("draft","{}") ?: "{}") }.getOrDefault(JSONObject()) }
 var step by remember { mutableStateOf(CreatorFlow.resume(draft.optString("screen"), draft.optInt("step"))) }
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
 var useSrdBackground by remember { mutableStateOf(draft.optBoolean("useSrdBackground")) }
 val backgroundOptions=remember(edition){CreatorContent.backgrounds(edition)}
 val bg=if(useSrdBackground)backgroundOptions.firstOrNull{it.name==background} else null
 var bgLanguages by remember{mutableStateOf(draft.optString("bgLanguages"))}
 var bgGaming by remember{mutableStateOf(draft.optString("bgGaming","Dice Set"))}
 var bgMagicAbility by remember{mutableStateOf(draft.optString("bgMagicAbility","WIS"))}
 var bgCantrips by remember{mutableStateOf(draft.optJSONArray("bgCantrips")?.let{a->(0 until a.length()).map{a.optString(it)}.toSet()}?:emptySet())}
 var bgSpell by remember{mutableStateOf(draft.optString("bgSpell"))}
 var classTools by remember{mutableStateOf(draft.optJSONArray("classTools")?.let{a->(0 until a.length()).map{a.optString(it)}.toSet()}?:emptySet())}
 var mode by remember { mutableStateOf(draft.optString("mode","Standard")) }
 var scores by remember { mutableStateOf(draft.optJSONArray("scores")?.let { a -> List(a.length()) { a.optInt(it) } }?.takeIf { it.size==6 } ?: CharacterMath.standard) }
 var origin by remember { mutableStateOf(draft.optJSONArray("origin")?.let{a->List(a.length()){a.optInt(it)}}?.takeIf{it.size==6}?:List(6){0}) }
 fun readSet(key:String):Set<String> = draft.optJSONArray(key)?.let{a->(0 until a.length()).map{a.optString(it)}.toSet()}?:emptySet()
 var trained by remember { mutableStateOf(readSet("trained")) }
 var backgroundSkills by remember { mutableStateOf(readSet("backgroundSkills")) }
 val chosenBackgroundSkills=bg?.skills?:backgroundSkills

 var picks by remember { mutableStateOf<Map<String,String>>(draft.optJSONObject("picks")?.let{o->o.keys().asSequence().map{it.toString()}.associateWith{key->o.optString(key)}}?:emptyMap()) }
 val casters=classes.filter{StartingRules.casting(it,edition).isNotEmpty()}
 val flow=CreatorFlow.pages(casters.isNotEmpty())
 val page=step.takeIf{it in flow}?:CreatorPage.Background
 val position=flow.indexOf(page)
 val slots=AdvancementRules.slots(classes,edition)
 val activePicks=picks.filterKeys{it in slots}
 val rule=if(customOrigin)null else OriginRules.find(edition,race)
 val conflicts=chosenBackgroundSkills.intersect(trained+racialSkills+rule?.skills.orEmpty())
 val effectiveOrigin=OriginRules.bonuses(rule,edition,origin)
 val skillCount=when { rule?.name=="Half-Elf"&&edition=="2014"->2;edition=="2024"&&rule?.name in listOf("Elf","Human")->1;else->0 }
 val racialPool=if(edition=="2024"&&rule?.name=="Elf")listOf("Insight","Perception","Survival") else AdvancementRules.skills
 val validRacialSkills=racialSkills.size==skillCount&&racialPool.containsAll(racialSkills)&&racialSkills.none{it in trained||it in chosenBackgroundSkills}&&rule?.skills.orEmpty().none{it in trained||it in chosenBackgroundSkills}
 val finalScores=AdvancementRules.finalScores(scores,effectiveOrigin,activePicks)
 var weapon by remember { mutableStateOf(draft.optString("weapon")) }
 var shield by remember { mutableStateOf(draft.optBoolean("shield")) }
 var spellSearch by remember { mutableStateOf("") }
 val spellCatalogResult=remember(edition){runCatching{CreatorSpells.load(context,edition)}}
 val spellCatalog=spellCatalogResult.getOrNull()
 var armor by remember { mutableStateOf(draft.optString("armor")) }
 var gold by remember { mutableStateOf(draft.optString("gold","0")) }
 var gear by remember { mutableStateOf(draft.optString("gear")) }
 var spellText by remember { mutableStateOf(draft.optString("spellText")) }
 var manualGear by remember{mutableStateOf(draft.optBoolean("manualGear",
  draft.optString("weapon").isNotBlank()||draft.optString("armor").isNotBlank()||draft.optString("gear").isNotBlank()||draft.optInt("gold")>0||draft.optBoolean("shield")))}
 var gearPicks by remember{mutableStateOf<Map<String,Int>>(draft.optJSONObject("gearPicks")?.let{o->o.keys().asSequence().map{it.toString()}.associateWith{key->o.optInt(key)}}?:emptyMap())}
 var bardInstrument by remember{mutableStateOf(draft.optString("bardInstrument","Lute"))}
 val equipmentGroups=remember(clazz,edition,bg,bardInstrument,classTools,bgGaming){
  CreatorContent.groups(clazz,edition,bg,bardInstrument,classTools.firstOrNull()?:"Woodcarver's Tools",bgGaming)
 }
 val chosenKits=if(manualGear)emptyList() else equipmentGroups.map{it.chosen(gearPicks)}
 val sourceMagic=bg?.magicList.orEmpty()
 val validBgMagic=sourceMagic.isEmpty()||bgCantrips.size==2&&
  MagicInitiate.valid(sourceMagic,bgCantrips.first(),bgCantrips.last(),bgSpell,bgMagicAbility)&&
  !(rule?.name=="Human"&&originFeat=="Magic Initiate"&&miList==sourceMagic)
 val bgLanguageList=OriginChoices.languages(bgLanguages)
 val validBgLanguage=bg?.name!="Acolyte"||edition!="2014"||bgLanguageList.size==2&&
  bgLanguageList.map{it.lowercase()}.distinct().size==2&&bgLanguageList.none{l->l.equals("Common",true)||
   ((rule?.name in setOf("Half-Elf","High Elf"))&&l.equals("Elvish",true))||
   OriginChoices.languages(extraLanguages).any{it.equals(l,true)}}
 val spellEntries=runCatching { spellText.lines().filter{it.isNotBlank()}.map{line->
  val parts=line.split("|").map{it.trim()};require(parts.size==3)
  val c=classes.first{it.name.equals(parts[0],true)}
  val level=parts[1].toInt();require(level in 0..StartingRules.maxSpell(c,edition)&&StartingRules.casting(c,edition).isNotEmpty()&&parts[2].isNotBlank())
  JSONObject().put("nativeSourceClass",c.name).put("level",level).put("name",parts[2]).put("prepared",true).also{entry->spellCatalog?.let{cat->cat.find(parts[2],level)?.addDetails(entry,cat.edition)}}
 }}.getOrNull()
 val validEquipment=!manualGear||gold.toIntOrNull()?.let{it in 0..999999}==true
 val validSpells=spellEntries!=null&&spellEntries.map{it.optString("nativeSourceClass")+":"+it.optString("name").lowercase()}.distinct().size==spellEntries.size&&classes.all{c->val a=StartingRules.casting(c,edition);val entries=spellEntries.filter{it.optString("nativeSourceClass")==c.name};val score=finalScores.getOrElse(CharacterMath.abilities.indexOf(a)){10};entries.count{it.optInt("level")==0}<=LoadoutRules.cantripLimit(c,edition)&&entries.count{it.optInt("level")>0}<=LoadoutRules.spellLimit(c,edition,score)}
 var confirmReset by remember { mutableStateOf(false) }
 var error by remember { mutableStateOf("") }
 fun persist() {
  val data = JSONObject().put("screen",step.name).put("name",name).put("race",race).put("class",clazz)
   .put("background",background).put("mode",mode).put("scores",JSONArray(scores))
   .put("edition",edition).put("primaryLevel",primaryLevel).put("subclass",subclass).put("extra",extra).put("extraLevel",extraLevel).put("extraSubclass",extraSubclass)
  data.put("miList",miList).put("miA",miA).put("miB",miB).put("miSpell",miSpell)
  data.put("skilled",JSONArray(skilled.toList())).put("originFeat",originFeat).put("originAbility",originAbility).put("originCantrip",originCantrip)
  data.put("extraLanguages",extraLanguages).put("originTool",originTool)
  data.put("customOrigin",customOrigin).put("originOption",originOption).put("originSize",originSize).put("racialSkills",JSONArray(racialSkills.toList()))
  data.put("origin",JSONArray(origin)).put("trained",JSONArray(trained.toList())).put("backgroundSkills",JSONArray(backgroundSkills.toList())).put("picks",JSONObject(picks))
  data.put("useSrdBackground",useSrdBackground).put("bgLanguages",bgLanguages).put("bgGaming",bgGaming)
   .put("bgMagicAbility",bgMagicAbility).put("bgCantrips",JSONArray(bgCantrips.toList())).put("bgSpell",bgSpell)
   .put("classTools",JSONArray(classTools.toList())).put("manualGear",manualGear).put("gearPicks",JSONObject(gearPicks)).put("bardInstrument",bardInstrument)
  data.put("shield",shield).put("weapon",weapon).put("armor",armor).put("gold",gold).put("gear",gear).put("spellText",spellText)
  prefs.edit().putString("draft",data.toString()).apply()
 }
 val validIdentity=name.trim().length in 1..120
 val validSpecies=(rule?.name!="Human"||edition!="2024"||originFeat!="Magic Initiate"||MagicInitiate.valid(miList,miA,miB,miSpell,originAbility))&&(rule?.name!="Human"||edition!="2024"||originFeat in OriginFeats.names)&&(rule?.name!="High Elf"||edition!="2014"||originCantrip.isNotBlank())&&(rule==null||OriginChoices.valid(rule.name,edition,extraLanguages,originTool))&&(customOrigin||rule!=null)&&(rule==null||rule.options.isEmpty()||originOption in rule.options)&&race.isNotBlank()
 val validClass=clazz in ClassRules.rules&&classes.sumOf{it.level}<=20&&classes.map{it.name}.distinct().size==classes.size&&classTools.size==(when{clazz=="Bard"->3;clazz=="Monk"&&edition=="2024"->1;else->0})&&trained.size==AdvancementRules.skillCount(clazz)&&AdvancementRules.eligible(clazz,edition).containsAll(trained)
 val validClasses=ClassRules.valid(classes,finalScores)
 val validChoices=(rule?.name!="Human"||edition!="2024"||originFeat!="Skilled"||OriginFeats.skilledValid(skilled,trained+chosenBackgroundSkills+racialSkills))&&OriginRules.validBonus(rule,edition,effectiveOrigin)&&validRacialSkills&&conflicts.isEmpty()&&CreatorContent.bonusEligible(bg?.abilities.orEmpty(),origin)&&validBgMagic&&validBgLanguage&&AdvancementRules.valid(scores,effectiveOrigin,activePicks,classes,edition,trained,chosenBackgroundSkills,rule)
 val validStats=CreatorRules.validScores(mode,scores)
 val bonusControls:@Composable ()->Unit={
  SectionTitle(if(edition=="2024")"Background ability bonuses" else "Ancestry ability bonuses")
  if(edition=="2014"&&rule?.name=="Half-Elf"){
   Text("Choose two different abilities. Charisma already gets +2.")
   val choices=CharacterMath.abilities.take(5)
   val picked=choices.filterIndexed{i,_->origin[i]>0}
   repeat(2){index->
    val value=picked.getOrNull(index).orEmpty()
    val eligible=choices.filter{it !in picked||it==value}
    CreatorPicker("Bonus ability ${index+1}",value,eligible,emptyLabel="Choose an ability"){ability->
     origin=origin.toMutableList().apply{if(value.isNotEmpty())this[choices.indexOf(value)]=0;this[choices.indexOf(ability)]=1}
     persist()
    }
   }
  }else if(rule==null||edition=="2024"){
   Text("Allocated: ${effectiveOrigin.sum()} / 3")
   CharacterMath.abilities.forEachIndexed{i,ability->
    Row(verticalAlignment=Alignment.CenterVertically){
     Text("$ability +${effectiveOrigin[i]}",modifier=Modifier.weight(1f))
     TextButton(enabled=origin[i]>0,onClick={origin=origin.toMutableList().apply{this[i]--};persist()}){Text("−")}
     TextButton(enabled=origin[i]<2&&origin.sum()<3&&(bg?.abilities.orEmpty().isEmpty()||ability in bg!!.abilities),onClick={origin=origin.toMutableList().apply{this[i]++};persist()}){Text("+")}
    }
   }
  }
 }
 val canContinue=when(page){
  CreatorPage.Basics->validIdentity&&validStats
  CreatorPage.Species->validSpecies&&(edition=="2024"||OriginRules.validBonus(rule,edition,effectiveOrigin))
  CreatorPage.Class->validClass
  CreatorPage.Spells->validSpells
  CreatorPage.Background->background.isNotBlank()&&validChoices
  CreatorPage.Equipment->validEquipment&&(casters.isNotEmpty()||validSpells)
  CreatorPage.Review->validIdentity&&validStats&&validSpecies&&validClass&&background.isNotBlank()&&validClasses&&validChoices&&validSpells&&validEquipment
 }
 val blocker=if(canContinue)"" else when(page){
  CreatorPage.Basics->"Enter a character name and check your ability scores."
  CreatorPage.Species->"Choose a species and complete its required options."
  CreatorPage.Class->"Choose your class, skill and tool proficiencies. Maximum total level: 20."
  CreatorPage.Spells->"Check spell entries and selection limits."
  CreatorPage.Background->when{
   conflicts.isNotEmpty()->"Resolve repeated proficiencies: ${conflicts.sorted().joinToString()}."
   !validBgMagic->"Finish this background’s Magic Initiate choices. Human and background selections must use different spell lists."
   !validBgLanguage->"Choose two additional languages not already known."
   else->"Choose a background and finish its skill and advancement choices."
  }
  CreatorPage.Equipment->if(!validEquipment)"Starting gold must be between 0 and 999999." else "This class has no spellcasting. Remove the previous class’s spells."
  CreatorPage.Review->when{
   !validSpecies->"Return to Species and complete the required choices."
   !validClass||!validClasses->"Check Class and Basics: class choices or multiclass ability requirements are incomplete."
   !validSpells->if(casters.isEmpty())"Return to Equipment and remove leftover class spells." else "Return to Spells and check selection limits."
   else->"Review your earlier steps before saving."
  }
 }
 fun navigate(next:CreatorPage){step=next;error="";persist()}
 BackHandler(enabled=!busy){if(position>0)navigate(flow[position-1]) else{persist();onBack()}}
 Column(Modifier.fillMaxSize()){
  Row(Modifier.fillMaxWidth().padding(vertical=4.dp),verticalAlignment=Alignment.CenterVertically){
   Column(Modifier.weight(1f)){
    Text("Step ${position+1} of ${flow.size}",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
    Text(page.label,style=MaterialTheme.typography.headlineMedium)
   }
   TextButton(enabled=!busy,onClick={persist();onBack()},modifier=Modifier.semantics{contentDescription="Save draft and exit"}){Text("Close")}
  }
  LinearProgressIndicator(progress={ (position+1f)/flow.size },modifier=Modifier.fillMaxWidth())
  key(page){
   val scroll=rememberScrollState()
   if(page==CreatorPage.Spells){
    CreatorSpellPage(Modifier.weight(1f),spellCatalog,casters,edition,finalScores,spellEntries,spellText,spellSearch,{spellSearch=it},{spellText=it;persist()})
   }else Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
    when(page){
     CreatorPage.Basics->{
      OutlinedTextField(name,{name=it;persist()},label={Text("Character name")},singleLine=true,modifier=Modifier.fillMaxWidth())
      SectionTitle("Ability scores")
      Text("Set class levels and multiclass options on the Class step.")
      Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
       listOf("Standard" to "Standard array","Rolled" to "Roll 4d6, drop lowest","Manual" to "Enter my own scores","Point buy" to "Point buy").forEach{(option,label)->
        CreatorOption(label,"",mode==option){
         if(mode!=option){mode=option;scores=when(option){"Standard"->CharacterMath.standard;"Point buy"->List(6){8};"Manual"->List(6){10};else->List(6){CreatorRules.roll()}};persist()}
        }
       }
      }
      if(mode=="Rolled")OutlinedButton(onClick={scores=List(6){CreatorRules.roll()};persist()}){Text("Roll again")}
      if(mode=="Point buy")Text("Points spent: ${scores.sumOf{CharacterMath.cost(it.coerceIn(8,15))}} / 27")
      if(mode in listOf("Standard","Rolled"))Text("Assign one value to each ability. Picking another value swaps the two scores.")
      repeat(2){row->
       Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        repeat(3){column->
         val index=row*3+column
         val value=scores[index]
         if(mode=="Manual"){
          CreatorPicker(CharacterMath.abilities[index],value.toString(),(3..18).map{it.toString()},Modifier.weight(1f)){picked->
           scores=scores.toMutableList().apply{this[index]=picked.toInt()};persist()
          }
         }else if(mode=="Point buy"){
          CreatorPicker(CharacterMath.abilities[index],value.toString(),(8..15).filter{n->scores.sumOf{CharacterMath.cost(it)}-CharacterMath.cost(value)+CharacterMath.cost(n)<=27}.map{it.toString()},Modifier.weight(1f)){picked->
           scores=scores.toMutableList().apply{this[index]=picked.toInt()};persist()
          }
         }else{
          CreatorPicker(CharacterMath.abilities[index],value.toString(),scores.distinct().sortedDescending().map{it.toString()},Modifier.weight(1f)){picked->
           scores=CreatorFlow.assign(scores,index,picked.toInt());persist()
          }
         }
        }
       }
      }
      TextButton(enabled=!busy,onClick={confirmReset=true}){Text("Reset draft")}
     }
     CreatorPage.Species->{
    Text("Rules edition",style=MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { listOf("2014","2024").forEach { e -> FilterChip(selected=edition==e,onClick={if(edition!=e){edition=e;race="";originOption="";racialSkills=emptySet();origin=List(6){0};useSrdBackground=false;classTools=emptySet();bgCantrips=emptySet();bgSpell="";persist()}},label={Text(e)}) } }
    FilterChip(selected=customOrigin,onClick={customOrigin=!customOrigin;race="";originOption="";racialSkills=emptySet();origin=List(6){0};persist()},label={Text("Custom origin")})
    if(customOrigin) OutlinedTextField(race,{race=it;persist()},label={Text("Custom origin")})
    else {
     var choosing by remember { mutableStateOf(rule==null) }
     LaunchedEffect(choosing){scroll.scrollTo(0)}
     if(choosing||rule==null) OriginRules.list(edition).forEach{r->
      CreatorOption(r.name,speciesSummary(r),race==r.name){
       if(race!=r.name){race=r.name;originOption="";originSize=if(r.size=="Choice")"Medium" else r.size;racialSkills=emptySet();origin=r.bonuses;persist()}
       choosing=false
      }
     }
     if(!choosing) rule?.let{r->
      CreatorOption(r.name,speciesSummary(r),true){choosing=true}
      OutlinedButton(onClick={choosing=true}){Text("Change species")}
      SectionTitle("Traits")
      r.traits.split("|").filter{it.isNotBlank()}.forEach{Text(it)}
      if(r.options.isNotEmpty()) Text("Choose a lineage or ancestry")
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
      if(edition=="2014"&&(customOrigin||rule?.name=="Half-Elf"))bonusControls()
     }
     CreatorPage.Class->{
    var choosing by remember { mutableStateOf(clazz !in ClassRules.rules) }
    LaunchedEffect(choosing){scroll.scrollTo(0)}
    if(choosing) ClassRules.rules.forEach{(key,info)->
     CreatorOption(key,classSummary(info),clazz==key){
      if(clazz!=key){clazz=key;subclass="";trained=emptySet();classTools=emptySet();persist()}
      choosing=false
     }
    } else {
     ClassRules.rules[clazz]?.let{info->CreatorOption(clazz,classSummary(info),true){choosing=true}}
     OutlinedButton(onClick={choosing=true}){Text("Change class")}
    val indexedSubclasses=remember(clazz,edition){
     runCatching{val index=Compendium.load(context,CreatorSpells.version(edition));val parent=index.search(clazz,"class").firstOrNull{it.name==clazz}
      parent?.let{index.search(kind="subclass",parent=it.id).map{entry->entry.name}}.orEmpty()}.getOrDefault(emptyList())
    }
    Row { TextButton(enabled=primaryLevel>1,onClick={primaryLevel--;persist()}){Text("-")};Text("Level $primaryLevel");TextButton(enabled=primaryLevel<20,onClick={primaryLevel++;persist()}){Text("+")} }
    if(clazz in ClassRules.rules && primaryLevel>=ClassRules.subclassLevel(clazz,edition)){
     SectionTitle("Subclass")
     val suggestions=(indexedSubclasses+if(edition=="2014")when(clazz){"Bard"->listOf("College of Lore");"Rogue"->listOf("Thief");"Fighter"->listOf("Champion");else->emptyList()}else emptyList()).distinct()
     if(suggestions.isNotEmpty()) CreatorPicker("SRD subclass",subclass,listOf("")+suggestions,emptyLabel="Choose a subclass"){subclass=it;persist()}
     OutlinedTextField(subclass,{subclass=it;persist()},label={Text("Subclass name")},modifier=Modifier.fillMaxWidth())
    }
    Text("Optional second class")
    ClassPicker(extra,allowNone=true){extra=it;extraSubclass="";persist()}
    if(extra.isNotBlank()){
     Row { TextButton(enabled=extraLevel>1,onClick={extraLevel--;persist()}){Text("-")};Text("Level $extraLevel");TextButton(enabled=extraLevel<19,onClick={extraLevel++;persist()}){Text("+")} }
     if(extraLevel>=ClassRules.subclassLevel(extra,edition)) OutlinedTextField(extraSubclass,{extraSubclass=it;persist()},label={Text("Second subclass (custom)")})
    }
    if(skillCount>0){Text("Origin skills (choose $skillCount)");racialPool.forEach{k->FilterChip(selected=k in racialSkills,onClick={racialSkills=if(k in racialSkills)racialSkills-k else racialSkills+k;persist()},enabled=k in racialSkills||(racialSkills.size<skillCount&&k !in trained&&k !in chosenBackgroundSkills),label={Text(k)})}}
    Text("Starting class skills (choose ${AdvancementRules.skillCount(clazz)})")
    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
     (AdvancementRules.eligible(clazz,edition)+trained).distinct().forEach{skill->FilterChip(selected=skill in trained,onClick={trained=if(skill in trained)trained-skill else trained+skill;persist()},enabled=skill in trained||(skill !in chosenBackgroundSkills&&skill !in racialSkills&&skill !in rule?.skills.orEmpty()&&trained.size<AdvancementRules.skillCount(clazz)),label={Text(skill)})}
    }
      val toolCount=when{clazz=="Bard"->3;clazz=="Monk"&&edition=="2024"->1;else->0}
      if(toolCount>0){
       SectionTitle("Tool proficiencies")
       Text("Chosen ${classTools.size} / $toolCount")
       val list=if(clazz=="Bard")CreatorContent.instruments else CreatorContent.instruments+CreatorContent.artisans
       FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        list.forEach{tool->FilterChip(selected=tool in classTools,onClick={classTools=if(tool in classTools)classTools-tool else classTools+tool;persist()},enabled=tool in classTools||classTools.size<toolCount,label={Text(tool)})}
       }
      }
      Text("Total level cannot exceed 20.")

      }
     }
     CreatorPage.Spells->Unit // separately rendered using a lazy list
     CreatorPage.Background->{
      var choosing by remember{mutableStateOf(background.isBlank())}
      LaunchedEffect(choosing){scroll.scrollTo(0)}
      if(choosing){
       backgroundOptions.forEach{b->
        CreatorOption(b.name,"${b.summary}  Skills: ${b.skills.sorted().joinToString()}"+b.tool.takeIf{it.isNotBlank()}?.let{" · $it"}.orEmpty(),bg==b){
         if(bg!=b){bgCantrips=emptySet();bgSpell="";bgMagicAbility=if(b.magicList=="Wizard")"INT" else "WIS"}
         background=b.name;useSrdBackground=true;choosing=false;persist()
        }
       }
       CreatorOption("Custom background","Name it and pick two skills",!useSrdBackground&&background.isNotBlank()){
        useSrdBackground=false;choosing=false;persist()
       }
      }else if(bg==null){
       OutlinedTextField(background,{background=it;persist()},label={Text("Custom background name")},singleLine=true,modifier=Modifier.fillMaxWidth())
       Text("Background skills · ${backgroundSkills.size} / 2")
       FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        AdvancementRules.skills.forEach{skill->FilterChip(selected=skill in backgroundSkills,onClick={backgroundSkills=if(skill in backgroundSkills)backgroundSkills-skill else backgroundSkills+skill;persist()},enabled=skill in backgroundSkills||(backgroundSkills.size<2&&skill !in trained&&skill !in racialSkills&&skill !in rule?.skills.orEmpty()),label={Text(skill)})}
       }
       OutlinedButton(onClick={choosing=true}){Text("Change background")}
      }else{
       FieldPanel(Modifier.fillMaxWidth(),Ember){
        Text(bg.name,style=MaterialTheme.typography.titleLarge)
        Text(bg.summary)
        Text("Skill proficiencies: "+bg.skills.sorted().joinToString())
        if(bg.tool.isNotBlank())Text("Tool proficiency: "+bg.tool)
        if(bg.feat.isNotBlank())Text("Origin feat: "+bg.feat+if(sourceMagic.isNotBlank())" ($sourceMagic)" else "")
       }
       OutlinedButton(onClick={choosing=true}){Text("Change background")}
       if(conflicts.isNotEmpty()){
        Text("Already proficient in ${conflicts.sorted().joinToString()}. Choose different class or species skill picks.",color=MaterialTheme.colorScheme.error)
        if(conflicts.any{it in trained||it in racialSkills})OutlinedButton(onClick={navigate(CreatorPage.Class)}){Text("Adjust skill choices")}
       }
       if(bg.tool=="Gaming Set")CreatorPicker("Gaming set",bgGaming,CreatorContent.gamingSets){bgGaming=it;persist()}
       if(edition=="2014"&&bg.name=="Acolyte")OutlinedTextField(bgLanguages,{bgLanguages=it;persist()},label={Text("Two additional languages, comma separated")},modifier=Modifier.fillMaxWidth())
       if(sourceMagic.isNotEmpty()){
        SectionTitle("Magic Initiate · $sourceMagic")
        CreatorPicker("Spellcasting ability",bgMagicAbility,listOf("INT","WIS","CHA")){bgMagicAbility=it;persist()}
        Text("Cantrips · ${bgCantrips.size} / 2")
        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
         MagicInitiate.cantrips[sourceMagic].orEmpty().filter{spellCatalog==null||spellCatalog.find(it,0)!=null}.forEach{n->
          FilterChip(selected=n in bgCantrips,onClick={bgCantrips=if(n in bgCantrips)bgCantrips-n else bgCantrips+n;persist()},enabled=n in bgCantrips||bgCantrips.size<2,label={Text(n)})
         }
        }
        CreatorPicker("Level 1 spell",bgSpell,MagicInitiate.spells[sourceMagic].orEmpty().filter{spellCatalog==null||spellCatalog.find(it,1)!=null},emptyLabel="Choose a spell"){bgSpell=it;persist()}
       }
      }
    if(edition=="2024") bonusControls()
    if(rule?.name=="Human"&&edition=="2024"&&originFeat=="Skilled"){Text("Skilled: choose three skills or tools");(AdvancementRules.skills+OriginFeats.tools).forEach{k->FilterChip(selected=k in skilled,onClick={skilled=if(k in skilled)skilled-k else skilled+k;persist()},enabled=k in skilled||(skilled.size<3&&k !in trained&&k !in chosenBackgroundSkills&&k !in racialSkills),label={Text(k)})}}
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

     }
     CreatorPage.Equipment->{
    if(casters.isEmpty()&&!validSpells){
     FieldPanel(Modifier.fillMaxWidth()){
      Text("Your draft still has class spells, but the current class choices cannot cast them.")
      var confirmClear by remember{mutableStateOf(false)}
      OutlinedButton(onClick={confirmClear=true}){Text("Remove leftover spells")}
      if(confirmClear)AlertDialog(
       onDismissRequest={confirmClear=false},
       title={Text("Remove class spells from this draft?")},
       text={Text("Species and feat spells are not affected.")},
       confirmButton={TextButton(onClick={spellText="";persist();confirmClear=false}){Text("Remove")}},
       dismissButton={TextButton(onClick={confirmClear=false}){Text("Cancel")}}
      )
     }
    }
    SectionTitle("Starting equipment")
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
     FilterChip(selected=!manualGear,onClick={manualGear=false;persist()},label={Text("Guided choices")})
     FilterChip(selected=manualGear,onClick={manualGear=true;persist()},label={Text("Manual equipment")})
    }
    if(!manualGear){
     if(edition=="2024"&&clazz=="Bard")CreatorPicker("Instrument for Bard package",bardInstrument,CreatorContent.instruments){bardInstrument=it;persist()}
     equipmentGroups.forEach{group->
      FieldPanel(Modifier.fillMaxWidth(),Ember){
       Text(group.title,style=MaterialTheme.typography.titleMedium)
       if(group.choices.size==1)Text(group.chosen(gearPicks).text)
       else CreatorGearOptions(group,gearPicks){i->gearPicks=gearPicks+(group.id to i);persist()}
      }
     }
     if(bg==null)Text("Custom background equipment can be added below; no package is assumed.")
     Text("Starting gold: ${chosenKits.sumOf{it.gp}} GP")
     Text("Estimated AC: ${CreatorEquipment.previewAc(chosenKits,CharacterMath.modifier(finalScores[1]))}")
     OutlinedTextField(gear,{gear=it;persist()},label={Text("Extra gear, one item per line")},modifier=Modifier.fillMaxWidth())
    }else{
    FilterChip(selected=shield,onClick={shield=!shield;persist()},label={Text("Shield")})
    Text("Estimated AC: ${LoadoutRules.armorBase(armor,CharacterMath.modifier(finalScores[1]))+if(shield||armor=="Shield")2 else 0}")
    OutlinedButton(onClick={weapon=StartingRules.suggestedWeapon(clazz);persist()}){Text("Suggest class weapon")}
    CreatorPicker("Weapon",weapon,listOf("")+StartingRules.weapons,emptyLabel="No weapon"){weapon=it;persist()}
    Text("Armor or shield")
    CreatorPicker("Armor",armor,listOf("","Leather armor","Scale mail","Chain mail"),emptyLabel="No armor"){armor=it;persist()}
    OutlinedTextField(gold,{gold=it;persist()},label={Text("Starting gold (GP)")})
    OutlinedTextField(gear,{gear=it;persist()},label={Text("Additional gear, one item per line")},modifier=Modifier.fillMaxWidth())
    Text("Custom gear weights and equipment proficiency must be checked after creation.")
    }
     }
     CreatorPage.Review->{
      val level=classes.sumOf{it.level}
      FieldPanel(Modifier.fillMaxWidth(),Ember){
       Text(name,style=MaterialTheme.typography.headlineSmall)
       Text(listOf(race,classes.joinToString(" / "){it.name},"Level $level",background).filter{it.isNotBlank()}.joinToString(" · "))
       if(validClasses){
        val maxHp=ClassRules.hp(classes,finalScores[2])+(rule?.hpPerLevel?:0)*level
        val dexMod=CharacterMath.modifier(finalScores[1])
        val ac=if(manualGear)LoadoutRules.armorBase(armor,dexMod)+if(shield||armor=="Shield")2 else 0 else CreatorEquipment.previewAc(chosenKits,dexMod)
        Text("HP $maxHp / $maxHp · AC $ac · Speed ${if(edition=="2024"&&rule?.name=="Elf"&&originOption=="Wood Elf")35 else rule?.speed?:30} ft")
        Text("Saving throws: "+ClassRules.saves(classes,edition).joinToString())
       }
      }
      repeat(2){row->
       Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        repeat(3){column->
         val index=row*3+column
         StatTile(CharacterMath.abilities[index],"${finalScores[index]} (${CharacterMath.signed(CharacterMath.modifier(finalScores[index]))})",Modifier.weight(1f))
        }
       }
      }
      SectionTitle("Skills")
      Text((trained+chosenBackgroundSkills+racialSkills+rule?.skills.orEmpty()).sorted().joinToString().ifBlank{"None selected"})
      val tools=classTools+listOfNotNull(bg?.tool?.takeIf{it.isNotBlank()}?.let{if(it=="Gaming Set")bgGaming else it})
      if(tools.isNotEmpty())Text("Tools: "+tools.sorted().joinToString())
      if(bg?.feat.orEmpty().isNotBlank())Text("Background feat: ${bg!!.feat}")
      SectionTitle("Equipment")
      val gearSummary=if(manualGear)listOf(weapon,armor,if(shield)"Shield" else "","$gold GP")
       else chosenKits.flatMap{it.items}.groupBy{it.name}.map{(n,items)->val amount=items.sumOf{it.quantity};n+if(amount>1)" ×$amount" else ""}+listOf("${chosenKits.sumOf{it.gp}} GP")
      Text((gearSummary+gear.lines()).filter{it.isNotBlank()}.joinToString())
      if(casters.isNotEmpty()||!spellEntries.isNullOrEmpty()){
       SectionTitle("Spells")
       Text(spellEntries.orEmpty().joinToString{it.optString("name")}.ifBlank{"No class spells selected"})
       StartingRules.pools(classes,edition).forEach{pool->Text("Level ${pool.level} × ${pool.max}"+if(pool.pact)" · Pact Magic" else "")}
      }
      if(slots.isNotEmpty()){
       SectionTitle("Advancement")
       AdvancementRules.milestones(classes,edition).forEach{Text(it)}
      }
      Text("Custom feats and subclass features require manual effects.",style=MaterialTheme.typography.bodySmall)
      SectionTitle("Edit a step")
      flow.dropLast(1).forEach{target->OutlinedButton(enabled=!busy,onClick={navigate(target)},modifier=Modifier.fillMaxWidth()){Text(target.label)}}
     }
    }
   }
  }
  HorizontalDivider(color=BrassLine.copy(alpha=.45f))
  if(error.isNotBlank()||blocker.isNotBlank())Text(error.ifBlank{blocker},Modifier.padding(top=6.dp),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
  Row(Modifier.fillMaxWidth().padding(top=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
   if(position>0)OutlinedButton(enabled=!busy,onClick={navigate(flow[position-1])},modifier=Modifier.heightIn(min=48.dp)){Text("Back")}
   Button(enabled=!busy&&canContinue,modifier=Modifier.weight(1f).heightIn(min=48.dp),shape=RoundedCornerShape(10.dp),onClick={
    if(page!=CreatorPage.Review)navigate(flow[position+1]) else {
     try {
      val base=CreatorRules.record(name,race,clazz,background,scores,mode)
      val prof=AdvancementRules.apply(base,scores,effectiveOrigin,activePicks,classes,edition,trained,chosenBackgroundSkills,rule)
      val gearAndSpells=StartingRules.apply(prof,classes,edition,if(manualGear)weapon else "",if(manualGear)armor else "",
       if(manualGear)gold.toInt() else 0,gear,spellEntries!!,manualGear&&shield)
      val equipped=if(manualGear)gearAndSpells else CreatorEquipment.apply(gearAndSpells,chosenKits,clazz,edition,finalScores[1],finalScores[0])
      val ancestry=OriginRules.apply(equipped,rule,edition,originOption,if(rule?.size=="Choice")originSize else rule?.size?:"Medium",racialSkills)
      val feats=OriginFeats.apply(OriginChoices.apply(ancestry,extraLanguages,originTool),originFeat,originAbility,originCantrip,skilled)
      val speciesDone=if(rule?.name=="Human"&&edition=="2024"&&originFeat=="Magic Initiate")MagicInitiate.configure(feats,miList,miA,miB,miSpell,originAbility)else feats
      val backgroundMagic=if(sourceMagic.isNotEmpty())JSONObject().put("list",sourceMagic).put("a",bgCantrips.first()).put("b",bgCantrips.last()).put("spell",bgSpell).put("ability",bgMagicAbility) else null
      val backgroundTool=if(bg?.tool=="Gaming Set")bgGaming else bg?.tool.orEmpty()
      val created=CreatorContent.applyBackground(speciesDone,bg,backgroundTool,
       if(edition=="2014"&&bg?.name=="Acolyte")bgLanguages else "",backgroundMagic,classTools)
      onCreate(created){prefs.edit().remove("draft").apply()}
     }
     catch(e:Exception){error=e.message?:"Invalid character"}
    }
   }){Text(if(page==CreatorPage.Review)"Save character" else "Continue")}
  }
 }
 if(confirmReset) AlertDialog(onDismissRequest={confirmReset=false},title={Text("Discard draft?")},text={Text("All unfinished character choices will be cleared.")},confirmButton={TextButton(onClick={step=CreatorPage.Basics;miList="Wizard";miA="";miB="";miSpell="";originAbility="CHA";originCantrip="";spellSearch="";error="";skilled=emptySet();originFeat="";name="";race="";customOrigin=false;extraLanguages="";originTool="";originOption="";originSize="Medium";racialSkills=emptySet();clazz="";edition="2014";primaryLevel=1;subclass="";extra="";extraLevel=1;extraSubclass="";background="";mode="Standard";scores=CharacterMath.standard;origin=List(6){0};trained=emptySet();backgroundSkills=emptySet();picks=emptyMap();weapon="";armor="";shield=false;gold="0";gear="";spellText="";useSrdBackground=false;bgLanguages="";bgGaming="Dice Set";bgMagicAbility="WIS";bgCantrips=emptySet();bgSpell="";classTools=emptySet();gearPicks=emptyMap();manualGear=false;bardInstrument="Lute";persist();confirmReset=false}){Text("Discard")}},dismissButton={TextButton(onClick={confirmReset=false}){Text("Cancel")}})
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

private fun classSummary(info:ClassRule)="Hit die d${info.die} · Saves ${info.saves.joinToString("/")}"
private fun speciesSummary(rule:OriginRule)=buildString{
 append("Speed ${rule.speed} ft")
 if(rule.vision>0)append(" · Darkvision ${rule.vision} ft")
 val bonuses=rule.bonuses.mapIndexedNotNull{i,v->if(v>0)"${CharacterMath.abilities[i]} +$v" else null}
 if(bonuses.isNotEmpty())append(" · ").append(bonuses.joinToString())
}

@Composable
private fun CreatorOption(title:String,subtitle:String,selected:Boolean,enabled:Boolean=true,multiple:Boolean=false,onSelect:()->Unit){
 val colors=MaterialTheme.colorScheme
 val shape=RoundedCornerShape(9.dp)
 Surface(
  modifier=Modifier.fillMaxWidth(),
  shape=shape,
  color=if(selected)colors.primaryContainer else colors.surface,
  border=BorderStroke(1.dp,if(selected)colors.primary else colors.outline.copy(alpha=.35f))
 ){
  val interaction=if(multiple)Modifier.toggleable(selected,enabled=enabled,role=Role.Checkbox,onValueChange={onSelect()})
   else Modifier.selectable(selected,enabled=enabled,role=Role.RadioButton,onClick=onSelect)
  Row(Modifier.fillMaxWidth().heightIn(min=48.dp).then(interaction).padding(10.dp),
   verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
   if(multiple)Checkbox(checked=selected,onCheckedChange=null,enabled=enabled)
   else RadioButton(selected=selected,onClick=null,enabled=enabled)
   Column(Modifier.weight(1f)){
    Text(title,style=MaterialTheme.typography.titleSmall,color=colors.onSurface.copy(alpha=if(enabled)1f else .55f))
    if(subtitle.isNotBlank())Text(subtitle,style=MaterialTheme.typography.bodySmall,color=colors.onSurfaceVariant)
   }
  }
 }
}

@Composable
private fun CreatorPicker(title:String,value:String,options:List<String>,modifier:Modifier=Modifier,emptyLabel:String="None",onPick:(String)->Unit){
 var expanded by remember{mutableStateOf(false)}
 Column(modifier){
  Text(title,style=MaterialTheme.typography.labelMedium)
  Box{
   OutlinedButton(onClick={expanded=true},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp),contentPadding=PaddingValues(horizontal=4.dp)){
    Text(value.ifBlank{emptyLabel})
   }
   DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}){
    options.forEach{option->DropdownMenuItem(text={Text(option.ifBlank{emptyLabel})},onClick={expanded=false;onPick(option)})}
   }
  }
 }
}

@Composable
private fun CreatorGearOptions(group:CreatorGearGroup,picks:Map<String,Int>,onPick:(Int)->Unit){
 var expanded by remember(group.id){mutableStateOf(false)}
 Text(group.chosen(picks).text)
 OutlinedButton(onClick={expanded=true}){Text("Change")}
 if(expanded)AlertDialog(
  onDismissRequest={expanded=false},title={Text(group.title)},
  text={LazyColumn(verticalArrangement=Arrangement.spacedBy(6.dp)){
   items(group.choices.size){i->
    val choice=group.choices[i]
    CreatorOption(choice.text,"",choice==group.chosen(picks)){onPick(i);expanded=false}
   }
  }},
  confirmButton={TextButton(onClick={expanded=false}){Text("Cancel")}}
 )
}

@Composable
private fun CreatorSpellPage(modifier:Modifier,catalog:CreatorSpells?,casters:List<ClassChoice>,edition:String,scores:List<Int>,
 parsed:List<JSONObject>?,raw:String,query:String,onSearch:(String)->Unit,onChange:(String)->Unit){
 var editingCustom by remember{mutableStateOf(false)}
 LazyColumn(modifier.fillMaxWidth().padding(vertical=10.dp).imePadding(),verticalArrangement=Arrangement.spacedBy(8.dp)){
  item{OutlinedTextField(query,onSearch,label={Text("Filter spells by name")},singleLine=true,modifier=Modifier.fillMaxWidth())}
  if(catalog==null)item{Text("The offline spell catalog could not be loaded. Custom spell entry is still available.",color=MaterialTheme.colorScheme.error)}
  if(parsed==null)item{Text("One or more saved spell picks no longer fit these classes or levels. Review Custom spells below.",color=MaterialTheme.colorScheme.error)}
  casters.forEach{c->
   val a=StartingRules.casting(c,edition)
   val score=scores[CharacterMath.abilities.indexOf(a)]
   val choices=catalog?.eligible(c,edition,query).orEmpty()
   val picked=parsed.orEmpty().filter{it.optString("nativeSourceClass")==c.name}
   item(key="class:${c.name}"){
    SectionTitle("${c.name} · level ${c.level}")
    if(edition=="2014"&&c.name in listOf("Fighter","Rogue"))
     Text("The Wizard list is shown; check your subclass’s limits on eligible spell schools.",style=MaterialTheme.typography.bodySmall)
   }
   listOf(true,false).forEach{cantrip->
    val limit=if(cantrip)LoadoutRules.cantripLimit(c,edition) else LoadoutRules.spellLimit(c,edition,score)
    val count=picked.count{(it.optInt("level")==0)==cantrip}
    if(limit>0||count>0){
     item(key="heading:${c.name}:$cantrip"){
      Text("${if(cantrip)"Cantrips" else "Spells"} · $count / $limit",style=MaterialTheme.typography.titleMedium)
      if(choices.none{(it.level==0)==cantrip})Text("No matching spells.",style=MaterialTheme.typography.bodySmall)
     }
     items(choices.filter{(it.level==0)==cantrip},key={"${c.name}:${it.level}:${it.name}"}){spell->
      var open by remember{mutableStateOf(false)}
      val line="${c.name} | ${spell.level} | ${spell.name}"
      fun matches(input:String):Boolean{
       val parts=input.split("|").map{it.trim()}
       return parts.size==3&&parts[0].equals(c.name,true)&&parts[2].equals(spell.name,true)
      }
      val selected=raw.lines().any{matches(it)}
      FieldPanel(Modifier.fillMaxWidth()){
       Row(verticalAlignment=Alignment.CenterVertically){
        Checkbox(selected,{
         val list=raw.lines().filter{it.isNotBlank()}
         onChange((if(selected)list.filterNot{matches(it)}else list+line).joinToString("\n"))
        },enabled=selected||count<limit,modifier=Modifier.semantics{contentDescription="Choose ${spell.name}"})
        DisclosureRow("${spell.name} · "+if(cantrip)"Cantrip" else "Level ${spell.level}",open,{open=!open})
       }
       if(open){
        Text(listOf(spell.casting,spell.range,spell.duration).filter{it.isNotBlank()}.joinToString(" · "),style=MaterialTheme.typography.labelMedium)
        Text(spell.summary)
        Text("Excerpt · SRD ${catalog?.edition}, p. ${spell.page}",style=MaterialTheme.typography.bodySmall)
       }
      }
     }
    }
   }
  }
  item{
   DisclosureRow("Custom spells",editingCustom,{editingCustom=!editingCustom})
   if(editingCustom){
    OutlinedTextField(raw,onChange,label={Text("Class | level | name")},modifier=Modifier.fillMaxWidth())
    Text("One spell per line. Use 0 for a cantrip.",style=MaterialTheme.typography.bodySmall)
   }
  }
  if(catalog!=null)item{Text(catalog.attribution,style=MaterialTheme.typography.bodySmall)}
 }
}
