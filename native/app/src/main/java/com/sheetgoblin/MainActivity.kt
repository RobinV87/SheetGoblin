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
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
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
  setContent { SheetTheme { Screen() } }
 }
 @Composable private fun Screen() {
  val dao = remember { db.characters() }
  val rows by dao.observe().collectAsState(initial = emptyList())
  val scope = rememberCoroutineScope()
  var message by remember { mutableStateOf("") }
  var selected by rememberSaveable { mutableStateOf<String?>(null) }
  var journalOpen by rememberSaveable { mutableStateOf(false) }
  var spellbookOpen by rememberSaveable { mutableStateOf(false) }
  var inventoryOpen by rememberSaveable { mutableStateOf(false) }
  var editing by rememberSaveable { mutableStateOf(false) }
  var busy by remember { mutableStateOf(false) }
  var creatorOpen by rememberSaveable { mutableStateOf(false) }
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
   Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal=12.dp, vertical=8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {

    val active = rows.firstOrNull { it.id == selected }?.let { runCatching { OriginUpgrade.upgrade(it) }.getOrDefault(it) }
    BackHandler(enabled=active!=null&&!busy){ when { editing->editing=false; journalOpen->journalOpen=false; spellbookOpen->spellbookOpen=false; inventoryOpen->inventoryOpen=false; else->selected=null } }
    BackHandler(enabled=creatorOpen&&!busy){creatorOpen=false}
    if(creatorOpen) {
     Box(Modifier.weight(1f).fillMaxWidth()) {
      GuidedCreator(busy,onCreate={record,clearDraft ->
       if(!busy){busy=true;scope.launch {
        try { dao.insert(listOf(record));clearDraft();creatorOpen=false;selected=record.id;editing=false;message="Character created" }
        catch(e:Exception){message=e.message?:"Creation failed"} finally{busy=false}
       }}
      },onBack={creatorOpen=false})
     }
    } else if(active != null) {
     CharacterBanner(active,busy,onVault={selected=null;editing=false;inventoryOpen=false;spellbookOpen=false;journalOpen=false})
     Box(Modifier.weight(1f).fillMaxWidth()){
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
     }
     if(!editing) NavigationBar(containerColor=MaterialTheme.colorScheme.surface,windowInsets=WindowInsets(0,0,0,0)){
      val current=when{journalOpen->3;spellbookOpen->2;inventoryOpen->1;else->0}
      listOf("Sheet","Gear","Magic","Journal").forEachIndexed{index,label->
       NavigationBarItem(selected=current==index,onClick={if(!busy){inventoryOpen=index==1;spellbookOpen=index==2;journalOpen=index==3}},icon={Text(listOf("⚔","▣","✦","▤")[index],style=MaterialTheme.typography.titleLarge)},label={Text(label)},enabled=!busy,
        colors=NavigationBarItemDefaults.colors(selectedIconColor=if(index==2)Amethyst else Ember,selectedTextColor=Ember,
         indicatorColor=if(index==2)MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
         unselectedIconColor=Parchment,unselectedTextColor=MaterialTheme.colorScheme.onSurfaceVariant))
      }
     }
    } else {
     Text("SheetGoblin",style=MaterialTheme.typography.headlineLarge,color=MaterialTheme.colorScheme.primary)
     Text("Character vault · ${rows.size} adventurers")
     SectionTitle("Create or import")
     Button(onClick={creatorOpen=true}) { Text("Create / resume character") }
     Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick = { importer.launch(arrayOf("application/json","text/plain","application/octet-stream")) }) { Text("Import") }
      OutlinedButton(onClick = { exporter.launch("sheetgoblin-backup.json") }) { Text("Backup") }
     }
     if (PortableBackup.enabled) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick = { zipImporter.launch(arrayOf("application/zip","application/octet-stream")) }) { Text("Restore ZIP") }
      OutlinedButton(onClick = { zipExporter.launch("sheetgoblin-backup.zip") }) { Text("Backup ZIP") }
     }
     LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      items(rows, key = { it.id }) { row -> Card(onClick = { selected = row.id; editing = false; inventoryOpen = false; spellbookOpen = false; journalOpen = false }, modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){val c=remember(row.payload){runCatching{JSONObject(row.payload).getJSONObject("character")}.getOrDefault(JSONObject())};val p=c.optJSONObject("sheet")?:c;Text(row.name,style=MaterialTheme.typography.titleLarge);Text("Level ${p.optInt("level",1)} · ${p.optString("race")} ${p.optString("class")}",style=MaterialTheme.typography.bodyMedium)} } }
     }
    }
    if(message.isNotEmpty()) Text(message)
   }
  }
 }
}
