package com.sheetgoblin
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class AdvancementRulesTest {
 private val base=CharacterMath.standard
 private val origin=listOf(0,0,2,0,0,1)
 private val classes=listOf(ClassChoice("Fighter",4))
 private val trained=setOf("Athletics","Perception")
 private val background=setOf("Arcana","History")
 private val picks=mapOf("Fighter:4" to "ASI:STR,STR")
 @Test fun bonusesAndAsiRemainSeparate(){
  assertEquals(listOf(17,14,15,12,10,9),AdvancementRules.finalScores(base,origin,picks))
  assertTrue(AdvancementRules.valid(base,origin,picks,classes,"2024",trained,background))
  assertFalse(AdvancementRules.valid(base,origin,picks,classes,"2024",trained,setOf("Athletics","History")))
  assertFalse(AdvancementRules.valid(base,origin,emptyMap(),classes,"2024",trained,background))
 }
 @Test fun extraFighterSlots(){
  assertEquals(listOf("Fighter:4","Fighter:6","Fighter:8"),AdvancementRules.slots(listOf(ClassChoice("Fighter",8)),"2014"))
 }
 @Test fun finalPayloadAndHp(){
  val row=CreatorRules.record("Test","Custom","Fighter","Custom",base,"Standard")
  val updated=AdvancementRules.apply(row,base,origin,picks,classes,"2024",trained,background)
  val restored=CharacterTransfer.decode(CharacterTransfer.encode(listOf(updated))).single()
  val root=JSONObject(restored.payload)
  assertEquals(17,root.getJSONObject("character").getJSONObject("stats").getInt("STR"))
  assertEquals(36,root.getJSONObject("inventory").getJSONObject("hp").getInt("max"))
 }
}
