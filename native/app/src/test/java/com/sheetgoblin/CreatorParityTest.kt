package com.sheetgoblin

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class CreatorParityTest {
 private fun catalog(edition:String):CreatorSpells {
  val v=CreatorSpells.version(edition)
  val path=listOf(File("src/main/assets/creator/spells-$v.json"),File("app/src/main/assets/creator/spells-$v.json"))
   .first{it.exists()}
  return CreatorSpells.parse(path.readText(),v)
 }

 @Test fun bardFindsRealSpellChoicesInBothEditions() {
  val a=catalog("2014");val b=catalog("2024")
  for((edition,cat) in listOf("2014" to a,"2024" to b)){
   assertTrue(cat.spells.size>300)
   assertEquals(cat.spells.size,cat.spells.map{it.name.lowercase() to it.level}.distinct().size)
   val bard=cat.eligible(ClassChoice("Bard"),edition,"")
   assertTrue(bard.size>20)
   assertTrue(bard.all{it.level<=1 && "Bard" in it.classes && it.summary.isNotBlank()})
   assertTrue(bard.any{it.name=="Vicious Mockery"})
   assertFalse(bard.any{it.name=="Eldritch Blast"})
  }
  assertTrue(a.find("Cure Wounds",1)!!.summary.contains("1d8"))
  assertTrue(b.find("Cure Wounds",1)!!.summary.contains("2d8"))
  assertTrue(a.find("Speak with Animals",1)!!.ritual)
 }

 @Test fun oldBardGuidedEquipmentAndSkillsSurviveCharacterTransfer(){
  val acolyte=CreatorContent.backgrounds("2014").single()
  assertEquals(setOf("Insight","Religion"),acolyte.skills)
  val groups=CreatorContent.groups("Bard","2014",acolyte,"Lute","", "")
  val picks=mapOf("2014:Bard:2" to CreatorContent.instruments.indexOf("Lute"))
  val kits=groups.map{it.chosen(picks)}
  assertTrue(kits.flatMap{it.items}.map{it.name}.containsAll(listOf("Rapier","Diplomat's Pack","Lute","Leather Armor","Dagger")))
  val classes=listOf(ClassChoice("Bard"))
  val scores=CharacterMath.standard
  val record=CreatorRules.record("Bard","Half-Elf","Bard","Acolyte",scores,"Standard")
  val trained=setOf("Deception","Persuasion","Performance")
  val prof=AdvancementRules.apply(record,scores,List(6){0},emptyMap(),classes,"2014",trained,acolyte.skills)
  val spells=StartingRules.apply(prof,classes,"2014","","",0,"",emptyList())
  val stocked=CreatorEquipment.apply(spells,kits,"Bard","2014",scores[1],scores[0])
  val finished=CreatorContent.applyBackground(stocked,acolyte,"","Orc, Dwarvish",null,setOf("Drum","Lute","Flute"))
  val restored=CharacterTransfer.decode(CharacterTransfer.encode(listOf(finished))).single()
  val root=JSONObject(restored.payload)
  val saved=root.getJSONObject("character")
  listOf("Insight","Religion","Performance").forEach{assertTrue(saved.getJSONArray("skillProficiencies").toString().contains(it))}
  assertEquals("Orc",saved.getJSONArray("nativeBackgroundLanguages").getString(0))
  val inv=root.getJSONObject("inventory")
  assertEquals(15,inv.getJSONObject("currency").getInt("gp"))
  val rapier=SheetOverviewRules.objects(inv.getJSONArray("items")).first{it.getString("name")=="Rapier"}
  assertEquals("1d8",rapier.getString("nativeDamageDice"))
  assertTrue(rapier.getBoolean("nativeAttackProficient"))
  assertEquals(11+CharacterMath.modifier(scores[1]),CreatorEquipment.previewAc(kits,CharacterMath.modifier(scores[1])))
 }

 @Test fun modernBardCanChooseGoldAndBackgroundKeepsEditionSpecificTraits(){
  val criminal=CreatorContent.backgrounds("2024").first{it.name=="Criminal"}
  assertEquals(setOf("DEX","CON","INT"),criminal.abilities)
  assertFalse(CreatorContent.bonusEligible(criminal.abilities,listOf(2,1,0,0,0,0)))
  assertTrue(CreatorContent.bonusEligible(criminal.abilities,listOf(0,2,1,0,0,0)))
  val groups=CreatorContent.groups("Bard","2024",criminal,"Lute","", "")
  assertEquals(90,groups.first().choices.last().gp)
  assertEquals(50,groups.last().choices.last().gp)
  assertEquals("Alert",criminal.feat)
  val c=CreatorRules.record("Bard","Elf","Bard","Criminal",CharacterMath.standard,"Standard")
  val finished=CreatorContent.applyBackground(c,criminal,"Thieves' Tools","",null,emptySet())
  assertTrue(CreatorContent.hasFeat(JSONObject(finished.payload).getJSONObject("character"),"Alert"))
 }

 @Test fun classCatalogGeneratorProvidesRealTextAndSource(){
  val c=catalog("2014").find("Mage Hand",0)!!
  assertTrue(c.summary.contains("spectral"))
  assertTrue(c.page>100)
 }
}
