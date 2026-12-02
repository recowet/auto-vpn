package com.recowet.autovpn
import android.app.*
import android.app.usage.*
import android.content.*
import android.net.*
import android.os.*

class AutoService:Service(){
 private val h=Handler(Looper.getMainLooper())
 private val prefs by lazy{getSharedPreferences("auto",MODE_PRIVATE)}
 private var cursor=0L
 private var app=""
 private var owned=false
 private var observed:Boolean?=null
 private var pending:Boolean?=null
 private var deadline=0L
 private var blocked=false
 private var offAt=0L
 private var manualOverride=false
 private val tick=object:Runnable{override fun run(){try{poll()}catch(e:Exception){log("Ошибка мониторинга: "+e.javaClass.simpleName)};h.postDelayed(this,750)}}
 override fun onBind(i:Intent?):IBinder?=null
 override fun onCreate(){super.onCreate();running=true
 val nm=getSystemService(NotificationManager::class.java)
 nm.createNotificationChannel(NotificationChannel("monitor","Мониторинг VPN",NotificationManager.IMPORTANCE_LOW))
 val pi=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
 startForeground(1,Notification.Builder(this,"monitor").setSmallIcon(android.R.drawable.ic_lock_lock).setContentTitle("Auto VPN").setContentText("Автоматическое управление VPN").setContentIntent(pi).setOngoing(true).build())
 cursor=System.currentTimeMillis()-60000;log("Служба запущена");h.post(tick)}
 override fun onStartCommand(i:Intent?,flags:Int,id:Int):Int=START_STICKY
 private fun log(s:String){prefs.edit().putString("log",(java.text.DateFormat.getDateTimeInstance().format(java.util.Date())+" "+s+"\n"+prefs.getString("log","")).take(16000)).apply()}
 private fun toggle(want:Boolean){try{sendBroadcast(Intent("com.v2raytun.android.action.widget.click").setComponent(ComponentName("com.v2raytun.android","com.v2raytun.android.receiver.WidgetProvider1x1")));pending=want;deadline=SystemClock.elapsedRealtime()+8000;log("Команда VPN: "+want)}catch(e:Exception){blocked=true;log("Ошибка Intent: "+e.javaClass.simpleName)}}
 private fun poll(){
 if(!prefs.getBoolean("enabled",false)||!hasUsage(this)){stopSelf();return}
 val now=System.currentTimeMillis()
 val events=getSystemService(UsageStatsManager::class.java).queryEvents(cursor,now+1)
 cursor=now+1
 val e=UsageEvents.Event()
 var latest=app
 while(events.hasNextEvent()){events.getNextEvent(e);if(e.eventType==1 && e.packageName!=packageName && e.packageName!="com.android.systemui" && e.packageName!="com.v2raytun.android")latest=e.packageName}
 if(latest!=app){app=latest;blocked=false;manualOverride=false;offAt=0;log("Активное приложение: "+app)}
 val state=vpn(this);val time=SystemClock.elapsedRealtime()
 val want=pending
 if(want!=null){if(state==want){owned=want;pending=null;log("VPN подтверждён: "+state)}else if(time>=deadline){pending=null;blocked=true;log("Нет подтверждения VPN")}else return}
 else if(observed!=null&&observed!=state){owned=false;manualOverride=prefs.getBoolean("manual",true);log("Внешнее изменение VPN: "+state)}
 observed=state
 if(app.isEmpty()||blocked||manualOverride)return
 val selected=prefs.getStringSet("apps",defaults)?:defaults
 if(app in selected){offAt=0;if(!state)toggle(true)}
 else if(state&&(owned||!prefs.getBoolean("manual",true))){if(offAt==0L)offAt=time+prefs.getInt("delay",0)*1000L;if(time>=offAt){offAt=0;toggle(false)}}
 }
 override fun onDestroy(){running=false;h.removeCallbacksAndMessages(null);log("Служба остановлена");super.onDestroy()}
 companion object{
 @Volatile var running=false
 val defaults=setOf("com.openai.chatgpt","com.google.android.youtube","org.telegram.messenger","com.instagram.android")
 fun hasUsage(c:Context):Boolean=c.getSystemService(AppOpsManager::class.java).checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),c.packageName)==AppOpsManager.MODE_ALLOWED
 fun vpn(c:Context):Boolean=c.getSystemService(ConnectivityManager::class.java).let{cm->cm.allNetworks.any{cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN)==true}}
 }
}
class BootReceiver:BroadcastReceiver(){override fun onReceive(c:Context,i:Intent){val p=c.getSharedPreferences("auto",Context.MODE_PRIVATE);if(p.getBoolean("enabled",false)&&p.getBoolean("boot",true)&&AutoService.hasUsage(c)){try{c.startForegroundService(Intent(c,AutoService::class.java))}catch(_:Exception){}}}}
