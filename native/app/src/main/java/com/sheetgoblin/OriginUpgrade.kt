package com.sheetgoblin
import org.json.JSONObject
internal object OriginUpgrade {
 fun upgrade(row:CharacterRecord):CharacterRecord {
 val root=JSONObject(row.payload)
 val o=root.optJSONObject("character")?.optJSONObject("nativeOrigin")?:return row
 if(o.optInt("schemaVersion")>=2)return row
 val edition=o.optString("edition")
 if(edition !in listOf("2014","2024"))return row
 val rule=OriginRules.find(edition,o.optString("name"))?:return row
 if(rule.options.isNotEmpty()&&o.optString("option") !in rule.options)return row
 return OriginTraits.sync(row)
 }
}
