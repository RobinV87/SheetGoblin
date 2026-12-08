package com.sheetgoblin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import org.json.JSONArray
import kotlin.random.Random

internal data class Health(val current:Int,val max:Int,val temp:Int) {
 fun damage(n:Int):Health { require(n>=0); return copy(current=(current-(n-temp).coerceAtLeast(0)).coerceAtLeast(0),temp=(temp-n).coerceAtLeast(0)) }
 fun heal(n:Int):Health { require(n>=0); return copy(current=(current.toLong()+n).coerceAtMost(max.toLong()).toInt()) }
}
@Composable internal fun CombatDashboard(record:CharacterRecord,busy:Boolean,onChange:(CharacterRecord)->Unit,onEdit:()->Unit,onBack:()->Unit,onInventory:()->Unit,onSpellbook:()->Unit,onJournal:()->Unit) {
 val root=remember(record.payload){JSONObject(record.payload)}
 val character=root.getJSONObject("character")
 val profile=character.optJSONObject("sheet")?:character
 val inv=root.getJSONObject("inventory")
 val hp=inv.optJSONObject("hp")?:JSONObject()
 val max=hp.optInt("max",profile.optInt("hp",0)).coerceAtLeast(0)
 val health=Health(hp.optInt("current",max).coerceIn(0,max),max,hp.optInt("temp",0).coerceAtLeast(0))
 var amount by remember(record.id){mutableStateOf("1")}
 var damageType by remember(record.id){mutableStateOf("Untyped")}
 var damageMenu by remember{mutableStateOf(false)}
 var allyInitiative by remember(record.id){mutableStateOf("")}
 var allyEligible by remember(record.id){mutableStateOf(false)}
 var condition by remember(record.id){mutableStateOf("")}
 var ac by remember(record.id){mutableStateOf(inv.optJSONObject("armorClass")?.optInt("value",profile.optInt("ac",10))?.toString()?:profile.optInt("ac",10).toString())}
 var speed by remember(record.id){mutableStateOf(profile.optString("speed","30"))}
 var mode by remember(record.id){mutableStateOf("Normal")}
 var roll by remember(record.id){mutableStateOf("")}
 var rest by remember(record.id){mutableStateOf("")}
 val stats=profile.optJSONObject("stats")
 val level=profile.optInt("level",1).coerceIn(1,20)
 val pb=CharacterMath.proficiency(level)
 fun mod(k:String)=CharacterMath.modifier(stats?.optInt(k,10)?:10)
 fun change(action:(JSONObject,JSONObject)->Unit){
  val copy=JSONObject(record.payload)
  action(copy.getJSONObject("character"),copy.getJSONObject("inventory"))
  onChange(record.copy(payload=copy.toString()))
 }
 fun setHealth(h:Health){change{_,i->val obj=i.optJSONObject("hp")?:JSONObject();obj.put("current",h.current).put("max",h.max).put("temp",h.temp);i.put("hp",obj)}}
 val rollD20=rememberD20Roller(record.id,character,busy)
 fun check(label:String,bonus:Int){
  rollD20(mode){rolled->
   val total=rolled.kept+bonus
   val result="$label: $total (d20: ${rolled.detail}, modifier ${CharacterMath.signed(bonus)})"
   roll=result
   change{_,i->if(label=="Initiative")i.put("nativeInitiative",total).put("nativeAlertSwapPending",true) else i.remove("nativeAlertSwapPending");val old=i.optJSONArray("rollLog")?:JSONArray();val log=JSONArray().put(JSONObject().put("id",java.util.UUID.randomUUID().toString()).put("text",result).put("at",System.currentTimeMillis()));for(j in 0 until minOf(old.length(),99))log.put(old.get(j));i.put("rollLog",log)}
  }
 }
 val n=amount.toIntOrNull()?.takeIf{it in 0..9999}
 val endurance=SheetOverviewRules.objects(inv.optJSONArray("combatResources")).firstOrNull{it.optString("id")=="origin:Relentless Endurance"&&it.optInt("remaining")>0}
 val death=inv.optJSONObject("deathSaves")?:JSONObject()
 val conditions=inv.optJSONArray("conditions")?:JSONArray()
 val saves=profile.optJSONArray("saveProficiencies")?:JSONArray()
 val skills=profile.optJSONArray("skillProficiencies")?:JSONArray()
 fun contains(a:JSONArray,s:String)=(0 until a.length()).any{a.optString(it).equals(s,true)}
 Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
  val combatStats=listOf(
   "AC" to LoadoutRules.effectiveAc(inv,mod("DEX"),inv.optJSONObject("armorClass")?.optInt("value",profile.optInt("ac",10))?:profile.optInt("ac",10)).toString(),
   "Initiative" to CharacterMath.signed(mod("DEX")+if(character.optJSONObject("nativeOrigin")?.optString("feat")=="Alert")pb else 0),
   "Speed" to (OriginTimed.speed(profile.optInt("speed",30),inv).toString()+" ft"),
   "PB" to CharacterMath.signed(pb)
  )
  BoxWithConstraints(Modifier.fillMaxWidth()){
   val columns=if(maxWidth>=336.dp&&LocalDensity.current.fontScale<=1.2f)4 else 2
   Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
    combatStats.chunked(columns).forEach{group->
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
      group.forEach{(label,value)->StatTile(label,value,Modifier.weight(1f))}
     }
    }
   }
  }

  FieldPanel(Modifier.fillMaxWidth(),accent=Amethyst){
   Text("Hit points",style=MaterialTheme.typography.titleMedium,color=Amethyst)
   Text("${health.current} / ${health.max}",style=MaterialTheme.typography.headlineLarge)
   LinearProgressIndicator(progress={if(max>0)health.current.toFloat()/max else 0f},modifier=Modifier.fillMaxWidth())
   Text("Temporary HP: ${health.temp}",color=MaterialTheme.colorScheme.onSurfaceVariant)
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
    OutlinedTextField(amount,{amount=it},label={Text("Amount")},singleLine=true,modifier=Modifier.weight(1f),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
    Box(Modifier.weight(1.4f)){
     OutlinedButton(onClick={damageMenu=true},modifier=Modifier.fillMaxWidth(),shape=CutCorners){Text("Type: $damageType")}
     DropdownMenu(expanded=damageMenu,onDismissRequest={damageMenu=false}){OriginCombat.damageTypes.forEach{t->DropdownMenuItem(text={Text(t)},onClick={damageType=t;damageMenu=false})}}
    }
   }
   if(n!=null&&OriginCombat.damage(n,damageType,character)!=n)Text("After resistance: "+OriginCombat.damage(n,damageType,character))
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
    Button(enabled=!busy&&n!=null,onClick={setHealth(health.damage(OriginCombat.damage(n!!,damageType,character)))},modifier=Modifier.weight(1f),shape=CutCorners){Text("Damage")}
    Button(enabled=!busy&&n!=null,onClick={setHealth(health.heal(n!!))},modifier=Modifier.weight(1f),shape=CutCorners){Text("Heal")}
   }
   if(n!=null&&n>0&&OriginCombat.canUseStoneEndurance(character,inv)){
    OutlinedButton(enabled=!busy,onClick={
     change{c,i->
      val result=OriginCombat.applyStoneEndurance(n,damageType,c,i){Random.nextInt(1,13)}
      if(result!=null){
       val adjusted=health.damage(result.damage)
       val h=i.optJSONObject("hp")?:JSONObject()
       i.put("hp",h.put("current",adjusted.current).put("max",adjusted.max).put("temp",adjusted.temp))
       roll="Stone’s Endurance: d12 ${result.rolled}; reduced by ${result.prevented}; ${result.damage} damage applied"
      }
     }
    }){Text("Use Stone’s Endurance reaction")}
   }
   if(health.current==0&&max>0&&endurance!=null)OutlinedButton(enabled=!busy,onClick={change{_,i->val r=SheetOverviewRules.objects(i.optJSONArray("combatResources")).first{it.optString("id")=="origin:Relentless Endurance"};r.put("remaining",r.optInt("remaining")-1);i.getJSONObject("hp").put("current",1)}}){Text("Relentless Endurance (if not killed outright)")}
   OutlinedButton(enabled=!busy&&n!=null,onClick={setHealth(health.copy(temp=n!!))}){Text("Set temporary HP")}
  }
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
   OutlinedButton(enabled=!busy,onClick={rest="short"},modifier=Modifier.weight(1f),shape=CutCorners){Text("Short rest")}
   OutlinedButton(enabled=!busy,onClick={rest="long"},modifier=Modifier.weight(1f),shape=CutCorners){Text("Long rest")}
  }
  SheetOverview(record,busy,onChange,onEdit,onSpellbook,onInventory)
  var showCombatSettings by remember(record.id){mutableStateOf(false)}
  OutlinedButton(onClick={showCombatSettings=!showCombatSettings}){Text(if(showCombatSettings)"Hide combat settings" else "Combat settings")}
  if(showCombatSettings){
  Text("Effective AC: ${LoadoutRules.effectiveAc(inv,mod("DEX"),ac.toIntOrNull()?:10)} (equipped armor and bonuses)")
  SectionTitle("Combat stats")
  OutlinedTextField(ac,{ac=it},label={Text("Base armor class")})
  OutlinedTextField(speed,{speed=it},label={Text("Speed (ft)")})
  OutlinedButton(enabled=!busy&&ac.toIntOrNull()?.let{it in 0..99}==true&&speed.toIntOrNull()?.let{it in 0..999}==true,onClick={change{c,i->val p=c.optJSONObject("sheet")?:c;p.put("speed",speed.toInt());val armor=i.optJSONObject("armorClass")?:JSONObject();armor.put("value",ac.toInt());i.put("armorClass",armor);i.put("nativeAutoAc",false)}}){Text("Save combat stats")}
  Text("Initiative ${CharacterMath.signed(mod("DEX")+if(character.optJSONObject("nativeOrigin")?.optString("feat")=="Alert")pb else 0)}")
  }
  SectionTitle("Death saves")
  for(k in listOf("successes","failures")){
   Row{Text("$k: ${death.optInt(k)} / 3",Modifier.weight(1f));TextButton(enabled=!busy,onClick={change{_,i->val d=i.optJSONObject("deathSaves")?:JSONObject();d.put(k,(d.optInt(k)+1).coerceAtMost(3));i.put("deathSaves",d)}}){Text("+")}}
  }
  OutlinedButton(enabled=!busy,onClick={change{_,i->val d=i.optJSONObject("deathSaves")?:JSONObject();d.put("successes",0).put("failures",0);i.put("deathSaves",d)}}){Text("Reset death saves")}
  SectionTitle("Conditions")
  for(j in 0 until conditions.length()){Row{Text(conditions.optString(j),Modifier.weight(1f));TextButton(enabled=!busy,onClick={change{_,i->i.optJSONArray("conditions")?.remove(j)}}){Text("Remove")}}}
  if(OriginTimed.active(inv,"origin:Draconic Flight"))Text("Flying speed: "+OriginTimed.speed(profile.optInt("speed",30),inv)+" ft")
  if(OriginTimed.active(inv,"origin:Large Form"))Text("Size: Large")
  if(OriginTimed.active(inv,"origin:Stonecunning"))Text("Tremorsense 60 ft while touching stone")
  OutlinedTextField(condition,{condition=it},label={Text("Condition")})
  Button(enabled=!busy&&condition.isNotBlank()&&condition.length<=80&&!(condition.trim().equals("Magical sleep",true)&&OriginCombat.immuneToMagicalSleep(character)),onClick={change{_,i->val a=i.optJSONArray("conditions")?:JSONArray();a.put(condition.trim());i.put("conditions",a);if(condition.trim().equals("Incapacitated",true))OriginTimed.end(i,"origin:Draconic Flight")};condition=""}){Text("Add condition")}
  OutlinedButton(enabled=!busy,onClick={check("Initiative",mod("DEX")+if(character.optJSONObject("nativeOrigin")?.optString("feat")=="Alert")pb else 0)}){Text("Roll initiative")}
  if(inv.has("nativeInitiative"))Text("Current initiative: "+inv.optInt("nativeInitiative"))
  if(character.optJSONObject("nativeOrigin")?.optString("feat")=="Alert"&&inv.optBoolean("nativeAlertSwapPending")){OutlinedTextField(allyInitiative,{allyInitiative=it},label={Text("Ally initiative")});FilterChip(selected=allyEligible,onClick={allyEligible=!allyEligible},label={Text("Willing ally, same combat, neither incapacitated")});Button(enabled=!busy&&allyEligible&&allyInitiative.toIntOrNull()!=null&&!contains(conditions,"Incapacitated"),onClick={change{_,i->val old=i.optInt("nativeInitiative");i.put("nativeInitiative",allyInitiative.toInt()).remove("nativeAlertSwapPending");roll="Initiative swapped; ally takes $old"};allyEligible=false}){Text("Swap initiative")}}
  if(roll.isNotEmpty())Text(roll)
  if(rest.isNotEmpty())AlertDialog(onDismissRequest={rest=""},title={Text("Confirm $rest rest")},text={Text(if(rest=="long")"Restore HP and eligible resources. Clear temporary HP." else "Recharge short-rest resources. Apply hit-die healing manually.")},confirmButton={TextButton(onClick={
   val long=rest=="long";change{c,i->
    if(long&&c.optJSONObject("nativeOrigin")?.let{it.optString("name")=="Human"&&it.optString("edition")=="2024"}==true)c.put("nativeHeroicInspiration",true)
    if(long){val h=i.optJSONObject("hp")?:JSONObject();h.put("current",max).put("max",max).put("temp",0);i.put("hp",h);val d=i.optJSONObject("deathSaves")?:JSONObject();d.put("successes",0).put("failures",0);i.put("deathSaves",d)}
    val resources=i.optJSONArray("combatResources")?:JSONArray()
    for(j in 0 until resources.length()){val r=resources.optJSONObject(j)?:continue;val recharge=r.optString("recharge");if(!r.isNull("max")&&(recharge=="short"||(long&&recharge=="long"))){r.put("remaining",r.optInt("max")).put("canUndo",false)}}
    val slots=i.optJSONArray("spellSlots")?:JSONArray()
    for(j in 0 until slots.length()){val slot=slots.optJSONObject(j)?:continue;if(long||slot.optBoolean("regainOnShortRest"))slot.put("used",0)}
    i.remove("undoSpend")
   };rest=""
  }){Text("Confirm")}},dismissButton={TextButton(onClick={rest=""}){Text("Cancel")}})
  SectionTitle("Recent rolls")
  val log=inv.optJSONArray("rollLog")?:JSONArray()
  for(j in 0 until minOf(log.length(),10))Text(log.optJSONObject(j)?.optString("text")?:"")
 }
}
