package com.sheetgoblin

import org.json.JSONObject
import org.json.JSONArray

internal object AdvancementRules {
 val skills="Acrobatics|Animal Handling|Arcana|Athletics|Deception|History|Insight|Intimidation|Investigation|Medicine|Nature|Perception|Performance|Persuasion|Religion|Sleight of Hand|Stealth|Survival".split("|")
 private val choices=mapOf(
 "Barbarian" to "Animal Handling|Athletics|Intimidation|Nature|Perception|Survival",
 "Cleric" to "History|Insight|Medicine|Persuasion|Religion",
 "Druid" to "Arcana|Animal Handling|Insight|Medicine|Nature|Perception|Religion|Survival",
 "Fighter" to "Acrobatics|Animal Handling|Athletics|History|Insight|Intimidation|Perception|Survival",
 "Monk" to "Acrobatics|Athletics|History|Insight|Religion|Stealth",
 "Paladin" to "Athletics|Insight|Intimidation|Medicine|Persuasion|Religion",
 "Ranger" to "Animal Handling|Athletics|Insight|Investigation|Nature|Perception|Stealth|Survival",
 "Rogue" to "Acrobatics|Athletics|Deception|Insight|Intimidation|Investigation|Perception|Performance|Persuasion|Sleight of Hand|Stealth",
 "Sorcerer" to "Arcana|Deception|Insight|Intimidation|Persuasion|Religion",
 "Warlock" to "Arcana|Deception|History|Intimidation|Investigation|Nature|Religion",
 "Wizard" to "Arcana|History|Insight|Investigation|Medicine|Religion")
 fun eligible(clazz:String,edition:String):List<String> = (if(clazz=="Bard")skills else choices[clazz]?.split("|")?:emptyList()) + if(edition=="2024"&&clazz=="Fighter")listOf("Persuasion") else emptyList()
 fun skillCount(clazz:String)=when(clazz){"Rogue"->4;"Bard","Ranger"->3;else->2}
 fun slots(classes:List<ClassChoice>,edition:String):List<String> = classes.flatMap { c ->
  val levels=listOf(4,8,12,16,19)+when(c.name){"Fighter"->listOf(6,14);"Rogue"->listOf(10);else->emptyList()}
  levels.sorted().filter{it<=c.level}.map{"${c.name}:$it"}
 }
 fun originValid(b:List<Int>,edition:String)=b.size==6&&b.all{it in 0..2}&&if(edition=="2024")b.sum()==3 else b.sum()<=3
 fun finalScores(base:List<Int>,origin:List<Int>,picks:Map<String,String>):List<Int>{
  val result=base.zip(origin){a,b->a+b}.toMutableList()
  picks.values.filter{it.startsWith("ASI:")}.forEach{pick->pick.removePrefix("ASI:").split(",").forEach{key->val i=CharacterMath.abilities.indexOf(key);if(i>=0)result[i]++}}
  return result
 }
 fun valid(base:List<Int>,origin:List<Int>,picks:Map<String,String>,classes:List<ClassChoice>,edition:String,trained:Set<String>,background:Set<String>,rule:OriginRule?=null):Boolean {
  if(base.size!=6||!OriginRules.validBonus(rule,edition,origin)||classes.isEmpty())return false
  if(trained.size!=skillCount(classes.first().name)||!eligible(classes.first().name,edition).containsAll(trained)||background.size!=2||!skills.containsAll(background)||trained.any{it in background})return false
  if(picks.keys!=slots(classes,edition).toSet())return false
  if(picks.any{(key,value)->if(value.startsWith("ASI:")){val a=value.removePrefix("ASI:").split(",");a.size!=2||!CharacterMath.abilities.containsAll(a)||(edition=="2024"&&key.endsWith(":19"))}else !value.startsWith("Feat:")||value.removePrefix("Feat:").isBlank()})return false
  return finalScores(base,origin,picks).all{it in 1..20}
 }
 fun milestones(classes:List<ClassChoice>,edition:String):List<String> = classes.flatMap{c->
  val sub=ClassRules.subclassLevel(c.name,edition)
  listOf("${c.name} 1: Starting class features") + (if(c.level>=sub)listOf("${c.name} $sub: Subclass features")else emptyList()) + (if(c.level>=5&&c.name in listOf("Barbarian","Fighter","Monk","Paladin","Ranger"))listOf("${c.name} 5: Extra Attack")else emptyList())
 }
 fun apply(row:CharacterRecord,base:List<Int>,origin:List<Int>,picks:Map<String,String>,classes:List<ClassChoice>,edition:String,trained:Set<String>,background:Set<String>,rule:OriginRule?=null):CharacterRecord{
  require(valid(base,origin,picks,classes,edition,trained,background,rule))
  val scores=finalScores(base,origin,picks)
  val root=JSONObject(row.payload);val c=root.getJSONObject("character")
  val stats=JSONObject();CharacterMath.abilities.forEachIndexed{i,k->stats.put(k,scores[i])}
  c.put("stats",stats).put("nativeBaseScores",JSONArray(base)).put("nativeOriginBonuses",JSONArray(origin))
   .put("nativeAdvancement",JSONObject(picks)).put("skillProficiencies",JSONArray((trained+background).toList()))
   .put("nativeClassMilestones",JSONArray(milestones(classes,edition)))
  return CreatorRules.withClasses(row.copy(payload=root.toString()),classes,scores,edition)
 }
}
