package com.s23hype.iosvolume
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.*
import android.view.Gravity
import android.graphics.Color

class UniversalActivity:Activity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
  val prefs=getSharedPreferences("universal",MODE_PRIVATE)
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(32,48,32,32);setBackgroundColor(0xff101116.toInt())}
  fun label(value:String,size:Float){root.addView(TextView(this).apply{text=value;textSize=size;setTextColor(Color.WHITE);setPadding(0,8,0,14)})}
  label("iOS Volume Bar Universal",28f);label("s23_hype · Rootless alpha",16f)
  label("This opt-in service handles volume up/down only. It does not read screen content, capture screenshots or transmit data. Disable the switch or service to restore stock volume controls. Native controls remain active on the lock screen.",15f)
  root.addView(Switch(this).apply{text="Enable custom volume controls";setTextColor(Color.WHITE);isChecked=prefs.getBoolean("enabled",false);setOnCheckedChangeListener{_,v->prefs.edit().putBoolean("enabled",v).apply()}})
  root.addView(Button(this).apply{text="Open Accessibility settings";setOnClickListener{startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}})
  root.addView(Switch(this).apply{text="Right-side volume bar";setTextColor(Color.WHITE);isChecked=VolumeSettings.local(this@UniversalActivity).right;setOnCheckedChangeListener{_,v->VolumeSettings.save(this@UniversalActivity,VolumeSettings.local(this@UniversalActivity).copy(right=v))}})
  root.addView(Switch(this).apply{text="Start with thin edge rail";setTextColor(Color.WHITE);isChecked=VolumeSettings.local(this@UniversalActivity).thinFirst;setOnCheckedChangeListener{_,v->VolumeSettings.save(this@UniversalActivity,VolumeSettings.local(this@UniversalActivity).copy(thinFirst=v))}})
  root.addView(Switch(this).apply{text="Show volume percentage";setTextColor(Color.WHITE);isChecked=VolumeSettings.local(this@UniversalActivity).showPercent;setOnCheckedChangeListener{_,v->VolumeSettings.save(this@UniversalActivity,VolumeSettings.local(this@UniversalActivity).copy(showPercent=v))}})
  label("Alpha: Android 13+; classic material only. Device compatibility and performance are not yet verified.",14f)
  setContentView(ScrollView(this).apply{addView(root)})
 }
}