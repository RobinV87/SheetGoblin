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
import java.text.DateFormat
import java.util.Date

internal object ProgressionMath {
 private val thresholds=listOf(0,300,900,2700,6500,14000,23000,34000,48000,64000,85000,100000,120000,140000,165000,195000,225000,265000,305000,355000)
 fun start(level:Int)=thresholds[level.coerceIn(1,20)-1]
 fun next(level:Int)=thresholds.getOrNull(level.coerceIn(1,20))
 fun ready(level:Int,xp:Long)=next(level)?.let{xp>=it}?:false
 fun progress(level:Int,xp:Long):Float {val end=next(level)?:return 1f;return ((xp-start(level)).toDouble()/(end-start(level))).coerceIn(0.0,1.0).toFloat()}
}
@Composable internal fun JournalScreen(record:CharacterRecord,busy:Boolean,onChange:(CharacterRecord)->Unit,onBack:()->Unit){
 val root=remember(record.payload){JSONObject(record.payload)}
 val c=root.getJSONObject("character");val p=c.optJSONObject("sheet")?:c
 val level=p.optInt("level",c.optInt("level",1)).coerceIn(1,20)
 val xp=c.optLong("xp",p.optLong("xp",0)).coerceAtLeast(0)
 val mode=c.optString("nativeProgressionMode","xp")
 val entries=root.optJSONArray("journal")?:JSONArray()
 val history=c.optJSONArray("nativeProgressionHistory")?:JSONArray()
 var notebook by remember { mutableStateOf(false) }
 if(notebook){CampaignNotebook(record,busy,onChange,onBack={notebook=false});return}
 var filter by remember{mutableStateOf("All")}
 var amount by remember{mutableStateOf("")}
 var reason by remember{mutableStateOf("")}
 var title by remember{mutableStateOf("")}
 var note by remember{mutableStateOf("")}
 var kind by remember{mutableStateOf("Session")}
 var query by remember{mutableStateOf("")}
 var editing by remember{mutableStateOf<Int?>(null)}
 var deleting by remember{mutableStateOf<Int?>(null)}
 var confirmLevel by remember{mutableStateOf(false)}
 var error by remember{mutableStateOf("")}
 fun mutate(action:(JSONObject,JSONObject)->Unit){if(busy)return;try{val copy=JSONObject(record.payload);action(copy,copy.getJSONObject("character"));onChange(record.copy(payload=copy.toString()));error=""}catch(e:Exception){error=e.message?:"Save failed"}}
 fun historyEvent(character:JSONObject,text:String){val old=character.optJSONArray("nativeProgressionHistory")?:JSONArray();old.put(JSONObject().put("text",text).put("createdAt",System.currentTimeMillis()));character.put("nativeProgressionHistory",old)}
 fun reset(){editing=null;title="";note="";kind="Session"}
 fun date(at:Long)=DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT).format(Date(at))
 LazyColumn(Modifier.fillMaxWidth().weightSafe(),verticalArrangement=Arrangement.spacedBy(10.dp)){
  item{
   OutlinedButton(enabled=!busy,onClick=onBack){Text("Combat dashboard")}
   Text("Journal & progression",style=MaterialTheme.typography.headlineMedium)
   if(error.isNotEmpty())Text(error,color=MaterialTheme.colorScheme.error)
   Text("Level $level · $xp XP",style=MaterialTheme.typography.titleLarge)
   LinearProgressIndicator(progress={ProgressionMath.progress(level,xp)},modifier=Modifier.fillMaxWidth())
   Text(ProgressionMath.next(level)?.let{"${(it-xp).coerceAtLeast(0)} XP to next level"}?:"Maximum level")
   Row{listOf("xp","milestone").forEach{m->FilterChip(selected=mode==m,onClick={mutate{_,ch->ch.put("nativeProgressionMode",m)}},enabled=!busy,label={Text(m.uppercase())},modifier=Modifier.padding(end=8.dp))}}
   OutlinedTextField(amount,{amount=it},label={Text("XP amount")})
   OutlinedTextField(reason,{reason=it},label={Text("Reason / milestone")})
   val n=amount.toLongOrNull()
   Row{Button(enabled=!busy&&n!=null&&n in 1..1000000000L&&xp<=Long.MAX_VALUE-n,onClick={mutate{_,ch->ch.put("xp",xp+n!!);historyEvent(ch,"+$n XP · $reason")};amount="";reason=""}){Text("Award XP")}
    TextButton(enabled=!busy&&n!=null&&n in 1..xp,onClick={mutate{_,ch->ch.put("xp",xp-n!!);historyEvent(ch,"-$n XP · $reason")};amount="";reason=""}){Text("Remove XP")}}
   Button(enabled=!busy&&level<20&&(mode=="milestone"||ProgressionMath.ready(level,xp)),onClick={confirmLevel=true}){Text("Advance to level ${level+1}")}
   OutlinedButton(enabled=!busy,onClick={notebook=true}){Text("Campaign notebook")}
   Text("Private journal",style=MaterialTheme.typography.titleLarge)
   Text("Stored locally and included in full character backups.")
   OutlinedTextField(query,{query=it},label={Text("Search notes")})
   Row{listOf("All","Session","Quest","Personal").forEach{k->TextButton(onClick={filter=k}){Text(if(filter==k)"[$k]" else k)}}}
   Text(if(editing==null)"New entry" else "Edit entry",style=MaterialTheme.typography.titleMedium)
   Row{listOf("Session","Quest","Personal").forEach{k->FilterChip(selected=kind==k,onClick={kind=k},label={Text(k)},modifier=Modifier.padding(end=4.dp))}}
   OutlinedTextField(title,{title=it},label={Text("Title (optional)")})
   OutlinedTextField(note,{note=it},label={Text("Notes")},minLines=4)
   Button(enabled=!busy&&note.isNotBlank()&&note.length<=50000&&title.length<=200,onClick={mutate{copy,_->
    val a=copy.optJSONArray("journal")?:JSONArray().also{copy.put("journal",it)}
    val index=editing;val e=if(index==null)JSONObject().put("id",UUID.randomUUID().toString()).put("createdAt",System.currentTimeMillis()) else a.getJSONObject(index)
    e.put("text",note.trim()).put("nativeTitle",title.trim()).put("nativeKind",kind).put("updatedAt",System.currentTimeMillis())
    if(index==null)a.put(e)
   };if(error.isEmpty())reset()}){Text("Save entry")}
   if(editing!=null)TextButton(onClick={reset()}){Text("Cancel edit")}
  }
  items(entries.length()){offset->val index=entries.length()-1-offset;val e=entries.optJSONObject(index)
   if(e!=null&&(filter=="All"||e.optString("nativeKind","Personal")==filter)&&(e.optString("text")+" "+e.optString("nativeTitle")).contains(query,true)){
    Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){
     Text(e.optString("nativeTitle").ifBlank{"Journal entry"},style=MaterialTheme.typography.titleMedium)
     Text(e.optString("nativeKind","Personal")+" · "+date(e.optLong("createdAt")))
     Text(e.optString("text"))
     Row{TextButton(enabled=!busy,onClick={editing=index;title=e.optString("nativeTitle");note=e.optString("text");kind=e.optString("nativeKind","Personal")}){Text("Edit")};TextButton(enabled=!busy,onClick={deleting=index}){Text("Delete")}}
    }}
   }
  }
  item{Text("Progression history",style=MaterialTheme.typography.titleLarge)}
  items(history.length()){offset->val e=history.optJSONObject(history.length()-1-offset);if(e!=null){Text(e.optString("text"));Text(date(e.optLong("createdAt")),style=MaterialTheme.typography.bodySmall)}}
 }
 if(confirmLevel)AlertDialog(onDismissRequest={confirmLevel=false},title={Text("Advance to level ${level+1}?")},text={Text("Proficiency updates automatically. Adjust HP, abilities, class features and spell slots manually after leveling.")},confirmButton={TextButton(enabled=!busy,onClick={mutate{_,ch->ch.put("level",level+1);ch.optJSONObject("sheet")?.put("level",level+1);historyEvent(ch,"Reached level ${level+1} · $mode · $reason")};confirmLevel=false;reason=""}){Text("Advance")}},dismissButton={TextButton(onClick={confirmLevel=false}){Text("Cancel")}})
 deleting?.let{index->AlertDialog(onDismissRequest={deleting=null},title={Text("Delete journal entry?")},text={Text("This cannot be undone.")},confirmButton={TextButton(enabled=!busy,onClick={mutate{copy,_->copy.getJSONArray("journal").remove(index)};deleting=null;reset()}){Text("Delete")}},dismissButton={TextButton(onClick={deleting=null}){Text("Cancel")}})}
}
private fun Modifier.weightSafe()=fillMaxHeight()
