package com.sheetgoblin
import androidx.compose.runtime.*
import androidx.compose.material3.*
import org.json.JSONObject
import org.json.JSONArray
@Composable internal fun FeatManagement(record:CharacterRecord,busy:Boolean,onChange:(CharacterRecord)->Unit){
 val root=JSONObject(record.payload);val c=root.getJSONObject("character");val o=c.optJSONObject("nativeOrigin")?:return
 val advancement=c.optJSONObject("nativeAdvancement")?:JSONObject()
 val choices=advancement.keys().asSequence().map{advancement.optString(it)}.toList()
 val extraCount=choices.count{it=="Feat:Magic Initiate"}
 val skilledCount=choices.count{it=="Feat:Skilled"}+if(o.optString("feat")=="Skilled")1 else 0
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
 if(skilledCount>(o.optJSONArray("skilled")?.length()?:0)/3){
 val existing=listOf("skillProficiencies","nativeFeatTools","nativeOriginTools").flatMap{key->val arr=c.optJSONArray(key)?:JSONArray();(0 until arr.length()).map{arr.optString(it)}}.toSet()
 Text("Choose three Skilled proficiencies")
 (AdvancementRules.skills+OriginFeats.tools).forEach{k->FilterChip(selected=k in picks,enabled=k in picks||picks.size<3&&k !in existing,onClick={picks=if(k in picks)picks-k else picks+k},label={Text(k)})}
 Button(enabled=!busy&&OriginFeats.skilledValid(picks,existing),onClick={runCatching{OriginFeats.grantSkilled(c,picks);record.copy(payload=root.toString())}.onSuccess{error="";onChange(it)}.onFailure{error=it.message?:"Invalid choices"}}){Text("Save Skilled")}
 }
 if(extraCount>(o.optJSONArray("extraMagicInitiate")?.length()?:0))RepeatMagicPanel(record,busy,onChange)
 if(error.isNotBlank())Text(error)
}

@Composable private fun RepeatMagicPanel(record:CharacterRecord,busy:Boolean,onChange:(CharacterRecord)->Unit){
 val root=JSONObject(record.payload);val o=root.getJSONObject("character").getJSONObject("nativeOrigin")
 val used=SheetOverviewRules.objects(o.optJSONArray("extraMagicInitiate")).map{it.optString("list")}+o.optJSONObject("magicInitiate")?.optString("list").orEmpty()
 var list by remember(record.id){mutableStateOf("")};var a by remember(record.id){mutableStateOf("")};var b by remember(record.id){mutableStateOf("")};var spell by remember(record.id){mutableStateOf("")};var ability by remember(record.id){mutableStateOf("INT")}
 Text("Additional Magic Initiate feat")
 MagicInitiate.cantrips.keys.filter{it !in used}.forEach{k->FilterChip(selected=list==k,onClick={list=k;a="";b="";spell=""},label={Text(k)})}
 listOf("INT","WIS","CHA").forEach{k->FilterChip(selected=ability==k,onClick={ability=k},label={Text(k)})}
 Text("First cantrip");MagicInitiate.cantrips[list].orEmpty().forEach{k->FilterChip(selected=a==k,onClick={a=k},label={Text(k)})}
 Text("Second cantrip");MagicInitiate.cantrips[list].orEmpty().forEach{k->FilterChip(selected=b==k,onClick={b=k},label={Text(k)})}
 Text("Level 1 spell");MagicInitiate.spells[list].orEmpty().forEach{k->FilterChip(selected=spell==k,onClick={spell=k},label={Text(k)})}
 Button(enabled=!busy&&list !in used&&MagicInitiate.valid(list,a,b,spell,ability),onClick={MagicInitiate.addRepeat(o,list,a,b,spell,ability);onChange(OriginTraits.sync(record.copy(payload=root.toString())));list="";a="";b="";spell=""}){Text("Grant additional Magic Initiate")}
}
