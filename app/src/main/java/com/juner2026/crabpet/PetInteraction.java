package com.juner2026.crabpet;
import android.os.SystemClock;
import java.util.Random;

public final class PetInteraction {
 public interface Listener {
  void onEncounter(String crabLine,String astraLine,String astraAction);
 }
 private static final long COOLDOWN_MS=90000L;
 private static final String[][] SCENES={
  {"你来干什么？","来陪小猫。","happy"},
  {"你挡路啦！","那我转个圈。","spin"},
  {"你也在等她？","嗯，一起等。","idle"},
  {"比比谁更帅？","墨镜拿来。","cool"},
  {"你的腿好短。","至少这次跟上了！","happy"},
  {"一起打个盹？","给我留个位置。","sleep"},
  {"今天谁值班？","我来，你休息。","happy"},
  {"你头上是什么？","小猫送的圣诞帽。","happy"},
  {"借我一点位置。","靠过来吧。","idle"},
  {"又碰见你啦！","好巧呀。","happy"},
  {"你会跳舞吗？","看好了！","spin"},
  {"我们一起散步？","好呀，慢一点。","walk"}
 };
 private final Random random=new Random();
 private final Listener listener;
 private final float enterDistance,exitDistance;
 private boolean enabled=true,near=false;
 private long lastEncounter=-COOLDOWN_MS;
 private int previous=-1;
 public PetInteraction(float density,Listener callback){
  listener=callback;
  float d=Math.max(0.5f,density);
  enterDistance=96f*d;
  exitDistance=142f*d;
 }
 public void setEnabled(boolean value){enabled=value;if(!value)near=false;}
 public boolean isEnabled(){return enabled;}
 public void reset(){near=false;}
 public void update(int cx,int cy,int ax,int ay,boolean crabDragging,boolean astraDragging,boolean bothVisible){
  if(!enabled||!bothVisible){near=false;return;}
  if(cx<0||cy<0||ax<0||ay<0)return;
  double distance=Math.hypot((double)cx-ax,(double)cy-ay);
  if(distance>=exitDistance){near=false;return;}
  if(crabDragging||astraDragging||near||distance>enterDistance)return;
  near=true;
  long now=SystemClock.elapsedRealtime();
  if(now-lastEncounter<COOLDOWN_MS||listener==null)return;
  lastEncounter=now;
  int index;
  do{index=random.nextInt(SCENES.length);}while(index==previous&&SCENES.length>1);
  previous=index;
  String[] scene=SCENES[index];
  listener.onEncounter(scene[0],scene[1],scene[2]);
 }
}
