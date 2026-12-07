package com.sheetgoblin
import org.json.JSONObject
import org.json.JSONArray
import kotlin.random.Random

internal object SheetActions {
 fun dice(expression:String,roll:(Int)->Int={Random.nextInt(1,it+1)}):Int {
  val m=Regex("^([+-]?)([1-9][0-9]?)d(4|6|8|10|12|20|100)$",RegexOption.IGNORE_CASE).matchEntire(expression.trim())?:error("Unsupported dice expression")
  val sides=m.groupValues[3].toInt()
  return (if(m.groupValues[1]=="-")-1 else 1)*(1..m.groupValues[2].toInt()).sumOf{roll(sides)}
 }
 fun effects(inv:JSONObject,target:String)=SheetOverviewRules.objects(inv.optJSONArray("activeEffects")).filter{e->val a=e.optJSONArray("targets");(0 until (a?.length()?:0)).any{a?.optString(it)==target}}
 fun effectTerms(inv:JSONObject,target:String)=effects(inv,target).map{SheetTerm(it.optString("name"),it.optInt("flat"))}
 fun variable(inv:JSONObject,target:String)=effects(inv,target).sumOf{e->runCatching{dice(e.optString("dice"))}.getOrDefault(0)}
 fun armorTerms(p:JSONObject,inv:JSONObject):List<SheetTerm>{
  val dex=CharacterMath.modifier(SheetOverviewRules.score(p,"DEX"))
  val manual=inv.optJSONObject("armorClass")?.optInt("value",p.optInt("ac",10))?:p.optInt("ac",10)
  val equipped=SheetOverviewRules.objects(inv.optJSONArray("items")).filter{it.optBoolean("equipped")&&it.optString("locationId").isEmpty()}
  val armor=equipped.firstOrNull{it.optBoolean("nativeArmor")}
  val base=if(inv.optBoolean("nativeAutoAc"))LoadoutRules.armorBase(armor?.optString("name").orEmpty(),dex) else manual
  return listOf(SheetTerm(if(inv.optBoolean("nativeAutoAc"))armor?.optString("name")?:"Unarmored + DEX" else "Manual base",base),SheetTerm("Equipped bonuses",LoadoutRules.effectiveAc(inv,dex,manual)-base))+effectTerms(inv,"ac")
 }
 fun concentrating(s:JSONObject)=s.optBoolean("concentration")||s.optString("duration").startsWith("concentration",true)
 fun cast(row:CharacterRecord,spellIndex:Int,slotIndex:Int,replace:Boolean=false):CharacterRecord{
  val root=JSONObject(row.payload);val inv=root.getJSONObject("inventory");val s=inv.getJSONArray("spells").getJSONObject(spellIndex);val level=s.optInt("level",-1)
  require(!concentrating(s)||inv.optJSONObject("concentration")==null||replace){"Confirm concentration replacement"}
  val method=when(slotIndex){
   -1->{require(level==0);"cantrip"}
   -3->{val r=OriginMagic.free(inv,s)?:error("No innate use");require(r.optInt("remaining")>0);r.put("remaining",r.optInt("remaining")-1);"innate free use"}
   -2->{require(level>0&&s.optBoolean("ritual"));"ritual"}
   else->{val slot=inv.getJSONArray("spellSlots").getJSONObject(slotIndex);require(OriginMagic.slotAllowed(s)&&!s.optBoolean("ritualOnly")&&SpellMath.eligible(level,slot.optInt("level"),slot.optInt("used"),slot.optInt("max")));slot.put("used",slot.optInt("used")+1);"level ${slot.optInt("level")} slot"}
  }
  if(concentrating(s)){
   val keep=JSONArray();SheetOverviewRules.objects(inv.optJSONArray("activeEffects")).filterNot{it.optBoolean("concentration")}.forEach{keep.put(it)}
   inv.put("activeEffects",keep).put("concentration",JSONObject().put("name",s.optString("name")).put("rounds",JSONObject.NULL))
  }
  inv.remove("undoSpend")
  return SheetOverviewRules.log(row.copy(payload=root.toString()),"Cast ${s.optString("name")} · $method")
 }
}
