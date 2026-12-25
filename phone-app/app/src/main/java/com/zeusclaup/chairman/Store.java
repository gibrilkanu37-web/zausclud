package com.zeusclaup.chairman;

import android.content.Context;
import android.content.SharedPreferences;

/** What the phone remembers: the last call seen, and when a postponed call rings again. */
final class Store {
  static final String CALLS = "https://raw.githubusercontent.com/gibrilkanu37-web/zausclud/main/phone/call.json";
  static final String FAST = "https://api.github.com/repos/gibrilkanu37-web/zausclud/contents/phone/call.json?ref=main";
  /** A second line: a small file in Gibril's Drive. Only its name matters. */
  static final String BELL = "https://drive.google.com/uc?export=download&id=1UGdYZbzvcWthnysa2ijH0vQEtmvZz8Le";
  /** His own server: brain, memory and private messages. Nothing secret is written here. */
  static final String SERVER = "https://ykfserkgeuafflmrpsxm.supabase.co/functions/v1/chairman";
  static final long EVERY = 3 * 60_000L;

  static SharedPreferences prefs(Context c) { return c.getSharedPreferences("chairman", Context.MODE_PRIVATE); }
  static boolean seen(Context c, String id) { return ("|" + prefs(c).getString("seen", "") + "|").contains("|" + id + "|") || id.equals(prefs(c).getString("last", "")); }
  static void see(Context c, String id) {
    String all = id + "|" + prefs(c).getString("seen", "");
    prefs(c).edit().putString("seen", all.length() > 400 ? all.substring(0, 400) : all).apply();
  }
  static String token(Context c) { return prefs(c).getString("token", ""); }
  static void token(Context c, String t) { prefs(c).edit().putString("token", t).commit(); }
  /** The message that goes with the call that is ringing. It is already here when he taps Answer. */
  static void call(Context c, String id, String why, String words) { prefs(c).edit().putString("callId", id).putString("callWhy", why).putString("callWords", words).commit(); }
  static String callId(Context c) { return prefs(c).getString("callId", ""); }
  static String why(Context c) { return prefs(c).getString("callWhy", ""); }
  static String words(Context c) { return prefs(c).getString("callWords", ""); }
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
  /** Milliseconds until the next daily meeting that has not been held, or -1. */
  static long untilDaily(Context c) {
    int at = daily(c);
    if (at < 0) return -1;
    java.util.Calendar k = java.util.Calendar.getInstance(), n = java.util.Calendar.getInstance();
    k.set(java.util.Calendar.HOUR_OF_DAY, at / 60); k.set(java.util.Calendar.MINUTE, at % 60); k.set(java.util.Calendar.SECOND, 0);
    if (!k.after(n)) k.add(java.util.Calendar.DAY_OF_YEAR, 1);
    return k.getTimeInMillis() - n.getTimeInMillis();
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
