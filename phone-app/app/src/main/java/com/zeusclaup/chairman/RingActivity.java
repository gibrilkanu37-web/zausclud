package com.zeusclaup.chairman;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The incoming call: his face, Answer, or in 30 minutes. */
public class RingActivity extends Activity {
  private TextView line;
  private final BroadcastReceiver over = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) { finish(); } };

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
    else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

    FrameLayout all = new FrameLayout(this);
    ImageView face = new ImageView(this);
    face.setImageResource(R.drawable.face);
    face.setScaleType(ImageView.ScaleType.CENTER_CROP);
    face.setContentDescription("The Chairman");
    all.addView(face, new FrameLayout.LayoutParams(-1, -1));

    LinearLayout low = new LinearLayout(this);
    low.setOrientation(LinearLayout.VERTICAL);
    low.setGravity(Gravity.CENTER_HORIZONTAL);
    low.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x000B0706, 0xE60B0706, 0xFF0B0706}));
    int g = Look.dp(this, 20);
    low.setPadding(g, Look.dp(this, 80), g, Look.dp(this, 40));
    low.addView(Look.text(this, "The Chairman is calling", 27, true));
    line = Look.text(this, Store.meeting(this) ? "Time for your daily meeting" : Store.why(this).isEmpty() ? "He needs you now" : Store.why(this), 18, false);
    line.setPadding(0, Look.dp(this, 6), 0, Look.dp(this, 26));
    low.addView(line);
    LinearLayout row = new LinearLayout(this);
    Button later = Look.button(this, "In 30 minutes", 0xFFC8371E), yes = Look.button(this, "Answer", 0xFF1F8A4C);
    LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, Look.dp(this, 60), 1);
    half.setMargins(Look.dp(this, 6), 0, Look.dp(this, 6), 0);
    row.addView(later, half);
    row.addView(yes, half);
    low.addView(row, new LinearLayout.LayoutParams(-1, -2));
    all.addView(low, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
    setContentView(all);

    later.setOnClickListener(v -> { Watch.send(this, Watch.LATER); finish(); });
    yes.setOnClickListener(v -> { yes.setEnabled(false); later.setEnabled(false); answer(); });
    IntentFilter f = new IntentFilter("com.zeusclaup.chairman.OVER");
    if (Build.VERSION.SDK_INT >= 33) registerReceiver(over, f, RECEIVER_NOT_EXPORTED); else registerReceiver(over, f);
  }

  /** The call goes on inside the app, also over the lock screen. */
  private void answer() {
    Watch.send(this, Watch.STOP);
    ((android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE)).cancel(5);
    startActivity(CallActivity.open(this, Store.meeting(this) ? CallActivity.MEETING : CallActivity.ANSWER));
    finish();
  }

  @Override public void onBackPressed() { }
  @Override protected void onDestroy() {
    unregisterReceiver(over);
    super.onDestroy();
  }
}
