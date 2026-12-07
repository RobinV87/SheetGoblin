package com.sheetgoblin
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
class OriginUpgradeTest {
 @Test fun preserves(){val row=CharacterRecord(name="Test",payload="""{"character":{"level":5,"custom":"keep","nativeOrigin":{"name":"Dragonborn","edition":"2024","option":"Red"}},"inventory":{"combatResources":[{"id":"origin:Breath Weapon","max":3,"remaining":1,"custom":"keep"}],"spells":[{"name":"Custom","level":1}],"hp":{"current":7,"max":20}}}""")
 val upgraded=OriginUpgrade.upgrade(row);val root=JSONObject(upgraded.payload);val inv=root.getJSONObject("inventory")
 assertEquals(row.id,upgraded.id);assertEquals("keep",root.getJSONObject("character").getString("custom"));assertEquals(7,inv.getJSONObject("hp").getInt("current"));assertEquals(1,inv.getJSONArray("combatResources").getJSONObject(0).getInt("remaining"));assertEquals("keep",inv.getJSONArray("combatResources").getJSONObject(0).getString("custom"));assertEquals("Custom",inv.getJSONArray("spells").getJSONObject(0).getString("name"));assertEquals(upgraded,OriginUpgrade.upgrade(upgraded))}
 @Test fun legacyUntouched(){val row=CharacterRecord(name="Legacy",payload="""{"character":{"race":"Elf"},"inventory":{}}""");assertEquals(row,OriginUpgrade.upgrade(row))}

 @Test fun upgradePreservesAPlayedCharacterAndAlreadySpentInnateMagic(){
  val row=CharacterRecord(name="Vesper",payload="""{
   "character":{"level":5,"nativeOrigin":{"name":"Tiefling","edition":"2024","option":"Abyssal","castingAbility":"WIS"}},
   "inventory":{
    "hp":{"current":7,"max":22,"temp":4},
    "items":[{"id":"gear:1","name":"Travel journal","quantity":1}],
    "journal":[{"id":"journal:1","text":"Meet the ferryman at dawn"}],
    "spellSlots":[{"level":1,"used":2,"max":3}],
    "rollLog":[{"id":"roll:1","text":"Initiative: 12"}],
    "concentration":{"name":"Hold Person","rounds":3},
    "activeEffects":[{"id":"fx:1","name":"Hold Person","concentration":true}],
    "combatResources":[
     {"id":"origin:Hold Person","max":1,"remaining":0,"description":"old"},
     {"id":"custom:1","name":"Charm","max":2,"remaining":1}
    ],
    "spells":[
     {"name":"My spell","level":1,"notes":"Keep custom notes"},
     {"id":"spell:1","name":"Hold Person","level":2,"nativeOriginSpell":true,"nativeFreeResource":"origin:Hold Person","notes":"Keep origin spell notes"}
    ]
   }
  }""")
  val upgraded=OriginUpgrade.upgrade(row)
  val before=JSONObject(row.payload).getJSONObject("inventory")
  val root=JSONObject(upgraded.payload)
  val after=root.getJSONObject("inventory")
  assertEquals(row.id,upgraded.id)
  assertEquals(row.name,upgraded.name)
  assertEquals(2,root.getJSONObject("character").getJSONObject("nativeOrigin").getInt("schemaVersion"))
  for(key in listOf("hp","concentration"))assertEquals(key,plainJson(before.getJSONObject(key)),plainJson(after.getJSONObject(key)))
  for(key in listOf("items","journal","spellSlots","rollLog","activeEffects"))assertEquals(key,plainJson(before.getJSONArray(key)),plainJson(after.getJSONArray(key)))
  val spells=after.getJSONArray("spells")
  assertEquals(plainJson(before.getJSONArray("spells").getJSONObject(0)),plainJson(spells.getJSONObject(0)))
  val originSpell=(0 until spells.length()).map{spells.getJSONObject(it)}.single{it.optString("name")=="Hold Person"}
  assertEquals("spell:1",originSpell.getString("id"))
  assertEquals("Keep origin spell notes",originSpell.getString("notes"))
  assertEquals("WIS",originSpell.getString("nativeCastingAbility"))
  val resources=after.getJSONArray("combatResources")
  val uses=(0 until resources.length()).map{resources.getJSONObject(it)}
  assertEquals(0,uses.single{it.optString("id")=="origin:Hold Person"}.getInt("remaining"))
  assertEquals(plainJson(before.getJSONArray("combatResources").getJSONObject(1)),plainJson(uses.single{it.optString("id")=="custom:1"}))
  assertEquals(upgraded,OriginUpgrade.upgrade(upgraded))
 }

 @Test fun anUnknownOriginChoiceIsNotGuessed(){
  val row=CharacterRecord(name="Unconfirmed",payload="""{"character":{"nativeOrigin":{"edition":"2024","name":"Tiefling","option":"Homebrew"}},"inventory":{"hp":{"current":2}}}""")
  assertEquals(row,OriginUpgrade.upgrade(row))
 }

 // Android's org.json stubs lack similar(); compare structure through the common API.
 private fun plainJson(value:Any?):Any?=when(value){
  is JSONObject->value.keys().asSequence().associateWith{plainJson(value.get(it))}
  is JSONArray->(0 until value.length()).map{plainJson(value.get(it))}
  JSONObject.NULL->null
  else->value
 }
}
