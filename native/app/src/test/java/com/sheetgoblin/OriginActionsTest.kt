package com.sheetgoblin
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
class OriginActionsTest {
 @Test fun adrenaline(){val inv=JSONObject("""{"hp":{"temp":5},"combatResources":[{"id":"origin:Adrenaline Rush","remaining":1}]}""");OriginActions.use(inv,"origin:Adrenaline Rush",3);assertEquals(5,inv.getJSONObject("hp").getInt("temp"));assertThrows(IllegalArgumentException::class.java){OriginActions.use(inv,"origin:Adrenaline Rush",3)}}
 @Test fun breath(){val inv=JSONObject("""{"combatResources":[{"id":"origin:Breath Weapon","remaining":1,"description":"2d10 Fire"}]}""");assertEquals("Breath damage 14; successful save 7",OriginActions.use(inv,"origin:Breath Weapon",3){7})}
 @Test fun savage(){val rolls=listOf(2,7).iterator();assertEquals(10,OriginActions.weaponDamage("1d8",3,true){rolls.next()})}
}
