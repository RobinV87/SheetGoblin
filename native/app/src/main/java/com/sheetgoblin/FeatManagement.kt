package com.sheetgoblin
import androidx.compose.runtime.*
import androidx.compose.material3.*
import org.json.JSONObject
import org.json.JSONArray
@Composable internal fun FeatManagement(record:CharacterRecord,busy:Boolean,onChange:(CharacterRecord)->Unit){
 val root=JSONObject(record.payload);val c=root.getJSONObject("character");val o=c.optJSONObject("nativeOrigin")?:return
 val feat=o.optString("feat");val m=o.optJSONObject("magicInitiate")
 var list by remember(record.id){mutableStateOf(m?.optString("list")?:"Wizard")}
 var a by remember(record.id){mutableStateOf(m?.optString("a").orEmpty())}
 var b by remember(record.id){mutableStateOf(m?.optString("b").orEmpty())}
 var spell by remember(record.id){mutableStateOf(m?.optString("spell").orEmpty())}
 var ability by remember(record.id){mutableStateOf(m?.optString("ability")?:"CHA")}
 var picks by remember(record.id){mutableStateOf(emptySet<String>())}
 var error by remember(record.id){mutableStateOf("")}
 if(feat=="Magic Initiate"){
 Text("Magic Initiate configuration")
 if(m==null)MagicInitiate.cantrips.keys.forEach{k->FilterChip(selected=list==k,onClick={list=k;a="";b="";spell=""},label={Text(k)})}
 Text(list)
 if(m==null)listOf("INT","WIS","CHA").forEach{k->FilterChip(selected=ability==k,onClick={ability=k},label={Text(k)})}
 Text("First cantrip");MagicInitiate.cantrips[list].orEmpty().forEach{k->FilterChip(selected=a==k,onClick={a=k},label={Text(k)})}
 Text("Second cantrip");MagicInitiate.cantrips[list].orEmpty().forEach{k->FilterChip(selected=b==k,onClick={b=k},label={Text(k)})}
 Text("Level 1 spell");MagicInitiate.spells[list].orEmpty().forEach{k->FilterChip(selected=spell==k,onClick={spell=k},label={Text(k)})}
 Button(enabled=!busy&&MagicInitiate.valid(list,a,b,spell,ability)&&(m==null||c.optInt("level",1)>m.optInt("changedAt",1)),onClick={runCatching{MagicInitiate.configure(record,list,a,b,spell,ability)}.onSuccess{error="";onChange(it)}.onFailure{error=it.message?:"Choose exactly one replacement after leveling"}}){Text("Save Magic Initiate")}
 }
 if(feat=="Skilled"&&o.optJSONArray("skilled")==null){
 val existing=listOf("skillProficiencies","nativeFeatTools","nativeOriginTools").flatMap{key->val arr=c.optJSONArray(key)?:JSONArray();(0 until arr.length()).map{arr.optString(it)}}.toSet()
 Text("Choose three Skilled proficiencies")
 (AdvancementRules.skills+OriginFeats.tools).forEach{k->FilterChip(selected=k in picks,enabled=k in picks||picks.size<3&&k !in existing,onClick={picks=if(k in picks)picks-k else picks+k},label={Text(k)})}
 Button(enabled=!busy&&OriginFeats.skilledValid(picks,existing),onClick={runCatching{OriginFeats.grantSkilled(c,picks);record.copy(payload=root.toString())}.onSuccess{error="";onChange(it)}.onFailure{error=it.message?:"Invalid choices"}}){Text("Save Skilled")}
 }
 if(error.isNotBlank())Text(error)
}
