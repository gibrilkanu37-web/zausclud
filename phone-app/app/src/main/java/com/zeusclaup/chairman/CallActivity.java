package com.zeusclaup.chairman;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** The talk itself, by voice and by typing, all inside this app. */
public class CallActivity extends Activity implements Ears.Heard {
  static final String HOW = "how", CALL = "call", ANSWER = "answer", MEETING = "meeting", WRITE = "write";

  private Voice voice;
  private Ears ears;
  private TextView state, warning;
  private LinearLayout talk, warn;
  private ScrollView roll;
  private Button fix, speak;
  private EditText box;
  private TextView hearing;
  private String last = "";
  private boolean writing, busy, speaking, gone;

  static Intent open(android.content.Context c, String how) { return new Intent(c, CallActivity.class).putExtra(HOW, how).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP); }

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    String how = getIntent().getStringExtra(HOW);
    writing = WRITE.equals(how);
    if ((ANSWER.equals(how) || MEETING.equals(how)) && Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    setVolumeControlStream(AudioManager.STREAM_MUSIC);
    build();
    ears = new Ears(this, this);
    voice = new Voice(this, this::trouble);
    begin(how);
  }

  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); writing = WRITE.equals(i.getStringExtra(HOW)); hush(); begin(i.getStringExtra(HOW)); }

  private void begin(String how) {
    if (writing) { state.setText("Write to him"); history(); return; }
    if (ANSWER.equals(how)) {
      String words = Store.words(this), id = Store.callId(this);
      if (!id.isEmpty()) ask(Line.body("answered"), "id", id, 15_000, r -> { }, () -> { });
      if (!words.isEmpty()) { him(words, this::listen); return; }
      state.setText("Getting his message");
      ask(Line.body("check"), null, null, 15_000, r -> {
        JSONObject o = r.optJSONObject("call");
        him(o == null ? "Gibril, I rang you, but my message did not reach this phone. Ask me what it was." : o.optString("words"), this::listen);
      }, () -> him("Gibril, I rang you, but your internet is too weak to bring my message. Move to a better place and call me.", this::listen));
    } else if (MEETING.equals(how)) him("Gibril, this is the Chairman. It is time for our meeting.", () -> send("It is time for our daily meeting. Where do we stand, and what is the one thing that I should do next?", false));
    else {
      int h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
      him((h < 12 ? "Good morning" : h < 17 ? "Good afternoon" : "Good evening") + ", Gibril. The Chairman here. What is on your mind?", this::listen);
    }
  }

  /** He says it aloud and it stays on the screen. */
  private void him(String words, Runnable then) {
    if (gone) return;
    last = words;
    line(words, true);
    if (writing) { state.setText("Write to him"); return; }
    ears.stop();
    speaking = true;
    state.setText("He is speaking");
    speak.setText("Stop him");
    voice.say(words, () -> { speaking = false; speak.setText("Speak"); if (!gone && then != null) then.run(); });
  }

  private void listen() {
    if (gone || busy || writing) return;
    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) { state.setText("Let him hear you"); requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 7); return; }
    state.setText("Listening. Speak now");
    speak.setText("Listening");
    ears.listen();
  }
  @Override public void onRequestPermissionsResult(int code, String[] p, int[] got) {
    if (code != 7) return;
    if (got.length > 0 && got[0] == PackageManager.PERMISSION_GRANTED) listen();
    else { speak.setText("Speak"); state.setText("He cannot hear you without the microphone. Type to him below."); }
  }

  @Override public void part(String words) { if (hearing == null) hearing = line("", false); hearing.setText(words); down(); }
  @Override public void all(String words) { drop(); send(words, true); }
  @Override public void nothing(String why) { drop(); speak.setText("Speak"); state.setText(why); }
  private void drop() { if (hearing != null) { talk.removeView(hearing); hearing = null; } }

  private void send(String words, boolean show) {
    if (busy || words.trim().isEmpty()) return;
    hush();
    if (show) line(words, false);
    busy = true;
    state.setText("He is thinking");
    ask(Line.body("say"), "words", words, 60_000, r -> {
      busy = false;
      String s = r.optString("say");
      him(!s.isEmpty() ? s : "pair".equals(r.optString("error")) ? "This phone lost its key to my office. Go back and put in a new code." : "Something broke on my side. Say that again.", this::listen);
    }, () -> { busy = false; him("I cannot reach my office. Check your internet, then say that again.", null); state.setText("No internet. Tap Speak to try again."); });
  }

  private interface Got { void on(JSONObject r); }
  private void ask(JSONObject o, String key, String value, int wait, Got got, Runnable failed) {
    try { if (key != null) o.put(key, value); } catch (org.json.JSONException ignored) { }
    new Thread(() -> {
      JSONObject r = null;
      try { r = Line.ask(getApplicationContext(), o, wait); } catch (Exception ignored) { }
      final JSONObject x = r;
      runOnUiThread(() -> { if (!gone) { if (x == null) failed.run(); else got.on(x); } });
    }).start();
  }

  private void history() {
    ask(Line.body("talk"), null, null, 15_000, r -> {
      JSONArray a = r.optJSONArray("talk");
      for (int i = 0; a != null && i < a.length(); i++) line(a.optJSONObject(i).optString("words"), "chairman".equals(a.optJSONObject(i).optString("who")));
    }, () -> state.setText("No internet, so your old talks are not here."));
  }

  /** Says plainly why he cannot be heard, with one button that solves it. */
  private void trouble(int s) {
    if (warn == null) return;
    boolean bad = !writing && s != Voice.FINE && s != Voice.LOADING;
    warn.setVisibility(bad ? View.VISIBLE : View.GONE);
    if (!bad) return;
    warning.setText(trouble(s, false));
    fix.setText(trouble(s, true));
    fix.setOnClickListener(v -> repair(this, s, () -> trouble(voice.state())));
  }
  static String trouble(int s, boolean button) {
    switch (s) {
      case Voice.NONE: return button ? "Install a voice" : "Your phone has no voice installed, so you cannot hear him. Install \"Speech Recognition & Synthesis\" from Google, then call him again. Until then, read his words here.";
      case Voice.NO_ENGLISH: return button ? "Get the English voice" : "Your phone's voice has no English yet, so you cannot hear him. Download the English voice, then call him again.";
      case Voice.MUTED: return button ? "Turn the sound up" : "The media sound on your phone is off, so you cannot hear him.";
      default: return button ? "Open voice settings" : "Your phone's voice did not start. Open the voice settings, choose Google, and play the sample there.";
    }
  }
  static void repair(Activity a, int s, Runnable done) {
    if (s == Voice.MUTED) {
      AudioManager am = (AudioManager) a.getSystemService(AUDIO_SERVICE);
      am.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) * .7f), AudioManager.FLAG_SHOW_UI);
      done.run();
      return;
    }
    Intent[] ways = s == Voice.NONE ? new Intent[]{new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.google.android.tts")), new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.tts"))}
        : s == Voice.NO_ENGLISH ? new Intent[]{new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA), new Intent("com.android.settings.TTS_SETTINGS")} : new Intent[]{new Intent("com.android.settings.TTS_SETTINGS"), new Intent(android.provider.Settings.ACTION_SETTINGS)};
    for (Intent i : ways) try { a.startActivity(i); return; } catch (RuntimeException ignored) { }
  }

  private void hush() { speaking = false; voice.hush(); ears.stop(); drop(); speak.setText("Speak"); }

  private TextView line(String words, boolean his) {
    TextView t = Look.text(this, words, 18, false);
    t.setGravity(Gravity.START);
    t.setTextIsSelectable(true);
    int p = Look.dp(this, 14);
    t.setPadding(p, Look.dp(this, 10), p, Look.dp(this, 10));
    GradientDrawable g = new GradientDrawable();
    g.setCornerRadius(Look.dp(this, 18));
    g.setColor(his ? 0xFF2A211D : 0xFF1F5A3A);
    t.setBackground(g);
    LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, -2);
    l.gravity = his ? Gravity.START : Gravity.END;
    l.setMargins(his ? 0 : Look.dp(this, 40), 0, his ? Look.dp(this, 40) : 0, Look.dp(this, 10));
    talk.addView(t, l);
    down();
    return t;
  }
  private void down() { roll.post(() -> roll.fullScroll(View.FOCUS_DOWN)); }

  private void build() {
    int g = Look.dp(this, 16);
    LinearLayout all = new LinearLayout(this);
    all.setOrientation(LinearLayout.VERTICAL);
    all.setFitsSystemWindows(true);
    ImageView face = new ImageView(this);
    face.setImageResource(R.drawable.face);
    face.setScaleType(ImageView.ScaleType.CENTER_CROP);
    face.setContentDescription("The Chairman");
    all.addView(face, new LinearLayout.LayoutParams(-1, 0, writing ? 1.2f : 3));
    state = Look.text(this, "Calling", 17, true);
    state.setPadding(g, Look.dp(this, 10), g, Look.dp(this, 10));
    all.addView(state, new LinearLayout.LayoutParams(-1, -2));

    warn = new LinearLayout(this);
    warn.setOrientation(LinearLayout.VERTICAL);
    warn.setPadding(g, 0, g, Look.dp(this, 10));
    warning = Look.text(this, "", 16, false);
    warning.setTextColor(0xFFFFC9A8);
    warning.setPadding(0, 0, 0, Look.dp(this, 8));
    fix = Look.button(this, "", 0xFFC8371E);
    warn.addView(warning);
    warn.addView(fix, new LinearLayout.LayoutParams(-1, Look.dp(this, 52)));
    warn.setVisibility(View.GONE);
    all.addView(warn);

    roll = new ScrollView(this);
    talk = new LinearLayout(this);
    talk.setOrientation(LinearLayout.VERTICAL);
    talk.setPadding(g, 0, g, 0);
    roll.addView(talk);
    all.addView(roll, new LinearLayout.LayoutParams(-1, 0, 4));

    LinearLayout type = new LinearLayout(this);
    type.setPadding(g, Look.dp(this, 8), g, Look.dp(this, 8));
    box = new EditText(this);
    box.setHint("Type to him");
    box.setHintTextColor(0xFFB9ABA3);
    box.setTextColor(Color.WHITE);
    box.setTextSize(17);
    box.setMaxLines(4);
    box.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_AUTO_CORRECT);
    box.setImeOptions(EditorInfo.IME_ACTION_SEND | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    box.setOnEditorActionListener((v, id, e) -> { typed(); return true; });
    Button go = Look.button(this, "Send", 0xFF3A302B);
    type.addView(box, new LinearLayout.LayoutParams(0, -2, 1));
    type.addView(go, new LinearLayout.LayoutParams(-2, Look.dp(this, 52)));
    all.addView(type);
    go.setOnClickListener(v -> typed());

    LinearLayout low = new LinearLayout(this);
    low.setPadding(Look.dp(this, 10), 0, Look.dp(this, 10), g);
    speak = Look.button(this, "Speak", 0xFF1F8A4C);
    Button repeat = Look.button(this, "Say again", 0xFF3A302B), end = Look.button(this, writing ? "Close" : "End", 0xFFC8371E);
    for (Button x : new Button[]{speak, repeat, end}) {
      x.setTextSize(15);
      x.setPadding(0, 0, 0, 0);
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Look.dp(this, 56), 1);
      p.setMargins(Look.dp(this, 5), 0, Look.dp(this, 5), 0);
      low.addView(x, p);
    }
    all.addView(low);
    setContentView(all);
    speak.setOnClickListener(v -> { if (busy) return; writing = false; if (speaking) { hush(); listen(); } else listen(); });
    repeat.setOnClickListener(v -> { if (busy || last.isEmpty()) return; writing = false; hush(); speaking = true; state.setText("He is speaking"); speak.setText("Stop him"); voice.say(last, () -> { speaking = false; speak.setText("Speak"); listen(); }); });
    end.setOnClickListener(v -> finish());
  }

  private void typed() { String s = box.getText().toString().trim(); if (s.isEmpty() || busy) return; box.setText(""); send(s, true); }

  @Override protected void onResume() { super.onResume(); trouble(voice.state()); }
  @Override protected void onStop() { super.onStop(); if (!isChangingConfigurations()) { hush(); if (!busy) state.setText("Tap Speak to go on"); } }
  @Override protected void onDestroy() { gone = true; ears.stop(); voice.close(); super.onDestroy(); }
}
