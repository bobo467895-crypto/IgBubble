package com.igbubble;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.os.Parcelable;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

public class NotifListener extends NotificationListenerService {
  static final String IG="com.instagram.android";
  static NotifListener inst;
  static String myName;
  static final Map<String,String> names=new HashMap<>();

  static class Handle { PendingIntent pi; RemoteInput ri; }
  static class Msg { String text, sender; long time; boolean mine; }

  static boolean canReply(String name){
    NotifListener l=inst;
    if(l==null||name==null) return false;
    return l.liveHandle(name)!=null;
  }
  static boolean reply(Context c,String name,String text){
    NotifListener l=inst;
    if(l==null||name==null) return false;
    Handle h=l.liveHandle(name);
    if(h==null) return false;
    try{
      Intent it=new Intent();
      Bundle b=new Bundle();
      b.putCharSequence(h.ri.getResultKey(),text);
      RemoteInput.addResultsToIntent(new RemoteInput[]{h.ri},it,b);
      h.pi.send(c,0,it);
      return true;
    }catch(Exception e){ return false; }
  }

  @Override public void onListenerConnected(){
    inst=this;
    try{
      StatusBarNotification[] all=getActiveNotifications();
      if(all!=null) for(StatusBarNotification s:all){ try{ ingest(s); }catch(Exception e){} }
    }catch(Exception e){}
  }
  @Override public void onListenerDisconnected(){
    inst=null;
    try{ if(Build.VERSION.SDK_INT>=24) requestRebind(new ComponentName(this,NotifListener.class)); }catch(Exception e){}
  }
  @Override public void onDestroy(){ inst=null; super.onDestroy(); }

  @Override public void onNotificationPosted(StatusBarNotification s){
    try{
      if(s==null) return;
      if(!IG.equals(s.getPackageName())){ generic(s); return; }
      ingest(s);
    }catch(Exception e){}
  }
  @Override public void onNotificationRemoved(StatusBarNotification s){
    if(s!=null&&IG.equals(s.getPackageName())){
      BubbleService b=BubbleService.inst;
      if(b!=null) b.refresh();
    }
  }

  // كل إشعارات بقية التطبيقات (اختياري عبر Sync.ALL_APPS)
  void generic(StatusBarNotification s){
    if(!Sync.ALL_APPS) return;
    try{
      if(s.isOngoing()||getPackageName().equals(s.getPackageName())) return;
      Notification n=s.getNotification();
      if(n==null||n.extras==null) return;
      if((n.flags&Notification.FLAG_GROUP_SUMMARY)!=0) return;
      String ti=str(n.extras.getCharSequence(Notification.EXTRA_TITLE));
      String tx=str(n.extras.getCharSequence(Notification.EXTRA_TEXT));
      if(tx==null||tx.trim().isEmpty()) return;
      String app=s.getPackageName();
      try{ app=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(app,0)).toString(); }catch(Exception e){}
      long t=s.getPostTime()>0?s.getPostTime():System.currentTimeMillis();
      Sync.capture(this,app,ti==null?"":ti,tx,false,t);
    }catch(Exception e){}
  }

  static String str(CharSequence c){ return c==null?null:c.toString(); }
  static boolean ok(String s,String self){
    return s!=null&&!s.trim().isEmpty()&&!s.equals(self)&&!s.equals(myName);
  }
  static String senderOf(Bundle b){
    CharSequence s=b.getCharSequence("sender");
    if(s!=null&&s.length()>0) return s.toString();
    if(Build.VERSION.SDK_INT>=28){
      try{
        Parcelable p=b.getParcelable("sender_person");
        if(p instanceof android.app.Person){
          CharSequence n=((android.app.Person)p).getName();
          if(n!=null) return n.toString();
        }
      }catch(Exception e){}
    }
    return null;
  }
  List<Msg> parse(Bundle ex,String self){
    List<Msg> l=new ArrayList<>();
    Parcelable[] a=ex.getParcelableArray("android.messages");
    if(a==null) return l;
    for(Parcelable p:a){
      if(!(p instanceof Bundle)) continue;
      Bundle b=(Bundle)p;
      CharSequence t=b.getCharSequence("text");
      if(t==null||t.length()==0) continue;
      Msg m=new Msg();
      m.text=t.toString(); m.time=b.getLong("time",0); m.sender=senderOf(b);
      m.mine=self!=null&&m.sender!=null&&m.sender.equals(self);
      l.add(m);
    }
    return l;
  }
  String resolve(StatusBarNotification s,Bundle ex,String self,List<Msg> ms){
    String ct=str(ex.getCharSequence("android.conversationTitle"));
    String ti=str(ex.getCharSequence(Notification.EXTRA_TITLE));
    String n=null;
    if(ok(ct,self)) n=ct; else if(ok(ti,self)) n=ti;
    if(n==null) for(Msg m:ms){ if(ok(m.sender,self)){ n=m.sender; break; } }
    String key=s.getKey();
    if(n==null) n=names.get(key);
    if(n!=null) names.put(key,n);
    return n;
  }
  Handle handleOf(StatusBarNotification s){
    Notification.Action[] as=s.getNotification().actions;
    if(as==null) return null;
    for(Notification.Action a:as){
      RemoteInput[] ri=a.getRemoteInputs();
      if(ri!=null&&ri.length>0&&a.actionIntent!=null){
        Handle h=new Handle(); h.pi=a.actionIntent; h.ri=ri[0]; return h;
      }
    }
    return null;
  }
  Handle liveHandle(String name){
    try{
      StatusBarNotification[] all=getActiveNotifications();
      if(all==null) return null;
      for(StatusBarNotification s:all){
        if(!IG.equals(s.getPackageName())) continue;
        Notification n=s.getNotification();
        if(n==null||(n.flags&Notification.FLAG_GROUP_SUMMARY)!=0||n.extras==null) continue;
        Bundle ex=n.extras;
        String self=str(ex.getCharSequence("android.selfDisplayName"));
        if(self!=null&&!self.trim().isEmpty()) myName=self;
        String nm=resolve(s,ex,self,parse(ex,self));
        if(name.equals(nm)){
          Handle h=handleOf(s);
          if(h!=null) return h;
        }
      }
    }catch(Exception e){}
    return null;
  }

  boolean isRecentOwn(String name,String text){
    try{
      JSONArray a=Store.msgs(this,name);
      if(a==null||a.length()==0) return false;
      JSONObject l=a.getJSONObject(a.length()-1);
      return l.optInt("o")==1&&text.equals(l.optString("x"))&&System.currentTimeMillis()-l.optLong("w")<30000;
    }catch(Exception e){ return false; }
  }

  Bitmap largeIcon(Notification n){
    try{
      Icon ic=n.getLargeIcon();
      if(ic==null) return null;
      Drawable d=ic.loadDrawable(this);
      if(d==null) return null;
      Bitmap bm=Bitmap.createBitmap(128,128,Bitmap.Config.ARGB_8888);
      Canvas c=new Canvas(bm);
      d.setBounds(0,0,128,128); d.draw(c);
      return bm;
    }catch(Exception e){ return null; }
  }

  void startBubble(){
    try{
      if(Settings.canDrawOverlays(this)) startForegroundService(new Intent(this,BubbleService.class));
    }catch(Exception e){}
  }

  void ingest(StatusBarNotification s){
    if(s==null||!IG.equals(s.getPackageName())) return;
    Notification n=s.getNotification();
    if(n==null||(n.flags&Notification.FLAG_GROUP_SUMMARY)!=0||n.extras==null) return;
    Bundle ex=n.extras;
    String self=str(ex.getCharSequence("android.selfDisplayName"));
    if(self!=null&&!self.trim().isEmpty()) myName=self;
    String ti=str(ex.getCharSequence(Notification.EXTRA_TITLE));
    List<Msg> ms=parse(ex,self);
    String name=resolve(s,ex,self,ms);
    if(name==null) return;

    if(ms.isEmpty()){
      String tx=str(ex.getCharSequence(Notification.EXTRA_TEXT));
      if(tx==null||tx.isEmpty()) return;
      Msg m=new Msg(); m.text=tx; m.mine=(ti!=null&&ti.equals(myName));
      ms.add(m);
    }

    SharedPreferences sp=Store.p(this);
    long seen=sp.getLong("t:"+name,0), maxT=seen;
    boolean added=false;
    for(Msg m:ms){
      if(m.time>0){ if(m.time<=seen) continue; if(m.time>maxT) maxT=m.time; }
      if(m.mine&&isRecentOwn(name,m.text)) continue;
      if(Store.add(this,name,m.text,m.mine)){
        added=true;
        Sync.capture(this,IG,name,m.text,m.mine,m.time>0?m.time:System.currentTimeMillis());
      }
    }
    if(maxT>seen) sp.edit().putLong("t:"+name,maxT).apply();

    if(ok(ti,self)&&Store.avatar(this,name)==null){
      Bitmap b=largeIcon(n);
      if(b!=null) Store.saveAvatar(this,name,b);
    }
    if(added){
      Store.touch(this,name);
      BubbleService b=BubbleService.inst;
      if(b!=null) b.onMessage(name); else startBubble();
    }
  }
}
