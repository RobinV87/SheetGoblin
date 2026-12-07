package com.sheetgoblin
import org.json.JSONObject
import org.json.JSONArray

internal data class OriginRule(val name:String,val page:Int,val speed:Int=30,val size:String="Medium",val vision:Int=0,val bonuses:List<Int> = List(6){0},val traits:String="",val options:List<String> = emptyList(),val hpPerLevel:Int=0,val skills:List<String> = emptyList())
internal object OriginRules {
 private fun b(vararg v:Int)=v.toList()
 val dragons="Black|Blue|Brass|Bronze|Copper|Gold|Green|Red|Silver|White".split("|")
 val old=listOf(
 OriginRule("Hill Dwarf",3,25,vision=60,bonuses=b(0,0,2,0,1,0),traits="Dwarven Resilience|Dwarven Combat Training|Tool Proficiency|Stonecunning|Dwarven Toughness",hpPerLevel=1),
 OriginRule("High Elf",4,vision=60,bonuses=b(0,2,0,1,0,0),traits="Keen Senses|Fey Ancestry|Trance|Elf Weapon Training|Cantrip|Extra Language",skills=listOf("Perception")),
 OriginRule("Lightfoot Halfling",4,25,"Small",bonuses=b(0,2,0,0,0,1),traits="Lucky|Brave|Halfling Nimbleness|Naturally Stealthy"),
 OriginRule("Human",5,bonuses=b(1,1,1,1,1,1),traits="Extra Language"),
 OriginRule("Dragonborn",5,bonuses=b(2,0,0,0,0,1),traits="Draconic Ancestry|Breath Weapon|Damage Resistance",options=dragons),
 OriginRule("Rock Gnome",6,25,"Small",60,b(0,0,1,2,0,0),traits="Gnome Cunning|Artificer's Lore|Tinker"),
 OriginRule("Half-Elf",6,vision=60,bonuses=b(0,0,0,0,0,2),traits="Fey Ancestry|Skill Versatility|Extra Language"),
 OriginRule("Half-Orc",7,vision=60,bonuses=b(2,0,1,0,0,0),traits="Menacing|Relentless Endurance|Savage Attacks",skills=listOf("Intimidation")),
 OriginRule("Tiefling",7,vision=60,bonuses=b(0,0,0,1,0,2),traits="Hellish Resistance|Infernal Legacy"))
 val modern=listOf(
 OriginRule("Dragonborn",84,vision=60,traits="Draconic Ancestry|Breath Weapon|Damage Resistance|Draconic Flight",options=dragons),
 OriginRule("Dwarf",84,vision=120,traits="Dwarven Resilience|Dwarven Toughness|Stonecunning",hpPerLevel=1),
 OriginRule("Elf",84,vision=60,traits="Elven Lineage|Fey Ancestry|Keen Senses|Trance",options=listOf("Drow","High Elf","Wood Elf")),
 OriginRule("Gnome",85,size="Small",vision=60,traits="Gnomish Cunning|Gnomish Lineage",options=listOf("Forest Gnome","Rock Gnome")),
 OriginRule("Goliath",85,35,traits="Giant Ancestry|Large Form|Powerful Build",options=listOf("Cloud Giant","Fire Giant","Frost Giant","Hill Giant","Stone Giant","Storm Giant")),
 OriginRule("Halfling",86,size="Small",traits="Brave|Halfling Nimbleness|Luck|Naturally Stealthy"),
 OriginRule("Human",86,size="Choice",traits="Resourceful|Skillful|Versatile"),
 OriginRule("Orc",86,vision=120,traits="Adrenaline Rush|Relentless Endurance"),
 OriginRule("Tiefling",86,size="Choice",vision=60,traits="Fiendish Legacy|Otherworldly Presence",options=listOf("Abyssal","Chthonic","Infernal")))
 fun list(edition:String)=if(edition=="2024")modern else old
 fun find(edition:String,name:String)=list(edition).firstOrNull{it.name==name}
 fun bonuses(rule:OriginRule?,edition:String,manual:List<Int>)=if(rule==null||edition=="2024"||rule.name=="Half-Elf")manual else rule.bonuses
 fun validBonus(rule:OriginRule?,edition:String,values:List<Int>):Boolean=when{
 rule==null||edition=="2024"->AdvancementRules.originValid(values,edition)
 rule.name=="Half-Elf"->values.size==6&&values[5]==2&&values.take(5).all{it in 0..1}&&values.take(5).sum()==2
 else->values==rule.bonuses
 }
 fun apply(row:CharacterRecord,rule:OriginRule?,edition:String,option:String,size:String,skills:Set<String>):CharacterRecord{
 if(rule==null)return row
 require(rule in list(edition)&& (rule.options.isEmpty()||option in rule.options))
 require(if(rule.size=="Choice")size in listOf("Small","Medium") else size==rule.size)
 val root=JSONObject(row.payload);val c=root.getJSONObject("character");val inv=root.getJSONObject("inventory")
 val speed=if(edition=="2024"&&rule.name=="Elf"&&option=="Wood Elf")35 else rule.speed
 val vision=if(edition=="2024"&&rule.name=="Elf"&&option=="Drow")120 else rule.vision
 c.put("speed",speed).put("size",size).put("nativeDarkvision",vision).put("nativeOrigin",JSONObject().put("name",rule.name).put("edition",edition).put("option",option).put("page",rule.page).put("hpPerLevel",rule.hpPerLevel))
 c.put("nativeOriginTraits",JSONArray(rule.traits.split("|")))
 val a=c.optJSONArray("skillProficiencies")?:JSONArray()
 c.put("skillProficiencies",JSONArray(((0 until a.length()).map{a.getString(it)}+rule.skills+skills).distinct()))
 val hp=inv.getJSONObject("hp");val bonus=rule.hpPerLevel*c.getInt("level")
 hp.put("max",hp.getInt("max")+bonus).put("current",hp.getInt("current")+bonus);c.put("hp",hp.getInt("max"));inv.put("hpMax",hp.getInt("max"))
 return OriginTraits.sync(row.copy(payload=root.toString()))
 }
}
