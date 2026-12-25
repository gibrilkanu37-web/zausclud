package com.zeusclaup.chairman;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.TimeZone;

/** Every few minutes: is there a new call? Works while the phone sleeps. */
public class Tick extends BroadcastReceiver {
  static void next(Context c, long in) {
    AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    PendingIntent pi = PendingIntent.getBroadcast(c, 1, new Intent(c, Tick.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    long daily = Store.untilDaily(c);
    if (daily >= 0) in = Math.min(in, daily + 1_000);
    long at = SystemClock.elapsedRealtime() + in;
    boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
    if (exact) am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi);
    else am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi);
  }

  @Override public void onReceive(Context context, Intent intent) {
    final Context c = context.getApplicationContext();
    next(c, Store.EVERY);
    final PendingResult done = goAsync();
    final PowerManager.WakeLock lock = ((PowerManager) c.getSystemService(Context.POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "chairman:tick");
    lock.acquire(25_000);
    new Thread(() -> {
      try { check(c); } finally { if (lock.isHeld()) lock.release(); done.finish(); }
    }).start();
  }

  static void check(Context c) {
    long again = Store.again(c);
    if (again > 0 && System.currentTimeMillis() >= again) { Store.again(c, 0); Watch.ring(c); return; }
    if (Store.dailyDue(c)) { Store.met(c); Store.tries(c, 0); Store.meeting(c, true); Watch.ring(c); return; }
    try {
      String page = get(Store.FAST);
      if (page == null) page = get(Store.CALLS);
      Store.checked(c, page != null);
      if (page == null) return;
      JSONObject o = new JSONObject(page);
      String id = o.optString("id", "none");
      if (id.isEmpty() || id.equals("none") || id.equals(Store.last(c))) return;
      Store.last(c, id);
      if (System.currentTimeMillis() - time(o.optString("at")) > 3 * 3_600_000L) return;
      Store.tries(c, 0);
      Store.meeting(c, false);
      Watch.ring(c);
    } catch (Exception e) {
      Store.checked(c, false);
    }
  }

  /** The fast address is at most a minute old but has an hourly limit. The slow one has no limit and can be five minutes old. */
  private static String get(String address) {
    HttpURLConnection h = null;
    try {
      h = (HttpURLConnection) new URL(address).openConnection();
      h.setConnectTimeout(6_000);
      h.setReadTimeout(5_000);
      h.setUseCaches(false);
      h.setRequestProperty("Accept", "application/vnd.github.raw+json");
      if (h.getResponseCode() != 200) return null;
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      try (InputStream in = h.getInputStream()) {
        byte[] b = new byte[1024];
        int n;
        while ((n = in.read(b)) > 0 && out.size() < 8192) out.write(b, 0, n);
      }
      return out.toString("UTF-8");
    } catch (Exception e) { return null; } finally { if (h != null) h.disconnect(); }
  }

  private static long time(String s) {
    try {
      SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
      f.setTimeZone(TimeZone.getTimeZone("UTC"));
      return f.parse(s).getTime();
    } catch (Exception e) { return System.currentTimeMillis(); }
  }
}
