package com.zeusclaup.chairman;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/** The incoming call: his face, Answer, or in 30 minutes. */
public class RingActivity extends Activity {
  private final Handler hand = new Handler(Looper.getMainLooper());
  private TextToSpeech voice;
  private boolean left;
  private TextView line;
  private final BroadcastReceiver over = new BroadcastReceiver() { @Override public void onReceive(Context c, Intent i) { finish(); } };

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
    else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    voice = new TextToSpeech(this, s -> { if (s == TextToSpeech.SUCCESS && voice != null) { voice.setLanguage(Locale.UK); voice.setPitch(.75f); voice.setSpeechRate(.92f); } });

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
    line = Look.text(this, Store.meeting(this) ? "Time for your daily meeting" : "He needs you now", 18, false);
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

  private void answer() {
    Watch.send(this, Watch.STOP);
    boolean meeting = Store.meeting(this);
    String words = meeting ? "Gibril, this is the Chairman. It is time for our meeting. I am opening my office. Tap, give me the report, and I will tell you where we stand."
        : "Gibril, this is the Chairman. I need you now. I am opening my office, tap Answer there and I will tell you everything.";
    line.setText(meeting ? "I am opening my office. Tap \"Give me the report\" there." : "I need you now. I am opening my office. Tap Answer there.");
    voice.setOnUtteranceProgressListener(new UtteranceProgressListener() {
      @Override public void onStart(String id) { }
      @Override public void onDone(String id) { hand.post(RingActivity.this::office); }
      @Override public void onError(String id) { hand.post(RingActivity.this::office); }
    });
    if (voice.speak(words, TextToSpeech.QUEUE_FLUSH, null, "hello") != TextToSpeech.SUCCESS) hand.postDelayed(this::office, 1500);
    hand.postDelayed(this::office, 14_000);
  }

  private void office() {
    if (left) return;
    left = true;
    if (Build.VERSION.SDK_INT >= 26) ((KeyguardManager) getSystemService(KEYGUARD_SERVICE)).requestDismissKeyguard(this, null);
    try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Store.APP))); } catch (RuntimeException e) { line.setText("Open the Chairman in Claude."); return; }
    finish();
  }

  @Override public void onBackPressed() { }
  @Override protected void onDestroy() {
    hand.removeCallbacksAndMessages(null);
    unregisterReceiver(over);
    if (voice != null) { voice.shutdown(); voice = null; }
    super.onDestroy();
  }
}
