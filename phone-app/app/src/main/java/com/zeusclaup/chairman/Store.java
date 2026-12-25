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
  static long reached(Context c) { return prefs(c).getLong("reached", 0); }
}
