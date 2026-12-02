package com.igbubble;
import android.app.Notification; import android.os.Bundle; import android.service.notification.*;
public class NotifListener extends NotificationListenerService {
  @Override public void onNotificationPosted(StatusBarNotification s){
    if(!"com.instagram.android".equals(s.getPackageName())) return;
    Notification n=s.getNotification();
    if((n.flags&Notification.FLAG_GROUP_SUMMARY)!=0) return;
    Bundle e=n.extras;
    CharSequence t=e.getCharSequence(Notification.EXTRA_TITLE), x=e.getCharSequence(Notification.EXTRA_TEXT);
    if(t==null||x==null) return;
    Store.add(this,t.toString(),x.toString());
    BubbleService b=BubbleService.inst; if(b!=null) b.refresh();
  }
}
