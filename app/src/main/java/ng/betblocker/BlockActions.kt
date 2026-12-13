package ng.betblocker
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
private const val CUSTOM_LOCK_MS=30L*LockStore.DAY
@Composable fun LockAllCard(siteMode:Boolean){
 val c=LocalContext.current; var msg by remember{mutableStateOf("")}
 Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){
  Column(Modifier.padding(16.dp)){
   Text(if(siteMode)"Lock all websites" else "Lock all betting apps",style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
   Text("Applies a 30-day lock to every entry in this category, including your custom entries.",color=Color(0xFFC9B8E8),style=MaterialTheme.typography.bodySmall)
   Spacer(Modifier.height(8.dp))
   Button(onClick={
    val ids=if(siteMode) Blocklist.brands.map{LockStore.siteId(it.name)}+CustomBlockStore.CUSTOM_SITES_ID
      else Blocklist.brands.filter{it.name!=BigList.NAME}.map{it.name}+CustomBlockStore.apps(c).map{"Custom app: $it"}
    ids.distinct().forEach{LockStore.lockForMs(c,it,CUSTOM_LOCK_MS)}
    msg="All locks in this category have been set for at least 30 days."
   }){Text("Lock all")}
   if(msg.isNotBlank())Text(msg,color=Color.White)
  }
 }
}
@Composable fun MasterLockAllCard(){
 val c=LocalContext.current; var msg by remember{mutableStateOf("")}
 Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){
  Column(Modifier.padding(16.dp)){
   Text("Master Lock All",style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
   Text("Lock every listed betting app and website, including custom entries.",color=Color(0xFFC9B8E8),style=MaterialTheme.typography.bodySmall)
   Spacer(Modifier.height(8.dp))
   Button(onClick={
    val ids=LockStore.allIds()+CustomBlockStore.apps(c).map{"Custom app: $it"}+CustomBlockStore.CUSTOM_SITES_ID
    ids.distinct().forEach{LockStore.lockForMs(c,it,CUSTOM_LOCK_MS)}
    msg="Master Lock All applied for at least 30 days."
   }){Text("Lock everything")}
   if(msg.isNotBlank())Text(msg,color=Color.White)
  }
 }
}
@Composable fun CustomEntryCard(siteMode:Boolean){
 val c=LocalContext.current; var entry by remember{mutableStateOf("")}; var msg by remember{mutableStateOf("")}; var refresh by remember{mutableIntStateOf(0)}
 val entries=remember(refresh,siteMode){if(siteMode)CustomBlockStore.sites(c) else CustomBlockStore.apps(c)}
 Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){
  Column(Modifier.padding(16.dp)){
   Text(if(siteMode)"Add a website" else "Add an app",style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
   Text(if(siteMode)"Enter a domain such as example.com. The VPN filter blocks it while Custom websites is locked." else "Enter the Android package name of an app installed on this phone.",color=Color(0xFFC9B8E8),style=MaterialTheme.typography.bodySmall)
   Spacer(Modifier.height(8.dp))
   OutlinedTextField(value=entry,onValueChange={entry=it.take(253)},singleLine=true,label={Text(if(siteMode)"Website domain" else "App package name")},modifier=Modifier.fillMaxWidth())
   Spacer(Modifier.height(8.dp))
   Button(onClick={
    val ok=if(siteMode)CustomBlockStore.addSite(c,entry) else CustomBlockStore.addApp(c,entry)
    msg=if(ok)"Added. Lock Custom websites or the custom app to activate protection." else "That entry doesn't look valid."
    if(ok){entry="";refresh++}
   }){Text("Add to my blocklist")}
   if(msg.isNotBlank())Text(msg,color=Color.White)
   if(entries.isNotEmpty())Text("Your entries (\${entries.size}): \${entries.joinToString(", ")}",color=Color.White,style=MaterialTheme.typography.bodySmall)
  }
 }
}