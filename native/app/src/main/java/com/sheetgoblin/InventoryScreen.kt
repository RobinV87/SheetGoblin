package com.sheetgoblin
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import org.json.JSONArray
import java.util.UUID
import kotlin.random.Random

internal object InventoryMath {
 fun capacity(str:Int,size:String)=str*15.0*when(size.lowercase()){"tiny"->0.5;"large"->2.0;"huge"->4.0;"gargantuan"->8.0;else->1.0}
 fun coinWeight(count:Long)=count/50.0
}
private val denominations=listOf("cp","sp","ep","gp","pp")
private fun objects(a:JSONArray?)=(0 until (a?.length()?:0)).mapNotNull{a?.optJSONObject(it)}
private fun coins(i:JSONObject,id:String)=if(id.isEmpty())i.optJSONObject("currency") else i.optJSONObject("storedCurrency")?.optJSONObject(id)
private fun coinWeight(i:JSONObject,id:String)=InventoryMath.coinWeight(denominations.sumOf{coins(i,id)?.optLong(it,0)?:0L})
private fun weight(item:JSONObject)=item.optDouble("weight",0.0).let{if(it.isFinite()&&it>=0)it else 0.0}*item.optInt("quantity",1)
private fun locationWeight(i:JSONObject,id:String)=objects(i.optJSONArray("items")).filter{it.optString("locationId")==id}.sumOf{weight(it)}+coinWeight(i,id)
internal fun equipmentBonus(i:JSONObject)=objects(i.optJSONArray("items")).filter{it.optBoolean("equipped")&&it.optString("locationId").isEmpty()}.sumOf{it.optInt("equipmentAcBonus",0)}

@Composable internal fun InventoryScreen(record:CharacterRecord,busy:Boolean,onChange:(CharacterRecord)->Unit,onBack:()->Unit){
 val root=remember(record.payload){JSONObject(record.payload)}
 val c=root.getJSONObject("character");val p=c.optJSONObject("sheet")?:c
 val i=root.getJSONObject("inventory")
 val items=objects(i.optJSONArray("items"));val locations=objects(i.optJSONArray("storage"))
 var name by remember{mutableStateOf("")};var qty by remember{mutableStateOf("1")};var lbs by remember{mutableStateOf("")}
 var desc by remember{mutableStateOf("")};var category by remember{mutableStateOf("gear")}
 var destination by remember{mutableStateOf("")};var storageName by remember{mutableStateOf("")};var cap by remember{mutableStateOf("")}
 var coin by remember{mutableStateOf("gp")};var count by remember{mutableStateOf("0")}
 var error by remember{mutableStateOf("")};var editing by remember{mutableStateOf<Int?>(null)}
 var remove by remember{mutableStateOf<Int?>(null)}
 var query by remember{mutableStateOf("")}
 var bonus by remember{mutableStateOf("0")};var dice by remember{mutableStateOf("")};var ability by remember{mutableStateOf("STR")};var trained by remember{mutableStateOf(false)}
 var result by remember{mutableStateOf("")}
 val rollD20=rememberD20Roller(record.id,c,busy)
 fun mutate(action:(JSONObject)->Unit){try{val copy=JSONObject(record.payload);action(copy.getJSONObject("inventory"));onChange(record.copy(payload=copy.toString()));error=""}catch(e:Exception){error=e.message?:"Inventory change failed"}}
 fun array(inv:JSONObject,key:String)=inv.optJSONArray(key)?:JSONArray().also{inv.put(key,it)}
 fun locationLabel(id:String)=locations.firstOrNull{it.optString("id")==id}?.optString("name")?:"On your person"
 fun validate(inv:JSONObject,id:String,extra:Double){if(id.isEmpty())return;val loc=objects(inv.optJSONArray("storage")).firstOrNull{it.optString("id")==id}?:error("Storage not found");val limit=loc.optDouble("capacity",Double.NaN);require(!limit.isFinite()||locationWeight(inv,id)+extra<=limit+1e-8){"Storage capacity exceeded"}}
 fun reset(){editing=null;name="";qty="1";lbs="";desc="";category="gear";bonus="0";dice="";ability="STR";trained=false}
 val carried=locationWeight(i,"")+items.filter{it.optString("locationId").isEmpty()}.sumOf{item->val bag=locations.firstOrNull{it.optString("id")==item.optString("bagId")&&it.optString("kind")=="bag"};if(bag!=null&&!bag.optBoolean("fixedWeight"))locationWeight(i,bag.optString("id")) else 0.0}
 val capacity=InventoryMath.capacity(p.optJSONObject("stats")?.optInt("STR",10)?:10,p.optString("size","Medium"))
 Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
  OutlinedButton(onClick=onBack,enabled=!busy){Text("Combat dashboard")}
  Text("Inventory",style=MaterialTheme.typography.headlineMedium)
  Text(String.format(java.util.Locale.US,"Carried %.2f / %.2f lb",carried,capacity))
  if(carried>capacity)Text("Over carrying capacity",color=MaterialTheme.colorScheme.error)
  if(items.any{it.isNull("weight")||!it.optDouble("weight",Double.NaN).isFinite()})Text("Some item weights are unknown.")
  Text("Equipped AC adjustment: ${CharacterMath.signed(equipmentBonus(i))}")
  if(error.isNotEmpty())Text(error,color=MaterialTheme.colorScheme.error)
  OutlinedTextField(query,{query=it},label={Text("Search inventory")})
  val groups=listOf("")+locations.map{it.optString("id")}
  groups.forEach{id->
   Text(locationLabel(id),style=MaterialTheme.typography.titleLarge)
   Text(String.format(java.util.Locale.US,"%.2f lb",locationWeight(i,id)))
   items.forEachIndexed{index,item->if(item.optString("locationId")==id&&item.optString("name").contains(query,true)){
    Card(Modifier.fillMaxWidth()){Column(Modifier.padding(10.dp)){
     Text("${item.optString("name")} × ${item.optInt("quantity",1)}")
     Text("${item.optString("category")} · ${if(item.optBoolean("equipped"))"Equipped" else "Stored"}")
     if(item.optString("description").isNotBlank())Text(item.optString("description"))
     Row{TextButton(enabled=!busy,onClick={editing=index;name=item.optString("name");qty=item.optInt("quantity",1).toString();lbs=if(item.isNull("weight"))"" else item.optString("weight");desc=item.optString("description");category=item.optString("category","gear");destination=id;bonus=item.optInt("equipmentAcBonus").toString();dice=item.optString("nativeDamageDice");ability=item.optString("nativeAttackAbility","STR");trained=item.optBoolean("nativeAttackProficient")}){Text("Edit / move")}
      if(id.isEmpty())TextButton(enabled=!busy,onClick={mutate{inv->val obj=array(inv,"items").getJSONObject(index);obj.put("equipped",!obj.optBoolean("equipped"))}}){Text(if(item.optBoolean("equipped"))"Unequip" else "Equip")}
      TextButton(enabled=!busy,onClick={remove=index}){Text("Remove")}
     }
     if(id.isEmpty()&&item.optBoolean("equipped")&&item.optString("category")=="weapon"){
      TextButton(enabled=!busy,onClick={
       val key=item.optString("nativeAttackAbility","STR")
       val mod=CharacterMath.modifier(p.optJSONObject("stats")?.optInt(key,10)?:10)
       val pb=if(item.optBoolean("nativeAttackProficient"))CharacterMath.proficiency(p.optInt("level",1).coerceIn(1,20)) else 0
       rollD20("Normal"){rolled->
        result="Attack: ${rolled.kept+mod+pb} (d20 ${rolled.detail})"
        val m=Regex("([1-9][0-9]?)d(4|6|8|10|12|20)").matchEntire(item.optString("nativeDamageDice"))
        if(m!=null){
         val damage=(1..m.groupValues[1].toInt()).sumOf{Random.nextInt(1,m.groupValues[2].toInt()+1)}
         result+=" · Damage ${(damage+mod).coerceAtLeast(0)}"
        }
       }
      }){Text("Roll attack & damage")}
     }
    }}
   }}
  }
  if(result.isNotEmpty())Text(result)
  Text(if(editing==null)"Add item" else "Edit item",style=MaterialTheme.typography.titleLarge)
  OutlinedTextField(name,{name=it},label={Text("Item name")})
  OutlinedTextField(qty,{qty=it},label={Text("Quantity")})
  OutlinedTextField(lbs,{lbs=it},label={Text("Weight per item (lb, optional)")})
  OutlinedTextField(desc,{desc=it},label={Text("Description")})
  Choice("Category",category,listOf("gear","weapon","armor","shield","accessory","consumable","other").map{it to it}){category=it}
  Choice("Location",destination,groups.map{it to locationLabel(it)}){destination=it}
  OutlinedTextField(bonus,{bonus=it},label={Text("Equipped AC bonus")})
  if(category=="weapon"){OutlinedTextField(dice,{dice=it},label={Text("Damage dice e.g. 1d8")});Choice("Attack ability",ability,listOf("STR" to "STR","DEX" to "DEX")){ability=it};Row{Checkbox(trained,{trained=it});Text("Proficient",Modifier.padding(top=12.dp))}}
  val q=qty.toIntOrNull();val w=lbs.toDoubleOrNull();val b=bonus.toIntOrNull()
  Button(enabled=!busy&&name.isNotBlank()&&q!=null&&q in 1..999999&&(lbs.isBlank()||w!=null&&w.isFinite()&&w in 0.0..999999.0)&&b!=null&&b in -20..20&&(dice.isBlank()||Regex("[1-9][0-9]?d(4|6|8|10|12|20)").matches(dice)),onClick={
   mutate{inv->val a=array(inv,"items");val index=editing;val obj=if(index==null)JSONObject() else a.getJSONObject(index);val oldId=obj.optString("locationId");val oldWeight=if(index!=null&&oldId==destination)weight(obj) else 0.0
    require(obj.optString("bagId").isEmpty()||locations.none{it.optString("id")==destination&&it.optString("kind")=="bag"}){"Bags cannot be nested"}
    validate(inv,destination,(w?:0.0)*q!!-oldWeight)
    obj.put("name",name.trim()).put("quantity",q).put("weight",w?:JSONObject.NULL).put("description",desc).put("category",category).put("locationId",destination).put("equipmentAcBonus",b).put("nativeDamageDice",dice).put("nativeAttackAbility",ability).put("nativeAttackProficient",trained)
    if(destination.isNotEmpty()||oldId!=destination)obj.put("equipped",false).put("placement","")
    if(index==null)a.put(obj)
   };if(error.isEmpty())reset()
  }){Text("Save item")}
  if(editing!=null)TextButton(onClick={reset()}){Text("Cancel edit")}
  SectionTitle("Storage")
  OutlinedTextField(storageName,{storageName=it},label={Text("Storage name")})
  OutlinedTextField(cap,{cap=it},label={Text("Capacity lb (optional)")})
  val limit=cap.toDoubleOrNull()
  Button(enabled=!busy&&storageName.isNotBlank()&&(cap.isBlank()||limit!=null&&limit.isFinite()&&limit>=0),onClick={mutate{inv->array(inv,"storage").put(JSONObject().put("id",UUID.randomUUID().toString()).put("kind","storage").put("name",storageName.trim()).put("capacity",limit?:JSONObject.NULL))};storageName="";cap=""}){Text("Add external storage")}
  if(editing!=null)OutlinedButton(enabled=!busy,onClick={mutate{inv->val item=array(inv,"items").getJSONObject(editing!!);require(item.optString("bagId").isEmpty()&&item.optInt("quantity",1)==1&&locations.none{it.optString("id")==item.optString("locationId")&&it.optString("kind")=="bag"}){"Choose a single item outside a bag"};val id=UUID.randomUUID().toString();item.put("bagId",id);array(inv,"storage").put(JSONObject().put("id",id).put("kind","bag").put("name",item.optString("name")).put("capacity",limit?:JSONObject.NULL).put("fixedWeight",false))}}){Text("Register edited item as bag")}
  SectionTitle("Currency")
  Choice("Coin location",destination,groups.map{it to locationLabel(it)}){destination=it}
  Text(denominations.joinToString(" · "){k->"${coins(i,destination)?.optLong(k,0)?:0} $k"})
  Choice("Denomination",coin,denominations.map{it to it.uppercase()}){coin=it}
  OutlinedTextField(count,{count=it},label={Text("New balance")})
  val balance=count.toLongOrNull()
  Button(enabled=!busy&&balance!=null&&balance in 0..999999,onClick={mutate{inv->val old=coins(inv,destination)?.optLong(coin,0)?:0;validate(inv,destination,InventoryMath.coinWeight(balance!!-old));val obj=coins(inv,destination)?:JSONObject();obj.put(coin,balance);if(destination.isEmpty())inv.put("currency",obj) else {val stored=inv.optJSONObject("storedCurrency")?:JSONObject();stored.put(destination,obj);inv.put("storedCurrency",stored)}}}){Text("Set balance")}
  if(remove!=null)AlertDialog(onDismissRequest={remove=null},title={Text("Remove item?")},text={Text("This removes the entire stack.")},confirmButton={TextButton(onClick={mutate{inv->val a=array(inv,"items");val item=a.getJSONObject(remove!!);require(item.optString("bagId").isEmpty()){"Registered bags cannot be removed yet"};a.remove(remove!!)};remove=null;reset()}){Text("Remove")}},dismissButton={TextButton(onClick={remove=null}){Text("Cancel")}})
 }
}
@Composable private fun Choice(label:String,value:String,options:List<Pair<String,String>>,onChange:(String)->Unit){
 var open by remember{mutableStateOf(false)}
 Box{OutlinedButton(onClick={open=true}){Text("$label: ${options.firstOrNull{it.first==value}?.second?:value}")};DropdownMenu(expanded=open,onDismissRequest={open=false}){options.forEach{(key,title)->DropdownMenuItem(text={Text(title)},onClick={onChange(key);open=false})}}}
}
