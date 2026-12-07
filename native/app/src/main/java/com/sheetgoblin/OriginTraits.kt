package com.sheetgoblin
import org.json.JSONObject
import org.json.JSONArray

internal data class OriginUse(val name:String,val max:Int,val recharge:String,val detail:String)
internal object OriginTraits {
 val dragonDamage=mapOf("Black" to "Acid","Blue" to "Lightning","Brass" to "Fire","Bronze" to "Lightning","Copper" to "Acid","Gold" to "Fire","Green" to "Poison","Red" to "Fire","Silver" to "Cold","White" to "Cold")
 fun resistance(name:String,option:String)=when(name){
 "Dragonborn"->dragonDamage[option]
 "Dwarf","Hill Dwarf"->"Poison"
 "Tiefling"->when(option){"Abyssal"->"Poison";"Chthonic"->"Necrotic";else->"Fire"}
 else->null
 }
 fun uses(name:String,edition:String,option:String,level:Int,con:Int):List<OriginUse>{
 val pb=CharacterMath.proficiency(level);val modern=edition=="2024"
 val out=mutableListOf<OriginUse>()
 fun add(n:String,m:Int=1,r:String="long",d:String=""){out.add(OriginUse(n,m,r,d))}
 when(name){
 "Dragonborn"->{val dice=if(modern)1+listOf(5,11,17).count{level>=it} else 2+listOf(6,11,16).count{level>=it}
 val save=if(!modern&&option in listOf("Green","Silver","White"))"CON" else "DEX"
 val shape=if(modern)"15 ft cone or 30 ft line" else if(option in listOf("Black","Blue","Brass","Bronze","Copper"))"30 ft line" else "15 ft cone"
 add("Breath Weapon",if(modern)pb else 1,if(modern)"long" else "short","${dice}d${if(modern)10 else 6} ${dragonDamage[option]} · $shape · $save DC ${8+pb+CharacterMath.modifier(con)} · half on success")
 if(modern&&level>=5)add("Draconic Flight",d="Bonus action: fly at walking speed for 10 minutes")}
 "Dwarf"->add("Stonecunning",pb,d="Bonus action: 60 ft tremorsense on stone for 10 minutes")
 "Half-Orc","Orc"->{add("Relentless Endurance",d="When reduced to zero HP without being killed outright, drop to 1 instead");if(modern)add("Adrenaline Rush",pb,"short","Bonus action Dash; gain $pb temporary HP")}
 "Goliath"->{val detail=when(option){"Cloud Giant"->"Bonus action teleport 30 ft";"Fire Giant"->"On hit, extra 1d10 fire";"Frost Giant"->"On hit, extra 1d6 cold and speed reduced by 10 ft";"Hill Giant"->"On hit, Large or smaller target falls prone";"Stone Giant"->"Reaction: reduce damage by 1d12 + CON modifier";else->"Reaction: 1d8 thunder to attacker within 60 ft"}
 add(option,pb,d=detail);if(level>=5)add("Large Form",d="Bonus action: Large size, advantage on STR checks, +10 ft speed for 10 minutes")}
 }
 fun spell(n:String,unlock:Int=1,m:Int=1){if(level>=unlock)add(n,m,d="Innate spell: cast without a spell slot; resolve spell effects manually")}
 if(name=="Tiefling"){if(!modern){spell("Hellish Rebuke (level 2)",3);spell("Darkness",5)}else when(option){"Abyssal"->{spell("Ray of Sickness",3);spell("Hold Person",5)};"Chthonic"->{spell("False Life",3);spell("Ray of Enfeeblement",5)};else->{spell("Hellish Rebuke",3);spell("Darkness",5)}}}
 if(modern&&name=="Elf")when(option){"Drow"->{spell("Faerie Fire",3);spell("Darkness",5)};"High Elf"->{spell("Detect Magic",3);spell("Misty Step",5)};"Wood Elf"->{spell("Longstrider",3);spell("Pass without Trace",5)}}
 if(modern&&name=="Gnome"&&option=="Forest Gnome")spell("Speak with Animals",m=pb)
 return out
 }
 fun cantrips(name:String,edition:String,option:String):List<String> = when {
 name=="Tiefling"&&edition=="2014"->listOf("Thaumaturgy")
 name=="Tiefling"->listOf("Thaumaturgy",when(option){"Abyssal"->"Poison Spray";"Chthonic"->"Chill Touch";else->"Fire Bolt"})
 name=="Elf"->listOf(when(option){"Drow"->"Dancing Lights";"Wood Elf"->"Druidcraft";else->"Prestidigitation"})
 name=="Gnome"->if(option=="Forest Gnome")listOf("Minor Illusion") else listOf("Mending","Prestidigitation")
 else->emptyList()
 }
 fun sync(row:CharacterRecord):CharacterRecord{
 val root=JSONObject(row.payload);val c=root.getJSONObject("character");val o=c.optJSONObject("nativeOrigin")?:return row
 val inv=root.getJSONObject("inventory");val name=o.getString("name");val edition=o.getString("edition");val option=o.optString("option");val level=c.optInt("level",1)
 val con=c.optJSONObject("stats")?.optInt("CON",10)?:10
 val existing=inv.optJSONArray("combatResources")?:JSONArray()
 val all=(0 until existing.length()).mapNotNull{existing.optJSONObject(it)}
 val result=JSONArray(all.filter{!it.optString("id").startsWith("origin:")})
 uses(name,edition,option,level,con).forEach{u->
 val id="origin:"+u.name;val prev=all.firstOrNull{it.optString("id")==id}
 val spent=if(prev==null)0 else (prev.optInt("max")-prev.optInt("remaining")).coerceAtLeast(0)
 result.put((prev?.let{JSONObject(it.toString())}?:JSONObject()).put("id",id).put("name",u.name).put("max",u.max).put("remaining",(u.max-spent).coerceIn(0,u.max)).put("recharge",u.recharge).put("description",u.detail).put("canUndo",false).put("dice",""))
 }
 inv.put("combatResources",result)
 c.put("nativeOriginResistances",JSONArray(listOfNotNull(resistance(name,option))))
 c.put("nativeOriginCantrips",JSONArray(cantrips(name,edition,option)))
 val languages=if(edition=="2014")listOf("Common")+when(name){"Hill Dwarf"->listOf("Dwarvish");"High Elf","Half-Elf"->listOf("Elvish");"Lightfoot Halfling"->listOf("Halfling");"Dragonborn"->listOf("Draconic");"Rock Gnome"->listOf("Gnomish");"Half-Orc"->listOf("Orc");"Tiefling"->listOf("Infernal");else->emptyList()} else listOf("Common")
 c.put("nativeOriginLanguages",JSONArray((languages+(o.optJSONArray("extraLanguages")?.let{a->(0 until a.length()).map{a.getString(it)}}?:emptyList())).distinct()))
 c.put("nativeOriginTools",JSONArray(if(name=="Rock Gnome"&&edition=="2014")listOf("Tinker's tools")else listOf(o.optString("tool")).filter{it.isNotBlank()}))
 c.put("nativeOriginWeapons",JSONArray(when(name){"Hill Dwarf"->listOf("Battleaxe","Handaxe","Light hammer","Warhammer");"High Elf"->listOf("Longsword","Shortsword","Shortbow","Longbow");else->emptyList()}))
 o.put("schemaVersion",2)
 OriginMagic.sync(c,inv,o)
 return row.copy(payload=root.toString())
 }
}
