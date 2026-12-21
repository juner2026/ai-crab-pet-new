package com.juner2026.crabpet;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

public final class AstraBubble {
 private final Context context;
 private final WindowManager wm;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final Runnable dismiss=this::hide;
 private TextView bubble;
 private WindowManager.LayoutParams params;
 private int anchorX,anchorY;
 public AstraBubble(Context c){context=c;wm=(WindowManager)c.getSystemService(Context.WINDOW_SERVICE);}
 private int dp(int n){return Math.round(n*context.getResources().getDisplayMetrics().density);}
 private int width(){return context.getResources().getDisplayMetrics().widthPixels;}
 private int height(){return context.getResources().getDisplayMetrics().heightPixels;}
 private TextView createView(){
  TextView t=new TextView(context);
  t.setTextColor(Color.rgb(42,65,87));
  t.setTextSize(13f);
  t.setGravity(Gravity.CENTER);
  t.setMaxLines(3);
  t.setEllipsize(TextUtils.TruncateAt.END);
  t.setMaxWidth(Math.min(dp(188),Math.max(dp(50),width()-dp(16))));
  t.setPadding(dp(13),dp(8),dp(13),dp(8));
  t.setIncludeFontPadding(false);
  GradientDrawable bg=new GradientDrawable();
  bg.setColor(Color.argb(244,245,251,255));
  bg.setStroke(Math.max(1,dp(1)),Color.rgb(139,199,241));
  bg.setCornerRadius(dp(17));
  t.setBackground(bg);
  t.setElevation(dp(2));
  return t;
 }
 public void show(String text,int x,int y,long duration){
  if(TextUtils.isEmpty(text)||wm==null||!Settings.canDrawOverlays(context))return;
  handler.removeCallbacks(dismiss);
  anchorX=x;anchorY=y;
  if(bubble==null){
   bubble=createView();
   params=new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
   params.gravity=Gravity.TOP|Gravity.LEFT;
   params.alpha=0.76f;
  }
  bubble.setText(text);
  measurePosition();
  try{
   if(bubble.isAttachedToWindow())wm.updateViewLayout(bubble,params);else wm.addView(bubble,params);
   handler.postDelayed(dismiss,Math.max(1000L,Math.min(duration,9000L)));
  }catch(RuntimeException e){android.util.Log.w("AstraBubble","Cannot show bubble",e);hide();}
 }
 private void measurePosition(){
  if(bubble==null||params==null)return;
  int spec=View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED);
  bubble.measure(spec,spec);
  int w=bubble.getMeasuredWidth(),h=bubble.getMeasuredHeight();
  int margin=dp(6);
  params.x=Math.max(margin,Math.min(anchorX-w/2,width()-w-margin));
  int above=anchorY-dp(42)-h;
  int desired=above<dp(28)?anchorY+dp(42):above;
  params.y=Math.max(margin,Math.min(desired,height()-h-margin));
 }
 public void follow(int x,int y){
  if(bubble==null||!bubble.isAttachedToWindow())return;
  if(anchorX==x&&anchorY==y)return;
  anchorX=x;anchorY=y;measurePosition();
  try{wm.updateViewLayout(bubble,params);}catch(RuntimeException e){hide();}
 }
 public boolean isVisible(){return bubble!=null&&bubble.isAttachedToWindow();}
 public void hide(){
  handler.removeCallbacks(dismiss);
  TextView old=bubble;bubble=null;params=null;
  if(old!=null)try{wm.removeViewImmediate(old);}catch(IllegalArgumentException ignored){}
 }
 public void destroy(){hide();handler.removeCallbacksAndMessages(null);}
}
