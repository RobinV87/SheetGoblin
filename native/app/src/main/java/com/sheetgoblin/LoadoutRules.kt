package com.sheetgoblin
import org.json.JSONObject

internal object LoadoutRules {
 data class Bundle(val weapon:String,val armor:String,val shield:Boolean,val gear:String)
 fun bundles(clazz:String):List<Bundle>{
  val martial=clazz in listOf("Fighter","Paladin","Barbarian","Ranger")
  val armor=when(clazz){"Fighter","Paladin"->"Chain mail";"Ranger","Rogue","Bard","Warlock","Druid"->"Leather armor";"Cleric"->"Scale mail";else->""}
  return listOf(Bundle(StartingRules.suggestedWeapon(clazz),armor,clazz in listOf("Fighter","Paladin","Cleric"),"Backpack\nBedroll\nRations"),Bundle(if(martial)"Longsword" else "Dagger",if(armor.isEmpty())"" else "Leather armor",false,"Backpack\nRope\nTorch"))
 }
 fun background(name:String)=when(name.trim().lowercase()){
  "acolyte"->"Holy symbol\nCommon clothes" to 15
  "criminal"->"Crowbar\nCommon clothes" to 15
  "sage"->"Ink\nQuill\nCommon clothes" to 10
  "soldier"->"Insignia\nCommon clothes" to 10
  else->"Common clothes" to 0
 }
 fun armorBase(name:String,dex:Int)=when(name.lowercase()){"leather armor"->11+dex;"studded leather armor"->12+dex;"chain shirt"->13+minOf(2,dex);"scale mail"->14+minOf(2,dex);"chain mail"->16;else->10+dex}
 fun armorWeight(name:String)=when(name){"Leather armor"->10;"Scale mail"->45;"Chain mail"->55;else->0}
 fun effectiveAc(inv:JSONObject,dex:Int,manual:Int):Int{
  val items=inv.optJSONArray("items")
  val equipped=(0 until (items?.length()?:0)).mapNotNull{items?.optJSONObject(it)}.filter{it.optBoolean("equipped")&&it.optString("locationId").isEmpty()}
  val armor=equipped.firstOrNull{it.optBoolean("nativeArmor")}
  val base=if(inv.optBoolean("nativeAutoAc"))armorBase(armor?.optString("name").orEmpty(),dex) else manual
  return base+equipped.filter{it.optString("category")!="shield"}.sumOf{it.optInt("equipmentAcBonus")}+(equipped.filter{it.optString("category")=="shield"}.maxOfOrNull{it.optInt("equipmentAcBonus")}?:0)
 }
 fun cantripLimit(c:ClassChoice,edition:String):Int{
  if(StartingRules.casting(c,edition).isEmpty())return 0
  val base=when(c.name){"Bard","Druid","Warlock","Fighter","Rogue"->2;"Cleric","Wizard"->3;"Sorcerer"->4;else->0}
  if(base==0)return 0
  return base+(if(c.level>=4)1 else 0)+(if(c.level>=10&&c.name !in listOf("Fighter","Rogue"))1 else 0)
 }
 private val known=mapOf("Bard" to listOf(4,5,6,7,8,9,10,11,12,14,15,15,16,18,19,19,20,22,22,22),"Sorcerer" to listOf(2,3,4,5,6,7,8,9,10,11,12,12,13,13,14,14,15,15,15,15),"Warlock" to listOf(2,3,4,5,6,7,8,9,10,10,11,11,12,12,13,13,14,14,15,15),"Ranger" to listOf(0,2,3,3,4,4,5,5,6,6,7,7,8,8,9,9,10,10,11,11))
 fun spellLimit(c:ClassChoice,edition:String,score:Int):Int{
  if(StartingRules.casting(c,edition).isEmpty())return 0
  if(edition=="2024")return when(c.name){"Paladin","Ranger"->listOf(2,3,4,5,6,6,7,7,9,9,10,10,11,11,12,12,14,14,15,15)[c.level-1];"Wizard","Cleric","Druid","Bard"->listOf(4,5,6,7,9,10,11,12,14,15,16,16,17,17,18,18,19,19,20,22)[c.level-1];else->known[c.name]?.get(c.level-1)?:maxOf(3,c.level/2+2)}
  return known[c.name]?.get(c.level-1)?:when(c.name){"Fighter","Rogue"->maxOf(3,c.level/2+2);else->maxOf(1,(if(c.name=="Paladin")c.level/2 else c.level)+CharacterMath.modifier(score))}
 }
 data class Spell(val name:String,val level:Int,val classes:String)
 // Small original index of SRD spell names; no copied descriptions.
 val catalog=listOf(
 Spell("Light",0,"Bard Cleric Sorcerer Wizard"),Spell("Mage Hand",0,"Bard Sorcerer Warlock Wizard Fighter Rogue"),Spell("Fire Bolt",0,"Sorcerer Wizard Fighter Rogue"),Spell("Guidance",0,"Cleric Druid"),Spell("Sacred Flame",0,"Cleric"),Spell("Eldritch Blast",0,"Warlock"),Spell("Minor Illusion",0,"Bard Sorcerer Warlock Wizard Fighter Rogue"),Spell("Produce Flame",0,"Druid"),
 Spell("Magic Missile",1,"Sorcerer Wizard Fighter Rogue"),Spell("Shield",1,"Sorcerer Wizard Fighter Rogue"),Spell("Cure Wounds",1,"Bard Cleric Druid Paladin Ranger"),Spell("Bless",1,"Cleric Paladin"),Spell("Healing Word",1,"Bard Cleric Druid"),Spell("Detect Magic",1,"Bard Cleric Druid Paladin Ranger Sorcerer Wizard"),Spell("Charm Person",1,"Bard Druid Sorcerer Warlock Wizard Rogue"),Spell("Hex",1,"Warlock"),Spell("Misty Step",2,"Sorcerer Warlock Wizard Fighter Rogue"),Spell("Invisibility",2,"Bard Sorcerer Warlock Wizard Rogue"),Spell("Fireball",3,"Sorcerer Wizard Fighter"),Spell("Counterspell",3,"Sorcerer Warlock Wizard Fighter"),Spell("Fly",3,"Sorcerer Warlock Wizard"),Spell("Dimension Door",4,"Bard Sorcerer Warlock Wizard"),Spell("Hold Monster",5,"Bard Sorcerer Warlock Wizard"))
 fun spellAbility(spell:JSONObject,fallback:String)=spell.optString("nativeCastingAbility").takeIf{it in listOf("INT","WIS","CHA")}?:fallback
}
