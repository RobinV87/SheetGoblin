package com.sheetgoblin
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
class SkilledTest {
 @Test fun grants(){val c=JSONObject("""{"nativeOrigin":{},"skillProficiencies":["History"]}""");OriginFeats.grantSkilled(c,setOf("Arcana","Stealth","Smith’s tools"));assertTrue(SheetOverviewRules.trained(c,"skillProficiencies","Arcana"));assertEquals("Smith’s tools",c.getJSONArray("nativeFeatTools").getString(0));assertFalse(OriginFeats.skilledValid(setOf("History","Arcana","Stealth"),setOf("History")))}
}
