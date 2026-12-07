package com.sheetgoblin
import org.json.JSONObject
internal object OriginFeats {
 val names=listOf("Alert","Magic Initiate","Savage Attacker","Skilled")
 fun apply(row:CharacterRecord,feat:String,ability:String,cantrip:String):CharacterRecord{
 val root=JSONObject(row.payload);val c=root.getJSONObject("character");val o=c.optJSONObject("nativeOrigin")?:return row
 if(o.optString("edition")=="2024"&&o.optString("name")=="Human"){require(feat in names);o.put("feat",feat);c.put("nativeOriginFeat",feat)}
 require(ability in listOf("INT","WIS","CHA"));o.put("castingAbility",ability)
 if(o.optString("name")=="High Elf"&&o.optString("edition")=="2014")o.put("cantrip",cantrip.trim())
 return OriginTraits.sync(row.copy(payload=root.toString()))
 }
}
