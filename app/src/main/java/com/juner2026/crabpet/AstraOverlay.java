package com.juner2026.crabpet;
import android.content.*;
import android.graphics.*;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.*;
import android.webkit.*;
import org.json.JSONObject;
public final class AstraOverlay {
 private final Context c;
 private final WindowManager wm;
 private final SharedPreferences prefs;
 private WebView web;
 private WindowManager.LayoutParams lp;
 private float dx,dy;
 private int sx,sy,taps;
 private long lastTap;
 private boolean dragging,ready,paused;
 private String mode="idle";
 public AstraOverlay(Context context){c=context;wm=(WindowManager)c.getSystemService(Context.WINDOW_SERVICE);prefs=c.getSharedPreferences("astra_pet",0);}
 private int dp(int n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
 private int width(){return c.getResources().getDisplayMetrics().widthPixels;}
 private int height(){return c.getResources().getDisplayMetrics().heightPixels;}
 private void clamp(){lp.x=Math.max(0,Math.min(lp.x,width()-lp.width));lp.y=Math.max(0,Math.min(lp.y,height()-lp.height));}
 public boolean show(){
 if(web!=null)return true;
 if(!Settings.canDrawOverlays(c)||wm==null)return false;
 web=new WebView(c);ready=false;paused=false;mode="idle";
 web.setBackgroundColor(Color.TRANSPARENT);
 web.setVerticalScrollBarEnabled(false);web.setHorizontalScrollBarEnabled(false);
 WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setBlockNetworkLoads(true);
 web.setWebViewClient(new WebViewClient(){public void onPageFinished(WebView v,String url){if(v!=web)return;ready=true;js("hat("+prefs.getBoolean("hat",true)+")");act(mode);js("pause("+paused+")");}});
 int size=dp(88);
 lp=new WindowManager.LayoutParams(size,size,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
 lp.gravity=Gravity.TOP|Gravity.LEFT;lp.x=prefs.getInt("x",width()-size-dp(24));lp.y=prefs.getInt("y",height()/2);clamp();
 web.setOnTouchListener(this::touch);
 try{wm.addView(web,lp);web.loadUrl("file:///android_asset/astra_view/index.html");return true;}catch(RuntimeException e){android.util.Log.e("AstraOverlay","attach failed",e);destroy();return false;}
 }
 private boolean touch(View v,MotionEvent e){
 if(lp==null||paused)return true;
 switch(e.getActionMasked()){
 case MotionEvent.ACTION_DOWN:dx=e.getRawX();dy=e.getRawY();sx=lp.x;sy=lp.y;dragging=false;break;
 case MotionEvent.ACTION_MOVE:
 float x=e.getRawX()-dx,y=e.getRawY()-dy;
 if(!dragging&&Math.hypot(x,y)>ViewConfiguration.get(c).getScaledTouchSlop()){dragging=true;taps=0;act("drag");}
 if(dragging){lp.x=sx+Math.round(x);lp.y=sy+Math.round(y);updatePosition();}break;
 case MotionEvent.ACTION_UP:
 if(dragging){savePosition();act("idle");}else{v.performClick();long now=SystemClock.uptimeMillis();taps=now-lastTap>650?1:taps+1;lastTap=now;if(taps>=5){taps=0;act("spin");}else act("happy");}dragging=false;break;
 case MotionEvent.ACTION_CANCEL:dragging=false;act("idle");break;
 }return true;}
 public void updatePosition(){if(web==null||lp==null)return;clamp();if(web.isAttachedToWindow())try{wm.updateViewLayout(web,lp);}catch(IllegalArgumentException e){destroy();}}
 public void moveTo(int x,int y){if(lp==null||dragging)return;lp.x=x;lp.y=y;updatePosition();}
 public void savePosition(){if(lp!=null)prefs.edit().putInt("x",lp.x).putInt("y",lp.y).apply();}
 private void js(String call){if(web!=null&&ready)web.evaluateJavascript("if(window.Astra)window.Astra."+call+";",null);}
 public void act(String action){if(action==null)return;mode=action;js("act("+JSONObject.quote(action)+")");}
 public void setHat(boolean on){prefs.edit().putBoolean("hat",on).apply();js("hat("+on+")");}
 public void pause(boolean on){paused=on;if(web==null)return;if(!on)web.onResume();js("pause("+on+")");if(on)web.onPause();}
 public int centerX(){return lp==null?-1:lp.x+lp.width/2;}
 public int centerY(){return lp==null?-1:lp.y+lp.height/2;}
 public boolean isDragging(){return dragging;}
 public boolean isVisible(){return web!=null&&web.isAttachedToWindow();}
 public boolean isReady(){return ready&&isVisible()&&!paused;}
 public void destroy(){WebView v=web;if(v==null)return;savePosition();ready=false;dragging=false;paused=false;web=null;lp=null;v.setOnTouchListener(null);v.stopLoading();try{wm.removeViewImmediate(v);}catch(IllegalArgumentException ignored){}v.destroy();}
}
