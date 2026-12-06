package com.sheetgoblin
import org.junit.Test
import org.junit.Assert.assertEquals
class InventoryMathTest {
 @Test fun capacity(){assertEquals(150.0,InventoryMath.capacity(10,"Medium"),0.001);assertEquals(75.0,InventoryMath.capacity(10,"Tiny"),0.001);assertEquals(300.0,InventoryMath.capacity(10,"Large"),0.001)}
 @Test fun coins(){assertEquals(2.0,InventoryMath.coinWeight(100),0.001)}
}
