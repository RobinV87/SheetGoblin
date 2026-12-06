package com.sheetgoblin
import org.junit.Test
import org.junit.Assert.*
class ProgressionMathTest {
 @Test fun thresholds(){assertEquals(300,ProgressionMath.next(1));assertFalse(ProgressionMath.ready(1,299));assertTrue(ProgressionMath.ready(1,300));assertNull(ProgressionMath.next(20));assertFalse(ProgressionMath.ready(20,999999))}
 @Test fun progress(){assertEquals(0.5f,ProgressionMath.progress(1,150),0.001f);assertEquals(1f,ProgressionMath.progress(1,900),0.001f);assertEquals(0f,ProgressionMath.progress(2,0),0.001f)}
}
