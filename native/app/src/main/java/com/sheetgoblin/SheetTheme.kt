package com.sheetgoblin
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val palette=darkColorScheme(
 primary=Color(0xFFE0B574),onPrimary=Color(0xFF32220C),
 secondary=Color(0xFFB6C5AC),onSecondary=Color(0xFF203021),
 background=Color(0xFF151715),onBackground=Color(0xFFECE7DB),
 surface=Color(0xFF1E211E),onSurface=Color(0xFFECE7DB),
 surfaceVariant=Color(0xFF30352F),onSurfaceVariant=Color(0xFFC9C9BD),
 outline=Color(0xFF777D70),error=Color(0xFFFFB4AB)
)
@Composable internal fun SheetTheme(content:@Composable ()->Unit){
 MaterialTheme(colorScheme=palette,shapes=Shapes(extraSmall=RoundedCornerShape(6.dp),small=RoundedCornerShape(8.dp),medium=RoundedCornerShape(12.dp),large=RoundedCornerShape(16.dp)),content=content)
}
@Composable internal fun StatTile(label:String,value:String,modifier:Modifier=Modifier){
 Card(modifier,colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceVariant)){
  Column(Modifier.padding(12.dp)){
   Text(label,style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
   Text(value,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
  }
 }
}
@Composable internal fun SectionTitle(label:String){
 Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
  Text(label,style=MaterialTheme.typography.titleLarge,color=MaterialTheme.colorScheme.primary)
  HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=0.35f))
 }
}
