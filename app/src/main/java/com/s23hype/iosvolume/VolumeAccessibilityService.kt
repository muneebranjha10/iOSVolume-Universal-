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
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.SeekBar
import java.lang.ref.WeakReference
import kotlin.math.roundToInt

class VolumeAccessibilityService : AccessibilityService() {
 companion object {
  private var current:WeakReference<VolumeAccessibilityService>?=null
  internal fun connected()=current?.get()!=null
  internal fun test():Boolean=current?.get()?.testOverlay() ?: false
  internal fun refresh(){current?.get()?.reload()}
  internal var status="Service not connected"; private set
  internal var keys=0; private set
 }
 private val main=Handler(Looper.getMainLooper())
 private val audio by lazy { getSystemService(Context.AUDIO_SERVICE) as AudioManager }
 private val wm by lazy { getSystemService(Context.WINDOW_SERVICE) as WindowManager }
 private val keyguard by lazy { getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager }
 private val power by lazy { getSystemService(Context.POWER_SERVICE) as PowerManager }
 private val prefs by lazy {getSharedPreferences("universal",MODE_PRIVATE)}
 private var panel:View?=null
 private var capsule:CapsuleView?=null
 private var fallback:SeekBar?=null
 private var stream=AudioManager.STREAM_MUSIC
 private var forceFallback=false
 private var touching=false
 private var lastStream=-1
 private var lastVolume=-1
 private val consumed=mutableSetOf<Int>()
 private val dismiss=Runnable { collapse() }
 private val remove=Runnable { clearPanel() }
 private val poll=object:Runnable {
  override fun run(){
   if(!enabled() || !prefs.getBoolean("observe",false))return
   try {
    if(usable()){
      val next=activeStream();val value=audio.getStreamVolume(next)
      if(lastStream==next && lastVolume>=0 && value!=lastVolume){
       stream=next; if(showPanel()){sync();schedule();status="Volume change observed (stock panel may remain)"}
      }
      lastStream=next;lastVolume=value
    }else{lastStream=-1;lastVolume=-1;clearPanel()}
   }catch(e:Exception){status="Observer: "+e.javaClass.simpleName}
   main.postDelayed(this,400)
  }
 }
 override fun onServiceConnected(){
  super.onServiceConnected()
  current=WeakReference(this);keys=0
  val info=serviceInfo
  info.flags=info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
  serviceInfo=info
  status="Connected — press a volume button"
  reload()
 }
 override fun onAccessibilityEvent(event:AccessibilityEvent?) {}
 override fun onInterrupt(){clearPanel();status="Service interrupted"}
 override fun onDestroy(){main.removeCallbacks(poll);clearPanel();consumed.clear();current=null;status="Service disconnected";super.onDestroy()}
 override fun onConfigurationChanged(newConfig:Configuration){super.onConfigurationChanged(newConfig);clearPanel()}
 private fun enabled()=prefs.getBoolean("enabled",false)
 private fun usable()=power.isInteractive && !keyguard.isKeyguardLocked && !audio.isVolumeFixed
 private fun activeStream():Int=if(audio.mode==AudioManager.MODE_IN_CALL || audio.mode==AudioManager.MODE_IN_COMMUNICATION) AudioManager.STREAM_VOICE_CALL else AudioManager.STREAM_MUSIC
 private fun level():Float {
   val min=audio.getStreamMinVolume(stream); val max=audio.getStreamMaxVolume(stream)
   return ((audio.getStreamVolume(stream)-min).toFloat()/(max-min).coerceAtLeast(1)).coerceIn(0f,1f)
 }
 private fun remember(){lastStream=stream;lastVolume=audio.getStreamVolume(stream)}
 private fun reload(){clearPanel();main.removeCallbacks(poll);lastStream=-1;lastVolume=-1;if(enabled() && prefs.getBoolean("observe",false))main.post(poll)}
 private fun testOverlay():Boolean {
  if(!enabled()){status="Enable custom controls first";return false}
  if(!usable()){status="Unlock screen or check fixed-volume device";return false}
  stream=activeStream()
  return try{val shown=showPanel();if(shown){sync();schedule();status="Overlay test shown"};shown}catch(e:Exception){status="Test: "+e.javaClass.simpleName;false}
 }
 override fun onKeyEvent(event:KeyEvent):Boolean {
   val key=event.keyCode
   if(key!=KeyEvent.KEYCODE_VOLUME_UP && key!=KeyEvent.KEYCODE_VOLUME_DOWN)return false
   if(event.action==KeyEvent.ACTION_UP)return consumed.remove(key)
   if(event.action!=KeyEvent.ACTION_DOWN)return false
   keys++;status="Volume key received"
   if(!enabled() || !usable())return consumed.contains(key)
   if(prefs.getBoolean("observe",false))return false
   return try {
     val next=activeStream()
     if(next!=stream){clearPanel();stream=next}
     if(!showPanel())return consumed.contains(key)
     val before=level()
     audio.adjustStreamVolume(stream,if(key==KeyEvent.KEYCODE_VOLUME_UP)AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,0)
     consumed.add(key)
     remember();sync();capsule?.apply { hardwarePress();if(before==level())pulseAtLimit();volumeStepHaptic() }
     status="Volume key handled";schedule();true
   }catch(e:Exception){status="Key handler: "+e.javaClass.simpleName;clearPanel();consumed.contains(key)}
 }
 private fun sync(){val v=level();capsule?.syncActualVolume(v);fallback?.progress=(v*100).roundToInt()}
 private fun adjust(value:Float){
   try{val min=audio.getStreamMinVolume(stream);val max=audio.getStreamMaxVolume(stream)
   audio.setStreamVolume(stream,(min+value.coerceIn(0f,1f)*(max-min)).roundToInt(),0);remember();sync()}catch(e:Exception){status="Adjustment: "+e.javaClass.simpleName}
   schedule()
 }
 private fun showPanel():Boolean {
   val s=VolumeSettings.local(this).copy(appVolume=false,lockscreenBar=false,horizontalBar=false,portraitLandscape=false)
   main.removeCallbacks(remove)
   if(panel!=null){capsule?.reopen();return true}
   val density=resources.displayMetrics.density
   val lp=WindowManager.LayoutParams((104*density).roundToInt(),(240*density).roundToInt(),WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,PixelFormat.TRANSLUCENT)
   lp.gravity=Gravity.CENTER_VERTICAL or (if(s.right)Gravity.RIGHT else Gravity.LEFT)
   if(!forceFallback){
    try{
      val v=CapsuleView(this,level(),{adjust(it)},{switchToFallback()},{})
      v.setStyle(s)
      v.setAudioGlyph(if(stream==AudioManager.STREAM_VOICE_CALL)AudioGlyph.PHONE else AudioGlyph.SPEAKER,stream==AudioManager.STREAM_VOICE_CALL)
      v.setOnTouchListener { _, event ->
       val handled=v.handle(event)
       if(event.actionMasked==MotionEvent.ACTION_DOWN && handled){touching=true;main.removeCallbacks(dismiss)}
       if(event.actionMasked==MotionEvent.ACTION_UP || event.actionMasked==MotionEvent.ACTION_CANCEL){touching=false;schedule()}
       handled
      }
      wm.addView(v,lp);panel=v;capsule=v;v.open(s.thinFirst);return true
    }catch(e:Exception){status="Capsule: "+e.javaClass.simpleName;clearPanel();forceFallback=true}
   }
   return try{
     val bar=SeekBar(this).apply{max=100;progress=(level()*100).roundToInt();contentDescription="Volume";rotation=-90f}
     val frame=android.widget.FrameLayout(this).apply{
       background=android.graphics.drawable.GradientDrawable().apply{setColor(0xee252932.toInt());cornerRadius=24*density}
       addView(bar,android.widget.FrameLayout.LayoutParams((190*density).roundToInt(),(48*density).roundToInt(),Gravity.CENTER))
     }
     bar.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
       override fun onStartTrackingTouch(seekBar:SeekBar){touching=true;main.removeCallbacks(dismiss)}
       override fun onStopTrackingTouch(seekBar:SeekBar){touching=false;schedule()}
       override fun onProgressChanged(seekBar:SeekBar,progress:Int,fromUser:Boolean){if(fromUser)adjust(progress/100f)}
     })
     wm.addView(frame,lp);panel=frame;fallback=bar;status="Safe volume renderer active";true
   }catch(e:Exception){status="Overlay failed: "+e.javaClass.simpleName;false}
 }
 private fun switchToFallback(){forceFallback=true;clearPanel();if(enabled() && usable() && showPanel())schedule()}
 private fun schedule(){main.removeCallbacks(dismiss);main.removeCallbacks(remove);if(!touching)main.postDelayed(dismiss,2500)}
 private fun collapse(){if(touching)return;capsule?.collapse();main.postDelayed(remove,if(capsule==null)0L else 650L)}
 private fun clearPanel(){main.removeCallbacks(dismiss);main.removeCallbacks(remove);touching=false;val v=panel;panel=null;capsule?.dispose();capsule=null;fallback=null;if(v!=null)runCatching{wm.removeViewImmediate(v)}}
}