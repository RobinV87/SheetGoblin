package com.sheetgoblin
import org.junit.Test
import org.junit.Assert.*
import org.json.JSONObject
class OriginTraitsTest {
 @Test fun breath(){val old=OriginTraits.uses("Dragonborn","2014","Green",6,14).first();assertEquals(1,old.max);assertEquals("short",old.recharge);assertTrue(old.detail.contains("3d6 Poison"));assertTrue(old.detail.contains("CON DC 13"));val modern=OriginTraits.uses("Dragonborn","2024","Red",5,14);assertEquals(3,modern.first().max);assertTrue(modern.first().detail.contains("2d10 Fire"));assertEquals(2,modern.size)}
 @Test fun unlocks(){assertEquals(0,OriginTraits.uses("Tiefling","2014","",1,10).size);assertEquals(2,OriginTraits.uses("Tiefling","2014","",5,10).size);assertEquals("Necrotic",OriginTraits.resistance("Tiefling","Chthonic"))}
 @Test fun spentPreserved(){val row=CharacterRecord(name="Test",payload="""{"character":{"level":5,"nativeOrigin":{"name":"Dragonborn","edition":"2024","option":"Red"}},"inventory":{"combatResources":[{"id":"origin:Breath Weapon","max":2,"remaining":0},{"id":"custom","name":"Custom"}]}}""");val r=OriginTraits.sync(row);val a=JSONObject(r.payload).getJSONObject("inventory").getJSONArray("combatResources");assertEquals("custom",a.getJSONObject(0).getString("id"));assertEquals(1,a.getJSONObject(1).getInt("remaining"));assertEquals(3,a.length())}
}
