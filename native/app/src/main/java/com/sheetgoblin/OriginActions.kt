package com.sheetgoblin
import org.json.JSONObject
import kotlin.random.Random
internal object OriginActions {
 fun use(inv:JSONObject,id:String,pb:Int,roll:(Int)->Int={Random.nextInt(1,it+1)}):String{
 val r=SheetOverviewRules.objects(inv.optJSONArray("combatResources")).firstOrNull{it.optString("id")==id}?:error("Unknown resource")
 require(r.optInt("remaining")>0)
 val result=when(id){
 "origin:Adrenaline Rush"->{val hp=inv.getJSONObject("hp");hp.put("temp",maxOf(hp.optInt("temp"),pb));"Dash; temporary HP "+hp.optInt("temp")}
 "origin:Breath Weapon"->{val expression=Regex("[0-9]+d[0-9]+").find(r.optString("description"))?.value?:error("Missing breath dice");val damage=SheetActions.dice(expression,roll);"Breath damage $damage; successful save "+damage/2}
 "origin:Fire Giant"->"Extra fire damage "+roll(10)
 "origin:Frost Giant"->"Extra cold damage "+roll(6)+"; target speed -10 ft until next turn"
 "origin:Cloud Giant"->"Bonus action: teleport up to 30 ft to visible unoccupied space"
 "origin:Hill Giant"->"On damaging hit against Large or smaller target: apply Prone"
 "origin:Draconic Flight","origin:Stonecunning","origin:Large Form"->{OriginTimed.start(inv,id);r.optString("description")}
 "origin:Storm Giant"->"Thunder damage "+roll(8)
 else->error("Resolve this action manually")
 }
 r.put("remaining",r.optInt("remaining")-1).put("canUndo",false);inv.remove("undoSpend")
 return result
 }
 val supported=setOf("origin:Adrenaline Rush","origin:Breath Weapon","origin:Fire Giant","origin:Frost Giant","origin:Storm Giant","origin:Cloud Giant","origin:Hill Giant","origin:Draconic Flight","origin:Stonecunning","origin:Large Form")
 fun weaponDamage(expression:String,modifier:Int,savage:Boolean,roll:(Int)->Int):Int{
 val first=SheetActions.dice(expression,roll)
 val chosen=if(savage)maxOf(first,SheetActions.dice(expression,roll))else first
 return (chosen+modifier).coerceAtLeast(0)
 }
}
