package com.recowet.autovpn
import android.app.*
import android.os.*
import android.content.*
import android.provider.Settings
import android.widget.*
import android.text.*
import android.view.*

class MainActivity:Activity(){
 private val prefs by lazy{getSharedPreferences("auto",MODE_PRIVATE)}
 private var picking=false
 private lateinit var root:LinearLayout
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 private fun screen(){root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(12),dp(16),dp(12))}
 val outer=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
 outer.setOnApplyWindowInsetsListener{v,i->if(Build.VERSION.SDK_INT>=30){val b=i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout());v.setPadding(b.left,b.top,b.right,b.bottom)}else{v.setPadding(0,i.systemWindowInsetTop,0,i.systemWindowInsetBottom)};i}
 val scroll=ScrollView(this);scroll.addView(root);outer.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));setContentView(outer);outer.requestApplyInsets()
 }
 private fun label(s:String){root.addView(TextView(this).apply{text=s;textSize=18f;setPadding(0,dp(8),0,dp(8))})}
 private fun button(s:String,a:()->Unit){root.addView(Button(this).apply{text=s;setOnClickListener{a()}})}
 private fun flag(s:String,k:String,d:Boolean){root.addView(Switch(this).apply{text=s;isChecked=prefs.getBoolean(k,d);setOnCheckedChangeListener{_,v->prefs.edit().putBoolean(k,v).apply()}})}
 private fun apps()=packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0).distinctBy{it.activityInfo.packageName}.filter{it.activityInfo.packageName!=packageName}.sortedBy{it.loadLabel(packageManager).toString().lowercase()}
 private fun selected()=prefs.getStringSet("apps",AutoService.defaults)?:AutoService.defaults
 override fun onCreate(b:Bundle?){super.onCreate(b);if(Build.VERSION.SDK_INT>=30)window.setDecorFitsSystemWindows(false);home()}
 override fun onResume(){super.onResume();if(!picking)home()}
 private fun home(){picking=false;screen();label("Auto VPN • 0.2.0")
 val allowed=AutoService.hasUsage(this)
 label(if(allowed)"Доступ к статистике: разрешён" else "Доступ к статистике: требуется")
 label(if(AutoService.running)"Мониторинг: работает" else "Мониторинг: остановлен")
 label(if(AutoService.vpn(this))"VPN: включён" else "VPN: выключен")
 val sw=Switch(this).apply{text="Автоматическое управление";isChecked=prefs.getBoolean("enabled",false)&&AutoService.running};root.addView(sw)
 sw.setOnCheckedChangeListener{_,v->if(v&&!AutoService.hasUsage(this)){sw.isChecked=false;startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))}else{prefs.edit().putBoolean("enabled",v).apply();if(v){try{startForegroundService(Intent(this,AutoService::class.java));if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),1)}catch(e:Exception){prefs.edit().putBoolean("enabled",false).apply();sw.isChecked=false;Toast.makeText(this,"Не удалось запустить службу",Toast.LENGTH_LONG).show()}}else stopService(Intent(this,AutoService::class.java))}}
 label("Выбранные приложения")
 for(a in apps().filter{it.activityInfo.packageName in selected()})label(a.loadLabel(packageManager).toString())
 button("Изменить список"){picker()}
 button("Разрешить доступ к статистике"){startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))}
 button("Настройки батареи HyperOS"){startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+packageName)))}
 flag("Учитывать ручное управление","manual",true);flag("Автозапуск после перезагрузки","boot",true)
 label("Задержка отключения (0–300 сек)")
 val delay=EditText(this).apply{inputType=2;setText(prefs.getInt("delay",0).toString())};root.addView(delay);watch(delay){prefs.edit().putInt("delay",it.toIntOrNull()?.coerceIn(0,300)?:0).apply()}
 button("Диагностика"){val installed=try{packageManager.getPackageInfo("com.v2raytun.android",0);true}catch(_:Exception){false};AlertDialog.Builder(this).setTitle("Диагностика").setMessage("v2RayTun: "+(if(installed)"найден" else "не найден")+"\nДоступ к статистике: "+(if(AutoService.hasUsage(this))"разрешён" else "нет")+"\nМониторинг: "+(if(AutoService.running)"работает" else "остановлен")+"\nБатарея HyperOS: установите Нет ограничений").setPositiveButton("OK",null).show()}
 button("Журнал событий"){AlertDialog.Builder(this).setTitle("Журнал").setMessage(prefs.getString("log","Нет событий")).setPositiveButton("OK",null).show()}
 }
 private fun watch(e:EditText,a:(String)->Unit){e.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){a(s.toString())};override fun afterTextChanged(s:Editable?){} })}
 private fun picker(){picking=true;screen();label("Выбор приложений");val draft=selected().toMutableSet();val all=apps()
 button("Сохранить"){prefs.edit().putStringSet("apps",draft.toSet()).apply();home()}
 button("Отмена"){home()}
 val search=EditText(this).apply{hint="Поиск по названию";setSingleLine(true)};root.addView(search)
 val count=TextView(this);root.addView(count)
 val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(list)
 fun render(q:String){list.removeAllViews();count.text="Выбрано: "+draft.size;for(a in all){val name=a.loadLabel(packageManager).toString();val p=a.activityInfo.packageName;if(!name.contains(q.trim(),true))continue;list.addView(CheckBox(this).apply{text=name;isChecked=p in draft;setOnCheckedChangeListener{_,v->if(v)draft.add(p)else draft.remove(p);count.text="Выбрано: "+draft.size}})}}
 watch(search){render(it)};render("")
 }
 override fun onBackPressed(){if(picking)home()else super.onBackPressed()}
}
