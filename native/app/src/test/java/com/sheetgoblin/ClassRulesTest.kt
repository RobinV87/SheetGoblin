package com.sheetgoblin
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class ClassRulesTest {
 @Test fun multiclassHpUsesStartingClass() {
  val classes=listOf(ClassChoice("Fighter",2),ClassChoice("Wizard",3))
  assertEquals(38,ClassRules.hp(classes,14))
  assertEquals(listOf("STR","CON"),ClassRules.saves(classes,"2014"))
 }
 @Test fun prerequisitesAndLevelCap() {
  val classes=listOf(ClassChoice("Fighter",2),ClassChoice("Wizard",3))
  assertTrue(ClassRules.valid(classes,listOf(13,10,14,13,10,10)))
  assertFalse(ClassRules.valid(classes,listOf(13,10,14,12,10,10)))
  assertFalse(ClassRules.valid(listOf(ClassChoice("Fighter",20),ClassChoice("Wizard",1)),List(6){15}))
 }
 @Test fun editionDifferences() {
  assertEquals(1,ClassRules.subclassLevel("Cleric","2014"))
  assertEquals(3,ClassRules.subclassLevel("Cleric","2024"))
  assertFalse("CHA" in ClassRules.saves(listOf(ClassChoice("Rogue",15)),"2014"))
  assertTrue("CHA" in ClassRules.saves(listOf(ClassChoice("Rogue",15)),"2024"))
 }
 @Test fun payloadSurvivesTransfer() {
  val scores=CharacterMath.standard
  val row=CreatorRules.record("Test","Human","Fighter","Custom",scores,"Standard")
  val updated=CreatorRules.withClasses(row,listOf(ClassChoice("Fighter",2)),scores,"2014")
  val restored=CharacterTransfer.decode(CharacterTransfer.encode(listOf(updated))).single()
  val root=JSONObject(restored.payload)
  assertEquals(2,root.getJSONObject("character").getInt("level"))
  assertEquals(18,root.getJSONObject("inventory").getJSONObject("hp").getInt("max"))
 }
}
