package com.recowet.autovpn
import android.accessibilityservice.AccessibilityService
import android.content.*
import android.net.*
import android.os.*
import android.view.accessibility.AccessibilityEvent

class AutoService : AccessibilityService() {
 private val h=Handler(Looper.getMainLooper())
 private val prefs by lazy { getSharedPreferences("auto", MODE_PRIVATE) }
 private var app=""
 private var owned=false
 private var pending=false
 private var blocked=false
 private var generation=0
 private fun vpn():Boolean = getSystemService(ConnectivityManager::class.java).let { cm -> cm.allNetworks.any { cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN)==true } }
 private fun log(s:String){ prefs.edit().putString("log",(java.text.DateFormat.getDateTimeInstance().format(java.util.Date())+" "+s+"\n"+prefs.getString("log","")).take(12000)).apply() }
 private fun selected()=prefs.getStringSet("apps",defaults)?:defaults
 private fun toggle(want:Boolean){
 if(pending || vpn()==want)return
 pending=true
 try {
 sendBroadcast(Intent("com.v2raytun.android.action.widget.click").setComponent(ComponentName("com.v2raytun.android","com.v2raytun.android.receiver.WidgetProvider1x1")))
 log(if(want)"Запрос VPN ON" else "Запрос VPN OFF")
 h.postDelayed({
 pending=false
 if(vpn()==want){owned=want;log("Переключение подтверждено");evaluate()}else{blocked=true;log("Нет подтверждения VPN; повтор при смене приложения")}
 },4000)
 }catch(e:Exception){pending=false;blocked=true;log("Ошибка: "+e.javaClass.simpleName)}
 }
 private fun evaluate(){
 if(!prefs.getBoolean("enabled",false)||pending||blocked||app.isEmpty())return
 if(app in selected()){if(!vpn())toggle(true)}
 else if(vpn()&&(owned||!prefs.getBoolean("manual",true))){
 val g=++generation
 h.postDelayed({if(g==generation&&prefs.getBoolean("enabled",false)&&app !in selected()&&!blocked)toggle(false)},prefs.getInt("delay",0)*1000L)
 }
 }
 override fun onAccessibilityEvent(e:AccessibilityEvent?){
 val p=e?.packageName?.toString()?:return
 if(p==packageName||p=="com.android.systemui"||p=="com.v2raytun.android"||p==app)return
 generation++;app=p;blocked=false
 if(owned&&!vpn()&&!pending)owned=false
 evaluate()
 }
 override fun onInterrupt(){}
 override fun onDestroy(){h.removeCallbacksAndMessages(null);super.onDestroy()}
 companion object {val defaults=setOf("com.openai.chatgpt","com.google.android.youtube","org.telegram.messenger","com.instagram.android")}
}
