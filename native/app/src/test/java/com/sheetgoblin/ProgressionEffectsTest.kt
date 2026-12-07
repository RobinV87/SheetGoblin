package com.sheetgoblin
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import org.json.JSONArray
class ProgressionEffectsTest {
 @Test fun legacyAdvance(){
  val row=CreatorRules.record("Test","Custom","Fighter","Custom",CharacterMath.standard,"Standard")
  val root=JSONObject(row.payload);val c=root.getJSONObject("character");c.put("level",3).put("progression",JSONObject().put("classes",JSONArray().put(JSONObject().put("name","Fighter").put("level",3).put("subclass","Champion").put("custom",42))))
  root.getJSONObject("inventory").put("hp",JSONObject().put("max",20).put("current",0))
  val next=LevelRules.advance(row.copy(payload=root.toString()),0,6,"",choice="ASI:STR,STR")
  val out=JSONObject(next.payload)
  assertEquals(4,out.getJSONObject("character").getInt("level"))
  assertEquals(17,out.getJSONObject("character").getJSONObject("stats").getInt("STR"))
  assertEquals(42,out.getJSONObject("character").getJSONArray("nativeClasses").getJSONObject(0).getInt("custom"))
  assertEquals(0,out.getJSONObject("inventory").getJSONObject("hp").getInt("current"))
 }
 @Test fun rounds(){
  val inv=JSONObject().put("concentration",JSONObject().put("rounds",1)).put("activeEffects",JSONArray().put(JSONObject().put("concentration",true).put("rounds",JSONObject.NULL)).put(JSONObject().put("rounds",2)))
  EffectRounds.next(inv)
  assertFalse(inv.has("concentration"))
  assertEquals(1,inv.getJSONArray("activeEffects").length())
  assertEquals(1,inv.getJSONArray("activeEffects").getJSONObject(0).getInt("rounds"))
 }
 @Test fun portraitPayload(){
  val row=CreatorRules.record("Test","Custom","Wizard","Custom",CharacterMath.standard,"Standard")
  val root=JSONObject(row.payload);root.getJSONObject("character").put("nativePortrait","YWJj")
  val restored=CharacterTransfer.decode(CharacterTransfer.encode(listOf(row.copy(payload=root.toString())))).single()
  assertEquals("YWJj",JSONObject(restored.payload).getJSONObject("character").getString("nativePortrait"))
 }
}
