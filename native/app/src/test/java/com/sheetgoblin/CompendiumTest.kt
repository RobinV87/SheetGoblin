package com.sheetgoblin
import org.junit.Test
import org.junit.Assert.*
import org.json.JSONObject
import org.json.JSONArray
class CompendiumTest {
 private fun fixture()=JSONObject().put("schema",1).put("edition","5.1").put("license","CC-BY-4.0").put("attribution","Test").put("complete",false).put("entries",JSONArray().put(JSONObject().put("id","5.1:race:dwarf").put("name","Dwarf").put("kind","race").put("page",3)).put(JSONObject().put("id","5.1:subrace:hill-dwarf").put("name","Hill Dwarf").put("kind","subrace").put("page",4).put("parent","5.1:race:dwarf")))
 @Test fun search(){val c=Compendium.parse(fixture().toString(),"5.1");assertEquals(2,c.search("DWARF").size);assertEquals(1,c.search(kind="subrace",parent="5.1:race:dwarf").size);assertFalse(c.complete)}
 @Test fun rejectsWrongEdition(){assertTrue(runCatching{Compendium.parse(fixture().toString(),"5.2.1")}.isFailure)}
 @Test fun rejectsMissingParent(){val f=fixture();f.getJSONArray("entries").getJSONObject(1).put("parent","5.1:race:missing");assertTrue(runCatching{Compendium.parse(f.toString(),"5.1")}.isFailure)}
 @Test fun rejectsDuplicate(){val f=fixture();val a=f.getJSONArray("entries");a.put(a.getJSONObject(0));assertTrue(runCatching{Compendium.parse(f.toString(),"5.1")}.isFailure)}
}
