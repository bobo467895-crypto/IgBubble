package com.igbubble;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.List;
import org.json.JSONArray;

public class MainActivity extends Activity {
  LinearLayout box; String sel;
  int dp(int v){ return Ui.dp(this,v); }

  @Override protected void onCreate(Bundle b){
    super.onCreate(b);
    if(Build.VERSION.SDK_INT>=33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
    ScrollView sv=new ScrollView(this); sv.setBackgroundColor(0xFFFFF5F9);
    box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(16),dp(16),dp(16),dp(24));
    sv.addView(box); setContentView(sv);
  }
  @Override protected void onResume(){ super.onResume(); render(); }
  @Override public void onBackPressed(){ if(sel!=null){ sel=null; render(); } else super.onBackPressed(); }

  View btn(String t,Runnable a){
    Button b=new Button(this); b.setText(t); b.setTextColor(Color.WHITE); b.setAllCaps(false);
    GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,Ui.IG); g.setCornerRadius(80);
    b.setBackground(g); b.setOnClickListener(v->a.run());
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,dp(8),0,0); b.setLayoutParams(lp);
    return b;
  }
  
  boolean isNotifEnabled() {
    try {
      String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
      return flat != null && flat.contains(getPackageName());
    } catch(Exception e) { return false; }
  }

  void render(){ box.removeAllViews(); if(sel==null) list(); else chat(); }

  void list(){
    box.addView(Ui.tv(this,"IG Bubble",22,Ui.PINK,true));
    
    if(!Settings.canDrawOverlays(this))
      box.addView(btn("1) العرض فوق التطبيقات",()->startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())))));
    
    if(!isNotifEnabled())
      box.addView(btn("2) الوصول إلى الإشعارات",()->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))));
    
    box.addView(btn("3) تشغيل الفقاعة",()->{
      if(!Settings.canDrawOverlays(this)){ Toast.makeText(this,"فعّل الخطوة 1 أولاً",Toast.LENGTH_SHORT).show(); return; }
      startForegroundService(new Intent(this,BubbleService.class));
    }));
    
    LinearLayout hd=new LinearLayout(this); hd.setGravity(Gravity.CENTER_VERTICAL); hd.setPadding(0,dp(20),0,dp(8));
    hd.addView(Ui.tv(this,"السجل",18,0xFF111111,true),new LinearLayout.LayoutParams(0,-2,1));
    TextView del=Ui.tv(this,"حذف الكل",14,Ui.PINK,true);
    del.setOnClickListener(v->{ Store.deleteAll(this); BubbleService s=BubbleService.inst; if(s!=null) s.sync(); render(); });
    hd.addView(del); box.addView(hd);
    List<String> ps=Store.people(this);
    if(ps.isEmpty()){ box.addView(Ui.tv(this,"لا توجد رسائل بعد",14,0xFF888888,false)); return; }
    for(String k:ps){
      JSONArray a=Store.msgs(this,k);
      String lm=a.length()>0?a.optJSONObject(a.length()-1).optString("x"):"";
      LinearLayout r=new LinearLayout(this); r.setGravity(Gravity.CENTER_VERTICAL); r.setPadding(0,dp(8),0,dp(8));
      r.addView(Ui.avatar(this,k,dp(48)),new LinearLayout.LayoutParams(dp(48),dp(48)));
      LinearLayout c=new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
      c.addView(Ui.tv(this,k,16,0xFF111111,true));
      TextView t=Ui.tv(this,lm,13,0xFF777777,false); t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END); c.addView(t);
      LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(0,-2,1); cl.setMargins(dp(12),0,0,0); r.addView(c,cl);
      r.setOnClickListener(v->{ sel=k; render(); });
      box.addView(r);
    }
  }

  void chat(){
    TextView back=Ui.tv(this,"← رجوع",16,Ui.PINK,true);
    back.setOnClickListener(v->{ sel=null; render(); }); box.addView(back);
    LinearLayout hd=new LinearLayout(this); hd.setGravity(Gravity.CENTER_VERTICAL); hd.setPadding(0,dp(12),0,dp(12));
    hd.addView(Ui.avatar(this,sel,dp(48)),new LinearLayout.LayoutParams(dp(48),dp(48)));
    LinearLayout.LayoutParams nl=new LinearLayout.LayoutParams(0,-2,1); nl.setMargins(dp(12),0,dp(12),0);
    hd.addView(Ui.tv(this,sel,18,0xFF111111,true),nl);
    TextView del=Ui.tv(this,"حذف",14,Ui.PINK,true);
    del.setOnClickListener(v->{ Store.delete(this,sel); BubbleService s=BubbleService.inst; if(s!=null) s.sync(); sel=null; render(); });
    hd.addView(del); box.addView(hd);
    LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
    Ui.fill(this,l,Store.msgs(this,sel),sel,()->chatReload(l));
    box.addView(l);
  }
  void chatReload(LinearLayout l){
    l.removeAllViews();
    Ui.fill(this,l,Store.msgs(this,sel),sel,()->chatReload(l));
  }
}
