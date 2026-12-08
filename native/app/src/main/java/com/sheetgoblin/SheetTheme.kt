package com.sheetgoblin

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject

internal val Ink = Color(0xFF151214)
internal val Parchment = Color(0xFFF9E6CD)
internal val Ember = Color(0xFFFF9C49)
internal val Amethyst = Color(0xFFD9ADE5)
internal val BrassLine = Color(0xFF9B7A65)

internal val CutCorners=GenericShape { size,_->
 val cut=minOf(size.width,size.height)*0.15f
 moveTo(cut,0f)
 lineTo(size.width-cut,0f)
 lineTo(size.width,cut)
 lineTo(size.width,size.height-cut)
 lineTo(size.width-cut,size.height)
 lineTo(cut,size.height)
 lineTo(0f,size.height-cut)
 lineTo(0f,cut)
 close()
}

private val palette=darkColorScheme(
 primary=Ember,onPrimary=Color(0xFF281305),primaryContainer=Color(0xFF542C1C),onPrimaryContainer=Parchment,
 secondary=Amethyst,onSecondary=Color(0xFF27132D),secondaryContainer=Color(0xFF3B293F),onSecondaryContainer=Color(0xFFF6D6FF),
 background=Ink,onBackground=Parchment,
 surface=Color(0xFF211B20),onSurface=Parchment,
 surfaceVariant=Color(0xFF2E2529),onSurfaceVariant=Color(0xFFE0C8B2),
 surfaceContainer=Color(0xFF211B20),surfaceContainerHigh=Color(0xFF30232C),
 outline=BrassLine,error=Color(0xFFFFB4AB)
)
private val baseType=Typography()
private val fieldType=Typography(
 headlineLarge=baseType.headlineLarge.copy(fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold),
 headlineMedium=baseType.headlineMedium.copy(fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold),
 headlineSmall=baseType.headlineSmall.copy(fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold),
 titleLarge=baseType.titleLarge.copy(fontFamily=FontFamily.Serif,fontWeight=FontWeight.SemiBold)
)

@Composable internal fun SheetTheme(content:@Composable ()->Unit){
 MaterialTheme(colorScheme=palette,typography=fieldType,shapes=Shapes(small=CutCorners,medium=CutCorners,large=CutCorners),content=content)
}

internal fun decodePortrait(encoded:String):Bitmap?=runCatching{
 if(encoded.isBlank()||encoded.length>350000)return@runCatching null
 val bytes=Base64.decode(encoded,Base64.DEFAULT)
 val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
 BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts)
 if(opts.outWidth !in 1..1024||opts.outHeight !in 1..1024)null else BitmapFactory.decodeByteArray(bytes,0,bytes.size)
}.getOrNull()

@Composable internal fun FieldPanel(
 modifier:Modifier=Modifier,
 accent:Color=BrassLine,
 content:@Composable ColumnScope.()->Unit
){
 Surface(modifier,shape=CutCorners,color=MaterialTheme.colorScheme.surface,border=BorderStroke(1.dp,accent.copy(alpha=.65f))){
  Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp),content=content)
 }
}

@Composable internal fun CharacterBanner(record:CharacterRecord,busy:Boolean,onVault:()->Unit){
 val c=remember(record.payload){JSONObject(record.payload).getJSONObject("character")}
 val p=c.optJSONObject("sheet")?:c
 val portrait=c.optString("nativePortrait")
 val bitmap=remember(portrait){decodePortrait(portrait)?.asImageBitmap()}
 val primaryClass=c.optJSONArray("nativeClasses")?.optJSONObject(0)
 val role=p.optString("class").ifBlank{primaryClass?.optString("name").orEmpty()}
 val subclass=primaryClass?.optString("subclass").orEmpty()
 val roleLine=buildString{
  append("Level ").append(p.optInt("level",1))
  if(role.isNotBlank())append(" · ").append(role)
  if(subclass.isNotBlank()&&!role.contains(subclass,true))append(" (").append(subclass).append(")")
 }
 Surface(Modifier.fillMaxWidth(),shape=CutCorners,border=BorderStroke(1.dp,Ember.copy(alpha=.65f))){
  Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF392626),Ink))).padding(horizontal=10.dp,vertical=8.dp),
   verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
   Box(Modifier.size(48.dp).clip(CutCorners).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){
    if(bitmap!=null)Image(bitmap,"Character portrait",Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
    else DieMark(Modifier.size(29.dp))
   }
   Column(Modifier.weight(1f)){
    Text(record.name,style=MaterialTheme.typography.titleLarge)
    Text(roleLine,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   }
   TextButton(enabled=!busy,onClick=onVault,contentPadding=PaddingValues(horizontal=6.dp)){Text("Vault")}
  }
 }
}

@Composable private fun DieMark(modifier:Modifier){
 Canvas(modifier){
  val w=size.width;val h=size.height
  val points=listOf(Offset(w*.5f,h*.05f),Offset(w*.94f,h*.28f),Offset(w*.94f,h*.72f),Offset(w*.5f,h*.95f),Offset(w*.06f,h*.72f),Offset(w*.06f,h*.28f))
  points.indices.forEach{i->drawLine(Ember,points[i],points[(i+1)%points.size],1.45.dp.toPx())}
  val center=Offset(w*.5f,h*.64f)
  listOf(0,2,4).forEach{i->drawLine(Ember,center,points[i],1.3.dp.toPx())}
  drawLine(Ember,points[5],points[1],1.3.dp.toPx())
 }
}

@Composable internal fun StatTile(label:String,value:String,modifier:Modifier=Modifier){
 FieldPanel(modifier){
  Text(label,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  Text(value,style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
 }
}

@Composable internal fun SectionTitle(label:String){
 Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
  Text(label,style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.primary)
  HorizontalDivider(color=BrassLine.copy(alpha=.45f))
 }
}

@Composable internal fun DisclosureRow(label:String,open:Boolean,onToggle:()->Unit,accent:Color=BrassLine){
 OutlinedButton(onClick=onToggle,modifier=Modifier.fillMaxWidth().semantics{stateDescription=if(open)"Expanded" else "Collapsed"},shape=CutCorners,border=BorderStroke(1.dp,accent.copy(alpha=.6f))){
  Text(label,Modifier.weight(1f),color=MaterialTheme.colorScheme.onSurface)
  Text(if(open)"−" else "+",color=accent)
 }
}
