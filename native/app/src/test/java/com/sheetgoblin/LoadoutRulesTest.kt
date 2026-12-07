package com.sheetgoblin
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import org.json.JSONArray
class LoadoutRulesTest {
 @Test fun armorDexterity(){
  assertEquals(16,LoadoutRules.armorBase("Scale mail",4))
  assertEquals(13,LoadoutRules.armorBase("Scale mail",-1))
  assertEquals(16,LoadoutRules.armorBase("Chain mail",-2))
  assertEquals(14,LoadoutRules.armorBase("Leather armor",3))
 }
 @Test fun shieldDoesNotStack(){
  val shield=JSONObject().put("category","shield").put("equipped",true).put("equipmentAcBonus",2)
  val inv=JSONObject().put("nativeAutoAc",true).put("items",JSONArray().put(shield).put(shield))
  assertEquals(15,LoadoutRules.effectiveAc(inv,3,10))
 }
 @Test fun limitsAndSource(){
  assertEquals(3,LoadoutRules.cantripLimit(ClassChoice("Wizard"),"2014"))
  assertEquals(4,LoadoutRules.spellLimit(ClassChoice("Wizard"),"2014",16))
  assertEquals("CHA",LoadoutRules.spellAbility(JSONObject().put("nativeCastingAbility","CHA"),"INT"))
 }
}
