package com.zeusclaup.chairman;

import android.content.Context;
import android.content.SharedPreferences;

/** What the phone remembers: the last call seen, and when a postponed call rings again. */
final class Store {
  static final String CALLS = "https://raw.githubusercontent.com/gibrilkanu37-web/zausclud/main/phone/call.json";
  static final String APP = "https://claude.ai/artifact/TqeboSu1EPK8NDPEughsnn";
  static final long EVERY = 3 * 60_000L;

  static SharedPreferences prefs(Context c) { return c.getSharedPreferences("chairman", Context.MODE_PRIVATE); }
  static String last(Context c) { return prefs(c).getString("last", ""); }
  static void last(Context c, String id) { prefs(c).edit().putString("last", id).apply(); }
  static long again(Context c) { return prefs(c).getLong("again", 0); }
  static void again(Context c, long at) { prefs(c).edit().putLong("again", at).apply(); }
  static int tries(Context c) { return prefs(c).getInt("tries", 0); }
  static void tries(Context c, int n) { prefs(c).edit().putInt("tries", n).apply(); }
  static void checked(Context c, boolean ok) {
    SharedPreferences.Editor e = prefs(c).edit().putLong("asked", System.currentTimeMillis());
    if (ok) e.putLong("reached", System.currentTimeMillis());
    e.apply();
  }
  /** The daily meeting, in minutes after midnight. -1 means off. */
  static int daily(Context c) { return prefs(c).getInt("daily", -1); }
  static void daily(Context c, int minutes) {
    boolean past = minutes >= 0 && minutes <= minuteNow();
    prefs(c).edit().putInt("daily", minutes).putString("met", past ? today() : "").apply();
  }
  static boolean dailyDue(Context c) {
    int at = daily(c), late = minuteNow() - at;
    return at >= 0 && late >= 0 && late < 120 && !today().equals(prefs(c).getString("met", ""));
  }
  static void met(Context c) { prefs(c).edit().putString("met", today()).apply(); }
  /** What the phone is ringing for: the daily meeting, or something urgent. */
  static boolean meeting(Context c) { return prefs(c).getBoolean("meeting", false); }
  static void meeting(Context c, boolean yes) { prefs(c).edit().putBoolean("meeting", yes).apply(); }
  static String clock(int minutes) { return String.format(java.util.Locale.UK, "%02d:%02d", minutes / 60, minutes % 60); }
  private static int minuteNow() { java.util.Calendar k = java.util.Calendar.getInstance(); return k.get(java.util.Calendar.HOUR_OF_DAY) * 60 + k.get(java.util.Calendar.MINUTE); }
  private static String today() { return new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.UK).format(new java.util.Date()); }

  static long reached(Context c) { return prefs(c).getLong("reached", 0); }
}
