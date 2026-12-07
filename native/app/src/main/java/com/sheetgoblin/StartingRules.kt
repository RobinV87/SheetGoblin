package com.sheetgoblin
import org.json.JSONObject
import org.json.JSONArray

internal data class SlotPool(val level:Int,val max:Int,val pact:Boolean=false)
internal object StartingRules {
 private val full=listOf("2","3","42","43","432","433","4331","4332","43331","43332","433321","433321","4333211","4333211","43332111","43332111","433321111","433331111","433332111","433332211")
 fun ability(name:String)=when(name){"Bard","Sorcerer","Warlock","Paladin"->"CHA";"Cleric","Druid","Ranger"->"WIS";"Wizard"->"INT";else->""}
 private fun half(name:String)=name in listOf("Paladin","Ranger")
 private fun third(c:ClassChoice)=c.name=="Fighter"&&c.subclass.equals("Eldritch Knight",true)||c.name=="Rogue"&&c.subclass.equals("Arcane Trickster",true)
 fun casting(c:ClassChoice,edition:String)=if(third(c)&&c.level>=3)"INT" else if(half(c.name)&&c.level<2&&edition=="2014")"" else ability(c.name)
 private fun effective(c:ClassChoice,edition:String,solo:Boolean)=when{
  c.name=="Warlock"->0
  half(c.name)->if(solo||edition=="2024")(c.level+1)/2 else c.level/2
  third(c)->if(solo)(c.level+2)/3 else c.level/3
  else->c.level
 }
 fun pools(classes:List<ClassChoice>,edition:String):List<SlotPool>{
  val regular=classes.filter{it.name!="Warlock"&&casting(it,edition).isNotEmpty()}
  val level=regular.sumOf{effective(it,edition,regular.size==1)}.coerceIn(0,20)
  val result=if(level==0)mutableListOf() else full[level-1].mapIndexed{i,n->SlotPool(i+1,n.digitToInt())}.toMutableList()
  classes.firstOrNull{it.name=="Warlock"}?.let{c->result.add(SlotPool(minOf(5,(c.level+1)/2),when(c.level){1->1;in 2..10->2;in 11..16->3;else->4},true))}
  return result
 }
 fun maxSpell(c:ClassChoice,edition:String)=pools(listOf(c),edition).maxOfOrNull{it.level}?:0
 fun attack(score:Int,level:Int)=CharacterMath.modifier(score)+CharacterMath.proficiency(level)
 fun dc(score:Int,level:Int)=8+attack(score,level)
 val weapons=listOf("Dagger","Quarterstaff","Mace","Longsword","Rapier","Shortbow","Greataxe")
 fun weapon(name:String):JSONObject {
  val (weight,dice)=when(name){"Dagger"->1 to "1d4";"Quarterstaff"->4 to "1d6";"Mace"->4 to "1d6";"Longsword"->3 to "1d8";"Rapier"->2 to "1d8";"Shortbow"->2 to "1d6";else->7 to "1d12"}
  return item(name,weight,"weapon").put("nativeDamageDice",dice).put("nativeAttackAbility",if(name in listOf("Rapier","Shortbow"))"DEX" else "STR").put("nativeAttackProficient",false)
 }
 fun item(name:String,weight:Int,category:String="gear")=JSONObject().put("name",name).put("quantity",1).put("weight",weight).put("category",category).put("locationId","").put("equipped",false)
 fun suggestedWeapon(clazz:String)=when(clazz){"Barbarian"->"Greataxe";"Fighter","Paladin"->"Longsword";"Rogue","Bard"->"Rapier";"Ranger"->"Shortbow";"Cleric"->"Mace";else->"Quarterstaff"}
 fun apply(row:CharacterRecord,classes:List<ClassChoice>,edition:String,weapon:String,armor:String,gold:Int,gear:String,spells:List<JSONObject>,shield:Boolean=false):CharacterRecord{
  require(weapon in weapons||weapon.isEmpty());require(armor in listOf("","Leather armor","Scale mail","Chain mail","Shield"));require(gold in 0..999999)
  val root=JSONObject(row.payload);val inv=root.getJSONObject("inventory")
  val items=JSONArray()
  if(weapon.isNotEmpty())items.put(weapon(weapon).put("equipped",true))
  if(armor.isNotEmpty())items.put(item(armor,if(armor=="Shield")6 else LoadoutRules.armorWeight(armor),if(armor=="Shield")"shield" else "armor").put("equipmentAcBonus",if(armor=="Shield")2 else 0).put("nativeArmor",armor!="Shield").put("equipped",true))
  if(shield&&armor!="Shield")items.put(item("Shield",6,"shield").put("equipmentAcBonus",2).put("equipped",true))
  inv.put("nativeAutoAc",true)
  gear.lines().map{it.trim()}.filter{it.isNotEmpty()}.forEach{items.put(item(it,0))}
  inv.put("items",items).put("currency",JSONObject().put("gp",gold))
  inv.put("spellSlots",JSONArray(pools(classes,edition).map{JSONObject().put("level",it.level).put("max",it.max).put("used",0).put("regainOnShortRest",it.pact)}))
  val seen=mutableSetOf<String>()
  spells.forEach{s->val c=classes.firstOrNull{it.name==s.optString("nativeSourceClass")}?:error("Unknown spell class");require(casting(c,edition).isNotEmpty()&&s.optInt("level",-1) in 0..maxSpell(c,edition)&&s.optString("name").isNotBlank());require(seen.add(c.name+":"+s.optString("name").trim().lowercase()));s.put("nativeCastingAbility",casting(c,edition))}
  inv.put("spells",JSONArray(spells))
  classes.map{casting(it,edition)}.firstOrNull{it.isNotEmpty()}?.let{inv.put("nativeCastingAbility",it)}
  return row.copy(payload=root.toString())
 }
}
