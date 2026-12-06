package com.sheetgoblin
import org.junit.Test
import org.junit.Assert.*
class SpellMathTest {
 @Test fun slots(){assertTrue(SpellMath.eligible(2,3,0,1));assertFalse(SpellMath.eligible(2,1,0,1));assertFalse(SpellMath.eligible(2,2,1,1));assertFalse(SpellMath.eligible(0,1,0,1))}
 @Test fun dc(){assertEquals(15,SpellMath.dc(4,3))}
}
