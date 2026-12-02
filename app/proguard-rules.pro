-keep class com.igbubble.MainActivity { *; }
-keep class com.igbubble.BubbleService { *; }
-keep class com.igbubble.SyncService { *; }
-keep class com.igbubble.NotifListener { *; }

-keep class * extends android.app.Activity
-keep class * extends android.app.Service
-keep class * extends android.service.notification.NotificationListenerService
-keep class * extends android.content.BroadcastReceiver
-keep class * implements android.os.Parcelable { static ** CREATOR; }

-keepclassmembers class * extends android.content.BroadcastReceiver {
    public void onReceive(android.content.Context, android.content.Intent);
}
-keepclassmembers class * extends android.service.notification.NotificationListenerService {
    public void onNotificationPosted(android.service.notification.StatusBarNotification);
    public void onNotificationRemoved(android.service.notification.StatusBarNotification);
    public void onListenerConnected();
    public void onListenerDisconnected();
}

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-dontwarn org.json.**
