package com.sheetgoblin
import org.json.JSONObject
internal object OriginBenefits {
 fun weaponProficient(p:JSONObject,name:String):Boolean{
 val a=p.optJSONArray("nativeOriginWeapons")?:return false
 return (0 until a.length()).any{a.optString(it).equals(name,true)}
 }
 fun descriptions(p:JSONObject):List<Pair<String,String>>{
 val o=p.optJSONObject("nativeOrigin")?:return emptyList()
 val modern=o.optString("edition")=="2024"
 val rule=OriginRules.find(o.optString("edition"),o.optString("name"))?:return emptyList()
 val details=mapOf(
 "Dwarven Resilience" to if(modern)"Poison resistance; advantage on saves to avoid or end Poisoned." else "Poison resistance; advantage on saves against poison.",
 "Dwarven Toughness" to "Maximum HP increases by one per character level.",
 "Dwarven Combat Training" to "Proficiency with battleaxe, handaxe, light hammer and warhammer.",
 "Tool Proficiency" to "Choose smith's tools, brewer's supplies or mason's tools.",
 "Stonecunning" to if(modern)"Bonus action: tremorsense 60 feet for 10 minutes while touching stone; proficiency bonus uses per long rest." else "Double proficiency on Intelligence (History) checks about stonework origins.",
 "Keen Senses" to if(modern)"Choose Insight, Perception or Survival proficiency." else "Perception proficiency.",
 "Fey Ancestry" to if(modern)"Advantage on saves to avoid or end Charmed." else "Advantage on saves against charm; magic cannot put you to sleep.",
 "Trance" to if(modern)"Magic cannot put you to sleep; conscious meditation for four hours completes a long rest." else "Four hours of meditation provides the benefit of eight hours of sleep.",
 "Elf Weapon Training" to "Proficiency with longsword, shortsword, shortbow and longbow.",
 "Cantrip" to "Choose one Wizard cantrip; Intelligence is its casting ability.",
 "Extra Language" to "Choose one additional language.",
 "Lucky" to "Reroll a natural 1 on an attack, check or save; use the new result.",
 "Luck" to "Reroll a natural 1 on a D20 Test; use the new result.",
 "Brave" to "Advantage on saves against fear.",
 "Halfling Nimbleness" to if(modern)"Move through larger creatures' spaces but cannot stop there." else "Move through spaces of larger creatures.",
 "Naturally Stealthy" to "Hide when obscured by a creature at least one size larger.",
 "Draconic Ancestry" to "Chosen dragon determines breath damage and resistance.",
 "Breath Weapon" to if(modern)"Replace one attack with a cone or line; Dexterity save, half damage on success; proficiency bonus uses per long rest." else "Use an action to exhale ancestry-dependent damage; half on successful save; recharge on short or long rest.",
 "Damage Resistance" to "Resistance to the chosen dragon's damage type.",
 "Draconic Flight" to "Level 5: bonus action flight at walking speed for 10 minutes; once per long rest.",
 "Gnome Cunning" to "Advantage on Intelligence, Wisdom and Charisma saves against magic.",
 "Gnomish Cunning" to "Advantage on Intelligence, Wisdom and Charisma saves.",
 "Artificer's Lore" to "Double proficiency on History checks about magic items, alchemy or technology.",
 "Tinker" to "Tinker's tools proficiency; construct up to three clockwork devices, each costing 10 gp and one hour.",
 "Skill Versatility" to "Choose two skill proficiencies.",
 "Menacing" to "Intimidation proficiency.",
 "Relentless Endurance" to "Drop to 1 HP instead of zero when not killed outright; once per long rest.",
 "Savage Attacks" to "Add one weapon damage die to a melee weapon critical hit.",
 "Hellish Resistance" to "Fire resistance.",
 "Infernal Legacy" to "Thaumaturgy; level 3 Hellish Rebuke at spell level 2; level 5 Darkness; each leveled spell once per long rest, Charisma.",
 "Elven Lineage" to "Chosen lineage grants cantrip and level 3 and 5 spells, free uses and slot casting.",
 "Gnomish Lineage" to "Forest grants Minor Illusion and Speak with Animals; Rock grants Mending, Prestidigitation and clockwork crafting.",
 "Giant Ancestry" to "Chosen giant grants a special action or reaction, proficiency bonus uses per long rest.",
 "Large Form" to "Level 5: become Large for 10 minutes, gain advantage on Strength checks and +10 feet speed; once per long rest.",
 "Powerful Build" to "Count as one size larger for carrying capacity; advantage on checks to escape grapple.",
 "Resourceful" to "Gain Heroic Inspiration after a long rest.",
 "Skillful" to "Choose one skill proficiency.",
 "Versatile" to "Choose an Origin feat.",
 "Adrenaline Rush" to "Bonus action Dash and gain proficiency bonus temporary HP; proficiency bonus uses per short or long rest.",
 "Fiendish Legacy" to "Chosen legacy grants resistance, cantrip and spells at levels 3 and 5; free uses and slot casting.",
 "Otherworldly Presence" to "Thaumaturgy using the chosen legacy casting ability."
 )
 return rule.traits.split("|").mapNotNull{n->details[n]?.let{n to it}}
 }
}
