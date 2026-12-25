package com.zeusclaup.chairman;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** One screen: is the line open, try the ring, go and talk to him. */
public class MainActivity extends Activity {
  private final Handler hand = new Handler(Looper.getMainLooper());
  private TextView state;
  private Button fix, daily;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout all = new LinearLayout(this);
    all.setOrientation(LinearLayout.VERTICAL);
    all.setGravity(Gravity.CENTER_HORIZONTAL);
    int g = Look.dp(this, 22);
    all.setPadding(g, 0, g, g * 2);
    ImageView face = new ImageView(this);
    face.setImageResource(R.drawable.face);
    face.setScaleType(ImageView.ScaleType.CENTER_CROP);
    face.setContentDescription("The Chairman");
    LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, Look.dp(this, 360));
    fp.setMargins(-g, 0, -g, g);
    all.addView(face, fp);
    all.addView(Look.text(this, "The Chairman", 30, true));
    state = Look.text(this, "", 17, false);
    state.setPadding(0, Look.dp(this, 8), 0, Look.dp(this, 22));
    all.addView(state);
    fix = Look.button(this, "Finish the setup", 0xFFC8371E);
    Button test = Look.button(this, "Let him ring now", 0xFF1F8A4C), talk = Look.button(this, "Talk to him", 0xFF3A302B);
    daily = Look.button(this, "", 0xFF3A302B);
    for (Button x : new Button[]{fix, talk, daily, test}) {
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Look.dp(this, 58));
      p.setMargins(0, 0, 0, Look.dp(this, 12));
      all.addView(x, p);
    }
    ScrollView s = new ScrollView(this);
    s.addView(all);
    setContentView(s);
    fix.setOnClickListener(v -> step());
    daily.setOnClickListener(v -> pickTime());
    test.setOnClickListener(v -> { Store.meeting(this, false); test.setText("Lock your phone. It rings in 8 seconds"); hand.postDelayed(() -> { Watch.ring(getApplicationContext()); test.setText("Let him ring now"); }, 8_000); });
    talk.setOnClickListener(v -> { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Store.APP))); } catch (RuntimeException ignored) { } });
    Watch.listen(this);
    Tick.next(this, 2_000);
  }

  /** He rings every day at the time that Gibril picks here. This needs no internet. */
  private void pickTime() {
    int at = Store.daily(this) < 0 ? 17 * 60 : Store.daily(this);
    TimePickerDialog d = new TimePickerDialog(this, android.R.style.Theme_DeviceDefault_Dialog_Alert, (v, h, m) -> { Store.daily(this, h * 60 + m); Tick.next(this, Store.EVERY); dailyLabel(); }, at / 60, at % 60, true);
    d.setTitle("When should he ring you every day?");
    d.setButton(DialogInterface.BUTTON_NEUTRAL, "No daily call", (x, w) -> { Store.daily(this, -1); dailyLabel(); });
    d.show();
  }
  private void dailyLabel() { daily.setText(Store.daily(this) < 0 ? "Daily call: off" : "Daily call: " + Store.clock(Store.daily(this))); }

  private boolean mayNotify() { return Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED; }
  private boolean mayFill() { return Build.VERSION.SDK_INT < 34 || getSystemService(NotificationManager.class).canUseFullScreenIntent(); }
  private boolean mayStayAwake() { return ((PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName()); }

  /** TECNO, Infinix and itel phones close apps in the background unless they are on the auto-start list. */
  private boolean strict() {
    String m = (Build.MANUFACTURER + " " + Build.BRAND).toLowerCase(java.util.Locale.ROOT);
    return m.contains("tecno") || m.contains("infinix") || m.contains("itel") || m.contains("transsion");
  }
  private boolean mayStart() { return !strict() || Store.prefs(this).getBoolean("autostart", false); }
  private void autostart() {
    new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Last step: auto-start")
        .setMessage("Your phone closes apps to save power, and then he cannot ring you.\n\n1. Open Phone Master, find Auto-start, and switch on Chairman.\n2. Open your recent apps and lock Chairman there, so that \"clear all\" leaves him alone.\n\nThen come back and tap \"It is done\".")
        .setPositiveButton("Open Phone Master", (d, w) -> phoneMaster())
        .setNegativeButton("It is done", (d, w) -> Store.prefs(this).edit().putBoolean("autostart", true).apply()).show();
  }
  private void phoneMaster() {
    for (String p : new String[]{"com.transsion.phonemaster", "com.transsion.phonemanager"}) {
      Intent i = getPackageManager().getLaunchIntentForPackage(p);
      if (i != null) try { startActivity(i); return; } catch (RuntimeException ignored) { }
    }
    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
  }

  /** Asks for one thing at a time, on the phone's own screens. */
  private void step() {
    Uri me = Uri.parse("package:" + getPackageName());
    try {
      if (!mayNotify()) {
        if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) || !Store.prefs(this).getBoolean("askedNote", false)) { Store.prefs(this).edit().putBoolean("askedNote", true).apply(); requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1); }
        else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
      } else if (!mayFill()) startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, me));
      else if (!mayStayAwake()) startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, me));
      else if (!mayStart()) autostart();
    } catch (RuntimeException e) { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, me)); }
  }

  private void show() {
    boolean ready = mayNotify() && mayFill() && mayStayAwake() && mayStart();
    String of = strict() ? " of 4: " : " of 3: ";
    fix.setVisibility(ready ? View.GONE : View.VISIBLE);
    fix.setText(!mayNotify() ? "Step 1" + of + "let him send notices" : !mayFill() ? "Step 2" + of + "let him fill the screen" : !mayStayAwake() ? "Step 3" + of + "let him reach you while the phone sleeps" : "Step 4" + of + "keep him running");
    long at = Store.reached(this);
    state.setText(!ready ? "He cannot ring you yet." : at == 0 ? "Opening the line." : "He can ring this phone. Line checked " + (System.currentTimeMillis() - at < 60_000 ? "just now." : DateUtils.getRelativeTimeSpanString(at) + "."));
    hand.postDelayed(this::show, 3_000);
  }

  @Override protected void onResume() { super.onResume(); dailyLabel(); show(); }
  @Override protected void onPause() { hand.removeCallbacksAndMessages(null); super.onPause(); }
}
