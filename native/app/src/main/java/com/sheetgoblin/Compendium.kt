package com.sheetgoblin
import android.content.Context
import org.json.JSONObject
import java.util.Locale

internal data class CompendiumEntry(val id:String,val name:String,val kind:String,val page:Int,val parent:String?,val text:String)
internal class Compendium private constructor(val edition:String,val entries:List<CompendiumEntry>,val attribution:String,val complete:Boolean){
 fun search(query:String="",kind:String?=null,parent:String?=null)=entries.filter{(kind==null||it.kind==kind)&&(parent==null||it.parent==parent)&&(it.name.contains(query.trim(),true)||it.text.contains(query.trim(),true))}.sortedBy{it.name.lowercase(Locale.ROOT)}
 fun get(id:String)=entries.firstOrNull{it.id==id}
 companion object{
  val editions=setOf("5.1","5.2.1")
  val kinds=setOf("race","species","subrace","class","subclass","background","spell","equipment","weapon","armor","feat","condition","magic-item","rule")
  fun load(context:Context,edition:String):Compendium{
   require(edition in editions)
   return parse(context.assets.open("compendium/$edition/index.json").bufferedReader().use{it.readText()},edition)
  }
  fun parse(raw:String,edition:String):Compendium{
   require(edition in editions)
   val root=JSONObject(raw)
   require(root.getInt("schema")==1&&root.getString("edition")==edition&&root.getString("license")=="CC-BY-4.0")
   val attribution=root.getString("attribution");require(attribution.isNotBlank())
   val array=root.getJSONArray("entries")
   val entries=(0 until array.length()).map{i->val e=array.getJSONObject(i);CompendiumEntry(e.getString("id"),e.getString("name"),e.getString("kind"),e.getInt("page"),if(e.isNull("parent"))null else e.getString("parent"),e.optString("text"))}
   require(entries.isNotEmpty()&&entries.map{it.id}.distinct().size==entries.size)
   require(entries.all{it.id.startsWith("$edition:")&&it.name.isNotBlank()&&it.kind in kinds&&it.page>0})
   val byId=entries.associateBy{it.id}
   require(entries.all{e->when(e.kind){"subclass"->byId[e.parent]?.kind=="class";"subrace"->byId[e.parent]?.kind=="race";else->e.parent==null}})
   return Compendium(edition,entries,attribution,root.getBoolean("complete"))
  }
 }
}
