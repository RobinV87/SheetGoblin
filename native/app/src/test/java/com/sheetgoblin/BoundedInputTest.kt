package com.sheetgoblin
import org.junit.Test
import org.junit.Assert.assertEquals
class BoundedInputTest {
 @Test fun exactLimit() { assertEquals("abc", readBounded("abc".byteInputStream(), 3)) }
 @Test(expected = IllegalArgumentException::class) fun oversized() { readBounded("abcd".byteInputStream(), 3) }
}
