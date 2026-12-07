package com.sheetgoblin
import org.json.JSONObject
import org.json.JSONArray
internal object OriginChoices {
 val tools=listOf("Smith's tools","Brewer's supplies","Mason's tools")
 fun languageCount(name:String,edition:String)=if(edition=="2024")2 else if(name in listOf("Human","High Elf","Half-Elf"))1 else 0
 fun languages(raw:String)=raw.split(",").map{it.trim()}.filter{it.isNotBlank()}
 fun valid(name:String,edition:String,raw:String,tool:String):Boolean{
 val a=languages(raw);val count=languageCount(name,edition)
 return (count==0||a.size==count&&a.map{it.lowercase()}.distinct().size==count&&a.none{it.equals("Common",true)||it.length>80||((name=="High Elf"||name=="Half-Elf")&&it.equals("Elvish",true))})&&(edition!="2014"||name!="Hill Dwarf"||tool in tools)
 }
 fun apply(row:CharacterRecord,raw:String,tool:String):CharacterRecord{
 val root=JSONObject(row.payload);val c=root.getJSONObject("character");val o=c.optJSONObject("nativeOrigin")?:return row
 val name=o.getString("name");val edition=o.getString("edition")
 require(valid(name,edition,raw,tool))
 o.put("extraLanguages",JSONArray(if(languageCount(name,edition)>0)languages(raw)else emptyList<String>()))
 o.put("tool",if(edition=="2014"&&name=="Hill Dwarf")tool else "")
 return OriginTraits.sync(row.copy(payload=root.toString()))
 }
}
