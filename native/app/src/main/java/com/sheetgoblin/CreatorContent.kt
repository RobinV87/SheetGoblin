package com.sheetgoblin

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal data class CreatorSpell(
 val name:String,val level:Int,val page:Int,val casting:String,val range:String,val duration:String,
 val ritual:Boolean,val concentration:Boolean,val summary:String,val classes:Set<String>
){
 fun addDetails(record:JSONObject,edition:String){
  record.put("description",summary).put("castingTime",casting).put("range",range).put("duration",duration)
   .put("ritual",ritual).put("concentration",concentration).put("nativeSrdEdition",edition).put("nativeSrdPage",page)
 }
}
internal class CreatorSpells(val edition:String,val attribution:String,val spells:List<CreatorSpell>){
 private val byName=spells.associateBy{it.name.lowercase() to it.level}
 fun find(name:String,level:Int)=byName[name.lowercase() to level]
 fun eligible(c:ClassChoice,rules:String,query:String)=spells.filter{
  val list=if(c.name in listOf("Fighter","Rogue")&&StartingRules.casting(c,rules)=="INT")"Wizard" else c.name
  list in it.classes&&it.level<=StartingRules.maxSpell(c,rules)&&it.name.contains(query.trim(),true)
 }
 companion object{
  fun version(edition:String)=if(edition=="2024")"5.2.1" else "5.1"
  fun load(context:Context,edition:String):CreatorSpells{
   val v=version(edition)
   return parse(context.assets.open("creator/spells-$v.json").bufferedReader().use{it.readText()},v)
  }
  fun parse(raw:String,edition:String):CreatorSpells{
   val root=JSONObject(raw)
   require(root.getString("license")=="CC-BY-4.0")
   return CreatorSpells(edition,root.getString("attribution"),root.getJSONArray("spells").let{a->
    (0 until a.length()).map{i->
     val s=a.getJSONObject(i)
     val classes=s.getJSONArray("classes")
     CreatorSpell(s.getString("name"),s.getInt("level"),s.getInt("page"),s.getString("casting"),s.getString("range"),s.getString("duration"),s.getBoolean("ritual"),s.getBoolean("concentration"),s.getString("summary"),(0 until classes.length()).map{classes.getString(it)}.toSet())
    }
   })
  }
 }
}
internal data class CreatorGearItem(val name:String,val quantity:Int)
internal data class CreatorGearChoice(val text:String,val items:List<CreatorGearItem>,val gp:Int=0)
internal data class CreatorGearGroup(val id:String,val title:String,val choices:List<CreatorGearChoice>){
 fun chosen(picks:Map<String,Int>)=choices.getOrNull(picks[id]?:0)?:choices.first()
}
internal data class CreatorBackground(
 val name:String,val summary:String,val skills:Set<String>,val tool:String="",
 val abilities:Set<String> = emptySet(),val feat:String="",val magicList:String="",
 val equipment:List<CreatorGearChoice> = emptyList()
)

internal object CreatorContent {
 private fun kit(raw:String,gold:Int=0,label:String?=null):CreatorGearChoice{
  val items=raw.split("|").filter{it.isNotBlank()}.map{
   val parts=it.split("~",limit=2)
   CreatorGearItem(parts.first(),parts.getOrNull(1)?.toInt()?:1)
  }
  val text=(items.map{it.name+if(it.quantity>1)" ×${it.quantity}" else ""}+listOfNotNull(gold.takeIf{it>0}?.let{"$it GP"})).joinToString(", ")
  return CreatorGearChoice(label?:text,items,gold)
 }
 private fun alt(vararg options:String)=options.map{kit(it)}
 private fun group(id:String,label:String,options:List<CreatorGearChoice>)=CreatorGearGroup(id,label,options)
 val instruments=listOf("Bagpipes","Drum","Dulcimer","Flute","Lute","Lyre","Horn","Pan Flute","Shawm","Viol")
 val gamingSets=listOf("Dice Set","Dragonchess Set","Playing Card Set","Three-Dragon Ante Set")
 val artisans=listOf("Alchemist's Supplies","Brewer's Supplies","Calligrapher's Supplies","Carpenter's Tools","Cartographer's Tools","Cobbler's Tools","Cook's Utensils","Glassblower's Tools","Jeweler's Tools","Leatherworker's Tools","Mason's Tools","Painter's Supplies","Potter's Tools","Smith's Tools","Tinker's Tools","Weaver's Tools","Woodcarver's Tools")
 private val simpleMelee=listOf("Club","Dagger","Greatclub","Handaxe","Javelin","Light Hammer","Mace","Quarterstaff","Sickle","Spear")
 private val simple=simpleMelee+listOf("Light Crossbow","Dart","Shortbow","Sling")
 private val martialMelee=listOf("Battleaxe","Flail","Glaive","Greataxe","Greatsword","Halberd","Lance","Longsword","Maul","Morningstar","Pike","Rapier","Scimitar","Shortsword","Trident","War Pick","Warhammer","Whip")
 private val martial=martialMelee+listOf("Blowgun","Hand Crossbow","Heavy Crossbow","Longbow","Net")
 private fun weapons(names:List<String>,suffix:String="")=names.map{kit(it+suffix)}
 private fun crossbowOrSimple()=listOf(kit("Light Crossbow|Bolts~20"))+weapons(simple)

 // SRD 5.1 class equipment choices, pages 8–52; options are structured, not copied from the old catalog.
 private fun oldGear(clazz:String):List<Pair<String,List<CreatorGearChoice>>> = when(clazz){
  "Barbarian"->listOf("Martial weapon" to weapons(listOf("Greataxe")+(martialMelee-"Greataxe")),"Secondary weapons" to (listOf(kit("Handaxe~2"))+weapons(simple)),"Included equipment" to alt("Explorer's Pack|Javelin~4"))
  "Bard"->listOf("Weapon" to weapons(listOf("Rapier","Longsword")+simple),"Pack" to alt("Diplomat's Pack","Entertainer's Pack"),"Instrument" to alt(*instruments.toTypedArray()),"Included equipment" to alt("Leather Armor|Dagger"))
  "Cleric"->listOf("Weapon" to alt("Mace"),"Armor" to alt("Scale Mail","Leather Armor"),"Ranged or simple weapon" to crossbowOrSimple(),"Pack" to alt("Priest's Pack","Explorer's Pack"),"Included equipment" to alt("Shield|Holy Symbol"))
  "Druid"->listOf("Shield or simple weapon" to (listOf(kit("Shield"))+weapons(simple)),"Melee weapon" to weapons(listOf("Scimitar")+simpleMelee),"Included equipment" to alt("Leather Armor|Explorer's Pack|Druidic Focus"))
  "Fighter"->listOf("Armor" to alt("Chain Mail","Leather Armor|Longbow|Arrows~20"),"Martial weapon" to weapons(martial),"Shield or second martial weapon" to (listOf(kit("Shield"))+weapons(martial)),"Additional weapons" to alt("Light Crossbow|Bolts~20","Handaxe~2"),"Pack" to alt("Dungeoneer's Pack","Explorer's Pack"))
  "Monk"->listOf("Weapon" to weapons(listOf("Shortsword")+simple),"Pack" to alt("Dungeoneer's Pack","Explorer's Pack"),"Included equipment" to alt("Dart~10"))
  "Paladin"->listOf("Martial weapon" to weapons(martial),"Shield or second martial weapon" to (listOf(kit("Shield"))+weapons(martial)),"Additional weapons" to (listOf(kit("Javelin~5"))+weapons(simpleMelee)),"Pack" to alt("Priest's Pack","Explorer's Pack"),"Included equipment" to alt("Chain Mail|Holy Symbol"))
  "Ranger"->listOf("Armor" to alt("Scale Mail","Leather Armor"),"Melee weapons" to (listOf(kit("Shortsword~2"))+simpleMelee.map{kit(it+"~2")}),"Pack" to alt("Dungeoneer's Pack","Explorer's Pack"),"Included equipment" to alt("Longbow|Quiver|Arrows~20"))
  "Rogue"->listOf("Weapon" to alt("Rapier","Shortsword"),"Second weapon" to alt("Shortbow|Quiver|Arrows~20","Shortsword"),"Pack" to alt("Burglar's Pack","Dungeoneer's Pack","Explorer's Pack"),"Included equipment" to alt("Leather Armor|Dagger~2|Thieves' Tools"))
  "Sorcerer"->listOf("Weapon" to crossbowOrSimple(),"Spellcasting supplies" to alt("Component Pouch","Arcane Focus"),"Pack" to alt("Dungeoneer's Pack","Explorer's Pack"),"Included equipment" to alt("Dagger~2"))
  "Warlock"->listOf("Weapon" to crossbowOrSimple(),"Spellcasting supplies" to alt("Component Pouch","Arcane Focus"),"Pack" to alt("Scholar's Pack","Dungeoneer's Pack"),"Second weapon" to weapons(simple),"Included equipment" to alt("Leather Armor|Dagger~2"))
  "Wizard"->listOf("Weapon" to alt("Quarterstaff","Dagger"),"Spellcasting supplies" to alt("Component Pouch","Arcane Focus"),"Pack" to alt("Scholar's Pack","Explorer's Pack"),"Included equipment" to alt("Spellbook"))
  else->emptyList()
 }
 // SRD 5.2.1 Core Class Traits. The edition uses whole packages or gold, rather than 2014 pick groups.
 private fun modernGear(clazz:String,instrument:String,tool:String):List<CreatorGearChoice>{
  val (a,coin,cash)=when(clazz){
   "Barbarian"->Triple("Greataxe|Handaxe~4|Explorer's Pack",15,75)
   "Bard"->Triple("Leather Armor|Dagger~2|$instrument|Entertainer's Pack",19,90)
   "Cleric"->Triple("Chain Shirt|Shield|Mace|Holy Symbol|Priest's Pack",7,110)
   "Druid"->Triple("Leather Armor|Shield|Sickle|Druidic Focus (Quarterstaff)|Explorer's Pack|Herbalism Kit",9,50)
   "Fighter"->return listOf(kit("Chain Mail|Greatsword|Flail|Javelin~8|Dungeoneer's Pack",4),kit("Studded Leather Armor|Scimitar|Shortsword|Longbow|Arrows~20|Quiver|Dungeoneer's Pack",11),kit("",155))
   "Monk"->Triple("Spear|Dagger~5|$tool|Explorer's Pack",11,50)
   "Paladin"->Triple("Chain Mail|Shield|Longsword|Javelin~6|Holy Symbol|Priest's Pack",9,150)
   "Ranger"->Triple("Studded Leather Armor|Scimitar|Shortsword|Longbow|Arrows~20|Quiver|Druidic Focus (mistletoe)|Explorer's Pack",7,150)
   "Rogue"->Triple("Leather Armor|Dagger~2|Shortsword|Shortbow|Arrows~20|Quiver|Thieves' Tools|Burglar's Pack",8,100)
   "Sorcerer"->Triple("Spear|Dagger~2|Arcane Focus (crystal)|Dungeoneer's Pack",28,50)
   "Warlock"->Triple("Leather Armor|Sickle|Dagger~2|Arcane Focus (orb)|Book (occult lore)|Scholar's Pack",15,100)
   "Wizard"->Triple("Dagger~2|Arcane Focus (Quarterstaff)|Robe|Spellbook|Scholar's Pack",5,55)
   else->return emptyList()
  }
  return listOf(kit(a,coin),kit("",cash))
 }
 fun backgrounds(edition:String):List<CreatorBackground> = if(edition=="2014")listOf(
  CreatorBackground("Acolyte","You served a temple and learned its rites.",setOf("Insight","Religion"),
   equipment=listOf(kit("Holy Symbol|Prayer Book or Prayer Wheel|Incense~5|Vestments|Common Clothes|Pouch",15)))
 ) else listOf(
  CreatorBackground("Acolyte","You served a temple and learned its rites.",setOf("Insight","Religion"),"Calligrapher's Supplies",setOf("INT","WIS","CHA"),"Magic Initiate","Cleric",
   listOf(kit("Calligrapher's Supplies|Book (prayers)|Holy Symbol|Parchment~10|Robe",8),kit("",50))),
  CreatorBackground("Criminal","You learned to work unnoticed and escape trouble.",setOf("Sleight of Hand","Stealth"),"Thieves' Tools",setOf("DEX","CON","INT"),"Alert",
   equipment=listOf(kit("Dagger~2|Thieves' Tools|Crowbar|Pouch~2|Traveler's Clothes",16),kit("",50))),
  CreatorBackground("Sage","You spent years studying and recording what you learned.",setOf("Arcana","History"),"Calligrapher's Supplies",setOf("CON","INT","WIS"),"Magic Initiate","Wizard",
   listOf(kit("Quarterstaff|Calligrapher's Supplies|Book (history)|Parchment~8|Robe",8),kit("",50))),
  CreatorBackground("Soldier","You trained and served in a fighting force.",setOf("Athletics","Intimidation"),"Gaming Set",setOf("STR","DEX","CON"),"Savage Attacker",
   equipment=listOf(kit("Spear|Shortbow|Arrows~20|Gaming Set|Healer's Kit|Quiver|Traveler's Clothes",14),kit("",50)))
 )
 fun groups(clazz:String,edition:String,background:CreatorBackground?,instrument:String,tool:String,gamingSet:String):List<CreatorGearGroup>{
  val out=if(edition=="2014")oldGear(clazz).mapIndexed{i,(label,choices)->group("$edition:$clazz:$i","$clazz · $label",choices)}
   else modernGear(clazz,instrument,tool).takeIf{it.isNotEmpty()}?.let{listOf(group("$edition:$clazz:0","$clazz · Starting package",it))}.orEmpty()
  return out+background?.takeIf{it.equipment.isNotEmpty()}?.let{b->
   val choices=b.equipment.map{option->option.copy(text=option.text.replace("Gaming Set",gamingSet),items=option.items.map{if(it.name=="Gaming Set")it.copy(name=gamingSet)else it})}
   listOf(group("$edition:background:${b.name}", "${b.name} · Background equipment", choices))
  }.orEmpty()
 }
 fun bonusEligible(abilities:Set<String>,bonuses:List<Int>):Boolean=abilities.isEmpty()||
  bonuses.size==6&&bonuses.withIndex().all{(i,n)->n==0||CharacterMath.abilities[i] in abilities}
 fun hasBackgroundFeat(character:JSONObject,feat:String)=character.optJSONObject("nativeBackground")?.optString("feat")==feat
 fun hasFeat(character:JSONObject,feat:String)=hasBackgroundFeat(character,feat)||character.optJSONObject("nativeOrigin")?.optString("feat")==feat

 fun applyBackground(row:CharacterRecord,background:CreatorBackground?,tool:String,language:String,magic:JSONObject?,classTools:Set<String>):CharacterRecord{
  if(background==null&&classTools.isEmpty())return row
  val root=JSONObject(row.payload);val c=root.getJSONObject("character");val inv=root.getJSONObject("inventory")
  if(classTools.isNotEmpty())c.put("nativeClassTools",JSONArray(classTools.sorted()))
  if(background!=null){
   val entry=JSONObject().put("name",background.name).put("feat",background.feat).put("tool",tool)
   if(magic!=null)entry.put("magicInitiate",magic)
   c.put("nativeBackground",entry)
   if(tool.isNotBlank())c.put("nativeBackgroundTools",JSONArray(listOf(tool)))
   if(language.isNotBlank())c.put("nativeBackgroundLanguages",JSONArray(OriginChoices.languages(language)))
   if(background.feat.isNotBlank())c.put("nativeBackgroundFeats",JSONArray(listOf(background.feat)))
   magic?.let{m->
    // Keep the background grant independent of a Human's bonus origin feat.
    val spells=inv.optJSONArray("spells")?:JSONArray().also{inv.put("spells",it)}
    MagicInitiate.grant(inv,m,spells,"background:Magic Initiate")
   }
  }
  return row.copy(payload=root.toString())
 }
}
