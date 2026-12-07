package com.sheetgoblin

import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test

class CharacterTransferTest {
 private val fixture = """{"character":{"name":"Test adventurer","xp":6500,"sheet":{"level":5,"classes":[{"name":"Fighter","level":2},{"name":"Wizard","level":3}],"stats":{"STR":14,"INT":16},"customFeature":{"future":true}}},"inventory":{"items":[{"name":"Pack","bagId":"pack","quantity":1},{"name":"Rope","locationId":"pack","quantity":2}],"storage":[{"id":"pack","kind":"bag","name":"Pack"}],"spells":[{"name":"Test spell","level":1,"prepared":true}],"spellSlots":[{"level":1,"max":4,"used":2}],"combatResources":[{"name":"Test resource","max":2,"remaining":1}],"currency":{"gp":15},"hp":{"current":18,"max":30},"futureField":{"nested":[1,null,true]}},"journal":[{"text":"Private session note","createdAt":123456789,"custom":"keep"}],"futureRoot":"preserve"}"""
 private fun canonical(value: Any?): Any? = when (value) {
  is JSONObject -> value.keys().asSequence().associateWith { canonical(value.get(it)) }
  is JSONArray -> (0 until value.length()).map { canonical(value.get(it)) }
  JSONObject.NULL -> null
  else -> value
 }
 private fun reject(text: String) {
  assertTrue("Expected invalid input to be rejected", runCatching { CharacterTransfer.decode(text) }.isFailure)
 }
 @Test fun backupRoundTripPreservesAllPayloadFields() {
  val backup = JSONObject().put("format","character-creator-backup").put("version",1)
   .put("characters",JSONObject().put("legacy-key",JSONObject(fixture)))
  val row = CharacterTransfer.decode(backup.toString()).single()
  val restored = CharacterTransfer.decode(CharacterTransfer.encode(listOf(row))).single()
  assertEquals(canonical(JSONObject(fixture)), canonical(JSONObject(restored.payload)))
  assertNotEquals(row.id,restored.id)
 }
 @Test fun modificationPreservesUnrelatedFields() {
  val row = CharacterTransfer.decode(fixture).single()
  val edited = JSONObject(row.payload)
  edited.getJSONObject("inventory").getJSONObject("hp").put("current",12)
  val restored = CharacterTransfer.decode(CharacterTransfer.encode(listOf(row.copy(payload=edited.toString())))).single()
  assertEquals(canonical(edited), canonical(JSONObject(restored.payload)))
  assertEquals(12,JSONObject(restored.payload).getJSONObject("inventory").getJSONObject("hp").getInt("current"))
 }
 @Test fun duplicateImportsAreSeparateCopies() {
  val first = CharacterTransfer.decode(fixture).single()
  val second = CharacterTransfer.decode(fixture).single()
  assertNotEquals(first.id,second.id)
  assertEquals(2,CharacterTransfer.decode(CharacterTransfer.encode(listOf(first,second))).size)
  assertTrue(runCatching { CharacterTransfer.encode(listOf(first,first)) }.isFailure)
 }
 @Test fun rejectsMalformedAndUnsupportedFiles() {
  reject("{")
  reject("""{"character":{"name":123},"inventory":{}}""")
  reject("""{"character":{"name":"Test"},"inventory":{"items":[3]}}""")
  reject("""{"character":{"name":"Test"},"inventory":{},"journal":[{"text":"note"}]}""")
  reject("""{"character":{"name":"Test"},"inventory":{},"version":2}""")
  reject("""{"format":"character-creator","version":2,"character":{"name":"Test"},"inventory":{}}""")
  reject("""{"format":"character-creator-backup","version":1,"characters":{"valid":$fixture,"invalid":{}}}""")
 }
 @Test fun acceptsSingleCharacterAndBom() {
  val single = JSONObject(fixture).put("format","character-creator").put("version",1)
  assertEquals(canonical(single), canonical(JSONObject(CharacterTransfer.decode("\uFEFF"+single.toString()).single().payload)))
 }
}
