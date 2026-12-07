package com.sheetgoblin
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
class FeatManagementTest {
 @Test fun additiveSkilled(){val c=JSONObject("""{"nativeOrigin":{},"skillProficiencies":["History"]}""");OriginFeats.grantSkilled(c,setOf("Arcana","Stealth","Smith’s tools"));OriginFeats.grantSkilled(c,setOf("Athletics","Insight","Tinker’s tools"));assertEquals(5,c.getJSONArray("skillProficiencies").length());assertEquals(2,c.getJSONArray("nativeFeatTools").length());assertEquals(6,c.getJSONObject("nativeOrigin").getJSONArray("skilled").length())}
 @Test fun nextRound(){val i=JSONObject("""{"nativeSavageSpent":true}""");EffectRounds.next(i);assertFalse(i.optBoolean("nativeSavageSpent"))}
}
