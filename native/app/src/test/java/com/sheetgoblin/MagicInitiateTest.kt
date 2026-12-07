package com.sheetgoblin
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Test
import org.junit.Assert.*
class MagicInitiateTest {
 @Test fun lists(){assertTrue(MagicInitiate.valid("Wizard","Fire Bolt","Light","Shield","INT"));assertFalse(MagicInitiate.valid("Cleric","Fire Bolt","Light","Shield","WIS"));assertFalse(MagicInitiate.valid("Wizard","Light","Light","Shield","INT"))}
 @Test fun grants(){val o=JSONObject("""{"feat":"Magic Initiate","magicInitiate":{"list":"Wizard","a":"Fire Bolt","b":"Light","spell":"Shield","ability":"INT"}}""");val inv=JSONObject();val result=JSONArray();MagicInitiate.sync(inv,o,result);assertEquals(3,result.length());val spell=result.getJSONObject(2);assertTrue(OriginMagic.slotAllowed(spell));val resource=OriginMagic.free(inv,spell)!!;resource.put("remaining",0);MagicInitiate.sync(inv,o,JSONArray());assertEquals(0,OriginMagic.free(inv,spell)!!.getInt("remaining"))}
}
