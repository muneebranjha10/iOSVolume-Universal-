package com.s23hype.iosvolume

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.animation.ValueAnimator
import kotlin.math.roundToInt

/** Standalone Canvas renderer: no SystemUI classes, AGSL, capture or reflection. */
internal class BasicVolumeView(context:Context, private val settings:VolumeSettings, initial:Float,
 private val changed:(Float)->Unit, private val touching:(Boolean)->Unit,
 private val firstFrame:()->Unit, private val label:String="Media"):View(context){
 private val p=Paint(Paint.ANTI_ALIAS_FLAG)
 private val rect=RectF()
 private var target=initial.coerceIn(0f,1f)
 private var shown=target
 private var animation:ValueAnimator?=null
 private var drew=false
 private var dragging=false
 private var compact=settings.thinFirst&&!settings.keepFull
 private val density=resources.displayMetrics.density
 private fun dp(v:Float)=v*density
 init {isClickable=true;contentDescription="$label volume";importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_YES}
 fun update(value:Float,animate:Boolean=true){
  target=value.coerceIn(0f,1f);animation?.cancel()
  if(!animate||dragging){shown=target;invalidate();return}
  animation=ValueAnimator.ofFloat(shown,target).apply{duration=160;addUpdateListener{shown=it.animatedValue as Float;invalidate()};start()}
 }
 override fun onDraw(c:Canvas){
  super.onDraw(c)
  val w=width.toFloat();val h=height.toFloat()
  if(w<=0||h<=0)return
  val trackWidth=if(compact)dp(12f) else dp(46f)
  val x=if(settings.right)w-dp(7f)-trackWidth else dp(7f)
  val top=dp(12f);val bottom=h-dp(12f)
  rect.set(x,top,x+trackWidth,bottom)
  val radius=trackWidth/2
  p.style=Paint.Style.FILL;p.shader=null
  if(settings.glowStyle in 1..2){
   val color=if(settings.glowStyle==1)0xff8edbff.toInt() else 0xffa98aff.toInt()
   p.color=(color and 0x00ffffff) or ((settings.glowIntensity.coerceIn(0,100)*110/100) shl 24)
   for(i in 3 downTo 1){val pad=dp(i*1.3f);c.drawRoundRect(x-pad,top-pad,x+trackWidth+pad,bottom+pad,radius+pad,radius+pad,p)}
  }
  p.color=0xf1293039.toInt();c.drawRoundRect(rect,radius,radius,p)
  val checkpoint=c.save();c.clipPath(Path().apply{addRoundRect(rect,radius,radius,Path.Direction.CW)})
  p.color=if(settings.cyan)0xff78dfff.toInt() else settings.fillColor
  val fillTop=bottom-(bottom-top)*shown
  c.drawRect(x,fillTop,x+trackWidth,bottom,p);c.restoreToCount(checkpoint)
  p.color=0x99ffffff.toInt();p.strokeWidth=dp(.8f);p.style=Paint.Style.STROKE;c.drawRoundRect(rect,radius,radius,p);p.style=Paint.Style.FILL
  if(!compact){
   val cx=x+trackWidth/2;val cy=bottom-dp(22f)
   p.color=if(fillTop<cy)0xff21262d.toInt() else Color.WHITE
   val speaker=Path().apply{moveTo(cx-dp(9f),cy-dp(3f));lineTo(cx-dp(5f),cy-dp(3f));lineTo(cx,cy-dp(7f));lineTo(cx,cy+dp(7f));lineTo(cx-dp(5f),cy+dp(3f));lineTo(cx-dp(9f),cy+dp(3f));close()}
   c.drawPath(speaker,p);p.style=Paint.Style.STROKE;p.strokeWidth=dp(1.7f);p.strokeCap=Paint.Cap.ROUND
   if(shown>.01f)c.drawArc(cx-dp(4f),cy-dp(7f),cx+dp(9f),cy+dp(7f),-57f,114f,false,p)
   p.style=Paint.Style.FILL
   if(settings.showPercent){p.textAlign=Paint.Align.CENTER;p.textSize=dp(10f);p.color=if(fillTop<top+dp(18f))0xff21262d.toInt() else Color.WHITE;c.drawText("${(target*100).roundToInt()}%",cx,top+dp(18f),p)}
  }
  if(!drew){drew=true;post{if(isAttachedToWindow)firstFrame()}}
 }
 override fun onTouchEvent(e:MotionEvent):Boolean{
  when(e.actionMasked){
   MotionEvent.ACTION_DOWN->{if(e.x<rect.left-dp(8f)||e.x>rect.right+dp(8f)||e.y<rect.top||e.y>rect.bottom)return false;dragging=true;compact=false;touching(true)}
   MotionEvent.ACTION_MOVE->{if(!dragging)return false}
   MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{if(!dragging)return false;dragging=false;touching(false);if(e.actionMasked==MotionEvent.ACTION_UP)performClick();return true}
   else->return false
  }
  val v=((rect.bottom-e.y)/rect.height().coerceAtLeast(1f)).coerceIn(0f,1f)
  if(settings.stepHaptics&&(v*15).roundToInt()!=(target*15).roundToInt())performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
  update(v,false);changed(v);return true
 }
 override fun performClick():Boolean{super.performClick();return true}
 override fun onInitializeAccessibilityNodeInfo(info:AccessibilityNodeInfo){
  super.onInitializeAccessibilityNodeInfo(info);info.className="android.widget.SeekBar";info.rangeInfo=AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_FLOAT,0f,1f,target);info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS)
 }
 override fun performAccessibilityAction(action:Int,args:android.os.Bundle?):Boolean{
  if(action==AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.id&&args!=null){val v=args.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE).coerceIn(0f,1f);update(v);changed(v);return true}
  return super.performAccessibilityAction(action,args)
 }
 override fun onDetachedFromWindow(){animation?.cancel();super.onDetachedFromWindow()}
}
