package com.recowet.autovpn
import android.app.*
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.*
import android.text.*
class MainActivity:Activity(){
 private val prefs by lazy{getSharedPreferences("auto",MODE_PRIVATE)}
 override fun onCreate(savedInstanceState:Bundle?){
 super.onCreate(savedInstanceState)
 val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(32,32,32,32)}
 val scroll=ScrollView(this);scroll.addView(root);setContentView(scroll)
 fun label(s:String){root.addView(TextView(this).apply{text=s;textSize=18f})}
 fun button(s:String,action:()->Unit){root.addView(Button(this).apply{text=s;setOnClickListener{action()}})}
 fun flag(s:String,k:String,d:Boolean){root.addView(Switch(this).apply{text=s;isChecked=prefs.getBoolean(k,d);setOnCheckedChangeListener{_,v->prefs.edit().putBoolean(k,v).apply()}})}
 label("Auto VPN • 0.1.0")
 flag("Автоматическое управление","enabled",false)
 flag("Не отключать VPN, включённый вручную","manual",true)
 button("Разрешить отслеживание приложений"){startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}
 button("Настройки батареи HyperOS"){startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+packageName)))}
 button("Диагностика"){val enabled=Settings.Secure.getString(contentResolver,Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)?.contains(packageName)==true
 val installed=try{packageManager.getPackageInfo("com.v2raytun.android",0);true}catch(e:Exception){false}
 AlertDialog.Builder(this).setTitle("Диагностика").setMessage("v2RayTun: "+installed+"\nСлужба: "+enabled+"\nВ HyperOS выберите батарея → Нет ограничений.").setPositiveButton("OK",null).show()}
 label("Задержка отключения, секунд (0–300)")
 val delay=EditText(this).apply{inputType=2;setText(prefs.getInt("delay",0).toString())};root.addView(delay)
 fun watch(e:EditText,action:(String)->Unit){e.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){action(s.toString())};override fun afterTextChanged(s:Editable?){} })}
 watch(delay){prefs.edit().putInt("delay",it.toIntOrNull()?.coerceIn(0,300)?:0).apply()}
 button("Журнал событий"){AlertDialog.Builder(this).setTitle("Журнал").setMessage(prefs.getString("log","Нет событий")).setPositiveButton("OK",null).show()}
 label("Приложения для VPN")
 val search=EditText(this).apply{hint="Поиск"};root.addView(search)
 val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(list)
 val apps=packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0).distinctBy{it.activityInfo.packageName}.sortedBy{it.loadLabel(packageManager).toString().lowercase()}
 fun render(q:String){list.removeAllViews();for(a in apps){val p=a.activityInfo.packageName;val name=a.loadLabel(packageManager).toString();if(p==packageName||!("$name $p".contains(q,true)))continue
 list.addView(CheckBox(this).apply{text=name;isChecked=p in (prefs.getStringSet("apps",AutoService.defaults)?:AutoService.defaults);setOnCheckedChangeListener{_,v->val set=(prefs.getStringSet("apps",AutoService.defaults)?:AutoService.defaults).toMutableSet();if(v)set.add(p)else set.remove(p);prefs.edit().putStringSet("apps",set).apply()}})}}
 watch(search){render(it)};render("")
 }
}
