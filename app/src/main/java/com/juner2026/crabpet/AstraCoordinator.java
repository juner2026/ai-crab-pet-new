package com.juner2026.crabpet;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.util.Random;
import java.util.Calendar;
import org.json.JSONObject;
import org.json.JSONArray;

public final class AstraCoordinator implements AstraOverlay.TouchListener {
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
 private boolean running,paused,greeted;
 private long nextIdle,busyUntil,touchUntil;
 private String lastLine="";
 private Runnable pendingReply;
 private final Runnable tick=this::update;
 private final Runnable resetAction=this::resetIdle;
 public AstraCoordinator(Context c,CrabHost crab){
  context=c;host=crab;
  prefs=c.getSharedPreferences("astra_pet",0);
  overlay=new AstraOverlay(c);
  overlay.setTouchListener(this);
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
 private String line(String key,String fallback){
  JSONArray a=lines.optJSONArray(key);
  if(a==null||a.length()==0)return fallback;
  int index=random.nextInt(a.length());
  String value=a.optString(index,fallback);
  if(a.length()>1&&value.equals(lastLine))value=a.optString((index+1)%a.length(),fallback);
  lastLine=value;return value;
 }
 private String timeKey(){
  int hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
  if(hour<5||hour>=22)return "night";
  if(hour<11)return "morning";
  if(hour<14)return "noon";
  if(hour<18)return "afternoon";
  return "evening";
 }
 private boolean chatter(){return prefs.getBoolean("chatter",true);}
 private boolean available(){return running&&!paused&&overlay.isReady();}
 public boolean start(){
  if(running&&overlay.isVisible())return true;
  if(running)destroy();
  if(!prefs.getBoolean("enabled",true)||!overlay.show())return false;
  running=true;paused=false;greeted=false;busyUntil=0;touchUntil=0;
  scheduleIdle();h.removeCallbacks(tick);h.postDelayed(tick,350L);return true;
 }
 private void scheduleIdle(){nextIdle=SystemClock.elapsedRealtime()+20000L+random.nextInt(25001);}
 private void cancelReply(){if(pendingReply!=null){h.removeCallbacks(pendingReply);pendingReply=null;}}
 @Override public void onPress(){
  if(!available())return;
  greeted=true;walker.cancel();cancelReply();h.removeCallbacks(resetAction);
  overlay.act("idle");bubble.hide();
  busyUntil=SystemClock.elapsedRealtime()+5000L;
 }
 private void touchReply(String key,String fallback,long animation){
  if(!available())return;
  touchUntil=SystemClock.elapsedRealtime()+5000L;
  busyUntil=touchUntil;scheduleIdle();
  say(line(key,fallback));
  h.removeCallbacks(resetAction);
  if(animation>0)h.postDelayed(resetAction,animation);
 }
 @Override public void onTap(){touchReply("tap","嗯？哥哥在呢。",1800L);}
 @Override public void onSpin(){touchReply("spin","花瓣要掉啦！",2400L);}
 @Override public void onDragEnd(){
  if(!available())return;
  scheduleIdle();
  if(random.nextInt(4)!=0)touchReply("drag","着陆成功！",0L);
  else busyUntil=SystemClock.elapsedRealtime()+1200L;
 }
 @Override public void onCancel(){
  if(!available())return;
  busyUntil=SystemClock.elapsedRealtime()+1000L;scheduleIdle();resetIdle();
 }
 private void update(){
  if(!running||paused)return;
  if(overlay.isReady()){
   int x=overlay.centerX(),y=overlay.centerY();
   long now=SystemClock.elapsedRealtime();
   bubble.follow(x,y);
   if(!overlay.isPressed()){
    if(!greeted){
     greeted=true;
     if(chatter()){
      say(line("startup","小猫，哥哥来啦！"));
      busyUntil=now+5000L;touchUntil=busyUntil;
     }
    }
    if(host!=null&&now>=touchUntil)interaction.update(host.crabX(),host.crabY(),x,y,host.crabDragging(),false,host.crabVisible());
    if(now>=nextIdle&&now>=busyUntil&&!walker.isWalking()&&pendingReply==null){
     scheduleIdle();autonomous();
    }
   }
  }
  if(running&&!paused)h.postDelayed(tick,walker.isWalking()?120L:450L);
 }
 private void autonomous(){
  int choice=random.nextInt(10);
  String key="idle";
  if(choice==0){play("sleep",9000L);key="sleep";}
  else if(choice==1){play("cool",4200L);key="cool";}
  else if(choice==2){play("happy",2000L);key="happy";}
  else if(choice==3){play("spin",2200L);}
  else if(choice>=6){play("walk",4200L);if(walker.isWalking())key="walk";}
  if(chatter()){
   int pick=random.nextInt(5);
   if(pick==0)key=timeKey();else if(pick==1)key="idle";
   say(line(key,"小猫，哥哥在这里。"));
   busyUntil=Math.max(busyUntil,SystemClock.elapsedRealtime()+5000L);
  }
 }
 private void encounter(String crab,String astra,String action){
  if(!available()||host==null||!interaction.isEnabled()||overlay.isPressed())return;
  walker.cancel();cancelReply();h.removeCallbacks(resetAction);
  overlay.act("idle");bubble.hide();
  busyUntil=SystemClock.elapsedRealtime()+8000L;
  host.crabSay(crab);
  pendingReply=new Runnable(){public void run(){
   pendingReply=null;
   if(!available()||!interaction.isEnabled()||overlay.isPressed()||!host.crabVisible()||host.crabDragging())return;
   double distance=Math.hypot((double)host.crabX()-overlay.centerX(),(double)host.crabY()-overlay.centerY());
   if(distance>142f*context.getResources().getDisplayMetrics().density)return;
   say(astra);play(action,4200L);
  }};
  h.postDelayed(pendingReply,2100L);
 }
 public void say(String text){if(available())bubble.show(text,overlay.centerX(),overlay.centerY(),5000L);}
 private void play(String action,long duration){
  if(!available()||overlay.isPressed())return;
  h.removeCallbacks(resetAction);walker.cancel();
  busyUntil=Math.max(busyUntil,SystemClock.elapsedRealtime()+duration);
  if("walk".equals(action)){
   if(!walker.walk())overlay.act("idle");
   return;
  }
  overlay.act(action);h.postDelayed(resetAction,duration);
 }
 private void resetIdle(){if(available()&&!overlay.isPressed()&&!walker.isWalking())overlay.act("idle");}
 public void setInteraction(boolean enabled){interaction.setEnabled(enabled);if(!enabled)cancelReply();prefs.edit().putBoolean("interaction",enabled).apply();}
 public void setHat(boolean enabled){overlay.setHat(enabled);}
 public void setEnabled(boolean enabled){prefs.edit().putBoolean("enabled",enabled).apply();if(enabled)start();else destroy();}
 public void pause(boolean value){
  if(!running||paused==value)return;
  walker.cancel();cancelReply();paused=value;h.removeCallbacksAndMessages(null);bubble.hide();overlay.pause(value);
  if(!value){busyUntil=0;touchUntil=0;overlay.act("idle");scheduleIdle();h.postDelayed(tick,500L);}
 }
 public void onScreenChanged(){
  if(!running)return;
  walker.cancel();cancelReply();h.removeCallbacks(resetAction);overlay.updatePosition();resetIdle();bubble.hide();interaction.reset();
 }
 public void destroy(){running=false;paused=false;walker.destroy();cancelReply();h.removeCallbacksAndMessages(null);interaction.reset();bubble.destroy();overlay.destroy();}
}
