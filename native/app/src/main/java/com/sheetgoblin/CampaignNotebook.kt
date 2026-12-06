package com.sheetgoblin
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import org.json.JSONArray
import java.util.UUID

internal object NotebookRules {
 val kinds=listOf("Quest","NPC","Location","Session")
 fun statuses(kind:String)=when(kind){"Quest"->listOf("Active","Completed","Failed","On hold");"NPC"->listOf("Unknown","Ally","Neutral","Hostile");"Session"->listOf("Planned","Completed");else->listOf("Known","Visited")}
 fun tags(text:String)=text.split(",").map{it.trim()}.filter{it.isNotEmpty()}.distinctBy{it.lowercase()}.take(20)
}
@Composable internal fun CampaignNotebook(record:CharacterRecord,busy:Boolean,onChange:(CharacterRecord)->Unit,onBack:()->Unit){
 val root=remember(record.payload){JSONObject(record.payload)}
 val character=root.getJSONObject("character")
 val entries=character.optJSONArray("nativeNotebook")?:JSONArray()
 var kind by remember{mutableStateOf("Quest")}
 var filter by remember{mutableStateOf("All")}
 var search by remember{mutableStateOf("")}
 var pinnedOnly by remember{mutableStateOf(false)}
 var title by remember{mutableStateOf("")}
 var notes by remember{mutableStateOf("")}
 var tags by remember{mutableStateOf("")}
 var status by remember{mutableStateOf("Active")}
 var reference by remember{mutableStateOf("")}
 var editing by remember{mutableStateOf<String?>(null)}
 var deleting by remember{mutableStateOf<String?>(null)}
 var error by remember{mutableStateOf("")}
 fun mutate(action:(JSONArray)->Unit):Boolean{
  if(busy)return false
  return try{val copy=JSONObject(record.payload);val c=copy.getJSONObject("character");val a=c.optJSONArray("nativeNotebook")?:JSONArray().also{c.put("nativeNotebook",it)};action(a);onChange(record.copy(payload=copy.toString()));error="";true}catch(e:Exception){error=e.message?:"Save failed";false}
 }
 fun index(a:JSONArray,id:String)=(0 until a.length()).firstOrNull{a.optJSONObject(it)?.optString("id")==id}?:error("Entry not found")
 fun reset(){editing=null;title="";notes="";tags="";reference="";status=NotebookRules.statuses(kind).first()}
 fun choose(k:String){kind=k;reset()}
 val rows=(0 until entries.length()).mapNotNull{entries.optJSONObject(it)}.filter{e->
  (filter=="All"||e.optString("kind")==filter)&&(!pinnedOnly||e.optBoolean("pinned"))&&listOf("title","notes","tags","reference","status").any{e.optString(it).contains(search,true)}
 }.sortedWith(compareByDescending<JSONObject>{it.optBoolean("pinned")}.thenByDescending{it.optLong("updatedAt")})
 LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(10.dp)){
  item{
   OutlinedButton(enabled=!busy,onClick=onBack){Text("Journal")}
   Text("Campaign notebook",style=MaterialTheme.typography.headlineMedium)
   Text("${entries.length()} records · ${(0 until entries.length()).count{entries.optJSONObject(it)?.optString("status")=="Active"}} active quests")
   if(error.isNotEmpty())Text(error,color=MaterialTheme.colorScheme.error)
   OutlinedTextField(search,{search=it},label={Text("Search names, notes, tags")})
   NotebookChoice("Show",filter,listOf("All")+NotebookRules.kinds){filter=it}
   FilterChip(selected=pinnedOnly,onClick={pinnedOnly=!pinnedOnly},label={Text("Pinned only")})
   Text(if(editing==null)"New record" else "Edit record",style=MaterialTheme.typography.titleLarge)
   if(editing==null)NotebookChoice("Type",kind,NotebookRules.kinds){choose(it)} else Text(kind)
   OutlinedTextField(title,{title=it},label={Text(when(kind){"NPC"->"Name";"Location"->"Place";else->"Title"})})
   NotebookChoice("Status",status,NotebookRules.statuses(kind)){status=it}
   OutlinedTextField(reference,{reference=it},label={Text(when(kind){"Session"->"Session number / date";"NPC"->"Faction / location";"Quest"->"Quest giver / location";else->"Region"})})
   OutlinedTextField(tags,{tags=it},label={Text("Tags (comma separated)")})
   OutlinedTextField(notes,{notes=it},label={Text("Notes / objectives / recap")},minLines=4)
   Button(enabled=!busy&&title.isNotBlank()&&title.length<=200&&notes.length<=50000&&reference.length<=500&&tags.length<=1000,onClick={
    if(mutate{a->val id=editing;val e=if(id==null)JSONObject().put("id",UUID.randomUUID().toString()).put("createdAt",System.currentTimeMillis()).put("pinned",false) else a.getJSONObject(index(a,id))
     e.put("kind",kind).put("title",title.trim()).put("notes",notes).put("status",status).put("reference",reference.trim()).put("tags",JSONArray(NotebookRules.tags(tags))).put("updatedAt",System.currentTimeMillis());if(id==null)a.put(e)
    })reset()
   }){Text("Save record")}
   if(editing!=null)TextButton(onClick={reset()}){Text("Cancel edit")}
   Text("Records (${rows.size})",style=MaterialTheme.typography.titleLarge)
  }
  items(rows.size){n->val e=rows[n];val id=e.optString("id")
   Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
    Text(e.optString("title"),style=MaterialTheme.typography.titleMedium)
    Text("${e.optString("kind")} · ${e.optString("status")}"+if(e.optBoolean("pinned"))" · Pinned" else "")
    if(e.optString("reference").isNotBlank())Text(e.optString("reference"))
    val a=e.optJSONArray("tags")?:JSONArray();Text((0 until a.length()).joinToString(" · "){a.optString(it)})
    Text(e.optString("notes"))
    NotebookChoice("Status",e.optString("status"),NotebookRules.statuses(e.optString("kind"))){s->mutate{arr->arr.getJSONObject(index(arr,id)).put("status",s).put("updatedAt",System.currentTimeMillis())}}
    Row{TextButton(enabled=!busy,onClick={mutate{arr->val x=arr.getJSONObject(index(arr,id));x.put("pinned",!x.optBoolean("pinned"))}}){Text(if(e.optBoolean("pinned"))"Unpin" else "Pin")}
     TextButton(enabled=!busy,onClick={editing=id;kind=e.optString("kind");title=e.optString("title");notes=e.optString("notes");status=e.optString("status");reference=e.optString("reference");tags=(0 until a.length()).joinToString(", "){a.optString(it)}}){Text("Edit")}
     TextButton(enabled=!busy,onClick={deleting=id}){Text("Delete")}}
   }}
  }
 }
 deleting?.let{id->AlertDialog(onDismissRequest={deleting=null},title={Text("Delete record?")},text={Text("This cannot be undone.")},confirmButton={TextButton(enabled=!busy,onClick={if(mutate{it.remove(index(it,id))}){if(editing==id)reset();deleting=null}}){Text("Delete")}},dismissButton={TextButton(onClick={deleting=null}){Text("Cancel")}})}
}
@Composable private fun NotebookChoice(label:String,value:String,options:List<String>,onChange:(String)->Unit){
 var open by remember{mutableStateOf(false)}
 Box{OutlinedButton(onClick={open=true}){Text("$label: $value")};DropdownMenu(expanded=open,onDismissRequest={open=false}){options.forEach{k->DropdownMenuItem(text={Text(k)},onClick={open=false;onChange(k)})}}}
}
