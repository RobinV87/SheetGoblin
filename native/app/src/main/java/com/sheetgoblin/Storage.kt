package com.sheetgoblin
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.util.UUID

@Entity(tableName = "characters")
data class CharacterRecord(@PrimaryKey val id: String = UUID.randomUUID().toString(), val name: String, val payload: String)
@Dao interface CharacterDao {
 @Query("SELECT * FROM characters ORDER BY name COLLATE NOCASE") fun observe(): Flow<List<CharacterRecord>>
 @Query("SELECT * FROM characters") suspend fun snapshot(): List<CharacterRecord>
 @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(rows: List<CharacterRecord>)
 @Update suspend fun update(row: CharacterRecord)
}
@Database(entities = [CharacterRecord::class], version = 1, exportSchema = true)
abstract class SheetDatabase : RoomDatabase() { abstract fun characters(): CharacterDao }

object CharacterTransfer {
 fun decode(text: String): List<CharacterRecord> {
  val root = JSONObject(text.removePrefix("\uFEFF"))
  fun row(obj: JSONObject): CharacterRecord {
   val character = obj.getJSONObject("character")
   obj.getJSONObject("inventory")
   val rawName = character.get("name")
   require(rawName is String) { "Invalid character name" }
   val name = rawName.trim()
   require(name.isNotEmpty() && name.length <= 120) { "Invalid character name" }
   if (!character.isNull("sheet")) character.getJSONObject("sheet")
   val inventory = obj.getJSONObject("inventory")
   for (key in listOf("items", "spells", "spellSlots", "storage", "combatResources")) {
    if (!inventory.isNull(key)) {
     val array = inventory.getJSONArray(key)
     for (i in 0 until array.length()) array.getJSONObject(i)
    }
   }
   if (!obj.isNull("journal")) {
    val journal = obj.getJSONArray("journal")
    for (i in 0 until journal.length()) {
     val entry = journal.getJSONObject(i)
     require(entry.get("text") is String && entry.get("createdAt") is Number) { "Invalid journal entry" }
    }
   }
   return CharacterRecord(name = name, payload = obj.toString())
  }
  return when(root.optString("format")) {
   "character-creator-backup" -> {
    require(root.getInt("version") == 1)
    val entries = root.getJSONObject("characters")
    entries.keys().asSequence().map { row(entries.getJSONObject(it)) }.toList()
   }
   "character-creator" -> { require(root.getInt("version") == 1); listOf(row(root)) }
   "" -> { require(!root.has("format") && !root.has("version")) { "Unsupported character format" }; listOf(row(root)) }
   else -> error("Unsupported character format")
  }
 }
 fun encode(rows: List<CharacterRecord>): String {
  val entries = JSONObject()
  rows.forEach {
   require(!entries.has(it.id)) { "Duplicate character ID" }
   entries.put(it.id, JSONObject(it.payload))
  }
  return JSONObject().put("format","character-creator-backup").put("version",1).put("characters",entries).toString(2)
 }
}
