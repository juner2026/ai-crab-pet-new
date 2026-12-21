package com.juner2026.crabpet;
import android.app.Activity;
import android.os.Bundle;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
 private SharedPreferences prefs;
 private LinearLayout page;
 private TextView status;
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private int color(String s){return Color.parseColor(s);}
 private GradientDrawable rounded(String fill,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color(fill));g.setCornerRadius(dp(radius));return g;}
 private TextView text(String value,int size,String ink,boolean bold){TextView v=new TextView(this);v.setText(value);v.setTextSize(size);v.setTextColor(color(ink));v.setIncludeFontPadding(true);if(bold)v.setTypeface(Typeface.DEFAULT_BOLD);return v;}
 private void space(int n){View v=new View(this);page.addView(v,new LinearLayout.LayoutParams(-1,dp(n)));}
 private LinearLayout card(String fill){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(18),dp(14),dp(18),dp(14));l.setBackground(rounded(fill,22));page.addView(l,new LinearLayout.LayoutParams(-1,-2));return l;}
 private void option(LinearLayout parent,String title,String description,String key){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(9),0,dp(9));LinearLayout labels=new LinearLayout(this);labels.setOrientation(LinearLayout.VERTICAL);labels.addView(text(title,16,"#3E5268",true));labels.addView(text(description,12,"#657A90",false));row.addView(labels,new LinearLayout.LayoutParams(0,-2,1f));Switch sw=new Switch(this);sw.setContentDescription(title);sw.setChecked(prefs.getBoolean(key,true));sw.setOnCheckedChangeListener((button,on)->prefs.edit().putBoolean(key,on).apply());row.addView(sw);row.setOnClickListener(v->sw.toggle());parent.addView(row);}
 private void button(String label,String fill,String ink,View.OnClickListener click){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextSize(15);b.setTextColor(color(ink));b.setBackground(rounded(fill,17));b.setOnClickListener(click);page.addView(b,new LinearLayout.LayoutParams(-1,dp(52)));space(10);}
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 @Override public void onCreate(Bundle state){super.onCreate(state);prefs=getSharedPreferences("astra_pet",MODE_PRIVATE);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(color("#FFF8FA"));page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(22),dp(42),dp(22),dp(36));scroll.addView(page,new ScrollView.LayoutParams(-1,-2));
 page.addView(text("✦ 星星与小螃蟹",27,"#614A59",true));page.addView(text("LITTLE STAR  ×  LITTLE CRAB",12,"#98758A",false));space(24);
 LinearLayout crab=card("#FFE9E5");crab.addView(text("Claude  ·  小螃蟹",18,"#994F42",true));crab.addView(text("原版主角色，保留本地动作和触摸互动。",13,"#835E59",false));space(14);
 LinearLayout astra=card("#EAF5FF");astra.addView(text("Astra  ·  小白花",18,"#345E87",true));
 option(astra,"显示小白花","和小螃蟹一起出现在屏幕上","enabled");
 option(astra,"主动说话","空闲时约每20～45秒主动冒泡，关闭后仍回应触摸","chatter");
 option(astra,"双宠相遇互动","靠近时触发本地对话和彩蛋","interaction");
 option(astra,"圣诞帽","给小白花戴上红色圣诞帽","hat");space(16);
 LinearLayout tips=card("#FFF1E5");tips.addView(text("小白花互动指南",15,"#956444",true));tips.addView(text("轻戳：开心回应\n连续戳五次：转圈抗议\n拖动松手：随机撒娇\n靠近小螃蟹：触发双宠对话",13,"#896B58",false));space(16);
 LinearLayout permissions=card("#FFFFFF");status=text("检查悬浮窗权限中",14,"#576B82",true);permissions.addView(status);permissions.addView(text("双宠互动只使用本地预设，不需要模型 API。设置自动保存，主动说话开关即时读取，其他设置可重新启动桌宠后应用。",13,"#758197",false));space(18);
 button("授权悬浮窗","#FCE3ED","#88546B",v->openOverlaySettings());button("启动桌宠","#D4EAFF","#325F89",v->startPet());button("停止全部桌宠","#F0EDF2","#705F75",v->{boolean stopped=stopService(new Intent(this,PetService.class));toast(stopped?"已请求停止桌宠":"桌宠尚未运行");});
 TextView foot=text("为琳琳制作  ·  Astra  ♡  2.0 Beta 02",12,"#987C90",false);foot.setGravity(Gravity.CENTER);page.addView(foot);setContentView(scroll);}
 @Override protected void onResume(){super.onResume();if(status!=null)status.setText(Settings.canDrawOverlays(this)?"悬浮窗权限已开启":"需要授权悬浮窗才能显示桌宠");}
 private void openOverlaySettings(){try{startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}catch(ActivityNotFoundException e){toast("请在系统设置中开启显示在其他应用上层权限");}}
 private void startPet(){if(!Settings.canDrawOverlays(this)){toast("请先开启悬浮窗权限");return;}try{startForegroundService(new Intent(this,PetService.class));toast("已发送启动请求");}catch(RuntimeException e){android.util.Log.e("DualPets","Start failed",e);toast("启动失败，请检查系统权限");}}
}
