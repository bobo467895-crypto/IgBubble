package com.igbubble;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;

class Preview {
  static View cur;
  static Handler h=new Handler(Looper.getMainLooper());
  static final Runnable kill=new Runnable(){ @Override public void run(){ remove(); } };

  static void remove(){
    View v=cur; cur=null;
    if(v==null) return;
    try{ ((WindowManager)v.getContext().getSystemService(Context.WINDOW_SERVICE)).removeView(v); }catch(Exception e){}
  }

  static void show(Context c,String name){
    if(!Settings.canDrawOverlays(c)) return;
    h.post(()->{
      remove();
      try{
        WindowManager wm=(WindowManager)c.getSystemService(Context.WINDOW_SERVICE);
        int s=Ui.dp(c,56);
        FrameLayout f=new FrameLayout(c);
        f.addView(Ui.avatar(c,name,s),new FrameLayout.LayoutParams(s,s));
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(s,s,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.END;
        lp.x=Ui.dp(c,16); lp.y=Ui.dp(c,120);
        wm.addView(f,lp);
        cur=f;
        h.removeCallbacks(kill);
        h.postDelayed(kill,2600);
      }catch(Exception e){}
    });
  }
}
