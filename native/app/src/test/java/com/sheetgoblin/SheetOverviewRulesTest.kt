package com.sheetgoblin
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import org.json.JSONArray
class SheetOverviewRulesTest {
 @Test fun breakdown(){
  val p=JSONObject().put("level",5).put("stats",JSONObject().put("INT",18).put("dex",9))
  assertEquals(15,SheetOverviewRules.total(SheetOverviewRules.terms(p,"INT",true,8)))
  assertEquals(-1,SheetOverviewRules.total(SheetOverviewRules.terms(p,"DEX",false)))
 }
 @Test fun features(){
  val p=JSONObject().put("features",JSONArray().put(JSONObject().put("name","Extra Attack"))).put("nativeClassMilestones",JSONArray().put("Extra Attack")).put("nativeAdvancement",JSONObject().put("Fighter:4","Feat:Custom"))
  assertEquals(listOf("Extra Attack","Custom"),SheetOverviewRules.features(p))
 }
 @Test fun historyPreservesInventory(){
  val row=CreatorRules.record("Test","Custom","Wizard","Custom",CharacterMath.standard,"Standard")
  val root=JSONObject(row.payload);root.getJSONObject("inventory").put("custom",42)
  val next=SheetOverviewRules.log(row.copy(payload=root.toString()),"Check: 12")
  val inv=JSONObject(next.payload).getJSONObject("inventory")
  assertEquals(42,inv.getInt("custom"))
  assertEquals("Check: 12",inv.getJSONArray("rollLog").getJSONObject(0).getString("text"))
 }
}
