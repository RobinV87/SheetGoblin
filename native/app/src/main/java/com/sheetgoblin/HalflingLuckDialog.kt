package com.sheetgoblin

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import org.json.JSONObject
import kotlin.random.Random

private data class LuckChoice(val roll:D20Roll,val finish:(D20Roll)->Unit)

@Composable internal fun rememberD20Roller(key:Any,character:JSONObject,busy:Boolean): (String,(D20Roll)->Unit)->Unit {
 var pending by remember(key){mutableStateOf<LuckChoice?>(null)}
 fun die()=Random.nextInt(1,21)
 pending?.let{choice->
  fun finish(reroll:Boolean){
   if(busy||pending!==choice)return
   pending=null
   choice.finish(if(reroll)choice.roll.rerollOne(character,::die) else choice.roll)
  }
  AlertDialog(onDismissRequest={finish(false)},title={Text("Halfling Luck")},
   text={Text("You rolled ${choice.roll.dice.joinToString()}. Reroll one natural 1 or keep the original roll. If you reroll, you must use the new die.")},
   confirmButton={TextButton(enabled=!busy,onClick={finish(true)}){Text("Reroll the 1")}},
   dismissButton={TextButton(enabled=!busy,onClick={finish(false)}){Text("Keep roll")}})
 }
 return {mode,finish->
  if(!busy&&pending==null){
   val roll=D20Roll.start(mode,::die)
   if(roll.offersLuck(character))pending=LuckChoice(roll,finish) else finish(roll)
  }
 }
}
