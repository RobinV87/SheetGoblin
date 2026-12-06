package com.sheetgoblin
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

class MainActivity : ComponentActivity() {
 private val db by lazy { Room.databaseBuilder(applicationContext, SheetDatabase::class.java, "sheetgoblin.db").build() }
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFE0AE65))) { Screen() } }
 }
 @Composable private fun Screen() {
  val dao = remember { db.characters() }
  val rows by dao.observe().collectAsState(initial = emptyList())
  val scope = rememberCoroutineScope()
  var message by remember { mutableStateOf("") }
  var selected by remember { mutableStateOf<String?>(null) }
  var journalOpen by remember { mutableStateOf(false) }
  var spellbookOpen by remember { mutableStateOf(false) }
  var inventoryOpen by remember { mutableStateOf(false) }
  var editing by remember { mutableStateOf(false) }
  var busy by remember { mutableStateOf(false) }
  var name by remember { mutableStateOf("") }
  val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
   if(uri != null) scope.launch {
    try {
     val imported = withContext(Dispatchers.IO) {
      val json = contentResolver.openInputStream(uri)?.use { readBounded(it) } ?: error("Cannot open file")
      CharacterTransfer.decode(json)
     }
     dao.insert(imported)
     message = "Imported ${imported.size} characters"
    } catch(e: Exception) { message = e.message ?: "Import failed" }
   }
  }
  val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
   if(uri != null) scope.launch {
    try {
     val data = CharacterTransfer.encode(dao.snapshot())
     withContext(Dispatchers.IO) { contentResolver.openOutputStream(uri)?.use { it.write(data.toByteArray()) } ?: error("Cannot open destination") }
     message = "Backup exported"
    } catch(e: Exception) { message = e.message ?: "Export failed" }
   }
  }
  val zipImporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
   if(uri != null) scope.launch {
    try {
     val imported = withContext(Dispatchers.IO) { CharacterTransfer.decode(PortableBackup.read(this@MainActivity, uri)) }
     dao.insert(imported)
     message = "Verified backup: imported ${imported.size} characters"
    } catch(e: Exception) { message = e.message ?: "Backup import failed" }
   }
  }
  val zipExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
   if(uri != null) scope.launch {
    try {
     val json = CharacterTransfer.encode(dao.snapshot())
     withContext(Dispatchers.IO) { PortableBackup.export(this@MainActivity, uri, json) }
     message = "Verified ZIP backup exported"
    } catch(e: Exception) { message = e.message ?: "Backup export failed" }
   }
  }
  Surface(Modifier.fillMaxSize()) {
   Column(Modifier.safeDrawingPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text("SheetGoblin", style = MaterialTheme.typography.headlineLarge)
    Text("Native preview · local character vault")
    val active = rows.firstOrNull { it.id == selected }
    if(active != null) {
     if(editing) CharacterEditor(active, onSave = { updated ->
      scope.launch {
       try { dao.update(updated); editing = false; message = "Character saved" }
       catch(e: Exception) { message = e.message ?: "Save failed" }
      }
     }, onBack = { editing = false })
     else if(journalOpen) JournalScreen(active,busy,onChange={ updated ->
      if(!busy) { busy=true; scope.launch { try { dao.update(updated) } catch(e:Exception) { message=e.message ?: "Save failed" } finally { busy=false } } }
     },onBack={journalOpen=false})
     else if(spellbookOpen) SpellbookScreen(active,busy,onChange={ updated ->
      if(!busy) { busy=true; scope.launch { try { dao.update(updated) } catch(e:Exception) { message=e.message ?: "Save failed" } finally { busy=false } } }
     },onBack={spellbookOpen=false})
     else if(inventoryOpen) InventoryScreen(active,busy,onChange={ updated ->
      if(!busy) { busy=true; scope.launch { try { dao.update(updated) } catch(e:Exception) { message=e.message ?: "Save failed" } finally { busy=false } } }
     },onBack={inventoryOpen=false})
     else CombatDashboard(active,busy,onChange={ updated ->
      if(!busy) { busy=true; scope.launch {
       try { dao.update(updated) } catch(e:Exception) { message=e.message ?: "Save failed" } finally { busy=false }
      } }
     },onEdit={editing=true},onBack={selected=null},onInventory={inventoryOpen=true},onSpellbook={spellbookOpen=true},onJournal={journalOpen=true})
    } else {
     OutlinedTextField(name, { name = it }, label = { Text("Character name") }, singleLine = true)
     Button(enabled = name.trim().length in 1..120, onClick = {
      val n = name.trim()
      scope.launch {
       try {
        val character = JSONObject().put("name",n).put("level",1)
        val payload = JSONObject().put("character",character).put("inventory",JSONObject())
        dao.insert(listOf(CharacterRecord(name=n,payload=payload.toString())))
        name = ""
       } catch(e: Exception) { message = e.message ?: "Save failed" }
      }
     }) { Text("Create character") }
     Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick = { importer.launch(arrayOf("application/json","text/plain","application/octet-stream")) }) { Text("Import") }
      OutlinedButton(onClick = { exporter.launch("sheetgoblin-backup.json") }) { Text("Backup") }
     }
     if (PortableBackup.enabled) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick = { zipImporter.launch(arrayOf("application/zip","application/octet-stream")) }) { Text("Restore ZIP") }
      OutlinedButton(onClick = { zipExporter.launch("sheetgoblin-backup.zip") }) { Text("Backup ZIP") }
     }
     LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      items(rows, key = { it.id }) { row -> Card(onClick = { selected = row.id; editing = false; inventoryOpen = false; spellbookOpen = false; journalOpen = false }, modifier = Modifier.fillMaxWidth()) { Text(row.name, Modifier.padding(16.dp)) } }
     }
    }
    if(message.isNotEmpty()) Text(message)
   }
  }
 }
}
