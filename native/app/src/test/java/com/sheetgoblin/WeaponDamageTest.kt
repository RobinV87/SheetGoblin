package com.sheetgoblin

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class WeaponDamageTest {
 private fun origin(edition:String="2014",name:String="Half-Orc")=
  JSONObject().put("nativeOrigin",JSONObject().put("edition",edition).put("name",name))

 @Test fun halfOrcGreatswordAddsOneDieNotOneExtraSet() {
  val rolls=mutableListOf<Int>()
  val c=origin()
  val unchanged=c.toString()
  val r=WeaponDamage.roll("2d6",3,c,true,true){rolls.add(it);4}
  assertEquals(listOf(6,6,6,6,6),rolls)
  assertEquals(23,r.total)
  assertTrue(r.savageAttacks)
  assertEquals(unchanged,c.toString())
 }

 @Test fun regularAndRangedAttacksDoNotGetRacialDie() {
  assertEquals(5,WeaponDamage.roll("1d8",3,origin(),false,true){2}.total)
  val ranged=WeaponDamage.roll("1d8",3,origin(),true,false){2}
  assertEquals(7,ranged.total)
  assertFalse(ranged.savageAttacks)
 }

 @Test fun modernAndLegacyUnidentifiedCharactersOnlyGetNormalCriticalDice() {
  for(c in listOf(origin("2024","Orc"),origin("2024"),origin(name="Human"),JSONObject().put("race","Half-Orc"))) {
   val r=WeaponDamage.roll("2d6",3,c,true,true){4}
   assertEquals(19,r.total)
   assertEquals(4,r.diceCount)
   assertFalse(r.savageAttacks)
  }
 }

 @Test fun modifierIsAppliedOnceAndCannotHeal() {
  assertEquals(1,WeaponDamage.roll("1d4",-2,origin(),true,true){1}.total)
  assertEquals(0,WeaponDamage.roll("1d4",-3,origin(),false,false){1}.total)
 }
}
