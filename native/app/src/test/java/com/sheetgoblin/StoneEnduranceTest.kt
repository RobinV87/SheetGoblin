package com.sheetgoblin

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class StoneEnduranceTest {
 private fun character(con:Int=14)=JSONObject("""{"nativeOrigin":{"edition":"2024","name":"Goliath","option":"Stone Giant"},"stats":{"CON":$con},"nativeOriginResistances":["Fire"]}""")
 private fun inventory(uses:Int=1)=JSONObject("""{"hp":{"current":18,"max":18,"temp":4},"combatResources":[{"id":"origin:Stone Giant","remaining":$uses,"max":2},{"id":"manual:1","remaining":2}]}""")

 @Test fun reactionReducesBeforeResistanceThenTemporaryHp() {
  val c=character()
  val inv=inventory()
  val result=OriginCombat.applyStoneEndurance(19,"Fire",c,inv){6}!!
  assertEquals(8,result.prevented)
  assertEquals(5,result.damage)
  assertEquals(Health(17,18,0),Health(18,18,4).damage(result.damage))
  assertEquals(0,inv.getJSONArray("combatResources").getJSONObject(0).getInt("remaining"))
  assertEquals(2,inv.getJSONArray("combatResources").getJSONObject(1).getInt("remaining"))
  assertFalse(OriginCombat.canUseStoneEndurance(c,inv))
  assertNull(OriginCombat.applyStoneEndurance(19,"Fire",c,inv){error("Must not roll again")})
 }

 @Test fun clampsReductionWithoutIncreasingDamageOrCreatingHealing() {
  assertEquals(0,OriginCombat.applyStoneEndurance(3,"Untyped",character(),inventory()){12}!!.damage)
  assertEquals(3,OriginCombat.applyStoneEndurance(3,"Untyped",character(1),inventory()){1}!!.damage)
 }

 @Test fun wrongEditionAndAncestryDoNotSpendALegacyResource() {
  val inv=inventory()
  val snapshot=inv.toString()
  for((key,value) in listOf("edition" to "2014","option" to "Fire Giant")){
   val c=character()
   c.getJSONObject("nativeOrigin").put(key,value)
   assertNull(OriginCombat.applyStoneEndurance(9,"Untyped",c,inv){error("Ineligible roll")})
  }
  assertEquals(snapshot,inv.toString())
 }

 @Test fun invalidRollDoesNotSpendAUse() {
  val inv=inventory()
  val snapshot=inv.toString()
  assertThrows(IllegalArgumentException::class.java){
   OriginCombat.applyStoneEndurance(9,"Untyped",character(),inv){13}
  }
  assertEquals(snapshot,inv.toString())
 }
}
