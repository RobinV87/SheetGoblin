package com.sheetgoblin
import org.junit.Test
import org.junit.Assert.assertEquals
class CharacterMathTest {
 @Test fun modifiers() { assertEquals(-1,CharacterMath.modifier(9)); assertEquals(2,CharacterMath.modifier(14)) }
 @Test fun proficiency() { assertEquals(2,CharacterMath.proficiency(1)); assertEquals(3,CharacterMath.proficiency(5)); assertEquals(6,CharacterMath.proficiency(20)) }
 @Test fun pointBuy() { assertEquals(27, listOf(15,15,15,8,8,8).sumOf { CharacterMath.cost(it) }) }
}
