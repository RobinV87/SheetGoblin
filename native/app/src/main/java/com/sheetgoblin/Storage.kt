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
   val name = character.getString("name").trim()
   require(name.isNotEmpty() && name.length <= 120) { "Invalid character name" }
   if (obj.has("journal")) obj.getJSONArray("journal")
   return CharacterRecord(name = name, payload = obj.toString())
  }
  return when(root.optString("format")) {
   "character-creator-backup" -> {
    require(root.getInt("version") == 1)
    val entries = root.getJSONObject("characters")
    entries.keys().asSequence().map { row(entries.getJSONObject(it)) }.toList()
   }
   "character-creator" -> { require(root.getInt("version") == 1); listOf(row(root)) }
   "" -> listOf(row(root))
   else -> error("Unsupported character format")
  }
 }
 fun encode(rows: List<CharacterRecord>): String {
  val entries = JSONObject()
  rows.forEach { entries.put(it.id, JSONObject(it.payload)) }
  return JSONObject().put("format","character-creator-backup").put("version",1).put("characters",entries).toString(2)
 }
}
