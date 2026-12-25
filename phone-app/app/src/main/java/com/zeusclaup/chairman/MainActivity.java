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
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The front door: call him, write to him, and see that he can ring this phone and be heard. */
public class MainActivity extends Activity {
  private final Handler hand = new Handler(Looper.getMainLooper());
  private TextView state;
  private Button fix, daily, sound;
  private Voice voice;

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
    LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, Look.dp(this, 300));
    fp.setMargins(-g, 0, -g, g);
    all.addView(face, fp);
    all.addView(Look.text(this, "The Chairman", 30, true));
    state = Look.text(this, "", 17, false);
    state.setPadding(0, Look.dp(this, 8), 0, Look.dp(this, 22));
    all.addView(state);
    fix = Look.button(this, "Finish the setup", 0xFFC8371E);
    Button call = Look.button(this, "Call him", 0xFF1F8A4C), write = Look.button(this, "Write to him", 0xFF3A302B), test = Look.button(this, "Let him ring now", 0xFF3A302B);
    sound = Look.button(this, "Check his voice", 0xFF3A302B);
    daily = Look.button(this, "", 0xFF3A302B);
    for (Button x : new Button[]{call, write, fix, daily, test, sound}) {
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Look.dp(this, 58));
      p.setMargins(0, 0, 0, Look.dp(this, 12));
      all.addView(x, p);
    }
    ScrollView s = new ScrollView(this);
    s.addView(all);
    setContentView(s);
    fix.setOnClickListener(v -> step());
    daily.setOnClickListener(v -> pickTime());
    call.setOnClickListener(v -> { if (paired()) startActivity(CallActivity.open(this, CallActivity.CALL)); });
    write.setOnClickListener(v -> { if (paired()) startActivity(CallActivity.open(this, CallActivity.WRITE)); });
    sound.setOnClickListener(v -> checkVoice());
    test.setOnClickListener(v -> { Store.meeting(this, false); Store.call(this, "", "Test call", "Gibril, this is the Chairman. If you can hear me, my line to you works. This was only a test, so there is nothing to sign and nothing to fear. When a real call comes, you will hear my whole message right here, in my own office, and then you can answer me."); test.setText("Lock your phone. It rings in 8 seconds"); Store.tries(this, 0); Store.again(this, System.currentTimeMillis() + 7_500); Tick.next(this, 8_000); hand.postDelayed(() -> test.setText("Let him ring now"), 12_000); });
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

  /** The phone gets its own key once, for a code that works one time. */
  private boolean paired() { if (!Store.token(this).isEmpty()) return true; pair(""); return false; }
  private void pair(String note) {
    EditText in = new EditText(this);
    in.setHint("Your code");
    in.setSingleLine(true);
    in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
    new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Connect this phone to him").setMessage(note + "Type the code that Claude gave you. It works once, and only this phone can then talk to him.").setView(in)
        .setNegativeButton("Later", null).setPositiveButton("Connect", (d, w) -> {
          String code = in.getText().toString().trim();
          state.setText("Connecting.");
          new Thread(() -> {
            String wrong = "There is no internet right now.\n\n";
            try {
              org.json.JSONObject a = Line.ask(getApplicationContext(), Line.body("pair").put("code", code), 20_000);
              if (a.has("token")) { Store.token(getApplicationContext(), a.getString("token")); wrong = null; } else wrong = "That code did not work. Check it, or ask for a new one.\n\n";
            } catch (Exception ignored) { }
            final String x = wrong;
            runOnUiThread(() -> { if (isFinishing()) return; if (x == null) { Tick.next(this, 1_000); refresh(); } else pair(x); });
          }).start();
        }).show();
  }

  /** Does his voice really make a sound? It is measured first, and then played. */
  private void checkVoice() {
    if (voice != null) voice.close();
    sound.setText("Checking");
    voice = new Voice(this, s -> { });
    voice.measure(top -> {
      if (voice == null) return;
      int s = voice.state();
      if (s == Voice.FINE && top < 300) s = Voice.STUCK;
      if (s != Voice.FINE) { sound.setText("Check his voice"); tell(s); return; }
      sound.setText("Listen");
      voice.say("Gibril, this is the Chairman. Can you hear me?", () -> {
        sound.setText("Check his voice");
        if (voice != null && voice.state() != Voice.FINE) { tell(voice.state()); return; }
        if (!isFinishing()) new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Did you hear him?").setMessage("He said: Gibril, this is the Chairman. Can you hear me?")
            .setPositiveButton("Yes", null).setNegativeButton("No", (d, w) -> tell(Voice.STUCK)).show();
      });
    });
  }
  private void tell(int s) {
    if (isFinishing()) return;
    new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("You cannot hear him yet").setMessage(CallActivity.trouble(s, false))
        .setPositiveButton(CallActivity.trouble(s, true), (d, w) -> CallActivity.repair(this, s, this::checkVoice)).setNegativeButton("Later", null).show();
  }

  private boolean mayHear() { return checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED; }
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
      if (Store.token(this).isEmpty()) pair("");
      else if (!mayHear()) {
        if (shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO) || !Store.prefs(this).getBoolean("askedMic", false)) { Store.prefs(this).edit().putBoolean("askedMic", true).apply(); requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 2); }
        else startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, me));
      } else if (!mayNotify()) {
        if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) || !Store.prefs(this).getBoolean("askedNote", false)) { Store.prefs(this).edit().putBoolean("askedNote", true).apply(); requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1); }
        else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
      } else if (!mayFill()) startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, me));
      else if (!mayStayAwake()) startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, me));
      else if (!mayStart()) autostart();
    } catch (RuntimeException e) { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, me)); }
  }

  private void refresh() { hand.removeCallbacks(shows); show(); }
  private final Runnable shows = this::show;
  private void show() {
    boolean key = !Store.token(this).isEmpty(), ring = mayNotify() && mayFill() && mayStayAwake() && mayStart(), ready = key && mayHear() && ring;
    String of = " of " + (strict() ? 6 : 5) + ": ";
    fix.setVisibility(ready ? View.GONE : View.VISIBLE);
    fix.setText(!key ? "Step 1" + of + "put in your code" : !mayHear() ? "Step 2" + of + "let him hear you" : !mayNotify() ? "Step 3" + of + "let him send notices" : !mayFill() ? "Step 4" + of + "let him fill the screen" : !mayStayAwake() ? "Step 5" + of + "let him reach you while the phone sleeps" : "Step 6" + of + "keep him running");
    long at = Store.reached(this);
    state.setText(!key ? "This phone is not connected to him yet." : !ring ? "He cannot ring you yet." : at == 0 ? "Opening the line." : "He can ring this phone. Line checked " + (System.currentTimeMillis() - at < 60_000 ? "just now." : DateUtils.getRelativeTimeSpanString(at) + "."));
    hand.postDelayed(shows, 3_000);
  }

  @Override protected void onResume() { super.onResume(); dailyLabel(); show(); }
  @Override protected void onPause() { hand.removeCallbacks(shows); super.onPause(); }
  @Override protected void onStop() { if (voice != null) { voice.close(); voice = null; sound.setText("Check his voice"); } super.onStop(); }
}
