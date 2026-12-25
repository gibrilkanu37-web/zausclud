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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
    lock.acquire(45_000);
    new Thread(() -> {
      try { check(c); } finally { if (lock.isHeld()) lock.release(); done.finish(); }
    }).start();
  }

  static void check(Context c) {
    long again = Store.again(c);
    if (again > 0 && System.currentTimeMillis() >= again) { Store.again(c, 0); Watch.ring(c); return; }
    if (Store.dailyDue(c)) { Store.met(c); Store.tries(c, 0); Store.meeting(c, true); Watch.ring(c); return; }
    boolean new1 = false, new2 = false, heard = false;
    if (!Store.token(c).isEmpty()) try {
      JSONObject r = Line.ask(c, Line.body("check"), 9_000), o = r.optJSONObject("call");
      if (!r.has("error")) heard = true;
      if (o != null && fresh(c, o.optString("id"), System.currentTimeMillis())) {
        Store.checked(c, true);
        Store.call(c, o.optString("id"), o.optString("why"), o.optString("words"));
        Store.tries(c, 0);
        Store.meeting(c, false);
        Watch.ring(c);
        return;
      }
    } catch (Exception ignored) { }
    String page = get(Store.FAST, null);
    if (page == null) page = get(Store.CALLS, null);
    if (page != null) try {
      JSONObject o = new JSONObject(page);
      heard = true;
      new1 = fresh(c, o.optString("id", "none"), time(o.optString("at"), "yyyy-MM-dd'T'HH:mm:ss'Z'"));
    } catch (Exception ignored) { }
    String name = get(Store.BELL, "Content-Disposition");
    if (name != null) {
      heard = true;
      Matcher m = Pattern.compile("ring-(\\d{8}-\\d{4})").matcher(name);
      if (m.find()) new2 = fresh(c, "bell-" + m.group(1), time(m.group(1), "yyyyMMdd-HHmm"));
    }
    Store.checked(c, heard);
    if (new1 || new2) { Store.call(c, "", "", ""); Store.tries(c, 0); Store.meeting(c, false); Watch.ring(c); }
  }

  /** True once for each call that is new and less than three hours old. */
  private static boolean fresh(Context c, String id, long at) {
    if (id.isEmpty() || id.equals("none") || Store.seen(c, id)) return false;
    Store.see(c, id);
    return System.currentTimeMillis() - at < 3 * 3_600_000L;
  }

  /** The fast address is at most a minute old but has an hourly limit. The slow one has no limit and can be five minutes old. */
  private static String get(String address, String header) {
    HttpURLConnection h = null;
    try {
      h = (HttpURLConnection) new URL(address).openConnection();
      h.setConnectTimeout(6_000);
      h.setReadTimeout(5_000);
      h.setUseCaches(false);
      h.setRequestProperty("Accept", "application/vnd.github.raw+json");
      if (h.getResponseCode() != 200) return null;
      if (header != null) return h.getHeaderField(header);
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      try (InputStream in = h.getInputStream()) {
        byte[] b = new byte[1024];
        int n;
        while ((n = in.read(b)) > 0 && out.size() < 8192) out.write(b, 0, n);
      }
      return out.toString("UTF-8");
    } catch (Exception e) { return null; } finally { if (h != null) h.disconnect(); }
  }

  private static long time(String s, String form) {
    try {
      SimpleDateFormat f = new SimpleDateFormat(form, Locale.US);
      f.setTimeZone(TimeZone.getTimeZone("UTC"));
      return f.parse(s).getTime();
    } catch (Exception e) { return System.currentTimeMillis(); }
  }
}
