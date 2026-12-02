package com.igbubble;
import android.animation.ValueAnimator;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.InputType;
import android.util.DisplayMetrics;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import java.util.*;

public class BubbleService extends Service {
  static BubbleService inst;
  static final int OV=WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
  WindowManager wm; Handler h=new Handler(Looper.getMainLooper());
  int size; boolean isOpen, bubbleOn;
  List<String> row=new ArrayList<>(); String last, cur;
  FrameLayout bubble, hdAv; View xv; TextView rx, title, hint; EditText input;
  LinearLayout heads, list, inputBar; ScrollView scroll; Root root;
  WindowManager.LayoutParams bp, xp, rp;
  BroadcastReceiver sysRx;

  // فحص دوري أثناء فتح اللوحة: يظهر/يخفي خانة الكتابة حسب وجود الإشعار فعلاً
  final Runnable tick=new Runnable(){ @Override public void run(){
    if(!isOpen) return;
    try{ inputState(); }catch(Exception e){}
    h.postDelayed(this,1200);
  }};

  int dp(int v){ return Ui.dp(this,v); }
  @Override public IBinder onBind(Intent i){ return null; }

  class Root extends FrameLayout {
    Root(){ super(BubbleService.this); }
    @Override public boolean dispatchKeyEvent(KeyEvent e){
      if(e.getKeyCode()==KeyEvent.KEYCODE_BACK){
        if(e.getAction()==KeyEvent.ACTION_UP) h.post(()->closePanel());
        return true;
      }
      return super.dispatchKeyEvent(e);
    }
    // فقدان التركيز (سحب شريط الإشعارات، الانتقال لتطبيق آخر...) يطوي المحادثة إلى فقاعة
    @Override public void onWindowFocusChanged(boolean has){
      super.onWindowFocusChanged(has);
      if(!has) h.postDelayed(()->{
        if(isOpen&&root==Root.this&&!Root.this.hasWindowFocus()&&!Ui.dialogOpen) closePanel();
      },300);
    }
  }

  @Override public int onStartCommand(Intent i,int f,int id){
    if(inst==null){
      inst=this;
      NotificationChannel ch=new NotificationChannel("b","Bubble",NotificationManager.IMPORTANCE_MIN);
      getSystemService(NotificationManager.class).createNotificationChannel(ch);
      startForeground(1,new Notification.Builder(this,"b").setSmallIcon(android.R.drawable.sym_action_chat).setContentTitle("IG Bubble").build());
      wm=(WindowManager)getSystemService(WINDOW_SERVICE);
      size=dp(60);
      buildX(); buildBubble(); sync();
    }
    return START_STICKY;
  }

  void load(){
    row=Store.row(this); last=Store.last(this);
    if(last==null||!row.contains(last)) last=row.isEmpty()?null:row.get(0);
  }
  void sync(){
    h.post(()->{
      load();
      if(row.isEmpty()) hideAll();
      else if(isOpen){ if(cur==null||!row.contains(cur)) cur=row.get(0); drawHeads(); drawPanel(); }
      else showBubble();
    });
  }
  void onMessage(String name){
    h.post(()->{
      load(); if(row.isEmpty()) return;
      if(isOpen){ if(cur==null) cur=row.get(0); drawHeads(); drawPanel(); }
      else showBubble();
    });
  }
  // يُستدعى من NotifListener عند اختفاء إشعار: نحدّث الخانة فقط ولا نمس الفقاعات
  void refresh(){ h.postDelayed(()->{ if(isOpen&&cur!=null){ try{ inputState(); }catch(Exception e){} } },400); }

  // استقبال أزرار النظام (الرئيسية / التطبيقات الأخيرة) لطيّ المحادثة
  void reg(){
    unreg();
    sysRx=new BroadcastReceiver(){
      @Override public void onReceive(Context c,Intent i){
        String r=i.getStringExtra("reason");
        if("homekey".equals(r)||"recentapps".equals(r)||"assist".equals(r)) h.post(()->closePanel());
      }
    };
    IntentFilter f=new IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
    try{
      if(Build.VERSION.SDK_INT>=33) registerReceiver(sysRx,f,2); // 2 = RECEIVER_EXPORTED
      else registerReceiver(sysRx,f);
    }catch(Exception e){ sysRx=null; }
  }
  void unreg(){
    if(sysRx!=null){ try{ unregisterReceiver(sysRx); }catch(Exception e){} sysRx=null; }
  }

  void hideAll(){
    if(isOpen){ isOpen=false; unreg(); h.removeCallbacks(tick); try{ wm.removeView(root); }catch(Exception e){} root=null; }
    if(bubbleOn){ try{ wm.removeView(bubble); }catch(Exception e){} bubbleOn=false; }
  }
  void dismissAll(){ row.clear(); Store.setRow(this,row); hideAll(); }

  void buildX(){
    TextView t=Ui.tv(this,"✕",22,Color.WHITE,false); t.setGravity(Gravity.CENTER);
    GradientDrawable g=new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(0xCC000000);
    t.setBackground(g); t.setVisibility(View.GONE); xv=t;
    xp=new WindowManager.LayoutParams(dp(56),dp(56),OV,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT);
    xp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL; xp.y=dp(48);
    wm.addView(xv,xp);
  }
  void buildBubble(){
    bubble=new FrameLayout(this);
    bp=new WindowManager.LayoutParams(size,size,OV,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,PixelFormat.TRANSLUCENT);
    bp.gravity=Gravity.TOP|Gravity.START; bp.x=0; bp.y=dp(220);
    bubble.setOnTouchListener(new View.OnTouchListener(){
      int sx,sy; float tx,ty; boolean moved;
      public boolean onTouch(View v,MotionEvent e){
        switch(e.getAction()){
          case MotionEvent.ACTION_DOWN: sx=bp.x; sy=bp.y; tx=e.getRawX(); ty=e.getRawY(); moved=false; return true;
          case MotionEvent.ACTION_MOVE:
            float dx=e.getRawX()-tx, dy=e.getRawY()-ty;
            if(!moved&&Math.hypot(dx,dy)>dp(8)){ moved=true; xv.setVisibility(View.VISIBLE); }
            if(moved){
              bp.x=(int)(sx+dx); bp.y=(int)(sy+dy); wm.updateViewLayout(bubble,bp);
              float s=over()?1.3f:1f; xv.setScaleX(s); xv.setScaleY(s);
            }
            return true;
          case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
            xv.setVisibility(View.GONE);
            if(!moved) openPanel(); else if(over()) dismissAll(); else snap();
            return true;
        }
        return false;
      }
    });
  }
  void updateBubble(){
    bubble.removeAllViews();
    bubble.addView(last==null?Ui.igIcon(this,size):Ui.avatar(this,last,size),new FrameLayout.LayoutParams(size,size));
    if(last!=null) bubble.addView(Ui.igIcon(this,dp(22)),new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.BOTTOM|Gravity.END));
  }
  void showBubble(){
    updateBubble();
    if(!bubbleOn){ try{ wm.addView(bubble,bp); bubbleOn=true; }catch(Exception e){} }
  }
  boolean over(){
    DisplayMetrics m=getResources().getDisplayMetrics();
    float bx=bp.x+size/2f, by=bp.y+size/2f, tx=m.widthPixels/2f, ty=m.heightPixels-dp(48)-dp(28);
    return Math.hypot(bx-tx,by-ty)<dp(70);
  }
  void snap(){
    DisplayMetrics m=getResources().getDisplayMetrics();
    int to=(bp.x+size/2)<m.widthPixels/2?0:m.widthPixels-size;
    bp.y=Math.max(dp(24),Math.min(bp.y,m.heightPixels-size-dp(80)));
    ValueAnimator a=ValueAnimator.ofInt(bp.x,to); a.setDuration(220); a.setInterpolator(new DecelerateInterpolator());
    a.addUpdateListener(v->{ bp.x=(int)v.getAnimatedValue(); try{ wm.updateViewLayout(bubble,bp); }catch(Exception e){} });
    a.start();
  }

  void openPanel(){
    if(isOpen||row.isEmpty()) return;
    isOpen=true;
    if(bubbleOn){ try{ wm.removeView(bubble); }catch(Exception e){} bubbleOn=false; }
    cur=(last!=null&&row.contains(last))?last:row.get(0);
    buildRoot();
    try{ wm.addView(root,rp); }catch(Exception e){ isOpen=false; showBubble(); return; }
    drawHeads(); drawPanel();
    reg();
    h.removeCallbacks(tick); h.postDelayed(tick,1200);
  }
  void closePanel(){
    if(!isOpen) return;
    isOpen=false;
    unreg(); h.removeCallbacks(tick);
    if(cur!=null){ last=cur; Store.setLast(this,cur); }
    try{ wm.removeView(root); }catch(Exception e){}
    root=null; showBubble();
  }
  void buildRoot(){
    root=new Root(); root.setBackgroundColor(0x88000000); root.setClipChildren(false);
    root.setOnClickListener(v->h.post(()->closePanel()));
    LinearLayout col=new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setClipChildren(false);
    heads=new LinearLayout(this); heads.setGravity(Gravity.CENTER); heads.setPadding(dp(8),dp(12),dp(8),dp(8));
    heads.setClipChildren(false); heads.setElevation(dp(10));
    heads.setClickable(true); // اللمس بين الرؤوس لا يغلق اللوحة
    col.addView(heads,new LinearLayout.LayoutParams(-1,-2));

    LinearLayout panel=new LinearLayout(this); panel.setOrientation(LinearLayout.VERTICAL); panel.setClickable(true);
    GradientDrawable pg=new GradientDrawable(); pg.setColor(Color.WHITE); float r=dp(24);
    pg.setCornerRadii(new float[]{r,r,r,r,0,0,0,0}); panel.setBackground(pg);

    LinearLayout hd=new LinearLayout(this); hd.setGravity(Gravity.CENTER_VERTICAL); hd.setPadding(dp(14),dp(10),dp(14),dp(10));
    hdAv=new FrameLayout(this); hd.addView(hdAv,new LinearLayout.LayoutParams(dp(44),dp(44)));
    title=Ui.tv(this,"",17,0xFF111111,true);
    LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(0,-2,1); tl.setMargins(dp(12),0,dp(12),0); hd.addView(title,tl);
    TextView go=Ui.tv(this,"فتح ↗",14,Ui.PINK,true); go.setOnClickListener(v->openIg()); hd.addView(go);
    panel.addView(hd,new LinearLayout.LayoutParams(-1,-2));

    list=new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); list.setPadding(0,dp(6),0,dp(6));
    scroll=new ScrollView(this); scroll.addView(list);
    panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

    hint=Ui.tv(this,"لا يوجد إشعار نشط للرد — سيظهر الرد عند وصول رسالة جديدة",13,0xFF888888,false);
    hint.setGravity(Gravity.CENTER); hint.setPadding(dp(12),dp(12),dp(12),dp(12));
    panel.addView(hint,new LinearLayout.LayoutParams(-1,-2));

    inputBar=new LinearLayout(this); inputBar.setGravity(Gravity.CENTER_VERTICAL); inputBar.setPadding(dp(10),dp(8),dp(10),dp(10));
    input=new EditText(this); input.setHint("رسالة"); input.setTextSize(15); input.setMaxLines(4);
    input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
    GradientDrawable ig=new GradientDrawable(); ig.setColor(0xFFFCE4EF); ig.setCornerRadius(dp(22));
    input.setBackground(ig); input.setPadding(dp(16),dp(8),dp(16),dp(8));
    inputBar.addView(input,new LinearLayout.LayoutParams(0,-2,1));
    TextView send=Ui.tv(this,"➤",18,Color.WHITE,true); send.setGravity(Gravity.CENTER);
    GradientDrawable sg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,Ui.IG); sg.setShape(GradientDrawable.OVAL);
    send.setBackground(sg); send.setOnClickListener(v->send());
    LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(dp(44),dp(44)); sl.setMargins(dp(8),0,0,0);
    inputBar.addView(send,sl);
    panel.addView(inputBar,new LinearLayout.LayoutParams(-1,-2));
    col.addView(panel,new LinearLayout.LayoutParams(-1,0,1));
    root.addView(col,new FrameLayout.LayoutParams(-1,-1));

    // INVISIBLE وليس GONE كي يكون له موضع حقيقي على الشاشة عند حساب السحب
    rx=Ui.tv(this,"✕",22,Color.WHITE,false); rx.setGravity(Gravity.CENTER);
    GradientDrawable xg=new GradientDrawable(); xg.setShape(GradientDrawable.OVAL); xg.setColor(0xDD000000);
    rx.setBackground(xg); rx.setVisibility(View.INVISIBLE);
    FrameLayout.LayoutParams xl=new FrameLayout.LayoutParams(dp(56),dp(56),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
    xl.bottomMargin=dp(90); root.addView(rx,xl);

    rp=new WindowManager.LayoutParams(-1,-1,OV,0,PixelFormat.TRANSLUCENT);
    rp.softInputMode=WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
  }

  void drawHeads(){
    if(heads==null) return;
    heads.removeAllViews(); int s=dp(56);
    View ig=Ui.igIcon(this,s); ig.setOnClickListener(v->openIg());
    LinearLayout.LayoutParams l0=new LinearLayout.LayoutParams(s,s); l0.setMargins(dp(6),0,dp(6),0); heads.addView(ig,l0);
    for(String k:row){
      View v=Ui.avatar(this,k,s); v.setAlpha(k.equals(cur)?1f:0.55f); headTouch(v,k);
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(s,s); lp.setMargins(dp(6),0,dp(6),0); heads.addView(v,lp);
    }
  }
  void drawPanel(){
    if(cur==null||title==null) return;
    title.setText(cur);
    hdAv.removeAllViews(); hdAv.addView(Ui.avatar(this,cur,dp(44)),new FrameLayout.LayoutParams(dp(44),dp(44)));
    fill(); inputState();
  }
  void fill(){
    if(list==null||scroll==null) return;
    Ui.fill(this,list,Store.msgs(this,cur),cur,()->{ fill(); });
    scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
  }
  void inputState(){
    if(inputBar==null||hint==null) return;
    boolean can=false;
    try{ can=NotifListener.canReply(cur); }catch(Exception e){}
    int a=can?View.VISIBLE:View.GONE, b=can?View.GONE:View.VISIBLE;
    if(inputBar.getVisibility()!=a) inputBar.setVisibility(a);
    if(hint.getVisibility()!=b) hint.setVisibility(b);
  }
  void select(String k){
    try{
      cur=k; last=k; Store.setLast(this,k);
      input.setText(""); drawHeads(); drawPanel();
    }catch(Exception e){
      // لا نترك خطأً واحداً يُسقط كل الفقاعات
      try{ drawHeads(); }catch(Exception x){}
    }
  }
  void removeHead(String k){
    row.remove(k); Store.setRow(this,row);
    if(row.isEmpty()){ hideAll(); return; }
    if(k.equals(cur)) cur=row.get(0);
    if(k.equals(last)){ last=row.get(0); Store.setLast(this,last); }
    drawHeads(); drawPanel();
  }
  boolean overX(View v){
    int[] a=new int[2], b=new int[2]; v.getLocationOnScreen(a); rx.getLocationOnScreen(b);
    float dx=a[0]+v.getWidth()/2f-(b[0]+rx.getWidth()/2f), dy=a[1]+v.getHeight()/2f-(b[1]+rx.getHeight()/2f);
    return Math.hypot(dx,dy)<dp(70);
  }
  void headTouch(View v,String key){
    final int slop=Math.max(ViewConfiguration.get(this).getScaledTouchSlop()*2,dp(14));
    v.setOnTouchListener(new View.OnTouchListener(){
      float x0,y0; boolean moved;
      public boolean onTouch(View view,MotionEvent e){
        switch(e.getActionMasked()){
          case MotionEvent.ACTION_DOWN: x0=e.getRawX(); y0=e.getRawY(); moved=false; return true;
          case MotionEvent.ACTION_MOVE:
            float dx=e.getRawX()-x0, dy=e.getRawY()-y0;
            if(!moved&&Math.hypot(dx,dy)>slop){ moved=true; rx.setVisibility(View.VISIBLE); }
            if(moved){
              view.setTranslationX(dx); view.setTranslationY(dy);
              float s=overX(view)?1.3f:1f; rx.setScaleX(s); rx.setScaleY(s);
            }
            return true;
          case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL:
            boolean over=moved&&overX(view);
            rx.setVisibility(View.INVISIBLE);
            if(!moved){ if(e.getActionMasked()==MotionEvent.ACTION_UP) select(key); }
            else if(over) removeHead(key);
            else view.animate().translationX(0).translationY(0).setDuration(150).start();
            return true;
        }
        return false;
      }
    });
  }
  void send(){
    String t=input.getText().toString().trim();
    if(t.isEmpty()||cur==null) return;
    boolean okSend=false;
    try{ okSend=NotifListener.reply(this,cur,t); }catch(Exception e){}
    if(okSend){ Store.add(this,cur,t,true); input.setText(""); fill(); }
    else{ Toast.makeText(this,"تعذّر الإرسال",Toast.LENGTH_SHORT).show(); inputState(); }
  }
  void openIg(){
    Intent in=getPackageManager().getLaunchIntentForPackage("com.instagram.android");
    if(in!=null){ in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(in); }
    h.post(()->closePanel());
  }

  @Override public void onDestroy(){
    inst=null;
    unreg(); h.removeCallbacks(tick);
    try{ wm.removeView(xv); }catch(Exception e){}
    if(bubbleOn){ try{ wm.removeView(bubble); }catch(Exception e){} }
    if(isOpen&&root!=null){ try{ wm.removeView(root); }catch(Exception e){} }
    super.onDestroy();
  }
}
