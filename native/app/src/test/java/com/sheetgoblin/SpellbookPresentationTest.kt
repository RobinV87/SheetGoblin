package com.sheetgoblin

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class SpellbookPresentationTest {
 @Test fun cantripNeedsNoSlot() {
  assertEquals(listOf(-1),availableCastMethods(JSONObject().put("level",0),JSONObject(),emptyList()).map{it.id})
 }

 @Test fun giftsAndPactSlotsKeepTheirOriginalIndices() {
  val spell=JSONObject("""{"level":1,"nativeOriginSpell":true,"nativeSlotAllowed":true,"nativeFreeResource":"origin:Hex"}""")
  val inv=JSONObject("""{"combatResources":[{"id":"origin:Hex","remaining":1}]}""")
  val slots=listOf(
   JSONObject("""{"level":1,"max":2,"used":2}"""),
   JSONObject("""{"level":3,"max":2,"used":1,"regainOnShortRest":true}""")
  )
  assertEquals(listOf(-3,1),availableCastMethods(spell,inv,slots).map{it.id})
  assertEquals("Level 3 pact slot",availableCastMethods(spell,inv,slots).last().label)
  spell.put("nativeSlotAllowed",false)
  assertEquals(listOf(-3),availableCastMethods(spell,inv,slots).map{it.id})
 }

 @Test fun ritualOnlyCannotAccidentallySpendASlot() {
  val spell=JSONObject("""{"level":2,"ritual":true,"ritualOnly":true}""")
  assertEquals(listOf(-2),availableCastMethods(spell,JSONObject(),listOf(JSONObject("""{"level":2,"max":1,"used":0}"""))).map{it.id})
 }
}
