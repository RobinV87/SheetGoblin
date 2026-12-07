package com.sheetgoblin
import org.json.JSONObject
import org.json.JSONArray
internal object OriginCombat {
 val damageTypes=listOf("Untyped","Acid","Bludgeoning","Cold","Fire","Force","Lightning","Necrotic","Piercing","Poison","Psychic","Radiant","Slashing","Thunder")
 fun damage(amount:Int,type:String,character:JSONObject):Int {
  require(amount>=0)
  val a=character.optJSONArray("nativeOriginResistances")?:JSONArray()
  return if(type!="Untyped"&&(0 until a.length()).any{a.optString(it).equals(type,true)})amount/2 else amount
 }
 const val stoneEnduranceId = "origin:Stone Giant"

 private fun stoneEnduranceResource(character:JSONObject, inventory:JSONObject):JSONObject? {
  val origin=character.optJSONObject("nativeOrigin")?:return null
  if(origin.optString("edition")!="2024" || origin.optString("name")!="Goliath" ||
     origin.optString("option")!="Stone Giant")return null
  val resources=inventory.optJSONArray("combatResources")?:return null
  return (0 until resources.length()).asSequence().mapNotNull{resources.optJSONObject(it)}
   .firstOrNull{it.optString("id")==stoneEnduranceId && it.optInt("remaining")>0}
 }

 fun canUseStoneEndurance(character:JSONObject,inventory:JSONObject):Boolean =
  stoneEnduranceResource(character,inventory)!=null

 internal data class StoneEnduranceResult(val rolled:Int,val prevented:Int,val damage:Int)

 fun applyStoneEndurance(amount:Int,type:String,character:JSONObject,inventory:JSONObject,
  rollD12:()->Int):StoneEnduranceResult? {
  require(amount>0)
  val resource=stoneEnduranceResource(character,inventory)?:return null
  val profile=character.optJSONObject("sheet")?:character
  val constitution=profile.optJSONObject("stats")?.optInt("CON",10)?:10
  val rolled=rollD12()
  require(rolled in 1..12)
  val prevented=(rolled+CharacterMath.modifier(constitution)).coerceIn(0,amount)
  val finalDamage=damage(amount-prevented,type,character)
  resource.put("remaining",resource.optInt("remaining")-1).put("canUndo",false)
  return StoneEnduranceResult(rolled,prevented,finalDamage)
 }
 fun immuneToMagicalSleep(character:JSONObject):Boolean=character.optJSONObject("nativeOrigin")?.optString("name") in listOf("Elf","High Elf","Half-Elf")
 fun advantage(character:JSONObject,ability:String,context:String):Boolean {
  val o=character.optJSONObject("nativeOrigin")?:return false
  val name=o.optString("name");val modern=o.optString("edition")=="2024"
  if(modern&&name=="Gnome"&&ability in listOf("INT","WIS","CHA")&&context.endsWith("save"))return true
  return when(context){
   "Poison save"->name in listOf("Dwarf","Hill Dwarf")
   "Charm save"->name in listOf("Elf","High Elf","Half-Elf")
   "Fear save"->name in listOf("Halfling","Lightfoot Halfling")
   "Ability save"->modern&&name=="Gnome"&&ability in listOf("INT","WIS","CHA")
   "Magic save"->!modern&&name=="Rock Gnome"&&ability in listOf("INT","WIS","CHA")
   "Escape grapple"->modern&&name=="Goliath"
   else->false
  }
 }
}
