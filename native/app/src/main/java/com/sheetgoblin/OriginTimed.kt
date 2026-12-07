package com.sheetgoblin
import org.json.JSONObject
internal object OriginTimed {
 val ids=setOf("origin:Draconic Flight","origin:Stonecunning","origin:Large Form")
 fun start(inv:JSONObject,id:String){require(id in ids);val effects=inv.optJSONObject("nativeOriginTimed")?:JSONObject().also{inv.put("nativeOriginTimed",it)};effects.put(id,100)}
 fun active(inv:JSONObject,id:String)= (inv.optJSONObject("nativeOriginTimed")?.optInt(id)?:0)>0
 fun end(inv:JSONObject,id:String){inv.optJSONObject("nativeOriginTimed")?.remove(id)}
 fun next(inv:JSONObject){val effects=inv.optJSONObject("nativeOriginTimed")?:return;effects.keys().asSequence().toList().forEach{k->val n=effects.optInt(k)-1;if(n<=0)effects.remove(k)else effects.put(k,n)}}
 fun speed(base:Int,inv:JSONObject)=base+if(active(inv,"origin:Large Form"))10 else 0
 fun size(base:String,inv:JSONObject)=if(active(inv,"origin:Large Form"))"Large" else base
}
