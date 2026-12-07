package com.sheetgoblin

import org.json.JSONObject

internal object WeaponDamage {
 private val dicePattern=Regex("([1-9][0-9]?)d(4|6|8|10|12|20|100)")

 fun canRoll(expression:String)=dicePattern.matches(expression)

 fun hasSavageAttacks(character:JSONObject):Boolean =
  character.optJSONObject("nativeOrigin")?.let{
   it.optString("edition")=="2014" && it.optString("name")=="Half-Orc"
  }==true

 data class Roll(val total:Int,val diceCount:Int,val sides:Int,val savageAttacks:Boolean)

 fun roll(expression:String,modifier:Int,character:JSONObject,critical:Boolean,meleeWeaponAttack:Boolean,
  die:(Int)->Int):Roll {
  val match=dicePattern.matchEntire(expression)?:error("Unsupported weapon damage dice")
  val sides=match.groupValues[2].toInt()
  val savage=critical && meleeWeaponAttack && hasSavageAttacks(character)
  val count=match.groupValues[1].toInt()*(if(critical) 2 else 1)+(if(savage) 1 else 0)
  return Roll(((1..count).sumOf{die(sides)}+modifier).coerceAtLeast(0),count,sides,savage)
 }
}
