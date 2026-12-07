package com.sheetgoblin
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
class OriginTimedTest {
 @Test fun duration(){val inv=JSONObject("""{"custom":7}""");OriginTimed.start(inv,"origin:Large Form");assertEquals(45,OriginTimed.speed(35,inv));assertEquals("Large",OriginTimed.size("Medium",inv));repeat(99){OriginTimed.next(inv)};assertTrue(OriginTimed.active(inv,"origin:Large Form"));OriginTimed.next(inv);assertEquals(35,OriginTimed.speed(35,inv));assertEquals(7,inv.getInt("custom"))}
 @Test fun saves(){val c=JSONObject("""{"nativeOrigin":{"name":"Gnome","edition":"2024"}}""");assertTrue(OriginCombat.advantage(c,"WIS","Fear save"));assertFalse(OriginCombat.advantage(c,"STR","Fear save"));assertTrue(OriginCombat.immuneToMagicalSleep(JSONObject("""{"nativeOrigin":{"name":"High Elf","edition":"2014"}}""")));assertFalse(OriginCombat.immuneToMagicalSleep(c))}
}
