package com.igbubble;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkRequest;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SyncService extends Service {
  static final int ID = 7;
  static final String CH = "sync";
  static SyncService inst;

  Handler h = new Handler(Looper.getMainLooper());
  ExecutorService ex = Executors.newSingleThreadExecutor();
  ConnectivityManager.NetworkCallback cb;
  volatile boolean busy;

  static void kick(Context c){
    Intent i = new Intent(c, SyncService.class);
    try { c.startForegroundService(i); }
    catch (Exception e) { try { c.startService(i); } catch (Exception x) {} }
  }

  final Runnable tick = new Runnable(){ @Override public void run(){
    h.removeCallbacks(stop);
    if (busy) return;
    if (!Sync.online(SyncService.this)) { h.postDelayed(tick, 30000); return; }
    busy = true;
    ex.execute(() -> {
      final boolean empty = Sync.drain(SyncService.this);
      h.post(() -> {
        busy = false;
        note(empty);
        if (empty) h.postDelayed(stop, 45000);
        else h.postDelayed(tick, 20000);
      });
    });
  }};

  final Runnable stop = new Runnable(){ @Override public void run(){
    if (Sync.count(SyncService.this) == 0) kill();
    else h.postDelayed(tick, 5000);
  }};

  @Override public IBinder onBind(Intent i){ return null; }

  @Override public int onStartCommand(Intent i, int f, int id){
    inst = this;
    startFg();
    reg();
    h.removeCallbacks(stop);
    h.removeCallbacks(tick);
    h.post(tick);
    return START_NOT_STICKY;
  }

  void startFg(){
    try {
      NotificationManager nm = getSystemService(NotificationManager.class);
      nm.createNotificationChannel(new NotificationChannel(CH, "مزامنة", NotificationManager.IMPORTANCE_MIN));
      Notification n = new Notification.Builder(this, CH)
          .setSmallIcon(android.R.drawable.stat_notify_sync)
          .setContentTitle("مزامنة مشفّرة")
          .setContentText(Sync.status(this))
          .setOngoing(true).build();
      if (Build.VERSION.SDK_INT >= 29)
        startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
      else startForeground(ID, n);
    } catch (Exception e) {}
  }

  void note(boolean empty){
    try {
      Notification n = new Notification.Builder(this, CH)
          .setSmallIcon(android.R.drawable.stat_notify_sync)
          .setContentTitle(empty ? "تم إرسال كل الرسائل" : "مزامنة مشفّرة")
          .setContentText(Sync.status(this))
          .setOngoing(true).build();
      getSystemService(NotificationManager.class).notify(ID, n);
    } catch (Exception e) {}
  }

  void reg(){
    if (cb != null) return;
    try {
      ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
      cb = new ConnectivityManager.NetworkCallback(){
        @Override public void onAvailable(Network n){
          h.removeCallbacks(stop);
          h.removeCallbacks(tick);
          h.post(tick);
        }
      };
      if (Build.VERSION.SDK_INT >= 24) cm.registerDefaultNetworkCallback(cb);
      else cm.registerNetworkCallback(new NetworkRequest.Builder().build(), cb);
    } catch (Exception e) { cb = null; }
  }

  void unreg(){
    if (cb == null) return;
    try { ((ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE)).unregisterNetworkCallback(cb); } catch (Exception e) {}
    cb = null;
  }

  void kill(){
    unreg();
    h.removeCallbacks(tick);
    h.removeCallbacks(stop);
    try {
      if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE);
      else stopForeground(true);
    } catch (Exception e) {}
    stopSelf();
  }

  @Override public void onDestroy(){
    inst = null;
    unreg();
    h.removeCallbacks(tick);
    h.removeCallbacks(stop);
    try { ex.shutdown(); } catch (Exception e) {}
    super.onDestroy();
  }
}
