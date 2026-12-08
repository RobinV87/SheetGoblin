package com.sheetgoblin
import org.json.JSONObject
import org.json.JSONArray
internal object OriginMagic {
 fun sync(c:JSONObject,inv:JSONObject,o:JSONObject){
 val modern=o.optString("edition")=="2024";val name=o.optString("name");val option=o.optString("option")
 val ability=if(modern)o.optString("castingAbility","CHA") else if(name=="High Elf")"INT" else "CHA"
 val existing=inv.optJSONArray("spells")?:JSONArray()
 val result=JSONArray()
 for(i in 0 until existing.length()){val s=existing.get(i);if(s !is JSONObject||!s.optBoolean("nativeOriginSpell")||s.optString("nativeGrantSource")=="background")result.put(s)}
 fun add(n:String,l:Int,resource:String="",slot:Boolean=modern){
 result.put(JSONObject().put("name",n).put("level",l).put("prepared",true).put("nativeOriginSpell",true).put("nativeCastingAbility",ability).put("nativeFreeResource",resource).put("nativeSlotAllowed",slot).put("concentration",n in listOf("Darkness","Faerie Fire","Detect Magic","Hold Person","Ray of Enfeeblement","Pass without Trace","Dancing Lights")))
 }
 OriginTraits.cantrips(name,o.optString("edition"),option).forEach{add(it,0)}
 if(name=="High Elf"&&!modern&&o.optString("cantrip").isNotBlank())add(o.getString("cantrip"),0)
 OriginTraits.uses(name,o.optString("edition"),option,c.optInt("level",1),10).filter{it.detail.startsWith("Innate spell:")}.forEach{u->
 val n=u.name.removeSuffix(" (level 2)")
 val l=if(u.name.endsWith("(level 2)")||n in listOf("Darkness","Hold Person","Ray of Enfeeblement","Misty Step","Pass without Trace"))2 else 1
 add(n,l,"origin:"+u.name)
 }
 MagicInitiate.sync(inv,o,result)
 val old=SheetOverviewRules.objects(existing).filter{it.optBoolean("nativeOriginSpell")&&it.optString("nativeGrantSource")!="background"}
 val used=mutableSetOf<Int>()
 for(i in 0 until result.length()){val generated=result.optJSONObject(i)?:continue;if(!generated.optBoolean("nativeOriginSpell")||generated.optString("nativeGrantSource")=="background")continue;val index=old.indices.firstOrNull{it !in used&&old[it].optString("name")==generated.optString("name")&&old[it].optString("nativeFreeResource")==generated.optString("nativeFreeResource")}?:continue;used.add(index);val merged=JSONObject(old[index].toString());generated.keys().forEach{k->merged.put(k,generated.get(k))};result.put(i,merged)}
 inv.put("spells",result)
 }
 fun slotAllowed(s:JSONObject)=!s.optBoolean("nativeOriginSpell")||s.optBoolean("nativeSlotAllowed")
 fun free(inv:JSONObject,s:JSONObject)=SheetOverviewRules.objects(inv.optJSONArray("combatResources")).firstOrNull{it.optString("id")==s.optString("nativeFreeResource")&&s.optString("nativeFreeResource").isNotBlank()}
}
