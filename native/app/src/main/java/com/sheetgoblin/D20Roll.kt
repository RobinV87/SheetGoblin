package com.sheetgoblin

import org.json.JSONObject

internal data class D20Roll(val mode:String,val dice:List<Int>,val replacedOneWith:Int?=null) {
 val kept:Int get()=when(mode){
  "Advantage"->dice.maxOrNull()!!
  "Disadvantage"->dice.minOrNull()!!
  else->dice.first()
 }
 val detail:String get()=dice.joinToString()+ (if(dice.size>1)"; kept $kept" else "")+
  (replacedOneWith?.let{"; Luck 1 → $it"}?:"")

 fun offersLuck(character:JSONObject):Boolean {
  val o=character.optJSONObject("nativeOrigin")?:return false
  return replacedOneWith==null && 1 in dice && when(o.optString("edition")){
   "2014"->o.optString("name")=="Lightfoot Halfling"
   "2024"->o.optString("name")=="Halfling"
   else->false
  }
 }

 fun rerollOne(character:JSONObject,die:()->Int):D20Roll {
  if(!offersLuck(character))return this
  val replacement=die()
  require(replacement in 1..20)
  val index=dice.indexOf(1)
  return copy(dice=dice.mapIndexed{i,value->if(i==index) replacement else value},replacedOneWith=replacement)
 }

 companion object {
  fun start(mode:String,die:()->Int)=D20Roll(mode,List(if(mode=="Normal")1 else 2){die().also{require(it in 1..20)}})
 }
}
