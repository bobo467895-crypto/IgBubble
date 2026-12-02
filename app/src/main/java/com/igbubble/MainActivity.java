package com.igbubble;
import android.app.Activity; import android.content.Intent; import android.graphics.Color;
import android.graphics.drawable.GradientDrawable; import android.net.Uri; import android.os.*;
import android.provider.Settings; import android.view.*; import android.widget.*;
public class MainActivity extends Activity {
  @Override protected void onCreate(Bundle b){
    super.onCreate(b);
    if(Build.VERSION.SDK_INT>=33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
    LinearLayout r=new LinearLayout(this); r.setOrientation(LinearLayout.VERTICAL);
    r.setGravity(Gravity.CENTER); r.setPadding(48,48,48,48); r.setBackgroundColor(0xFFFFF5F9);
    r.addView(btn("1) السماح بالعرض فوق التطبيقات",()->startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())))));
    r.addView(btn("2) الوصول إلى الإشعارات",()->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))));
    r.addView(btn("3) تشغيل الفقاعة",()->{
      if(!Settings.canDrawOverlays(this)){ Toast.makeText(this,"فعّل الخطوة 1 أولاً",Toast.LENGTH_SHORT).show(); return; }
      startForegroundService(new Intent(this,BubbleService.class)); }));
    setContentView(r);
  }
  View btn(String t,Runnable a){
    Button b=new Button(this); b.setText(t); b.setTextColor(Color.WHITE); b.setAllCaps(false);
    GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xFFF58529,0xFFDD2A7B,0xFF8134AF});
    g.setCornerRadius(80); b.setBackground(g); b.setOnClickListener(v->a.run());
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,16,0,16); b.setLayoutParams(lp);
    return b;
  }
}
