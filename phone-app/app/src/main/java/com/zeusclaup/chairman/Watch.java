package com.zeusclaup.chairman;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;

/** Keeps the line open, and rings like a phone call. */
public class Watch extends Service {
  static final String RING = "ring", STOP = "stop", LATER = "later";
  private static final int LINE = 1, CALL = 2;
  private final Handler hand = new Handler(Looper.getMainLooper());
  private MediaPlayer bell;
  private Vibrator buzz;
  private PowerManager.WakeLock lock;
  private boolean ringing;

  static void send(Context c, String what) {
    Intent i = new Intent(c, Watch.class).setAction(what);
    try { if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i); } catch (RuntimeException e) { if (RING.equals(what)) notifyCall(c); }
  }
  static void listen(Context c) { send(c, null); }
  static void ring(Context c) { send(c, RING); }

  private static void channels(Context c) {
    if (Build.VERSION.SDK_INT < 26) return;
    NotificationManager nm = c.getSystemService(NotificationManager.class);
    NotificationChannel a = new NotificationChannel("line", "Line to the Chairman", NotificationManager.IMPORTANCE_MIN);
    NotificationChannel b = new NotificationChannel("call", "Calls from the Chairman", NotificationManager.IMPORTANCE_HIGH);
    b.setSound(null, null);
    b.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
    b.setBypassDnd(true);
    nm.createNotificationChannel(a);
    nm.createNotificationChannel(b);
  }

  private static Notification.Builder builder(Context c, String channel) {
    return Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, channel) : new Notification.Builder(c);
  }

  private static PendingIntent screen(Context c) {
    return PendingIntent.getActivity(c, 2, new Intent(c, RingActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }

  static void notifyCall(Context c) {
    channels(c);
    Notification n = builder(c, "call").setSmallIcon(R.drawable.ic_chair).setContentTitle("The Chairman is calling").setContentText(Store.meeting(c) ? "Time for your daily meeting. Tap to answer." : (Store.why(c).isEmpty() ? "He needs you now" : Store.why(c)) + ". Tap to answer.")
        .setCategory(Notification.CATEGORY_CALL).setOngoing(true).setPriority(Notification.PRIORITY_MAX).setVisibility(Notification.VISIBILITY_PUBLIC)
        .setContentIntent(screen(c)).setFullScreenIntent(screen(c), true).build();
    ((NotificationManager) c.getSystemService(NOTIFICATION_SERVICE)).notify(CALL, n);
  }

  private void line() {
    channels(this);
    PendingIntent home = PendingIntent.getActivity(this, 3, new Intent(this, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    Notification n = builder(this, "line").setSmallIcon(R.drawable.ic_chair).setContentTitle("The Chairman can reach you").setContentIntent(home).setOngoing(true).build();
    if (Build.VERSION.SDK_INT >= 34) startForeground(LINE, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
    else startForeground(LINE, n);
  }

  @Override public int onStartCommand(Intent i, int flags, int id) {
    line();
    String a = i == null ? null : i.getAction();
    if (RING.equals(a)) start();
    else if (STOP.equals(a)) { Store.tries(this, 0); Store.again(this, 0); quiet(); }
    else if (LATER.equals(a)) { Store.tries(this, 0); Store.again(this, System.currentTimeMillis() + 30 * 60_000L); Tick.next(this, Store.EVERY); quiet(); }
    return START_STICKY;
  }

  private void start() {
    if (ringing) return;
    ringing = true;
    lock = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "chairman:ring");
    lock.acquire(70_000);
    notifyCall(this);
    AudioAttributes how = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
    try {
      bell = new MediaPlayer();
      bell.setAudioAttributes(how);
      bell.setDataSource(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE));
      bell.setLooping(true);
      bell.prepare();
      bell.start();
    } catch (Exception e) { bell = null; }
    buzz = (Vibrator) getSystemService(VIBRATOR_SERVICE);
    long[] p = {0, 900, 700};
    try { if (Build.VERSION.SDK_INT >= 26) buzz.vibrate(VibrationEffect.createWaveform(p, 0), how); else buzz.vibrate(p, 0, how); } catch (RuntimeException ignored) { }
    hand.postDelayed(this::missed, 55_000);
  }

  /** Nobody answered: ring again after ten minutes, three times in all. */
  private void missed() {
    int n = Store.tries(this) + 1;
    Store.tries(this, n);
    Store.again(this, n < 3 ? System.currentTimeMillis() + 10 * 60_000L : 0);
    quiet();
    Notification m = builder(this, "call").setSmallIcon(R.drawable.ic_chair).setContentTitle("The Chairman called").setContentText("Tap to hear what he needs.").setAutoCancel(true)
        .setContentIntent(PendingIntent.getActivity(this, 4, CallActivity.open(this, Store.meeting(this) ? CallActivity.MEETING : CallActivity.ANSWER), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)).build();
    ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(5, m);
    sendBroadcast(new Intent("com.zeusclaup.chairman.OVER").setPackage(getPackageName()));
  }

  private void quiet() {
    ringing = false;
    hand.removeCallbacksAndMessages(null);
    if (bell != null) { try { bell.stop(); } catch (RuntimeException ignored) { } bell.release(); bell = null; }
    if (buzz != null) { buzz.cancel(); buzz = null; }
    if (lock != null && lock.isHeld()) lock.release();
    ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).cancel(CALL);
  }

  @Override public void onDestroy() { quiet(); super.onDestroy(); }
  @Override public IBinder onBind(Intent i) { return null; }
}
