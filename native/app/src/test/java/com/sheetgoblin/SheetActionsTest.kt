package com.sheetgoblin
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import org.json.JSONArray
class SheetActionsTest {
 @Test fun diceAndEffects(){
  assertEquals(8,SheetActions.dice("2d6"){4})
  assertEquals(-4,SheetActions.dice("-1d4"){4})
  val inv=JSONObject().put("activeEffects",JSONArray().put(JSONObject().put("name","Cover").put("flat",2).put("targets",JSONArray().put("ac"))))
  assertEquals(12,SheetOverviewRules.total(SheetActions.armorTerms(JSONObject(),inv)))
  assertTrue(SheetActions.effectTerms(inv,"attack").isEmpty())
 }
 @Test fun castSpendsOnlySelectedPool(){
  val row=CreatorRules.record("Test","Custom","Wizard","Custom",CharacterMath.standard,"Standard")
  val root=JSONObject(row.payload);val inv=root.getJSONObject("inventory")
  inv.put("spells",JSONArray().put(JSONObject().put("name","Test spell").put("level",1)))
  inv.put("spellSlots",JSONArray().put(JSONObject().put("level",1).put("max",2).put("used",0)).put(JSONObject().put("level",1).put("max",1).put("used",0).put("regainOnShortRest",true)))
  val next=SheetActions.cast(row.copy(payload=root.toString()),0,1)
  val slots=JSONObject(next.payload).getJSONObject("inventory").getJSONArray("spellSlots")
  assertEquals(0,slots.getJSONObject(0).getInt("used"))
  assertEquals(1,slots.getJSONObject(1).getInt("used"))
  assertTrue(runCatching{SheetActions.cast(next,0,1)}.isFailure)
 }
}
