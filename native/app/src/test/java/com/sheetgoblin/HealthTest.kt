package com.sheetgoblin
import org.junit.Test
import org.junit.Assert.assertEquals
class HealthTest {
 @Test fun tempAbsorbsDamage(){assertEquals(Health(8,10,0),Health(10,10,3).damage(5))}
 @Test fun damageClamps(){assertEquals(Health(0,10,0),Health(2,10,0).damage(9))}
 @Test fun healingClamps(){assertEquals(Health(10,10,2),Health(8,10,2).heal(9))}
}
