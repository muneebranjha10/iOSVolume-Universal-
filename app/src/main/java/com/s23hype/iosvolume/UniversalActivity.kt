package com.s23hype.iosvolume
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.*
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.WindowInsets

class UniversalActivity:Activity(){
 private val main=Handler(Looper.getMainLooper())
 private lateinit var diagnostic:TextView
 private val refresh=object:Runnable{override fun run(){diagnostic.text="Service: "+(if(VolumeAccessibilityService.connected())"CONNECTED" else "NOT CONNECTED")+"\nVolume key events: "+VolumeAccessibilityService.keys+"\n"+VolumeAccessibilityService.status;main.postDelayed(this,500)}}
 override fun onResume(){super.onResume();main.removeCallbacks(refresh);main.post(refresh)}
 override fun onPause(){main.removeCallbacks(refresh);super.onPause()}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
  val prefs=getSharedPreferences("universal",MODE_PRIVATE)
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(32,48,32,32);setBackgroundColor(0xff101116.toInt())}
  fun label(value:String,size:Float):TextView=TextView(this).apply{text=value;textSize=size;setTextColor(Color.WHITE);setPadding(0,8,0,14);root.addView(this)}
  fun button(title:String,action:()->Unit){root.addView(Button(this).apply{text=title;setOnClickListener{action()}})}
  fun toggle(title:String,checked:Boolean,change:(Boolean)->Unit){root.addView(Switch(this).apply{text=title;setTextColor(Color.WHITE);isChecked=checked;setOnCheckedChangeListener{_,v->change(v)}})}
  fun update(f:(VolumeSettings)->VolumeSettings){VolumeSettings.save(this,f(VolumeSettings.local(this)));VolumeAccessibilityService.refresh()}
  label("iOS Volume Bar Universal",28f);label("s23_hype · v0.2.0 alpha",16f)
  label("Opt-in volume controls only. No screen content, screenshots, typing or network access. Disable this service to restore stock controls. Stock lock-screen controls remain unchanged.",15f)
  toggle("Enable custom volume controls",prefs.getBoolean("enabled",false)){prefs.edit().putBoolean("enabled",it).apply();VolumeAccessibilityService.refresh()}
  button("Open Accessibility settings"){startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}
  diagnostic=label("Checking service…",16f)
  button("Test overlay (no volume change)"){if(!VolumeAccessibilityService.test())Toast.makeText(this,"Enable custom controls and Accessibility first; check service status.",Toast.LENGTH_LONG).show()}
  toggle("Compatibility mode: observe volume changes (stock panel may also show)",prefs.getBoolean("observe",false)){prefs.edit().putBoolean("observe",it).apply();VolumeAccessibilityService.refresh()}
  val s=VolumeSettings.local(this)
  toggle("Right-side volume bar",s.right){v->update{it.copy(right=v)}}
  toggle("Start with thin edge rail",s.thinFirst){v->update{it.copy(thinFirst=v)}}
  toggle("Show volume percentage",s.showPercent){v->update{it.copy(showPercent=v)}}
  toggle("Volume step haptics",s.stepHaptics){v->update{it.copy(stepHaptics=v)}}
  toggle("Keep full capsule",s.keepFull){v->update{it.copy(keepFull=v)}}
  label("Edge glow (original renderer)",15f)
  val glow=Spinner(this);glow.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,arrayOf("Off","Ice","Aurora"));glow.setSelection(s.glowStyle.coerceIn(0,2));root.addView(glow)
  glow.onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener{
   override fun onNothingSelected(parent:android.widget.AdapterView<*>?){}
   override fun onItemSelected(parent:android.widget.AdapterView<*>?,view:android.view.View?,position:Int,id:Long){if(VolumeSettings.local(this@UniversalActivity).glowStyle!=position)update{it.copy(glowStyle=position)}}
  }
  label("Android 13+. If the overlay test works but the key counter stays at zero, try compatibility mode. It cannot suppress the stock panel. Optical live refraction and expanded mixer are not implemented in this alpha.",14f)
  val scroll=ScrollView(this).apply{addView(root);setOnApplyWindowInsetsListener{v,i->val bars=i.getInsets(WindowInsets.Type.systemBars());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);i}}
  setContentView(scroll)
 }
}