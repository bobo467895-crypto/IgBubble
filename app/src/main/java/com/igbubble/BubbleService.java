package com.igbubble;
import android.animation.ValueAnimator;
import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.util.DisplayMetrics;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class BubbleService extends Service {
  static BubbleService inst;
  WindowManager wm; WindowManager.LayoutParams bp, pp, xp;
  FrameLayout bubble; TextView badge, xv; LinearLayout panel, list; ScrollView scroll;
  boolean open; int size;
  Handler h=new Handler(Looper.getMainLooper());
  static final int PINK=0xFFDD2A7B;
  static final int[] IG={0xFFF58529,0xFFDD2A7B,0xFF8134AF};

  int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density); }
  DisplayMetrics dm(){ return getResources().getDisplayMetrics(); }
  TextView tv(String s,int sp,int c,boolean bold){
    TextView t=new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(c);
    if(bold) t.setTypeface(null,Typeface.BOLD); return t;
  }
  @Override public IBinder onBind(Intent i){ return null; }

  @Override public int onStartCommand(Intent i,int f,int id){
    if(inst==null){
      inst=this;
      NotificationChannel ch=new NotificationChannel("b","Bubble",NotificationManager.IMPORTANCE_MIN);
      getSystemService(NotificationManager.class).createNotificationChannel(ch);
      startForeground(1,new Notification.Builder(this,"b").setSmallIcon(android.R.drawable.sym_action_chat).setContentTitle("IG Bubble").build());
      build();
    }
    return START_STICKY;
  }

  void build(){
    wm=(WindowManager)getSystemService(WINDOW_SERVICE);
    size=dp(60);
    int T=WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, NF=WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;

    xv=tv("✕",22,Color.WHITE,false); xv.setGravity(Gravity.CENTER);
    GradientDrawable xg=new GradientDrawable(); xg.setShape(GradientDrawable.OVAL); xg.setColor(0xCC000000);
    xv.setBackground(xg); xv.setVisibility(View.GONE);
    xp=new WindowManager.LayoutParams(dp(56),dp(56),T,NF|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT);
    xp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL; xp.y=dp(48);
    wm.addView(xv,xp);

    bubble=new FrameLayout(this);
    TextView ic=tv("💬",26,Color.WHITE,false); ic.setGravity(Gravity.CENTER);
    GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,IG); bg.setShape(GradientDrawable.OVAL);
    ic.setBackground(bg);
    bubble.addView(ic,new FrameLayout.LayoutParams(size,size));
    badge=tv("0",11,Color.WHITE,true); badge.setGravity(Gravity.CENTER);
    GradientDrawable bd=new GradientDrawable(); bd.setShape(GradientDrawable.OVAL); bd.setColor(0xFFFF3040); bd.setStroke(dp(2),Color.WHITE);
    badge.setBackground(bd); badge.setVisibility(View.GONE);
    bubble.addView(badge,new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.TOP|Gravity.END));
    bp=new WindowManager.LayoutParams(size,size,T,NF|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,PixelFormat.TRANSLUCENT);
    bp.gravity=Gravity.TOP|Gravity.START; bp.x=0; bp.y=dp(220);
    bubble.setOnTouchListener(new View.OnTouchListener(){
      int sx,sy; float tx,ty; boolean moved;
      public boolean onTouch(View v,MotionEvent e){
        switch(e.getAction()){
          case MotionEvent.ACTION_DOWN: sx=bp.x; sy=bp.y; tx=e.getRawX(); ty=e.getRawY(); moved=false; return true;
          case MotionEvent.ACTION_MOVE:
            float dx=e.getRawX()-tx, dy=e.getRawY()-ty;
            if(!moved&&Math.hypot(dx,dy)>dp(8)){ moved=true; if(open) toggle(false); xv.setVisibility(View.VISIBLE); }
            if(moved){
              bp.x=(int)(sx+dx); bp.y=(int)(sy+dy); wm.updateViewLayout(bubble,bp);
              float s=over()?1.3f:1f; xv.setScaleX(s); xv.setScaleY(s);
            }
            return true;
          case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
            if(!moved) toggle(!open);
            else { xv.setVisibility(View.GONE); if(over()) stopSelf(); else snap(); }
            return true;
        }
        return false;
      }
    });
    wm.addView(bubble,bp);

    panel=new LinearLayout(this); panel.setOrientation(LinearLayout.VERTICAL);
    GradientDrawable pg=new GradientDrawable(); pg.setColor(Color.WHITE); pg.setCornerRadius(dp(24));
    panel.setBackground(pg); panel.setClipToOutline(true);
    LinearLayout hd=new LinearLayout(this); hd.setGravity(Gravity.CENTER_VERTICAL); hd.setPadding(dp(16),dp(12),dp(16),dp(12));
    hd.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,IG));
    hd.addView(tv("Instagram",17,Color.WHITE,true),new LinearLayout.LayoutParams(0,-2,1));
    TextView go=tv("فتح ↗",14,Color.WHITE,true);
    go.setOnClickListener(v->{
      Intent in=getPackageManager().getLaunchIntentForPackage("com.instagram.android");
      if(in!=null){ in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(in); }
      toggle(false);
    });
    hd.addView(go);
    list=new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); list.setPadding(0,dp(8),0,dp(8));
    scroll=new ScrollView(this); scroll.addView(list);
    panel.addView(hd,new LinearLayout.LayoutParams(-1,-2));
    panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    pp=new WindowManager.LayoutParams(dp(300),dp(420),T,NF,PixelFormat.TRANSLUCENT);
    pp.gravity=Gravity.TOP|Gravity.START;
    refresh();
  }

  boolean over(){
    DisplayMetrics m=dm();
    float bx=bp.x+size/2f, by=bp.y+size/2f, tx=m.widthPixels/2f, ty=m.heightPixels-dp(48)-dp(28);
    return Math.hypot(bx-tx,by-ty)<dp(70);
  }

  void snap(){
    int w=dm().widthPixels, to=(bp.x+size/2)<w/2?0:w-size;
    bp.y=Math.max(dp(24),Math.min(bp.y,dm().heightPixels-size-dp(80)));
    ValueAnimator a=ValueAnimator.ofInt(bp.x,to); a.setDuration(220); a.setInterpolator(new DecelerateInterpolator());
    a.addUpdateListener(v->{ bp.x=(int)v.getAnimatedValue(); try{ wm.updateViewLayout(bubble,bp); }catch(Exception e){} });
    a.start();
  }

  void toggle(boolean show){
    if(show==open) return;
    open=show;
    try{
      if(show){
        Store.clear(this); badge.setVisibility(View.GONE);
        int W=dm().widthPixels, H=dm().heightPixels, w=Math.min(W-dp(24),dp(340)), hg=dp(420);
        pp.width=w; pp.height=hg; pp.x=(W-w)/2;
        int below=bp.y+size+dp(8);
        pp.y=(below+hg<=H-dp(40))?below:Math.max(dp(24),bp.y-hg-dp(8));
        fillList(); wm.addView(panel,pp);
      } else wm.removeView(panel);
    }catch(Exception e){}
  }

  void refresh(){
    h.post(()->{
      if(open){ Store.clear(this); fillList(); return; }
      int u=Store.unread(this);
      badge.setText(u>99?"99+":String.valueOf(u));
      badge.setVisibility(u>0?View.VISIBLE:View.GONE);
    });
  }

  void fillList(){
    list.removeAllViews();
    JSONArray a=Store.all(this);
    if(a.length()==0){ TextView t=tv("لا توجد رسائل بعد",14,0xFF888888,false); t.setPadding(dp(16),dp(16),dp(16),dp(16)); list.addView(t); return; }
    SimpleDateFormat f=new SimpleDateFormat("HH:mm",Locale.getDefault());
    for(int i=0;i<a.length();i++){
      JSONObject o=a.optJSONObject(i); if(o==null) continue;
      LinearLayout c=new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(12),dp(8),dp(12),dp(8));
      GradientDrawable g=new GradientDrawable(); g.setColor(0xFFFCE4EF); g.setCornerRadius(dp(16)); c.setBackground(g);
      c.addView(tv(o.optString("f"),12,PINK,true));
      c.addView(tv(o.optString("t"),15,0xFF222222,false));
      c.addView(tv(f.format(new Date(o.optLong("w"))),10,0xFF999999,false));
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2); lp.setMargins(dp(10),dp(4),dp(60),dp(4));
      list.addView(c,lp);
    }
    scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
  }

  @Override public void onDestroy(){
    inst=null;
    for(View v:new View[]{bubble,xv,open?panel:null}){ try{ wm.removeView(v); }catch(Exception e){} }
    super.onDestroy();
  }
}
