package com.sheetgoblin
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
class OriginUpgradeTest {
 @Test fun preserves(){val row=CharacterRecord(name="Test",payload="""{"character":{"level":5,"custom":"keep","nativeOrigin":{"name":"Dragonborn","edition":"2024","option":"Red"}},"inventory":{"combatResources":[{"id":"origin:Breath Weapon","max":3,"remaining":1,"custom":"keep"}],"spells":[{"name":"Custom","level":1}],"hp":{"current":7,"max":20}}}""")
 val upgraded=OriginUpgrade.upgrade(row);val root=JSONObject(upgraded.payload);val inv=root.getJSONObject("inventory")
 assertEquals(row.id,upgraded.id);assertEquals("keep",root.getJSONObject("character").getString("custom"));assertEquals(7,inv.getJSONObject("hp").getInt("current"));assertEquals(1,inv.getJSONArray("combatResources").getJSONObject(0).getInt("remaining"));assertEquals("keep",inv.getJSONArray("combatResources").getJSONObject(0).getString("custom"));assertEquals("Custom",inv.getJSONArray("spells").getJSONObject(0).getString("name"));assertEquals(upgraded,OriginUpgrade.upgrade(upgraded))}
 @Test fun legacyUntouched(){val row=CharacterRecord(name="Legacy",payload="""{"character":{"race":"Elf"},"inventory":{}}""");assertEquals(row,OriginUpgrade.upgrade(row))}
}
