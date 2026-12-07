package com.sheetgoblin
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class StartingRulesTest {
 @Test fun multiclassAndPactPools(){
  assertEquals(listOf(SlotPool(1,4),SlotPool(2,3)),StartingRules.pools(listOf(ClassChoice("Wizard",3),ClassChoice("Paladin",2)),"2014"))
  assertEquals(listOf(SlotPool(1,3),SlotPool(3,2,true)),StartingRules.pools(listOf(ClassChoice("Wizard",2),ClassChoice("Warlock",5)),"2014"))
 }
 @Test fun editionRounding(){
  assertTrue(StartingRules.pools(listOf(ClassChoice("Paladin",1)),"2014").isEmpty())
  assertEquals(listOf(SlotPool(1,2)),StartingRules.pools(listOf(ClassChoice("Paladin",1)),"2024"))
  assertEquals(2,StartingRules.maxSpell(ClassChoice("Paladin",5),"2014"))
  assertEquals(5,StartingRules.maxSpell(ClassChoice("Warlock",20),"2024"))
 }
 @Test fun inventoryRoundTrip(){
  val row=CreatorRules.record("Test","Custom","Wizard","Custom",CharacterMath.standard,"Standard")
  val spell=JSONObject().put("name","Light").put("level",0).put("nativeSourceClass","Wizard").put("prepared",true)
  val result=StartingRules.apply(row,listOf(ClassChoice("Wizard")),"2014","Quarterstaff","",10,"Book",listOf(spell))
  val restored=CharacterTransfer.decode(CharacterTransfer.encode(listOf(result))).single()
  val inv=JSONObject(restored.payload).getJSONObject("inventory")
  assertEquals(2,inv.getJSONArray("items").length())
  assertEquals(10,inv.getJSONObject("currency").getInt("gp"))
  assertEquals("INT",inv.getString("nativeCastingAbility"))
  assertEquals(1,inv.getJSONArray("spells").length())
  assertEquals(13,StartingRules.dc(16,1))
 }
}
