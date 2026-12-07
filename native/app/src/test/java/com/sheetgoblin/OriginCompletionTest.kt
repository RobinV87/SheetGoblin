package com.sheetgoblin
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
class OriginCompletionTest {
 @Test fun resistance(){val c=JSONObject("""{"nativeOriginResistances":["Fire"]}""");assertEquals(5,OriginCombat.damage(11,"Fire",c));assertEquals(11,OriginCombat.damage(11,"Cold",c));assertEquals(Health(9,10,0),Health(10,10,4).damage(OriginCombat.damage(11,"Fire",c)))}
 @Test fun choices(){assertTrue(OriginChoices.valid("Hill Dwarf","2014","","Smith's tools"));assertFalse(OriginChoices.valid("Hill Dwarf","2014","",""));assertTrue(OriginChoices.valid("Human","2024","Elvish, Dwarvish",""));assertFalse(OriginChoices.valid("Human","2024","Elvish, elvish",""))}
 @Test fun conditional(){val c=JSONObject("""{"nativeOrigin":{"name":"Gnome","edition":"2024"}}""");assertTrue(OriginCombat.advantage(c,"INT","Ability save"));assertFalse(OriginCombat.advantage(c,"STR","Ability save"))}
}
