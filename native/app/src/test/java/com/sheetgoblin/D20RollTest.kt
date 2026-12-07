package com.sheetgoblin
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class D20RollTest {
 private fun origin(edition:String,name:String)=JSONObject().put("nativeOrigin",JSONObject().put("edition",edition).put("name",name))
 private val halfling=origin("2024","Halfling")

 @Test fun eitherEditionCanKeepTheOriginalOne() {
  val roll=D20Roll.start("Normal"){1}
  assertTrue(roll.offersLuck(halfling))
  assertTrue(roll.offersLuck(origin("2014","Lightfoot Halfling")))
  assertEquals(1,roll.kept)
  assertNull(roll.replacedOneWith)
 }

 @Test fun theReplacementIsMandatoryAndCannotRerollAgain() {
  val initial=D20Roll.start("Normal"){1}
  assertEquals(15,initial.rerollOne(halfling){15}.kept)
  val stillOne=initial.rerollOne(halfling){1}
  assertEquals(1,stillOne.kept)
  assertFalse(stillOne.offersLuck(halfling))
  assertSame(stillOne,stillOne.rerollOne(halfling){error("No second reroll")})
 }

 @Test fun twoDiceOnlyReplaceOneThenApplyAdvantageOrDisadvantage() {
  val advantage=D20Roll.start("Advantage"){1}.rerollOne(halfling){17}
  assertEquals(listOf(17,1),advantage.dice)
  assertEquals(17,advantage.kept)
  assertFalse(advantage.offersLuck(halfling))
  val dice=listOf(1,8).iterator()
  assertEquals(8,D20Roll.start("Disadvantage"){dice.next()}.rerollOne(halfling){17}.kept)
 }

 @Test fun unrelatedOriginsAndNonOnesDoNotPrompt() {
  val roll=D20Roll.start("Normal"){1}
  assertFalse(roll.offersLuck(origin("2024","Orc")))
  assertFalse(roll.offersLuck(origin("2014","Halfling")))
  assertFalse(roll.offersLuck(JSONObject()))
  assertFalse(D20Roll.start("Normal"){20}.offersLuck(halfling))
 }
}
