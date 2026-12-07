package com.sheetgoblin
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
class OriginMagicTest {
 @Test fun editionPermissions(){val c=JSONObject("""{"level":5}""");val inv=JSONObject();val o=JSONObject("""{"name":"Tiefling","edition":"2014"}""");OriginMagic.sync(c,inv,o);val spells=SheetOverviewRules.objects(inv.getJSONArray("spells"));assertEquals(3,spells.size);assertFalse(OriginMagic.slotAllowed(spells.last()));o.put("edition","2024").put("option","Infernal");OriginMagic.sync(c,inv,o);assertTrue(OriginMagic.slotAllowed(SheetOverviewRules.objects(inv.getJSONArray("spells")).last()))}
 @Test fun freeUse(){val row=CharacterRecord(name="Test",payload="""{"character":{},"inventory":{"spells":[{"name":"Darkness","level":2,"nativeOriginSpell":true,"nativeFreeResource":"origin:Darkness"}],"combatResources":[{"id":"origin:Darkness","remaining":1,"max":1}]}}""");val cast=SheetActions.cast(row,0,-3);assertEquals(0,JSONObject(cast.payload).getJSONObject("inventory").getJSONArray("combatResources").getJSONObject(0).getInt("remaining"));assertThrows(IllegalArgumentException::class.java){SheetActions.cast(cast,0,-3)}}
}
