package com.sheetgoblin

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import org.json.JSONArray
import kotlin.random.Random

internal data class SheetTerm(val label:String,val value:Int)
internal object SheetOverviewRules {
 fun score(p:JSONObject,key:String)=p.optJSONObject("stats")?.let{it.optInt(key,it.optInt(key.lowercase(),10))}?:10
 fun terms(p:JSONObject,key:String,trained:Boolean,base:Int=0):List<SheetTerm> =
  listOf(SheetTerm("Base",base),SheetTerm("$key modifier",CharacterMath.modifier(score(p,key))),SheetTerm("Proficiency",if(trained)CharacterMath.proficiency(p.optInt("level",1).coerceIn(1,20)) else 0))
 fun total(terms:List<SheetTerm>)=terms.sumOf{it.value}
 fun objects(a:JSONArray?)=(0 until (a?.length()?:0)).mapNotNull{a?.optJSONObject(it)}
 fun trained(p:JSONObject,field:String,key:String):Boolean{
  val a=p.optJSONArray(field)?:return false
  return (0 until a.length()).any{a.optString(it).equals(key,true)}
 }
 fun features(p:JSONObject):List<String>{
  val result=mutableListOf<String>()
  for(key in listOf("nativeClassMilestones","features","traits","highlights","feats")){
   val a=p.optJSONArray(key)?:continue
   for(i in 0 until a.length()){val obj=a.optJSONObject(i);val label=if(obj!=null)obj.optString("name",obj.optString("title")) else a.optString(i);if(label.isNotBlank())result.add(label)}
  }
  val choices=p.optJSONObject("nativeAdvancement")
  if(choices!=null)choices.keys().forEach{k->val v=choices.optString(k);if(v.startsWith("Feat:"))result.add(v.removePrefix("Feat:"))}
  return result.distinct()
 }
 fun log(row:CharacterRecord,message:String):CharacterRecord{
  val root=JSONObject(row.payload);val inv=root.getJSONObject("inventory");val old=inv.optJSONArray("rollLog")?:JSONArray()
  val next=JSONArray().put(JSONObject().put("id",java.util.UUID.randomUUID().toString()).put("text",message).put("at",System.currentTimeMillis()))
  for(i in 0 until minOf(99,old.length()))next.put(old.get(i))
  inv.put("rollLog",next);return row.copy(payload=root.toString())
 }
}
@Composable internal fun SheetOverview(record:CharacterRecord,busy:Boolean,onChange:(CharacterRecord)->Unit,onEdit:()->Unit,onMagic:()->Unit,onGear:()->Unit){
 val root=remember(record.payload){JSONObject(record.payload)}
 val c=root.getJSONObject("character");val p=JSONObject(c.toString())
 c.optJSONObject("sheet")?.let{s->s.keys().forEach{k->p.put(k,s.get(k))}}
 val inv=root.getJSONObject("inventory")
 val level=p.optInt("level",1).coerceIn(1,20)
 val pb=CharacterMath.proficiency(level)
 var detail by remember(record.id){mutableStateOf<Pair<String,List<SheetTerm>>?>(null)}
 var result by remember(record.id){mutableStateOf("")}
 var mode by remember(record.id){mutableStateOf("Normal")}
 var skillsOpen by remember(record.id){mutableStateOf(false)}
 var featuresOpen by remember(record.id){mutableStateOf(false)}
 fun roll(label:String,terms:List<SheetTerm>){
  val a=Random.nextInt(1,21);val b=if(mode=="Normal")a else Random.nextInt(1,21)
  val kept=when(mode){"Advantage"->maxOf(a,b);"Disadvantage"->minOf(a,b);else->a}
  val bonus=SheetOverviewRules.total(terms)
  result="$label: ${kept+bonus} (d20 $a"+(if(mode=="Normal")"" else ", $b; kept $kept")+", ${CharacterMath.signed(bonus)})"
  onChange(SheetOverviewRules.log(record,result))
 }
 Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
  Text("${p.optString("race")} · ${p.optString("background")}",style=MaterialTheme.typography.labelLarge)
  Text("${p.optString("class")} · Level $level",style=MaterialTheme.typography.titleLarge)
  Text("XP ${p.optInt("xp",c.optInt("xp"))} · Proficiency +$pb")
  Row{TextButton(enabled=!busy,onClick=onEdit){Text("Edit profile")};TextButton(onClick=onGear){Text("Equipment")};TextButton(onClick=onMagic){Text("Spellbook")}}
 }}
 SectionTitle("Ability scores")
 Row{listOf("Normal","Advantage","Disadvantage").forEach{m->FilterChip(selected=mode==m,onClick={mode=m},label={Text(m)},modifier=Modifier.weight(1f))}}
 CharacterMath.abilities.chunked(3).forEach{group->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){group.forEach{k->
  val terms=SheetOverviewRules.terms(p,k,false)
  Card(Modifier.weight(1f)){Column(Modifier.padding(6.dp)){
   Text(k,color=MaterialTheme.colorScheme.primary)
   Text("${SheetOverviewRules.score(p,k)}  (${CharacterMath.signed(SheetOverviewRules.total(terms))})")
   TextButton(enabled=!busy,onClick={roll("$k check",terms)}){Text("Check")}
   val save=SheetOverviewRules.terms(p,k,SheetOverviewRules.trained(p,"saveProficiencies",k))
   TextButton(enabled=!busy,onClick={roll("$k save",save)}){Text("Save ${CharacterMath.signed(SheetOverviewRules.total(save))}")}
   TextButton(onClick={detail="$k save" to save}){Text("Details")}
  }}
 }}}
 if(result.isNotBlank())Text(result,color=MaterialTheme.colorScheme.primary)
 OutlinedButton(onClick={skillsOpen=!skillsOpen}){Text(if(skillsOpen)"Hide skills" else "Skills & proficiency")}
 if(skillsOpen){
  val map=mapOf("Acrobatics" to "DEX","Animal Handling" to "WIS","Arcana" to "INT","Athletics" to "STR","Deception" to "CHA","History" to "INT","Insight" to "WIS","Intimidation" to "CHA","Investigation" to "INT","Medicine" to "WIS","Nature" to "INT","Perception" to "WIS","Performance" to "CHA","Persuasion" to "CHA","Religion" to "INT","Sleight of Hand" to "DEX","Stealth" to "DEX","Survival" to "WIS")
  map.forEach{(name,k)->val terms=SheetOverviewRules.terms(p,k,SheetOverviewRules.trained(p,"skillProficiencies",name));Row{TextButton(enabled=!busy,onClick={roll(name,terms)},modifier=Modifier.weight(1f)){Text("$name ${CharacterMath.signed(SheetOverviewRules.total(terms))}")};TextButton(onClick={detail=name to terms}){Text("Details")}}}
 }
 SectionTitle("Equipped attacks")
 val weapons=SheetOverviewRules.objects(inv.optJSONArray("items")).filter{it.optBoolean("equipped")&&it.optString("category")=="weapon"&&it.optString("locationId").isEmpty()}
 if(weapons.isEmpty())Text("No equipped weapons")
 weapons.forEach{w->val name=w.optString("name");val k=w.optString("nativeAttackAbility","STR");val terms=SheetOverviewRules.terms(p,k,w.optBoolean("nativeAttackProficient"));Row{TextButton(enabled=!busy,onClick={roll(name,terms)},modifier=Modifier.weight(1f)){Text("$name ${CharacterMath.signed(SheetOverviewRules.total(terms))}")};TextButton(onClick={detail=name to terms}){Text("Details")}};Text("Damage: ${w.optString("nativeDamageDice","Not configured")}")}
 SectionTitle("Spellcasting")
 val pools=SheetOverviewRules.objects(inv.optJSONArray("spellSlots"))
 if(pools.isEmpty())Text("No spell slots")
 pools.forEach{s->Text("Level ${s.optInt("level")} · ${(s.optInt("max")-s.optInt("used")).coerceAtLeast(0)}/${s.optInt("max")}"+if(s.optBoolean("regainOnShortRest"))" · Pact" else "")}
 val spells=SheetOverviewRules.objects(inv.optJSONArray("spells"))
 spells.map{LoadoutRules.spellAbility(it,inv.optString("nativeCastingAbility","INT"))}.distinct().forEach{k->val terms=SheetOverviewRules.terms(p,k,true,8);TextButton(onClick={detail="$k spell save DC" to terms}){Text("$k spell DC ${SheetOverviewRules.total(terms)} · details")}}
 TextButton(onClick=onMagic){Text("Open spellbook to cast")}
 OutlinedButton(onClick={featuresOpen=!featuresOpen}){Text(if(featuresOpen)"Hide features & traits" else "Features & traits")}
 if(featuresOpen){val features=SheetOverviewRules.features(p);if(features.isEmpty())Text("No recorded features");features.forEach{Text(it)}}
 detail?.let{(name,terms)->AlertDialog(onDismissRequest={detail=null},title={Text(name)},text={Column{terms.forEach{Text("${it.label}: ${CharacterMath.signed(it.value)}")};HorizontalDivider();Text("Total: ${SheetOverviewRules.total(terms)}");Text("Recorded fixed modifiers only; situational effects are not included.")}},confirmButton={TextButton(onClick={detail=null}){Text("Done")}})}
}
