package com.igbubble;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;

class Ui {
  static final int PINK=0xFFDD2A7B;
  static final int[] IG={0xFFF58529,0xFFDD2A7B,0xFF8134AF};
  static boolean dialogOpen;

  static int dp(Context c,int v){ return (int)(v*c.getResources().getDisplayMetrics().density+0.5f); }

  static TextView tv(Context c,String s,int sp,int col,boolean bold){
    TextView t=new TextView(c); t.setText(s); t.setTextSize(sp); t.setTextColor(col);
    if(bold) t.setTypeface(null,Typeface.BOLD);
    return t;
  }
  static void oval(View v){
    v.setOutlineProvider(new ViewOutlineProvider(){
      @Override public void getOutline(View x,Outline o){ o.setOval(0,0,x.getWidth(),x.getHeight()); }
    });
    v.setClipToOutline(true);
  }
  static FrameLayout ring(Context c){
    FrameLayout f=new FrameLayout(c);
    GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,IG);
    g.setShape(GradientDrawable.OVAL); f.setBackground(g);
    return f;
  }
  static View avatar(Context c,String key,int px){
    FrameLayout f=ring(c); int pad=Math.max(2,px/16), in=px-2*pad;
    View v; Bitmap b=key==null?null:Store.avatar(c,key);
    if(b!=null){
      ImageView iv=new ImageView(c); iv.setImageBitmap(b); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); v=iv;
    }else{
      String s=(key==null||key.isEmpty())?"?":key.substring(0,1).toUpperCase();
      TextView t=tv(c,s,Math.max(10,(int)(in/c.getResources().getDisplayMetrics().density/2.2f)),PINK,true);
      t.setGravity(Gravity.CENTER);
      GradientDrawable g=new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(0xFFFCE4EF);
      t.setBackground(g); v=t;
    }
    oval(v);
    FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(in,in); lp.gravity=Gravity.CENTER;
    f.addView(v,lp);
    return f;
  }
  static View igIcon(Context c,int px){
    FrameLayout f=ring(c); int pad=Math.max(2,px/16), in=px-2*pad;
    ImageView iv=new ImageView(c);
    try{ iv.setImageDrawable(c.getPackageManager().getApplicationIcon("com.instagram.android")); }
    catch(Exception e){ iv.setBackgroundColor(PINK); }
    iv.setScaleType(ImageView.ScaleType.CENTER_CROP); oval(iv);
    FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(in,in); lp.gravity=Gravity.CENTER;
    f.addView(iv,lp);
    return f;
  }
  static TextView msg(Context c,String text,boolean mine){
    TextView t=tv(c,text,15,mine?Color.WHITE:0xFF222222,false);
    t.setPadding(dp(c,12),dp(c,8),dp(c,12),dp(c,8));
    GradientDrawable g=mine?new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFFDD2A7B,0xFF8134AF}):new GradientDrawable();
    if(!mine) g.setColor(0xFFF1F1F1);
    g.setCornerRadius(dp(c,18)); t.setBackground(g); t.setMaxWidth(dp(c,260));
    return t;
  }

  static String timeStr(long w){
    try { return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(w)); }
    catch(Exception e){ return ""; }
  }

  static void fill(Context c,LinearLayout list,JSONArray a){
    fill(c,list,a,null,null);
  }
  static void fill(final Context c,final LinearLayout list,final JSONArray a,final String name,final Runnable afterDelete){
    list.removeAllViews();
    for(int i=0;i<a.length();i++){
      final JSONObject o=a.optJSONObject(i); if(o==null) continue;
      boolean mine=o.optInt("o")==1;
      LinearLayout wrap=new LinearLayout(c); wrap.setOrientation(LinearLayout.VERTICAL);
      LinearLayout.LayoutParams wl=new LinearLayout.LayoutParams(-2,-2);
      wl.gravity=mine?Gravity.RIGHT:Gravity.LEFT;
      wl.setMargins(dp(c,10),dp(c,4),dp(c,10),dp(c,4));

      TextView b=msg(c,o.optString("x"),mine);
      final int idx=i;
      b.setOnLongClickListener(v->{
        if(name==null) return false;
        boolean act=c instanceof android.app.Activity;
        Context dc=act?c:new ContextThemeWrapper(c,android.R.style.Theme_DeviceDefault_Light_Dialog_Alert);
        android.app.AlertDialog dlg=new android.app.AlertDialog.Builder(dc)
          .setTitle("حذف الرسالة؟")
          .setMessage(o.optString("x"))
          .setPositiveButton("حذف",(d,w)->{
            Store.deleteMsg(c,name,idx);
            if(afterDelete!=null) afterDelete.run();
          })
          .setNegativeButton("إلغاء",null)
          .create();
        // من داخل خدمة (الفقاعة) يجب أن تكون النافذة من نوع overlay وإلا ينهار التطبيق
        if(!act&&dlg.getWindow()!=null) dlg.getWindow().setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY);
        dlg.setOnDismissListener(x->{ dialogOpen=false; });
        dialogOpen=true;
        dlg.show();
        return true;
      });
      wrap.addView(b);

      TextView t=tv(c,timeStr(o.optLong("w")),10,0xFF999999,false);
      t.setPadding(mine?0:dp(c,4),dp(c,2),mine?dp(c,4):0,0);
      t.setGravity(mine?Gravity.RIGHT:Gravity.LEFT);
      wrap.addView(t);

      list.addView(wrap,wl);
    }
  }
}
