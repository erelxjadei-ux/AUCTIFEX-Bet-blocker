package ng.betblocker
import android.content.Context
import org.json.JSONArray
object CustomBlockStore {
 const val CUSTOM_SITES_ID = "Custom websites"
 private fun prefs(c: Context)=c.getSharedPreferences("custom_blocklist",Context.MODE_PRIVATE)
 private fun read(c:Context,key:String):List<String> = try {
  val a=JSONArray(prefs(c).getString(key,"[]")?:"[]")
  (0 until a.length()).map{a.getString(it).trim().lowercase()}.filter{it.isNotBlank()}.distinct()
 } catch(_:Exception){emptyList()}
 private fun write(c:Context,key:String,values:List<String>){
  val a=JSONArray(); values.distinct().forEach{a.put(it)}
  prefs(c).edit().putString(key,a.toString()).apply()
 }
 fun apps(c:Context)=read(c,"apps")
 fun sites(c:Context)=read(c,"sites")
 fun addApp(c:Context,packageName:String):Boolean{
  val v=packageName.trim().lowercase()
  if(!v.matches(Regex("[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)+")) || v==c.packageName.lowercase()) return false
  write(c,"apps",apps(c)+v); return true
 }
 fun addSite(c:Context,raw:String):Boolean{
  val v=raw.trim().lowercase().removePrefix("https://").removePrefix("http://").substringBefore('/').substringBefore(':').removePrefix("www.")
  if(v.length !in 4..253 || !v.contains('.') || !v.matches(Regex("[a-z0-9.-]+")) || v.startsWith(".") || v.endsWith(".") || v.contains("..")) return false
  write(c,"sites",sites(c)+v); return true
 }
 fun isAppBlocked(c:Context,pkg:String)=pkg.lowercase() in apps(c)
 fun lockedCustomSites(c:Context)=if(LockStore.isLocked(c,CUSTOM_SITES_ID)) sites(c) else emptyList()
}