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
