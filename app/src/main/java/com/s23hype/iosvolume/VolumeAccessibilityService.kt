package com.s23hype.iosvolume

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.KeyguardManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference
import kotlin.math.roundToInt

class VolumeAccessibilityService:AccessibilityService(){
 companion object {
  private var current:WeakReference<VolumeAccessibilityService>?=null
  internal fun connected()=current?.get()!=null
  internal fun test()=current?.get()?.testOverlay()?:false
  internal fun refresh(){current?.get()?.reload()}
  internal var status="Service not connected";private set
  internal var keys=0;private set
  internal var changes=0;private set
  internal var frames=0;private set
  internal var lastError="None";private set
 }
 private val main=Handler(Looper.getMainLooper())
 private val audio by lazy{getSystemService(Context.AUDIO_SERVICE) as AudioManager}
 private val wm by lazy{getSystemService(Context.WINDOW_SERVICE) as WindowManager}
 private val power by lazy{getSystemService(Context.POWER_SERVICE) as PowerManager}
 private val keyguard by lazy{getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager}
 private val prefs by lazy{getSharedPreferences("universal",MODE_PRIVATE)}
 private val streams=intArrayOf(AudioManager.STREAM_MUSIC,AudioManager.STREAM_RING,AudioManager.STREAM_NOTIFICATION,AudioManager.STREAM_ALARM,AudioManager.STREAM_SYSTEM,AudioManager.STREAM_VOICE_CALL)
 private val previous=mutableMapOf<Int,Int>()
 private val consumed=mutableSetOf<Int>()
 private var panel:BasicVolumeView?=null
 private var stream=AudioManager.STREAM_MUSIC
 private var touching=false
 private var verifiedOverlay=false
 private var started=false
 private val dismiss=Runnable{clearPanel()}
 private val poll=object:Runnable{
  override fun run(){
   if(!started||!enabled())return
   val available=runCatching{usable()}.getOrDefault(false)
   if(!available){previous.clear();clearPanel();main.postDelayed(this,1000);return}
   try{
    val changed=mutableListOf<Int>()
    for(s in streams){val value=runCatching{audio.getStreamVolume(s)}.getOrNull()?:continue;val before=previous.put(s,value);if(before!=null&&before!=value)changed.add(s)}
    if(changed.isNotEmpty()){
     changes++
     val preferred=activeStream()
     val s=if(preferred in changed)preferred else changed.first()
     if(!touching){if(show(s)){panel?.update(level(s));schedule();status="Observed "+name(s)+" volume change"}}
    }
   }catch(e:Exception){error("Volume observer",e)}
   main.postDelayed(this,250)
  }
 }
 override fun onServiceConnected(){super.onServiceConnected();started=true;current=WeakReference(this);keys=0;changes=0;frames=0;lastError="None";reload()}
 override fun onAccessibilityEvent(event:AccessibilityEvent?){}
 override fun onInterrupt(){clearPanel();status="Service interrupted"}
 override fun onUnbind(intent:android.content.Intent?):Boolean{stop();return super.onUnbind(intent)}
 override fun onDestroy(){stop();super.onDestroy()}
 private fun stop(){started=false;main.removeCallbacks(poll);clearPanel();consumed.clear();if(current?.get()===this)current=null;status="Service disconnected"}
 override fun onConfigurationChanged(config:Configuration){super.onConfigurationChanged(config);clearPanel()}
 private fun enabled()=prefs.getBoolean("enabled",false)
 private fun replace()=prefs.getBoolean("replace_keys",false)
 private fun usable()=power.isInteractive&&!keyguard.isKeyguardLocked&&!audio.isVolumeFixed
 private fun activeStream()=if(audio.mode==AudioManager.MODE_IN_CALL||audio.mode==AudioManager.MODE_IN_COMMUNICATION)AudioManager.STREAM_VOICE_CALL else AudioManager.STREAM_MUSIC
 private fun name(s:Int)=when(s){AudioManager.STREAM_RING->"Ringtone";AudioManager.STREAM_NOTIFICATION->"Notification";AudioManager.STREAM_ALARM->"Alarm";AudioManager.STREAM_SYSTEM->"System";AudioManager.STREAM_VOICE_CALL->"Call";else->"Media"}
 private fun level(s:Int):Float{val min=audio.getStreamMinVolume(s);val max=audio.getStreamMaxVolume(s);return ((audio.getStreamVolume(s)-min).toFloat()/(max-min).coerceAtLeast(1)).coerceIn(0f,1f)}
 private fun error(stage:String,e:Exception){lastError=stage+": "+e.javaClass.simpleName+": "+(e.message?:"");status=stage+" failed";android.util.Log.w("iOSVolumeUniversal",stage,e)}
 private fun reload(){
  clearPanel();main.removeCallbacks(poll);previous.clear();verifiedOverlay=false
  try{val info=serviceInfo;info.flags=if(enabled()&&replace())info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS else info.flags and AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS.inv();serviceInfo=info}catch(e:Exception){error("Key filter configuration",e)}
  status=if(!enabled())"Connected; custom controls off" else if(replace())"Connected; test overlay before replacing keys" else "Connected; observing native volume changes"
  if(enabled())main.post(poll)
 }
 private fun testOverlay():Boolean{
  if(!enabled()){status="Enable custom controls first";return false}
  return try{if(!usable()){status="Unlock screen; fixed-volume devices are unsupported";false}else if(show(activeStream())){schedule();status="Overlay attached; waiting for first frame";true}else false}catch(e:Exception){error("Test overlay",e);false}
 }
 override fun onKeyEvent(event:KeyEvent):Boolean{
  val key=event.keyCode
  if(key!=KeyEvent.KEYCODE_VOLUME_UP&&key!=KeyEvent.KEYCODE_VOLUME_DOWN)return false
  if(event.action==KeyEvent.ACTION_UP)return consumed.remove(key)
  if(event.action!=KeyEvent.ACTION_DOWN)return false
  keys++
  if(!enabled()||!replace()||!verifiedOverlay||!runCatching{usable()}.getOrDefault(false)){status="Key received; native control retained";return consumed.contains(key)}
  return try{
   val s=activeStream()
   // Never swallow a new key if the overlay cannot be attached.
   if(!show(s))return consumed.contains(key)
   audio.adjustStreamVolume(s,if(key==KeyEvent.KEYCODE_VOLUME_UP)AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,0)
   consumed.add(key)
   panel?.update(level(s));schedule();status="Key handled ("+name(s)+")";true
  }catch(e:Exception){error("Volume key",e);consumed.contains(key)}
 }
 private fun show(s:Int):Boolean{
  if(panel!=null&&stream==s)return true
  clearPanel();stream=s
  val cfg=VolumeSettings.local(this)
  val density=resources.displayMetrics.density
  val lp=WindowManager.LayoutParams((66*density).roundToInt(),(200*density).roundToInt(),WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT)
  lp.gravity=Gravity.CENTER_VERTICAL or (if(cfg.right)Gravity.RIGHT else Gravity.LEFT)
  return try{
   val view=BasicVolumeView(this,cfg,level(s),{v->adjust(v)},{down->touching=down;if(down)main.removeCallbacks(dismiss)else schedule()},{frames++;verifiedOverlay=true;status="Overlay frame drawn"},name(s))
   wm.addView(view,lp);panel=view;true
  }catch(e:Exception){error("Overlay attach",e);false}
 }
 private fun adjust(value:Float){
  try{if(!enabled()||!usable())return
   val min=audio.getStreamMinVolume(stream);val max=audio.getStreamMaxVolume(stream)
   audio.setStreamVolume(stream,(min+value.coerceIn(0f,1f)*(max-min)).roundToInt(),0);panel?.update(level(stream),false)
  }catch(e:Exception){error("Slider adjustment",e)}
  schedule()
 }
 private fun schedule(){main.removeCallbacks(dismiss);if(!touching)main.postDelayed(dismiss,2500)}
 private fun clearPanel(){main.removeCallbacks(dismiss);touching=false;val v=panel;panel=null;if(v!=null)runCatching{wm.removeViewImmediate(v)}}
}
