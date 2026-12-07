package com.sheetgoblin
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Test
import org.junit.Assert.*
class RepeatMagicTest {
 @Test fun repeat(){val o=JSONObject("""{"feat":"Magic Initiate","magicInitiate":{"list":"Wizard","a":"Fire Bolt","b":"Light","spell":"Shield","ability":"INT"}}""");MagicInitiate.addRepeat(o,"Cleric","Guidance","Light","Bless","WIS");assertThrows(IllegalArgumentException::class.java){MagicInitiate.addRepeat(o,"Cleric","Guidance","Light","Bless","WIS")};val inv=JSONObject();val spells=JSONArray();MagicInitiate.sync(inv,o,spells);assertEquals(6,spells.length());OriginMagic.free(inv,spells.getJSONObject(2))!!.put("remaining",0);assertEquals(1,OriginMagic.free(inv,spells.getJSONObject(5))!!.getInt("remaining"))}
}
