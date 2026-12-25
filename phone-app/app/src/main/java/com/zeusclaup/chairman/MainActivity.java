package com.zeusclaup.chairman;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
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
  private Button fix;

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
    for (Button x : new Button[]{fix, test, talk}) {
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Look.dp(this, 58));
      p.setMargins(0, 0, 0, Look.dp(this, 12));
      all.addView(x, p);
    }
    ScrollView s = new ScrollView(this);
    s.addView(all);
    setContentView(s);
    fix.setOnClickListener(v -> step());
    test.setOnClickListener(v -> { test.setText("Lock your phone. It rings in 8 seconds"); hand.postDelayed(() -> { Watch.ring(getApplicationContext()); test.setText("Let him ring now"); }, 8_000); });
    talk.setOnClickListener(v -> { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Store.APP))); } catch (RuntimeException ignored) { } });
    Watch.listen(this);
    Tick.next(this, 2_000);
  }

  private boolean mayNotify() { return Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED; }
  private boolean mayFill() { return Build.VERSION.SDK_INT < 34 || getSystemService(NotificationManager.class).canUseFullScreenIntent(); }
  private boolean mayStayAwake() { return ((PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName()); }

  /** Asks for one thing at a time, on the phone's own screens. */
  private void step() {
    Uri me = Uri.parse("package:" + getPackageName());
    try {
      if (!mayNotify()) {
        if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) || !Store.prefs(this).getBoolean("askedNote", false)) { Store.prefs(this).edit().putBoolean("askedNote", true).apply(); requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1); }
        else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
      } else if (!mayFill()) startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, me));
      else if (!mayStayAwake()) startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, me));
    } catch (RuntimeException e) { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, me)); }
  }

  private void show() {
    boolean ready = mayNotify() && mayFill() && mayStayAwake();
    fix.setVisibility(ready ? View.GONE : View.VISIBLE);
    fix.setText(!mayNotify() ? "Step 1 of 3: let him send notices" : !mayFill() ? "Step 2 of 3: let him fill the screen" : "Step 3 of 3: let him reach you while the phone sleeps");
    long at = Store.reached(this);
    state.setText(!ready ? "He cannot ring you yet." : at == 0 ? "Opening the line." : "He can ring this phone. Line checked " + (System.currentTimeMillis() - at < 60_000 ? "just now." : DateUtils.getRelativeTimeSpanString(at) + "."));
    hand.postDelayed(this::show, 3_000);
  }

  @Override protected void onResume() { super.onResume(); show(); }
  @Override protected void onPause() { hand.removeCallbacksAndMessages(null); super.onPause(); }
}
