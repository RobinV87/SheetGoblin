package com.sheetgoblin

internal data class ClassRule(val die:Int,val saves:List<String>,val prerequisites:List<String>)
internal data class ClassChoice(val name:String,val level:Int=1,val subclass:String="")
internal object ClassRules {
 val rules=linkedMapOf(
  "Barbarian" to ClassRule(12,listOf("STR","CON"),listOf("STR")),
  "Bard" to ClassRule(8,listOf("DEX","CHA"),listOf("CHA")),
  "Cleric" to ClassRule(8,listOf("WIS","CHA"),listOf("WIS")),
  "Druid" to ClassRule(8,listOf("INT","WIS"),listOf("WIS")),
  "Fighter" to ClassRule(10,listOf("STR","CON"),listOf("STR","DEX")),
  "Monk" to ClassRule(8,listOf("STR","DEX"),listOf("DEX","WIS")),
  "Paladin" to ClassRule(10,listOf("WIS","CHA"),listOf("STR","CHA")),
  "Ranger" to ClassRule(10,listOf("STR","DEX"),listOf("DEX","WIS")),
  "Rogue" to ClassRule(8,listOf("DEX","INT"),listOf("DEX")),
  "Sorcerer" to ClassRule(6,listOf("CON","CHA"),listOf("CHA")),
  "Warlock" to ClassRule(8,listOf("WIS","CHA"),listOf("CHA")),
  "Wizard" to ClassRule(6,listOf("INT","WIS"),listOf("INT"))
 )
 fun valid(classes:List<ClassChoice>,scores:List<Int>):Boolean {
  if(scores.size!=6 || classes.isEmpty() || classes.any{it.name !in rules || it.level !in 1..20} ||
   classes.map{it.name}.distinct().size!=classes.size || classes.sumOf{it.level}>20) return false
  if(classes.size==1)return true
  return classes.all { c ->
   val checks=rules.getValue(c.name).prerequisites.map{scores[CharacterMath.abilities.indexOf(it)]>=13}
   if(c.name=="Fighter")checks.any{it}else checks.all{it}
  }
 }
 fun hp(classes:List<ClassChoice>,con:Int):Int {
  var first=true
  return classes.sumOf { c -> (1..c.level).sumOf {
   val die=rules.getValue(c.name).die
   val value=(if(first)die else die/2+1)+CharacterMath.modifier(con)
   first=false
   value.coerceAtLeast(1)
  } }
 }
 fun saves(classes:List<ClassChoice>,edition:String):List<String> {
  val result=rules.getValue(classes.first().name).saves.toMutableSet()
  if(classes.any{it.name=="Monk"&&it.level>=14})result.addAll(CharacterMath.abilities)
  if(classes.any{it.name=="Rogue"&&it.level>=15}){result.add("WIS");if(edition=="2024")result.add("CHA")}
  return result.toList()
 }
 fun subclassLevel(name:String,edition:String)=if(edition=="2024")3 else when(name){
  "Cleric","Sorcerer","Warlock"->1
  "Druid","Wizard"->2
  else->3
 }
}
