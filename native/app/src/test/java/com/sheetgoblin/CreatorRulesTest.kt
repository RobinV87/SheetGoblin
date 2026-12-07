package com.sheetgoblin
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import kotlin.random.Random

class CreatorRulesTest {
 @Test fun rollsStayWithinBounds() {
  val random=Random(42)
  repeat(1000){assertTrue(CreatorRules.roll(random) in 3..18)}
 }
 @Test fun scoreModesValidate() {
  assertTrue(CreatorRules.validScores("Standard",listOf(8,15,14,13,12,10)))
  assertFalse(CreatorRules.validScores("Standard",List(6){15}))
  assertTrue(CreatorRules.validScores("Point buy",listOf(15,15,15,8,8,8)))
  assertFalse(CreatorRules.validScores("Point buy",List(6){15}))
  assertFalse(CreatorRules.validScores("Rolled",listOf(19,10,10,10,10,10)))
 }
 @Test fun createdCharacterSurvivesTransfer() {
  val row=CreatorRules.record(" Test ","Human","Fighter","Custom",CharacterMath.standard,"Standard")
  val restored=CharacterTransfer.decode(CharacterTransfer.encode(listOf(row))).single()
  assertEquals("Test",restored.name)
  assertEquals(15,JSONObject(restored.payload).getJSONObject("character").getJSONObject("stats").getInt("STR"))
 }
}
