package com.igbubble;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

class Preview {
  static View card;
  static WindowManager wm;
  static final Handler h=new Handler(Looper.getMainLooper());
  static final Runnable hide=new Runnable(){ @Override public void run(){ remove(); } };

  static void show(final BubbleService s,final String name){
    try{
      JSONArray a=Store.msgs(s,name);
      if(a==null||a.length()==0) return;
      JSONObject l=a.getJSONObject(a.length()-1);
      if(l.optInt("o")==1) return;
      String text=l.optString("x");
      if(text.isEmpty()) return;
      if(s.isOpen||!s.bubbleOn||s.bp==null) return;
      remove();
      wm=(WindowManager)s.getSystemService(Context.WINDOW_SERVICE);
      DisplayMetrics m=s.getResources().getDisplayMetrics();

      LinearLayout c=new LinearLayout(s); c.setOrientation(LinearLayout.VERTICAL);
      int p=Ui.dp(s,12); c.setPadding(p,Ui.dp(s,8),p,Ui.dp(s,10));
      TextView n=Ui.tv(s,name,13,Ui.PINK,true); n.setSingleLine(true); n.setEllipsize(TextUtils.TruncateAt.END);
      TextView t=Ui.tv(s,text,14,0xFF222222,false); t.setMaxLines(2); t.setEllipsize(TextUtils.TruncateAt.END);
      c.addView(n); c.addView(t);
      GradientDrawable g=new GradientDrawable(); g.setColor(Color.WHITE);
      g.setCornerRadius(Ui.dp(s,16)); g.setStroke(Ui.dp(s,1),0xFFFCE4EF);
      c.setBackground(g); c.setElevation(Ui.dp(s,8));

      int w=Math.min(Ui.dp(s,240),m.widthPixels-s.size-Ui.dp(s,24));
      boolean left=(s.bp.x+s.size/2)<m.widthPixels/2;
      WindowManager.LayoutParams lp=new WindowManager.LayoutParams(w,WindowManager.LayoutParams.WRAP_CONTENT,
        BubbleService.OV,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT);
      lp.gravity=Gravity.TOP|Gravity.START;
      lp.x=left?s.bp.x+s.size+Ui.dp(s,8):s.bp.x-w-Ui.dp(s,8);
      lp.y=s.bp.y;
      c.setOnClickListener(v->{ remove(); Store.setLast(s,name); s.last=name; s.openPanel(); });
      wm.addView(c,lp); card=c;
      h.postDelayed(hide,3000);
    }catch(Exception e){}
  }

  static void remove(){
    h.removeCallbacks(hide);
    if(card!=null&&wm!=null){ try{ wm.removeView(card); }catch(Exception e){} }
    card=null;
  }
}
