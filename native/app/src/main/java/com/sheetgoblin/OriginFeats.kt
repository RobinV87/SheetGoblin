package com.sheetgoblin
import org.json.JSONObject
import org.json.JSONArray
internal object OriginFeats {
 val names=listOf("Alert","Magic Initiate","Savage Attacker","Skilled")
 val tools=listOf("Smith’s tools","Brewer’s supplies","Mason’s tools","Tinker’s tools","Thieves’ tools","Herbalism kit","Disguise kit","Forgery kit","Navigator’s tools","Cook’s utensils","Carpenter’s tools","Cartographer’s tools","Cobbler’s tools","Glassblower’s tools","Jeweler’s tools","Leatherworker’s tools","Painter’s supplies","Potter’s tools","Weaver’s tools","Woodcarver’s tools")
 fun skilledValid(picks:Set<String>,existing:Set<String>)=picks.size==3&&picks.all{it in AdvancementRules.skills||it in tools}&&picks.none{it in existing}
 fun grantSkilled(c:JSONObject,picks:Set<String>){
 val skills=c.optJSONArray("skillProficiencies")?:JSONArray();val old=(0 until skills.length()).map{skills.optString(it)}.toSet();val previousTools=c.optJSONArray("nativeFeatTools")?:JSONArray();val oldTools=(0 until previousTools.length()).map{previousTools.optString(it)}.toSet();require(skilledValid(picks,old+oldTools));c.put("skillProficiencies",JSONArray((old+picks.filter{it in AdvancementRules.skills}).toList()));c.put("nativeFeatTools",JSONArray((oldTools+picks.filter{it in tools}).toList()));val o=c.getJSONObject("nativeOrigin");val prior=o.optJSONArray("skilled")?:JSONArray();o.put("skilled",JSONArray((0 until prior.length()).map{prior.optString(it)}+picks.toList()))
 }
 fun apply(row:CharacterRecord,feat:String,ability:String,cantrip:String,skilled:Set<String> = emptySet()):CharacterRecord{
 val root=JSONObject(row.payload);val c=root.getJSONObject("character");val o=c.optJSONObject("nativeOrigin")?:return row
 if(o.optString("edition")=="2024"&&o.optString("name")=="Human"){require(feat in names);o.put("feat",feat);c.put("nativeOriginFeat",feat);if(feat=="Skilled")grantSkilled(c,skilled)}
 require(ability in listOf("INT","WIS","CHA"));o.put("castingAbility",ability)
 if(o.optString("name")=="High Elf"&&o.optString("edition")=="2014")o.put("cantrip",cantrip.trim())
 return OriginTraits.sync(row.copy(payload=root.toString()))
 }
}
