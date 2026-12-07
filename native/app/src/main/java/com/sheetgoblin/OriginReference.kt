package com.sheetgoblin
import android.content.Context
import org.json.JSONObject
internal object OriginReference {
 fun read(context:Context,edition:String):String {
 val pack=if(edition=="2024")"5.2.1" else "5.1"
 val range=if(edition=="2024")84..86 else 3..7
 val root=JSONObject(context.assets.open("compendium/$pack/pages.json").bufferedReader().use{it.readText()})
 val pages=root.getJSONArray("pages")
 return range.joinToString("\n\n"){n->val p=pages.getJSONObject(n-1);require(p.getInt("page")==n);p.getString("text").replace("\r","").replace('\u00a0',' ')}+"\n\nSource: System Reference Document $pack, Wizards of the Coast LLC, CC BY 4.0. https://www.dndbeyond.com/srd"
 }
}
