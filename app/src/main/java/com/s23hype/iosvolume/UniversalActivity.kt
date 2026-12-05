package com.s23hype.iosvolume

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.accessibility.AccessibilityManager
import android.accessibilityservice.AccessibilityServiceInfo
import android.widget.*
import kotlin.math.roundToInt

class UniversalActivity : Activity() {
 private val main=Handler(Looper.getMainLooper())
 private val prefs by lazy { getSharedPreferences("universal",MODE_PRIVATE) }
 private val bg=0xff10141c.toInt()
 private val surface=0xff1b2330.toInt()
 private val white=0xfff3f7ff.toInt()
 private val muted=0xffaab8cc.toInt()
 private val accent=0xff9ec6ff.toInt()
 private val green=0xff78e0a7.toInt()
 private lateinit var content:LinearLayout
 private lateinit var status:TextView
 private lateinit var progress:TextView
 private lateinit var action:Button
 private var page=0
 private var preview:CapsuleView?=null
 private var previewLevel=.58f
 private var previewFailed=false
 private val ticker=object:Runnable {
  override fun run(){updateStatus();main.postDelayed(this,500)}
 }
 private fun dp(n:Int)=(n*resources.displayMetrics.density).roundToInt()
 private fun shape(color:Int,r:Int=18)=GradientDrawable().apply{setColor(color);cornerRadius=dp(r).toFloat()}
 private fun text(s:String,size:Float,color:Int=white,bold:Boolean=false)=TextView(this).apply{
  this.text=s;textSize=size;setTextColor(color);if(bold)setTypeface(typeface,android.graphics.Typeface.BOLD)
  setPadding(0,dp(4),0,dp(4))
 }
 private fun addText(parent:LinearLayout,s:String,size:Float,color:Int=white,bold:Boolean=false):TextView=text(s,size,color,bold).also{parent.addView(it)}
 private fun card():LinearLayout=LinearLayout(this).apply{
  orientation=LinearLayout.VERTICAL;background=shape(surface);setPadding(dp(16),dp(14),dp(16),dp(14))
  content.addView(this,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(12)})
 }
 private fun button(parent:LinearLayout,title:String,primary:Boolean=false,click:()->Unit):Button=Button(this).apply{
  text=title;isAllCaps=false;setTextColor(if(primary)bg else white)
  backgroundTintList=ColorStateList.valueOf(if(primary)accent else 0xff344255.toInt())
  minHeight=dp(48);setOnClickListener{click()}
  parent.addView(this,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(6)})
 }
 private fun enabled()=prefs.getBoolean("enabled",false)
 private fun registered():Boolean=runCatching{
  val manager=getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
  val expected=ComponentName(this,VolumeAccessibilityService::class.java)
  manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).any{
   val info=it.resolveInfo.serviceInfo
   ComponentName(info.packageName,info.name)==expected
  }
 }.getOrDefault(false)
 private fun setEnabled(value:Boolean){prefs.edit().putBoolean("enabled",value).apply();VolumeAccessibilityService.refresh();updateStatus()}
 private fun accessibility(){runCatching{startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}.onFailure{Toast.makeText(this,"Open Settings > Accessibility manually.",Toast.LENGTH_LONG).show()}}
 private fun appInfo(){runCatching{startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+packageName)))}.onFailure{Toast.makeText(this,"Open the app info page in Settings.",Toast.LENGTH_LONG).show()}}
 private fun test(){
  if(!enabled() || !VolumeAccessibilityService.connected()){Toast.makeText(this,"Complete steps 1 and 2 first.",Toast.LENGTH_LONG).show();return}
  if(VolumeAccessibilityService.test())Toast.makeText(this,"Look for the volume capsule at the edge. This test does not change volume.",Toast.LENGTH_LONG).show()
  else Toast.makeText(this,"Overlay test could not start. See Diagnostics.",Toast.LENGTH_LONG).show()
  updateStatus()
 }
 override fun onCreate(state:Bundle?){super.onCreate(state);window.statusBarColor=bg;window.navigationBarColor=bg
  page=state?.getInt("page") ?: 0;render()
 }
 override fun onSaveInstanceState(out:Bundle){out.putInt("page",page);super.onSaveInstanceState(out)}
 override fun onResume(){super.onResume();main.removeCallbacks(ticker);main.post(ticker)}
 override fun onPause(){main.removeCallbacks(ticker);super.onPause()}
 override fun onDestroy(){main.removeCallbacks(ticker);preview?.dispose();super.onDestroy()}
 private fun updateStatus(){
  if(!::status.isInitialized || !::progress.isInitialized || !::action.isInitialized)return
  val connected=VolumeAccessibilityService.connected()
  val registered=registered()
  val ready=enabled()&&connected
  status.text=when{ready->"READY • Service connected";!enabled()->"OFF • Custom controls disabled";registered->"WAITING • Service not connected";else->"SETUP REQUIRED • Accessibility off"}
  status.setTextColor(if(ready)green else accent)
  progress.text="Custom controls: "+(if(enabled())"ON" else "OFF")+"  |  Accessibility: "+(if(connected)"CONNECTED" else if(registered)"ENABLED, NOT CONNECTED" else "OFF")+"\nVolume key events: "+VolumeAccessibilityService.keys+"\n"+VolumeAccessibilityService.status
  action.text=when{!enabled()->"1  Enable custom controls";!connected->"2  Open Accessibility settings";else->"3  Test volume overlay"}
 }
 private fun render(){
  preview?.dispose();preview=null;previewFailed=false
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(bg)}
  root.setOnApplyWindowInsetsListener{v,i->val bars=i.getInsets(WindowInsets.Type.systemBars());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);i}
  val header=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(10),dp(20),dp(4))}
  addText(header,"s23_hype  /  UNIVERSAL",12f,accent,true)
  addText(header,"iOS Volume Bar",30f,white,true)
  status=addText(header,"Checking service…",14f,accent,true)
  val tabs=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
  arrayOf("Setup","Style","Help").forEachIndexed{i,name->
   val b=Button(this).apply{text=name;isAllCaps=false;setTextColor(if(page==i)bg else white);backgroundTintList=ColorStateList.valueOf(if(page==i)accent else surface);setOnClickListener{page=i;render()}}
   tabs.addView(b,LinearLayout.LayoutParams(0,dp(52),1f))
  }
  header.addView(tabs);root.addView(header)
  content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(8),dp(20),dp(22))}
  val scroll=ScrollView(this).apply{isFillViewport=true;addView(content)}
  root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
  val summary=card()
  progress=addText(summary,"",13f,muted)
  action=button(summary,"Start setup",true){when{!enabled()->{setEnabled(true);render()};!VolumeAccessibilityService.connected()->accessibility();else->test()}}
  when(page){0->setup();1->style();else->help()}
  setContentView(root);updateStatus()
 }
 private fun setup(){
  val first=card()
  addText(first,"Get started",22f,white,true)
  addText(first,"1  Enable the module",17f,white,true)
  addText(first,"Turn on custom volume controls. Only volume up/down events are used; no screen content, screenshots, typing or network access.",14f,muted)
  val sw=Switch(this).apply{text="Custom volume controls";setTextColor(white);isChecked=enabled();setOnCheckedChangeListener{_,v->setEnabled(v)}}
  first.addView(sw)
  addText(first,"2  Grant Accessibility",17f,white,true)
  addText(first,"Open Accessibility, select Installed apps or Downloaded apps, choose iOS Volume Bar Universal and enable the service. Return here. Android controls the permission; this app cannot grant it for you.",14f,muted)
  button(first,"Open Accessibility settings"){accessibility()}
  addText(first,"3  Test and enjoy",17f,white,true)
  addText(first,"Tap Test overlay, then press your physical volume buttons. Try dragging the visible capsule. The key counter above should increase when the device delivers button events.",14f,muted)
  button(first,"Test overlay",true){test()}
  val blocked=card()
  addText(blocked,"Accessibility unavailable?",17f,white,true)
  addText(blocked,"Android may restrict Accessibility for sideloaded APKs. Only if you trust this APK, review the app's system App info page for the Allow restricted settings option. If Android or your administrator does not allow it, use stock controls.",14f,muted)
  button(blocked,"Open app info"){appInfo()}
  val safe=card()
  addText(safe,"Restore stock volume controls",17f,white,true)
  addText(safe,"Turn off custom controls or disable this app in Accessibility. Lock-screen volume remains stock.",14f,muted)
  button(safe,"Turn off custom controls"){setEnabled(false);render()}
 }
 private fun style(){
  val box=card()
  addText(box,"Live local preview",21f,white,true)
  addText(box,"Try the original renderer before granting any permission. Preview changes never affect real volume.",13f,muted)
  val frame=FrameLayout(this).apply{background=shape(0xff29374b.toInt());clipToPadding=false}
  box.addView(frame,LinearLayout.LayoutParams(-1,dp(250)))
  val s=VolumeSettings.local(this).copy(horizontalBar=false,portraitLandscape=false,appVolume=false,lockscreenBar=false)
  try{
   val v=CapsuleView(this,previewLevel,{value->previewLevel=value.coerceIn(0f,1f);preview?.syncActualVolume(previewLevel)},{previewFailed=true;frame.removeAllViews();frame.addView(text("Renderer unavailable on this device",14f,muted),FrameLayout.LayoutParams(-2,-2,Gravity.CENTER))},{})
   preview=v;v.setStyle(s);v.setOnTouchListener{_,e->v.handle(e)}
   frame.addView(v,FrameLayout.LayoutParams(dp(104),dp(240),Gravity.CENTER_VERTICAL or (if(s.right)Gravity.RIGHT else Gravity.LEFT)))
   v.post{if(v.isAttachedToWindow&&!previewFailed)v.open(s.thinFirst)}
  }catch(e:Exception){previewFailed=true;frame.addView(text("Preview unavailable: "+e.javaClass.simpleName,14f,muted))}
  val slider=SeekBar(this).apply{max=100;progress=(previewLevel*100).roundToInt();contentDescription="Preview volume"}
  slider.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
   override fun onStartTrackingTouch(b:SeekBar){}
   override fun onStopTrackingTouch(b:SeekBar){}
   override fun onProgressChanged(b:SeekBar,value:Int,fromUser:Boolean){if(fromUser){previewLevel=value/100f;preview?.setVolume(previewLevel)}}
  });box.addView(slider)
  fun save(f:(VolumeSettings)->VolumeSettings){VolumeSettings.save(this,f(VolumeSettings.local(this)));VolumeAccessibilityService.refresh();render()}
  val settings=card();addText(settings,"Appearance",21f,white,true)
  fun toggle(title:String,checked:Boolean,change:(Boolean)->Unit){settings.addView(Switch(this).apply{text=title;setTextColor(white);isChecked=checked;setOnCheckedChangeListener{_,v->change(v)}})}
  toggle("Right-side volume bar",s.right){v->save{it.copy(right=v)}}
  toggle("Start with thin edge rail",s.thinFirst){v->save{it.copy(thinFirst=v,keepFull=if(v)false else it.keepFull)}}
  toggle("Keep full capsule",s.keepFull){v->save{it.copy(keepFull=v,thinFirst=if(v)false else it.thinFirst)}}
  toggle("Show percentage",s.showPercent){v->save{it.copy(showPercent=v)}}
  toggle("Volume step haptics",s.stepHaptics){v->save{it.copy(stepHaptics=v)}}
  addText(settings,"Edge glow",15f,muted)
  val glow=Spinner(this);glow.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,arrayOf("Off","Ice","Aurora"));glow.setSelection(s.glowStyle.coerceIn(0,2));settings.addView(glow)
  glow.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
   override fun onNothingSelected(parent:AdapterView<*>?){}
   override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long){if(VolumeSettings.local(this@UniversalActivity).glowStyle!=position)save{it.copy(glowStyle=position)}}
  }
  addText(settings,"Live optical refraction and expanded mixer are not available in this alpha.",13f,muted)
 }
 private fun help(){
  val d=card();addText(d,"Diagnostics",21f,white,true)
  addText(d,"If the service is off, return to Setup. If the test is visible but the key counter stays at zero, your firmware or another service may prevent key filtering.",14f,muted)
  button(d,"Test overlay"){test()}
  button(d,"Copy diagnostic report"){
   val report="iOSVolume Universal 0.3.0\nDevice: "+android.os.Build.MANUFACTURER+" "+android.os.Build.MODEL+"\nAndroid SDK: "+android.os.Build.VERSION.SDK_INT+"\n"+progress.text
   (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("iOSVolume diagnostics",report))
   Toast.makeText(this,"Diagnostic report copied",Toast.LENGTH_SHORT).show()
  }
  val c=card();addText(c,"Compatibility mode",18f,white,true)
  addText(c,"Use this only if key filtering is unavailable. It observes local volume changes without consuming buttons, so the stock panel may also appear.",14f,muted)
  c.addView(Switch(this).apply{text="Observe volume changes";setTextColor(white);isChecked=prefs.getBoolean("observe",false);setOnCheckedChangeListener{_,v->prefs.edit().putBoolean("observe",v).apply();VolumeAccessibilityService.refresh()}})
  val about=card();addText(about,"About & privacy",18f,white,true)
  addText(about,"Android 13+ • Rootless • v0.3.0 alpha\nOriginal iOSVolume renderer, GPLv3 and upstream credits retained. No root, LSPosed or Shizuku required for the intended basic controls. Device compatibility is not guaranteed.",14f,muted)
  button(about,"Disable service in Android settings"){accessibility()}
 }
}
