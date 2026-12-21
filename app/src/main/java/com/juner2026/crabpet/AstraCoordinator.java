package com.juner2026.crabpet;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.util.Random;
import org.json.JSONObject;
import org.json.JSONArray;

public final class AstraCoordinator {
 public interface CrabHost {
  int crabX();
  int crabY();
  boolean crabVisible();
  boolean crabDragging();
  void crabSay(String text);
 }
 private final Context context;
 private final CrabHost host;
 private final AstraOverlay overlay;
 private final AstraWalker walker;
 private final AstraBubble bubble;
 private final PetInteraction interaction;
 private final SharedPreferences prefs;
 private final Handler h=new Handler(Looper.getMainLooper());
 private final Random random=new Random();
 private JSONObject lines=new JSONObject();
 private boolean running,paused;
 private long nextIdle,busyUntil;
 private Runnable pendingReply;
 private final Runnable tick=this::update;
 private final Runnable resetAction=this::resetIdle;
 public AstraCoordinator(Context c,CrabHost crab){
  context=c;host=crab;
  prefs=c.getSharedPreferences("astra_pet",0);
  overlay=new AstraOverlay(c);
  walker=new AstraWalker(c,overlay);
  bubble=new AstraBubble(c);
  interaction=new PetInteraction(c.getResources().getDisplayMetrics().density,this::encounter);
  interaction.setEnabled(prefs.getBoolean("interaction",true));
  loadLines();
 }
 private void loadLines(){
  try(InputStream in=context.getAssets().open("astra_view/dialogues.json");ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] data=new byte[1024];int n;
   while((n=in.read(data))!=-1)out.write(data,0,n);
   lines=new JSONObject(out.toString("UTF-8"));
  }catch(Exception e){android.util.Log.w("AstraCoordinator","Using fallback dialogue",e);}
 }
 private String line(String key,String fallback){JSONArray a=lines.optJSONArray(key);if(a==null||a.length()==0)return fallback;return a.optString(random.nextInt(a.length()),fallback);}
 public boolean start(){
  if(running&&overlay.isVisible())return true;
  if(running)destroy();
  if(!prefs.getBoolean("enabled",true)||!overlay.show())return false;
  running=true;paused=false;busyUntil=0;
  scheduleIdle();h.removeCallbacks(tick);h.postDelayed(tick,600L);return true;
 }
 private void scheduleIdle(){nextIdle=SystemClock.elapsedRealtime()+45000L+random.nextInt(75001);}
 private void cancelReply(){if(pendingReply!=null){h.removeCallbacks(pendingReply);pendingReply=null;}}
 private void update(){
  if(!running||paused)return;
  if(overlay.isReady()){
   int x=overlay.centerX(),y=overlay.centerY();
   bubble.follow(x,y);
   if(overlay.isDragging()){
    walker.cancel();cancelReply();h.removeCallbacks(resetAction);
    busyUntil=SystemClock.elapsedRealtime()+2200L;
   }
   if(host!=null)interaction.update(host.crabX(),host.crabY(),x,y,host.crabDragging(),overlay.isDragging(),host.crabVisible());
   long now=SystemClock.elapsedRealtime();
   if(now>=nextIdle&&now>=busyUntil&&!overlay.isDragging()&&!walker.isWalking()){
    scheduleIdle();int choice=random.nextInt(8);
    if(choice==0){play("sleep",12000L);say(line("sleep","打个小盹。"));}
    else if(choice==1){play("cool",4200L);say("今天也很帅。");}
    else if(choice==2){play("happy",2000L);say(line("happy","抓到一只小猫！"));}
    else if(choice==3){say(line("idle","在这里陪你。"));}
    else if(choice==4){play("spin",2000L);}
    else{play("walk",4200L);}
   }
  }
  if(running&&!paused)h.postDelayed(tick,walker.isWalking()?120L:450L);
 }
 private void encounter(String crab,String astra,String action){
  if(!running||paused||host==null||!interaction.isEnabled())return;
  walker.cancel();cancelReply();h.removeCallbacks(resetAction);
  overlay.act("idle");bubble.hide();
  busyUntil=SystemClock.elapsedRealtime()+8000L;
  host.crabSay(crab);
  pendingReply=new Runnable(){public void run(){
   pendingReply=null;
   if(!running||paused||!interaction.isEnabled()||!overlay.isReady()||overlay.isDragging()||!host.crabVisible()||host.crabDragging())return;
   double distance=Math.hypot((double)host.crabX()-overlay.centerX(),(double)host.crabY()-overlay.centerY());
   if(distance>142f*context.getResources().getDisplayMetrics().density)return;
   say(astra);play(action,4200L);
  }};
  h.postDelayed(pendingReply,2100L);
 }
 public void say(String text){if(running&&!paused&&overlay.isReady())bubble.show(text,overlay.centerX(),overlay.centerY(),3400L);}
 private void play(String action,long duration){
  if(!running||paused||overlay.isDragging()||!overlay.isReady())return;
  h.removeCallbacks(resetAction);walker.cancel();
  busyUntil=Math.max(busyUntil,SystemClock.elapsedRealtime()+duration);
  if("walk".equals(action)){
   if(!walker.walk())overlay.act("idle");
   return;
  }
  overlay.act(action);h.postDelayed(resetAction,duration);
 }
 private void resetIdle(){if(running&&!paused&&!overlay.isDragging()&&!walker.isWalking())overlay.act("idle");}
 public void setInteraction(boolean enabled){interaction.setEnabled(enabled);if(!enabled)cancelReply();prefs.edit().putBoolean("interaction",enabled).apply();}
 public void setHat(boolean enabled){overlay.setHat(enabled);}
 public void setEnabled(boolean enabled){prefs.edit().putBoolean("enabled",enabled).apply();if(enabled)start();else destroy();}
 public void pause(boolean value){
  if(!running||paused==value)return;
  walker.cancel();cancelReply();paused=value;h.removeCallbacksAndMessages(null);bubble.hide();overlay.pause(value);
  if(!value){busyUntil=0;overlay.act("idle");scheduleIdle();h.postDelayed(tick,500L);}
 }
 public void onScreenChanged(){
  if(!running)return;
  walker.cancel();cancelReply();h.removeCallbacks(resetAction);overlay.updatePosition();resetIdle();bubble.hide();interaction.reset();
 }
 public void destroy(){running=false;paused=false;walker.destroy();cancelReply();h.removeCallbacksAndMessages(null);interaction.reset();bubble.destroy();overlay.destroy();}
}
