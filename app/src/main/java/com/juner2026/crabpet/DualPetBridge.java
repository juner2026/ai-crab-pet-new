package com.juner2026.crabpet;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.view.MotionEvent;

public final class DualPetBridge implements AstraCoordinator.CrabHost {
 public interface Speaker { void say(String text); }
 private final SharedPreferences prefs;
 private final AstraCoordinator coordinator;
 private final int[] position=new int[2];
 private View crab;
 private Speaker speaker;
 private boolean touching,closed;

 public DualPetBridge(Context context,View crabView,Speaker callback){
  crab=crabView;
  speaker=callback;
  prefs=context.getSharedPreferences("astra_pet",Context.MODE_PRIVATE);
  coordinator=new AstraCoordinator(context,this);
 }

 public boolean start(){
  if(closed)return false;
  if(!prefs.getBoolean("enabled",true)){coordinator.destroy();return false;}
  boolean ok=coordinator.start();
  if(ok){
   coordinator.setHat(prefs.getBoolean("hat",true));
   coordinator.setInteraction(prefs.getBoolean("interaction",true));
  }
  return ok;
 }

 public void refresh(){if(!closed)start();}
 public void bind(View view){crab=view;touching=false;}
 public void observeTouch(MotionEvent event){
  if(closed||event==null)return;
  switch(event.getActionMasked()){
   case MotionEvent.ACTION_DOWN:touching=true;break;
   case MotionEvent.ACTION_UP:
   case MotionEvent.ACTION_CANCEL:touching=false;break;
  }
 }

 @Override public int crabX(){
  if(!crabVisible())return -1;
  crab.getLocationOnScreen(position);
  return position[0]+crab.getWidth()/2;
 }
 @Override public int crabY(){
  if(!crabVisible())return -1;
  crab.getLocationOnScreen(position);
  return position[1]+crab.getHeight()/2;
 }
 @Override public boolean crabVisible(){
  return !closed&&crab!=null&&crab.isAttachedToWindow()&&crab.isShown()&&crab.getAlpha()>0.1f&&crab.getWidth()>0&&crab.getHeight()>0;
 }
 @Override public boolean crabDragging(){return touching;}
 @Override public void crabSay(String text){
  if(crabVisible()&&speaker!=null&&!touching)speaker.say(text);
 }
 public void pause(boolean value){if(!closed)coordinator.pause(value);}
 public void screenChanged(){if(!closed)coordinator.onScreenChanged();}
 public void destroy(){
  if(closed)return;
  closed=true;touching=false;
  coordinator.destroy();
  crab=null;speaker=null;
 }
}
