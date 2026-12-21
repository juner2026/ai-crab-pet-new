package com.juner2026.crabpet;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.view.animation.AccelerateDecelerateInterpolator;
import java.util.Random;

public final class AstraWalker {
 private final Context context;
 private final AstraOverlay overlay;
 private final Random random=new Random();
 private ValueAnimator animator;
 private int lastX,lastY;
 public AstraWalker(Context c,AstraOverlay pet){context=c;overlay=pet;}
 private int dp(int n){return Math.round(n*context.getResources().getDisplayMetrics().density);}
 public boolean isWalking(){return animator!=null;}
 public boolean walk(){
  if(animator!=null||!overlay.isReady()||overlay.isDragging())return false;
  int screen=context.getResources().getDisplayMetrics().widthPixels;
  int size=dp(88),half=size/2;
  int start=overlay.centerX()-half;
  int top=overlay.centerY()-half;
  int margin=dp(5);
  int max=screen-size-margin;
  if(max<=margin)return false;
  boolean right=random.nextBoolean();
  int distance=dp(32+random.nextInt(65));
  if(start-margin<dp(24))right=true;
  if(max-start<dp(24))right=false;
  int end=Math.max(margin,Math.min(max,start+(right?distance:-distance)));
  if(Math.abs(end-start)<dp(8))return false;
  lastX=start;lastY=top;
  ValueAnimator a=ValueAnimator.ofInt(start,end);
  animator=a;
  a.setDuration(2560L+640L*random.nextInt(3));
  a.setInterpolator(new AccelerateDecelerateInterpolator());
  a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener(){
   @Override public void onAnimationUpdate(ValueAnimator value){
    if(animator!=value)return;
    if(!overlay.isReady()||overlay.isDragging()){cancel();return;}
    if(Math.abs(overlay.centerX()-half-lastX)>dp(2)||Math.abs(overlay.centerY()-half-lastY)>dp(2)){cancel();return;}
    int x=(Integer)value.getAnimatedValue();
    if(x!=lastX){overlay.moveTo(x,top);lastX=x;}
   }
  });
  a.addListener(new AnimatorListenerAdapter(){
   @Override public void onAnimationEnd(Animator value){
    if(animator!=value)return;
    animator=null;
    if(overlay.isReady()&&!overlay.isDragging()){
     overlay.savePosition();overlay.act("idle");
    }
   }
  });
  overlay.act("walk");a.start();return true;
 }
 public void cancel(){
  ValueAnimator old=animator;animator=null;
  if(old==null)return;
  old.removeAllUpdateListeners();old.removeAllListeners();old.cancel();
  if(overlay.isReady()&&!overlay.isDragging())overlay.savePosition();
 }
 public void destroy(){cancel();}
}
