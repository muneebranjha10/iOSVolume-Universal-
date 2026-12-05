package com.s23hype.iosvolume

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Context
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.content.res.Configuration
import kotlin.math.roundToInt

class VolumeAccessibilityService : AccessibilityService() {
 private val main=Handler(Looper.getMainLooper())
 private val audio by lazy { getSystemService(Context.AUDIO_SERVICE) as AudioManager }
 private val wm by lazy { getSystemService(Context.WINDOW_SERVICE) as WindowManager }
 private val keyguard by lazy { getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager }
 private var capsule:CapsuleView?=null
 private var stream=AudioManager.STREAM_MUSIC
 private val consumed=mutableSetOf<Int>()
 private val dismiss=Runnable { collapse() }
 private val remove=Runnable { clearPanel() }
 override fun onAccessibilityEvent(event:AccessibilityEvent?) {}
 override fun onInterrupt(){clearPanel()}
 override fun onDestroy(){clearPanel();consumed.clear();super.onDestroy()}
 override fun onConfigurationChanged(newConfig:Configuration){super.onConfigurationChanged(newConfig);clearPanel()}
 private fun enabled()=getSharedPreferences("universal",MODE_PRIVATE).getBoolean("enabled",false)
 private fun activeStream():Int=if(audio.mode==AudioManager.MODE_IN_CALL || audio.mode==AudioManager.MODE_IN_COMMUNICATION) AudioManager.STREAM_VOICE_CALL else AudioManager.STREAM_MUSIC
 private fun level():Float {
   val min=audio.getStreamMinVolume(stream); val max=audio.getStreamMaxVolume(stream)
   return (audio.getStreamVolume(stream)-min).toFloat()/(max-min).coerceAtLeast(1)
 }
 override fun onKeyEvent(event:KeyEvent):Boolean {
   val key=event.keyCode
   if(key!=KeyEvent.KEYCODE_VOLUME_UP && key!=KeyEvent.KEYCODE_VOLUME_DOWN)return false
   if(event.action==KeyEvent.ACTION_UP)return consumed.remove(key)
   if(event.action!=KeyEvent.ACTION_DOWN)return false
   if(!enabled() || keyguard.isKeyguardLocked || audio.isVolumeFixed)return false
   return try {
     stream=activeStream()
     // Attach the overlay before changing audio. If attachment fails, pass the event through.
     if(!showPanel())return false
     val before=level()
     audio.adjustStreamVolume(stream,if(key==KeyEvent.KEYCODE_VOLUME_UP)AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,0)
     val after=level()
     capsule?.apply { hardwarePress();setVolume(after);if(before==after)pulseAtLimit();volumeStepHaptic() }
     consumed.add(key); schedule();true
   }catch(e:Exception){clearPanel();false}
 }
 private fun showPanel():Boolean {
   val s=VolumeSettings.local(this).copy(appVolume=false,lockscreenBar=false,horizontalBar=false,portraitLandscape=false,volumeTheme=1,theme=1)
   main.removeCallbacks(remove)
   val existing=capsule
   if(existing!=null){existing.reopen();return true}
   val v=CapsuleView(this,level(),{ value -> 
      runCatching {
        val min=audio.getStreamMinVolume(stream);val max=audio.getStreamMaxVolume(stream)
        audio.setStreamVolume(stream,(min+value.coerceIn(0f,1f)*(max-min)).roundToInt(),0)
        capsule?.syncActualVolume(level())
      };schedule()
   },{clearPanel()},{})
   v.setStyle(s)
   v.setAudioGlyph(if(stream==AudioManager.STREAM_VOICE_CALL)AudioGlyph.PHONE else AudioGlyph.SPEAKER,stream==AudioManager.STREAM_VOICE_CALL)
   v.setOnTouchListener { _, event -> val handled=v.handle(event);if(event.actionMasked==MotionEvent.ACTION_DOWN)main.removeCallbacks(dismiss) else if(event.actionMasked==MotionEvent.ACTION_UP || event.actionMasked==MotionEvent.ACTION_CANCEL)schedule();handled }
   val density=resources.displayMetrics.density
   val lp=WindowManager.LayoutParams((104*density).roundToInt(),(260*density).roundToInt(),WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT)
   lp.gravity=Gravity.CENTER_VERTICAL or if(s.right)Gravity.RIGHT else Gravity.LEFT
   return try {wm.addView(v,lp);capsule=v;v.open(s.thinFirst);true}catch(e:Exception){v.dispose();false}
 }
 private fun schedule(){main.removeCallbacks(dismiss);main.removeCallbacks(remove);main.postDelayed(dismiss,2000)}
 private fun collapse(){capsule?.collapse();main.postDelayed(remove,650)}
 private fun clearPanel(){main.removeCallbacks(dismiss);main.removeCallbacks(remove);val v=capsule;capsule=null;if(v!=null){v.dispose();runCatching{wm.removeViewImmediate(v)}}}
}