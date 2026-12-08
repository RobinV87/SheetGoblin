package com.sheetgoblin
import org.json.JSONObject
import org.json.JSONArray
internal object MagicInitiate {
 val cantrips=mapOf("Cleric" to "Guidance|Light|Mending|Resistance|Sacred Flame|Spare the Dying|Thaumaturgy","Druid" to "Druidcraft|Elementalism|Guidance|Mending|Message|Poison Spray|Produce Flame|Resistance|Shillelagh|Spare the Dying|Starry Wisp","Wizard" to "Acid Splash|Chill Touch|Dancing Lights|Elementalism|Fire Bolt|Light|Mage Hand|Mending|Message|Minor Illusion|Poison Spray|Prestidigitation|Ray of Frost|Shocking Grasp|True Strike").mapValues{it.value.split("|")}
 val spells=mapOf("Cleric" to "Bane|Bless|Command|Create or Destroy Water|Cure Wounds|Detect Evil and Good|Detect Magic|Detect Poison and Disease|Guiding Bolt|Healing Word|Inflict Wounds|Protection from Evil and Good|Purify Food and Drink|Sanctuary|Shield of Faith","Druid" to "Animal Friendship|Charm Person|Create or Destroy Water|Cure Wounds|Detect Magic|Detect Poison and Disease|Entangle|Faerie Fire|Fog Cloud|Goodberry|Healing Word|Ice Knife|Jump|Longstrider|Protection from Evil and Good|Purify Food and Drink|Speak with Animals|Thunderwave","Wizard" to "Alarm|Burning Hands|Charm Person|Chromatic Orb|Color Spray|Comprehend Languages|Detect Magic|Disguise Self|Expeditious Retreat|False Life|Feather Fall|Find Familiar|Floating Disk|Fog Cloud|Grease|Hideous Laughter|Ice Knife|Identify|Illusory Script|Jump|Longstrider|Mage Armor|Magic Missile|Protection from Evil and Good|Ray of Sickness|Shield|Silent Image|Sleep|Thunderwave|Unseen Servant").mapValues{it.value.split("|")}
 fun valid(list:String,a:String,b:String,s:String,ability:String)=a!=b&&a in cantrips[list].orEmpty()&&b in cantrips[list].orEmpty()&&s in spells[list].orEmpty()&&ability in listOf("INT","WIS","CHA")
 fun configure(row:CharacterRecord,list:String,a:String,b:String,s:String,ability:String):CharacterRecord{
 require(valid(list,a,b,s,ability))
 val root=JSONObject(row.payload);val c=root.getJSONObject("character");val o=c.getJSONObject("nativeOrigin");require(o.optString("feat")=="Magic Initiate")
 val previous=o.optJSONObject("magicInitiate");if(previous!=null){require(previous.optString("list")==list&&previous.optString("ability")==ability);require(c.optInt("level",1)>previous.optInt("changedAt",1));require(listOf(previous.optString("a")!=a,previous.optString("b")!=b,previous.optString("spell")!=s).count{it}==1)}
 o.put("magicInitiate",JSONObject().put("changedAt",c.optInt("level",1)).put("list",list).put("a",a).put("b",b).put("spell",s).put("ability",ability))
 return OriginTraits.sync(row.copy(payload=root.toString()))
 }
 fun sync(inv:JSONObject,o:JSONObject,result:JSONArray){
 val primary=o.optJSONObject("magicInitiate")
 if(o.optString("feat")=="Magic Initiate"&&primary!=null)grant(inv,primary,result,"feat:Magic Initiate")
 val extra=o.optJSONArray("extraMagicInitiate")?:JSONArray()
 SheetOverviewRules.objects(extra).forEach{m->grant(inv,m,result,"feat:Magic Initiate:"+m.optString("list"))}
 }
 fun addRepeat(o:JSONObject,list:String,a:String,b:String,s:String,ability:String){require(valid(list,a,b,s,ability));val extra=o.optJSONArray("extraMagicInitiate")?:JSONArray().also{o.put("extraMagicInitiate",it)};require(o.optJSONObject("magicInitiate")?.optString("list")!=list&&SheetOverviewRules.objects(extra).none{it.optString("list")==list});extra.put(JSONObject().put("list",list).put("a",a).put("b",b).put("spell",s).put("ability",ability))}
 internal fun grant(inv:JSONObject,m:JSONObject,result:JSONArray,id:String){
 val list=m.optString("list");val a=m.optString("a");val b=m.optString("b");val s=m.optString("spell");val ability=m.optString("ability")
 if(!valid(list,a,b,s,ability))return
 val resources=inv.optJSONArray("combatResources")?:JSONArray().also{inv.put("combatResources",it)}
 if(SheetOverviewRules.objects(resources).none{it.optString("id")==id})resources.put(JSONObject().put("id",id).put("name","Magic Initiate").put("max",1).put("remaining",1).put("recharge","long"))
 val concentration=setOf("Guidance","Resistance","Dancing Lights","Bane","Bless","Detect Evil and Good","Detect Magic","Detect Poison and Disease","Protection from Evil and Good","Shield of Faith","Entangle","Faerie Fire","Fog Cloud","Expeditious Retreat","Hideous Laughter","Silent Image","Sleep")
 listOf(a,b,s).forEachIndexed{i,n->result.put(JSONObject().put("name",n).put("level",if(i==2)1 else 0).put("prepared",true).put("nativeOriginSpell",true).put("nativeGrantSource",if(id.startsWith("background:"))"background" else "origin").put("nativeCastingAbility",ability).put("nativeSlotAllowed",true).put("nativeFreeResource",if(i==2)id else "").put("concentration",n in concentration))}
 }
}
