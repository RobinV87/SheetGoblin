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
  for(key in listOf("nativeOriginLanguages","nativeOriginTools","nativeFeatTools","nativeOriginWeapons","nativeOriginResistances","nativeOriginCantrips","nativeOriginTraits","nativeClassMilestones","features","traits","highlights","feats")){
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
private data class WeaponDamagePrompt(val name:String,val dice:String,val modifier:Int)

@Composable internal fun SheetOverview(record:CharacterRecord,busy:Boolean,onChange:(CharacterRecord)->Unit,onEdit:()->Unit,onMagic:()->Unit,onGear:()->Unit){
 val root=remember(record.payload){JSONObject(record.payload)}
 val c=root.getJSONObject("character");val p=JSONObject(c.toString())
 c.optJSONObject("sheet")?.let{s->s.keys().forEach{k->p.put(k,s.get(k))}}
 val inv=root.getJSONObject("inventory")
 val level=p.optInt("level",1).coerceIn(1,20)
 val pb=CharacterMath.proficiency(level)
 var detail by remember(record.id){mutableStateOf<Pair<String,List<SheetTerm>>?>(null)}
 var pendingCritical by remember(record.id){mutableStateOf<WeaponDamagePrompt?>(null)}
 var pendingCast by remember(record.id){mutableStateOf<Pair<Int,Int>?>(null)}
 var quickMagic by remember(record.id){mutableStateOf(false)}
 var result by remember(record.id){mutableStateOf("")}
 var mode by remember(record.id){mutableStateOf("Normal")}
 var rollContext by remember(record.id){mutableStateOf("Ability save")}
 var contextMenu by remember{mutableStateOf(false)}
 var skillsOpen by remember(record.id){mutableStateOf(false)}
 var featuresOpen by remember(record.id){mutableStateOf(false)}
 var originReference by remember(record.id){mutableStateOf(false)}
 val context=androidx.compose.ui.platform.LocalContext.current
 fun roll(label:String,terms:List<SheetTerm>){
  val racial=(label=="STR check"&&OriginTimed.active(inv,"origin:Large Form"))||(label.endsWith(" save")&&OriginCombat.advantage(p,label.substringBefore(" "),rollContext))||(label.endsWith(" check")&&rollContext=="Escape grapple"&&OriginCombat.advantage(p,label.substringBefore(" "),rollContext))
  val effective=if(racial)if(mode=="Disadvantage")"Normal" else "Advantage" else mode
  fun die():Int{val v=Random.nextInt(1,21);return if(v==1&&p.optJSONObject("nativeOrigin")?.optString("name") in listOf("Halfling","Lightfoot Halfling"))Random.nextInt(1,21) else v}
  val a=die();val b=if(effective=="Normal")a else die()
  val kept=when(effective){"Advantage"->maxOf(a,b);"Disadvantage"->minOf(a,b);else->a}
  val target=when{label.endsWith(" attack")->"attack";label.endsWith(" save")->"save";label.endsWith(" check")->"check";else->"check"}
  val bonus=SheetOverviewRules.total(terms)+SheetActions.variable(inv,target)
  result="$label: ${kept+bonus} (d20 $a"+(if(effective=="Normal")"" else ", $b; kept $kept")+", ${CharacterMath.signed(bonus)})"
  onChange(SheetOverviewRules.log(record,result))
 }
 Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
  Text("${p.optString("race")} · ${p.optString("background")}",style=MaterialTheme.typography.labelLarge)
  Text("${p.optString("class")} · Level $level",style=MaterialTheme.typography.titleLarge)
  Text("XP ${p.optInt("xp",c.optInt("xp"))} · Proficiency +$pb")
  Row{TextButton(enabled=!busy,onClick=onEdit){Text("Edit profile")};TextButton(onClick=onGear){Text("Equipment")};TextButton(onClick=onMagic){Text("Spellbook")}}
 }}
 val acTerms=SheetActions.armorTerms(p,inv)
 TextButton(onClick={detail="Armor class" to acTerms}){Text("AC ${SheetOverviewRules.total(acTerms)} · breakdown")}
 SectionTitle("Ability scores")
 Box{OutlinedButton(onClick={contextMenu=true}){Text("Roll context: $rollContext")};DropdownMenu(expanded=contextMenu,onDismissRequest={contextMenu=false}){listOf("Ability save","Poison save","Charm save","Fear save","Magic save","Escape grapple").forEach{v->DropdownMenuItem(text={Text(v)},onClick={rollContext=v;contextMenu=false})}}}
 Row{listOf("Normal","Advantage","Disadvantage").forEach{m->FilterChip(selected=mode==m,onClick={mode=m},label={Text(m)},modifier=Modifier.weight(1f))}}
 CharacterMath.abilities.chunked(3).forEach{group->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){group.forEach{k->
  val terms=SheetOverviewRules.terms(p,k,false)
  Card(Modifier.weight(1f)){Column(Modifier.padding(6.dp)){
   Text(k,color=MaterialTheme.colorScheme.primary)
   Text("${SheetOverviewRules.score(p,k)}  (${CharacterMath.signed(SheetOverviewRules.total(terms))})")
   TextButton(enabled=!busy,onClick={roll("$k check",terms+SheetActions.effectTerms(inv,"check"))}){Text("Check")}
   val save=SheetOverviewRules.terms(p,k,SheetOverviewRules.trained(p,"saveProficiencies",k))
   TextButton(enabled=!busy,onClick={roll("$k save",save+SheetActions.effectTerms(inv,"save"))}){Text("Save ${CharacterMath.signed(SheetOverviewRules.total(save))}")}
   TextButton(onClick={detail="$k save" to save}){Text("Details")}
  }}
 }}}
 if(result.isNotBlank())Text(result,color=MaterialTheme.colorScheme.primary)
 OutlinedButton(onClick={skillsOpen=!skillsOpen}){Text(if(skillsOpen)"Hide skills" else "Skills & proficiency")}
 if(skillsOpen){
  val map=mapOf("Acrobatics" to "DEX","Animal Handling" to "WIS","Arcana" to "INT","Athletics" to "STR","Deception" to "CHA","History" to "INT","Insight" to "WIS","Intimidation" to "CHA","Investigation" to "INT","Medicine" to "WIS","Nature" to "INT","Perception" to "WIS","Performance" to "CHA","Persuasion" to "CHA","Religion" to "INT","Sleight of Hand" to "DEX","Stealth" to "DEX","Survival" to "WIS")
  map.forEach{(name,k)->val terms=SheetOverviewRules.terms(p,k,SheetOverviewRules.trained(p,"skillProficiencies",name));Row{TextButton(enabled=!busy,onClick={roll(name,terms+SheetActions.effectTerms(inv,"check"))},modifier=Modifier.weight(1f)){Text("$name ${CharacterMath.signed(SheetOverviewRules.total(terms))}")};TextButton(onClick={detail=name to terms}){Text("Details")}}}
 }
 SectionTitle("Equipped attacks")
 val weapons=SheetOverviewRules.objects(inv.optJSONArray("items")).filter{it.optBoolean("equipped")&&it.optString("category")=="weapon"&&it.optString("locationId").isEmpty()}
 if(weapons.isEmpty())Text("No equipped weapons")
 if(p.optJSONObject("nativeOrigin")?.optString("feat")=="Savage Attacker"){Text(if(inv.optBoolean("nativeSavageSpent"))"Savage Attacker spent this turn" else "Savage Attacker available");TextButton(enabled=!busy,onClick={val copy=JSONObject(record.payload);copy.getJSONObject("inventory").remove("nativeSavageSpent");onChange(record.copy(payload=copy.toString()))}){Text("Start next turn")}}
 fun rollWeapon(weapon:WeaponDamagePrompt,critical:Boolean,meleeWeaponAttack:Boolean=false){
  val damage=WeaponDamage.roll(weapon.dice,weapon.modifier,c,critical,meleeWeaponAttack){Random.nextInt(1,it+1)}
  val label=if(critical)"critical damage" else "damage"
  val detail=if(critical)" (${damage.diceCount}d${damage.sides} ${CharacterMath.signed(weapon.modifier)}"+(if(damage.savageAttacks)"; includes Savage Attacks" else "")+")" else ""
  result="${weapon.name} $label: ${damage.total}$detail"
  onChange(SheetOverviewRules.log(record,result))
 }
 weapons.forEach{w->
  val name=w.optString("name")
  val k=w.optString("nativeAttackAbility","STR")
  val terms=SheetOverviewRules.terms(p,k,(w.optBoolean("nativeAttackProficient")||OriginBenefits.weaponProficient(p,name)))+SheetActions.effectTerms(inv,"attack")
  val weapon=WeaponDamagePrompt(name,w.optString("nativeDamageDice"),CharacterMath.modifier(SheetOverviewRules.score(p,k)))
  val hasDice=WeaponDamage.canRoll(weapon.dice)
  Row{
   TextButton(enabled=!busy,onClick={roll("$name attack",terms)},modifier=Modifier.weight(1f)){Text("$name ${CharacterMath.signed(SheetOverviewRules.total(terms))}")}
   TextButton(onClick={detail=name to terms}){Text("Details")}
  }
  Row{
   TextButton(enabled=!busy&&hasDice,onClick={rollWeapon(weapon,false)}){Text("Roll damage · ${weapon.dice.ifBlank{"Not configured"}}")}
   if(hasDice)TextButton(enabled=!busy,onClick={if(WeaponDamage.hasSavageAttacks(c))pendingCritical=weapon else rollWeapon(weapon,true)}){Text("Roll critical")}
  }
  if(p.optJSONObject("nativeOrigin")?.optString("feat")=="Savage Attacker"&&hasDice)
   TextButton(enabled=!busy&&!inv.optBoolean("nativeSavageSpent"),onClick={
    val copy=JSONObject(record.payload);copy.getJSONObject("inventory").put("nativeSavageSpent",true)
    val damage=OriginActions.weaponDamage(weapon.dice,weapon.modifier,true){Random.nextInt(1,it+1)}
    result="$name Savage Attacker damage: $damage";onChange(SheetOverviewRules.log(record.copy(payload=copy.toString()),result))
   }){Text("Savage Attacker (on hit)")}
 }
 pendingCritical?.let{weapon->
  AlertDialog(onDismissRequest={pendingCritical=null},title={Text("${weapon.name} critical damage")},
   text={Text("Savage Attacks adds one weapon die to a melee weapon critical hit. A thrown weapon makes a ranged attack.")},
   confirmButton={TextButton(enabled=!busy,onClick={pendingCritical=null;rollWeapon(weapon,true,true)}){Text("Melee critical")}},
   dismissButton={TextButton(enabled=!busy,onClick={pendingCritical=null;rollWeapon(weapon,true)}){Text("Standard critical")}})
 }
 SectionTitle("Spellcasting")
 val pools=SheetOverviewRules.objects(inv.optJSONArray("spellSlots"))
 if(pools.isEmpty())Text("No spell slots")
 pools.forEach{s->Text("Level ${s.optInt("level")} · ${(s.optInt("max")-s.optInt("used")).coerceAtLeast(0)}/${s.optInt("max")}"+if(s.optBoolean("regainOnShortRest"))" · Pact" else "")}
 val spells=SheetOverviewRules.objects(inv.optJSONArray("spells"))
 spells.map{LoadoutRules.spellAbility(it,inv.optString("nativeCastingAbility","INT"))}.distinct().forEach{k->val terms=SheetOverviewRules.terms(p,k,true,8);TextButton(onClick={detail="$k spell save DC" to terms}){Text("$k spell DC ${SheetOverviewRules.total(terms)} · details")}}
 OutlinedButton(onClick={quickMagic=!quickMagic}){Text(if(quickMagic)"Hide quick casting" else "Quick casting")}
 fun requestCast(i:Int,j:Int){if(SheetActions.concentrating(spells[i])&&inv.optJSONObject("concentration")!=null)pendingCast=i to j else runCatching{SheetActions.cast(record,i,j)}.onSuccess{onChange(it)}.onFailure{result=it.message?:"Cast failed"}}
 if(quickMagic)spells.forEachIndexed{i,spell->
  Text(spell.optString("name"))
  val l=spell.optInt("level")
  if(l==0)TextButton(enabled=!busy,onClick={requestCast(i,-1)}){Text("Cast cantrip")}
  if(l>0&&spell.optBoolean("ritual"))TextButton(enabled=!busy,onClick={requestCast(i,-2)}){Text("Cast ritual")}
  if((OriginMagic.free(inv,spell)?.optInt("remaining",0)?:0)>0)TextButton(enabled=!busy,onClick={requestCast(i,-3)}){Text("Cast innate free use")}
  pools.forEachIndexed{j,slot->if(OriginMagic.slotAllowed(spell)&&!spell.optBoolean("ritualOnly")&&SpellMath.eligible(l,slot.optInt("level"),slot.optInt("used"),slot.optInt("max")))TextButton(enabled=!busy,onClick={requestCast(i,j)}){Text("Cast level ${slot.optInt("level")}"+if(slot.optBoolean("regainOnShortRest"))" Pact" else "")}}
 }
 pendingCast?.let{(i,j)->AlertDialog(onDismissRequest={pendingCast=null},title={Text("Replace concentration?")},confirmButton={TextButton(enabled=!busy,onClick={runCatching{SheetActions.cast(record,i,j,true)}.onSuccess{onChange(it)}.onFailure{result=it.message?:"Cast failed"};pendingCast=null}){Text("Cast")}},dismissButton={TextButton(onClick={pendingCast=null}){Text("Cancel")}})}
 TextButton(onClick=onMagic){Text("Open spellbook")}
 EffectPanel(record,busy,onChange)
 PortraitPanel(record,busy,onChange)
 LevelPanel(record,busy,onChange)
 OutlinedButton(onClick={featuresOpen=!featuresOpen}){Text(if(featuresOpen)"Hide features & traits" else "Features & traits")}
 if(featuresOpen){
 FeatManagement(record,busy,onChange)
 p.optJSONObject("nativeOrigin")?.let{o->OutlinedButton(onClick={originReference=!originReference}){Text(if(originReference)"Hide SRD origin reference" else "Read SRD origin reference")};if(originReference){val reference=remember(o.optString("edition")){runCatching{OriginReference.read(context,o.optString("edition"))}.getOrElse{"Reference unavailable"}};Text(reference)}}
OriginBenefits.descriptions(p).forEach{(name,description)->Text(name);Text(description)}
 val features=SheetOverviewRules.features(p);if(features.isEmpty())Text("No recorded features");features.forEach{Text(it)}}
 detail?.let{(name,terms)->AlertDialog(onDismissRequest={detail=null},title={Text(name)},text={Column{terms.forEach{Text("${it.label}: ${CharacterMath.signed(it.value)}")};HorizontalDivider();Text("Total: ${SheetOverviewRules.total(terms)}");Text("Recorded fixed modifiers only; situational effects are not included.")}},confirmButton={TextButton(onClick={detail=null}){Text("Done")}})}
}
