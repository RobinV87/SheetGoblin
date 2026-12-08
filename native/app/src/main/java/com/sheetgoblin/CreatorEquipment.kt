package com.sheetgoblin

import org.json.JSONArray
import org.json.JSONObject

/** New characters only; uses the same inventory shape as the manual creator. */
internal object CreatorEquipment {
 data class Weapon(val weight:Int,val dice:String,val dex:Boolean=false)
 private val weaponStats=mapOf(
  "Club" to Weapon(2,"1d4"),"Dagger" to Weapon(1,"1d4",true),"Greatclub" to Weapon(10,"1d8"),
  "Handaxe" to Weapon(2,"1d6"),"Javelin" to Weapon(2,"1d6"),"Light Hammer" to Weapon(2,"1d4"),
  "Mace" to Weapon(4,"1d6"),"Quarterstaff" to Weapon(4,"1d6"),"Sickle" to Weapon(2,"1d4"),"Spear" to Weapon(3,"1d6"),
  "Light Crossbow" to Weapon(5,"1d8",true),"Dart" to Weapon(0,"1d4",true),"Shortbow" to Weapon(2,"1d6",true),"Sling" to Weapon(0,"1d4",true),
  "Battleaxe" to Weapon(4,"1d8"),"Flail" to Weapon(2,"1d8"),"Glaive" to Weapon(6,"1d10"),"Greataxe" to Weapon(7,"1d12"),"Greatsword" to Weapon(6,"2d6"),
  "Halberd" to Weapon(6,"1d10"),"Lance" to Weapon(6,"1d12"),"Longsword" to Weapon(3,"1d8"),"Maul" to Weapon(10,"2d6"),"Morningstar" to Weapon(4,"1d8"),
  "Pike" to Weapon(18,"1d10"),"Rapier" to Weapon(2,"1d8",true),"Scimitar" to Weapon(3,"1d6",true),"Shortsword" to Weapon(2,"1d6",true),"Trident" to Weapon(4,"1d6"),
  "War Pick" to Weapon(2,"1d8"),"Warhammer" to Weapon(2,"1d8"),"Whip" to Weapon(3,"1d4",true),
  "Hand Crossbow" to Weapon(3,"1d6",true),"Heavy Crossbow" to Weapon(18,"1d10",true),"Longbow" to Weapon(2,"1d8",true)
 )
 private val armorNames=setOf("Leather Armor","Studded Leather Armor","Chain Shirt","Scale Mail","Chain Mail")
 private val finesse=setOf("Dagger","Dart","Rapier","Scimitar","Shortsword","Whip")
 private val simple=setOf("Club","Dagger","Greatclub","Handaxe","Javelin","Light Hammer","Mace","Quarterstaff","Sickle","Spear","Light Crossbow","Dart","Shortbow","Sling")
 private fun trained(name:String,clazz:String,edition:String)=name in simple||clazz in setOf("Barbarian","Fighter","Paladin","Ranger")||
  (clazz in listOf("Bard","Rogue")&&edition=="2014"&&name in setOf("Hand Crossbow","Longsword","Rapier","Shortsword"))||
  (clazz=="Rogue"&&edition=="2024"&&name in setOf("Rapier","Scimitar","Shortsword","Whip","Hand Crossbow"))||
  (clazz=="Monk"&&edition=="2014"&&name=="Shortsword")
 private fun weight(name:String,edition:String)=when(name){
  "Leather Armor"->10;"Studded Leather Armor"->13;"Chain Shirt"->20;"Scale Mail"->45;"Chain Mail"->55;"Shield"->6
  "Diplomat's Pack"->39;"Entertainer's Pack"->38;"Dungeoneer's Pack"->55;"Explorer's Pack"->59
  "Burglar's Pack"->42;"Scholar's Pack"->22;"Priest's Pack"->24
  else->0
 }
 fun apply(row:CharacterRecord,choices:List<CreatorGearChoice>,clazz:String,edition:String,dex:Int,str:Int):CharacterRecord {
  val root=JSONObject(row.payload);val inv=root.getJSONObject("inventory")
  val items=inv.optJSONArray("items")?:JSONArray().also{inv.put("items",it)}
  val add=choices.flatMap{it.items}.groupBy{it.name}.map{(name,lines)->CreatorGearItem(name,lines.sumOf{it.quantity})}
  var armorEquipped=SheetOverviewRules.objects(items).any{it.optBoolean("nativeArmor")&&it.optBoolean("equipped")}
  var shieldEquipped=SheetOverviewRules.objects(items).any{it.optString("category")=="shield"&&it.optBoolean("equipped")}
  for(line in add){
   val name=line.name
   val spec=weaponStats[name]
   val isArmor=name in armorNames
   val isShield=name=="Shield"
   val equip=when{
    isArmor&&!armorEquipped->{armorEquipped=true;true}
    isShield&&!shieldEquipped->{shieldEquipped=true;true}
    spec!=null->true
    else->false
   }
   val category=when{isArmor->"armor";isShield->"shield";spec!=null->"weapon";else->"gear"}
   val item=StartingRules.item(name,spec?.weight?:weight(name,edition),category).put("quantity",line.quantity).put("equipped",equip)
   if(isArmor)item.put("nativeArmor",true)
   if(isShield)item.put("equipmentAcBonus",2)
   if(spec!=null)item.put("nativeDamageDice",spec.dice)
    .put("nativeAttackAbility",if(spec.dex&&(name !in finesse||dex>=str))"DEX" else "STR")
    .put("nativeAttackProficient",trained(name,clazz,edition))
   items.put(item)
  }
  val currency=inv.optJSONObject("currency")?:JSONObject().also{inv.put("currency",it)}
  currency.put("gp",currency.optInt("gp")+choices.sumOf{it.gp})
  return row.copy(payload=root.toString())
 }
 fun previewAc(choices:List<CreatorGearChoice>,dex:Int):Int{
  val names=choices.flatMap{it.items}.map{it.name}
  return LoadoutRules.armorBase(names.firstOrNull{it in armorNames}.orEmpty(),dex)+if("Shield" in names)2 else 0
 }
}
