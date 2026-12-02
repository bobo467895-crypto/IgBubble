package com.igbubble;
import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.service.notification.*;
import java.util.*;

public class NotifListener extends NotificationListenerService {
  static final Map<String,Object[]> replies=Collections.synchronizedMap(new HashMap<String,Object[]>());

  static boolean canReply(String n){ return n!=null&&replies.containsKey(n); }

  static boolean reply(Context c,String n,String text){
    Object[] r=replies.get(n); if(r==null) return false;
    try{
      RemoteInput ri=(RemoteInput)r[2];
      Intent i=new Intent(); Bundle b=new Bundle();
      b.putCharSequence(ri.getResultKey(),text);
      RemoteInput.addResultsToIntent(new RemoteInput[]{ri},i,b);
      ((PendingIntent)r[1]).send(c,0,i);
      return true;
    }catch(Exception e){ return false; }
  }

  static Bitmap toBmp(Drawable d){
    if(d instanceof BitmapDrawable) return ((BitmapDrawable)d).getBitmap();
    int w=Math.max(1,d.getIntrinsicWidth()), h=Math.max(1,d.getIntrinsicHeight());
    Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
    Canvas c=new Canvas(b); d.setBounds(0,0,w,h); d.draw(c);
    return b;
  }

  void saveAvatar(Notification n,Bundle e,String name){
    try{
      Bitmap b=null;
      Icon ic=n.getLargeIcon();
      if(ic!=null){ Drawable d=ic.loadDrawable(this); if(d!=null) b=toBmp(d); }
      if(b==null){
        Object o=e.get(Notification.EXTRA_LARGE_ICON);
        if(o instanceof Bitmap) b=(Bitmap)o;
        else if(o instanceof Icon){ Drawable d=((Icon)o).loadDrawable(this); if(d!=null) b=toBmp(d); }
      }
      if(b==null) return;
      if(b.getWidth()>160) b=Bitmap.createScaledBitmap(b,160,Math.max(1,160*b.getHeight()/b.getWidth()),true);
      Store.saveAvatar(this,name,b);
    }catch(Exception ex){}
  }

  @Override public void onNotificationPosted(StatusBarNotification s){
    if(!"com.instagram.android".equals(s.getPackageName())) return;
    Notification n=s.getNotification();
    if((n.flags&Notification.FLAG_GROUP_SUMMARY)!=0) return;
    Bundle e=n.extras;
    CharSequence t=e.getCharSequence(Notification.EXTRA_TITLE), x=e.getCharSequence(Notification.EXTRA_TEXT);
    if(t==null||x==null) return;
    String name=t.toString(), text=x.toString();
    if(n.actions!=null){
      for(Notification.Action a:n.actions){
        RemoteInput[] r=a.getRemoteInputs();
        if(r!=null&&r.length>0&&a.actionIntent!=null){ replies.put(name,new Object[]{s.getKey(),a.actionIntent,r[0]}); break; }
      }
    }
    saveAvatar(n,e,name);
    boolean added=Store.add(this,name,text,false);
    if(!added){
      BubbleService b=BubbleService.inst; if(b!=null) b.refresh();
      return;
    }
    Store.touch(this,name);
    BubbleService b=BubbleService.inst;
    if(b!=null) b.onMessage(name);
    else{ try{ startForegroundService(new Intent(this,BubbleService.class)); }catch(Exception ex){} }
  }

  @Override public void onNotificationRemoved(StatusBarNotification s){
    if(!"com.instagram.android".equals(s.getPackageName())) return;
    synchronized(replies){
      Iterator<Map.Entry<String,Object[]>> it=replies.entrySet().iterator();
      while(it.hasNext()){ if(s.getKey().equals(it.next().getValue()[0])) it.remove(); }
    }
    BubbleService b=BubbleService.inst; if(b!=null) b.refresh();
  }
}
