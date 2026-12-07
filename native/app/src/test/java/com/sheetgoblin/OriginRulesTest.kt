package com.sheetgoblin
import org.junit.Test
import org.junit.Assert.*
import org.json.JSONObject
class OriginRulesTest {
 @Test fun editionIsolation(){assertEquals(9,OriginRules.old.size);assertEquals(9,OriginRules.modern.size);assertNull(OriginRules.find("2024","Half-Elf"));assertNull(OriginRules.find("2014","Goliath"))}
 @Test fun fixedBonuses(){val human=OriginRules.find("2014","Human");assertTrue(OriginRules.validBonus(human,"2014",List(6){1}));assertFalse(OriginRules.validBonus(human,"2014",List(6){0}));val half=OriginRules.find("2014","Half-Elf");assertTrue(OriginRules.validBonus(half,"2014",listOf(1,1,0,0,0,2)));assertFalse(OriginRules.validBonus(half,"2014",listOf(2,0,0,0,0,2)))}
 @Test fun dwarfHp(){val row=CharacterRecord(name="Test",payload="""{"character":{"level":3},"inventory":{"hp":{"max":20,"current":20}}}""");val r=OriginRules.apply(row,OriginRules.find("2024","Dwarf"),"2024","","Medium",emptySet());val p=JSONObject(r.payload);assertEquals(23,p.getJSONObject("inventory").getJSONObject("hp").getInt("max"));assertEquals(120,p.getJSONObject("character").getInt("nativeDarkvision"))}
}
