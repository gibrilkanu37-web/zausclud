package com.zeusclaup.chairman;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** His voice, spoken by the phone itself. It knows when it cannot be heard, and says why. */
final class Voice {
  static final int LOADING = 0, FINE = 1, NONE = 2, NO_ENGLISH = 3, MUTED = 4, STUCK = 5;
  interface Told { void on(int state); }

  private final Context c;
  private final Handler hand = new Handler(Looper.getMainLooper());
  private final Told told;
  private TextToSpeech tts;
  private int state = LOADING, turn;
  private boolean started;
  private Runnable waiting, after;

  Voice(Context c, Told told) {
    this.c = c;
    this.told = told;
    tts = new TextToSpeech(c, s -> hand.post(() -> ready(s)));
    hand.postDelayed(() -> { if (state == LOADING) set(NONE); }, 9_000);
  }

  private void ready(int s) {
    if (tts == null) return;
    if (s != TextToSpeech.SUCCESS || tts.getEngines().isEmpty()) { set(NONE); return; }
    int got = TextToSpeech.LANG_NOT_SUPPORTED;
    for (Locale l : new Locale[]{Locale.UK, Locale.US, Locale.ENGLISH}) if ((got = tts.setLanguage(l)) >= 0) break;
    if (got < 0) { set(NO_ENGLISH); return; }
    try {
      found: for (String man : new String[]{"en-gb-x-rjs", "en-gb-x-gbd", "en-gb-x-gbb"}) for (android.speech.tts.Voice v : tts.getVoices())
        if (v.getName().startsWith(man) && !v.isNetworkConnectionRequired() && !v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) { tts.setVoice(v); break found; }
    } catch (RuntimeException ignored) { }
    tts.setPitch(.82f);
    tts.setSpeechRate(.96f);
    tts.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
    tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
      @Override public void onStart(String id) { hand.post(() -> { if (mine(id)) { started = true; Log.i("Chairman", "voice speaks"); if (state == STUCK) set(FINE); } }); }
      @Override public void onDone(String id) { hand.post(() -> { if (mine(id) && id.endsWith("end")) finish(); }); }
      @Override public void onError(String id) { hand.post(() -> { if (mine(id)) { set(STUCK); finish(); } }); }
    });
    set(FINE);
  }

  private boolean mine(String id) { return id != null && id.startsWith(turn + "-"); }
  private void set(int s) {
    state = s;
    Log.i("Chairman", "voice state " + s);
    told.on(state());
    Runnable w = waiting;
    waiting = null;
    if (w != null) w.run();
  }
  private void finish() { hand.removeCallbacks(late); Runnable a = after; after = null; if (a != null) a.run(); }
  private final Runnable late = this::finish;

  /** What stands between him and Gibril's ear right now. */
  int state() {
    AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
    return state == FINE && am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0 ? MUTED : state;
  }

  /** Says all of it, however long it is, and then runs what comes after. Without a voice, the words stay on the screen. */
  void say(String words, Runnable then) {
    if (tts == null) return;
    if (state == LOADING) { waiting = () -> say(words, then); return; }
    turn++;
    after = then;
    hand.removeCallbacks(late);
    told.on(state());
    if (state == NONE || state == NO_ENGLISH) { hand.postDelayed(late, 400); return; }
    started = false;
    List<String> parts = cut(words);
    for (int i = 0; i < parts.size(); i++) {
      String id = turn + "-" + (i == parts.size() - 1 ? "end" : i);
      if (tts.speak(parts.get(i), i == 0 ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD, null, id) != TextToSpeech.SUCCESS) { set(STUCK); hand.postDelayed(late, 400); return; }
    }
    final int now = turn;
    hand.postDelayed(() -> { if (now == turn && !started && after != null) { set(STUCK); finish(); } }, 8_000);
    hand.postDelayed(late, 12_000 + words.length() * 130L);
  }

  /** Voices refuse very long texts, so he takes a breath between sentences. */
  static List<String> cut(String words) {
    List<String> all = new ArrayList<>();
    StringBuilder b = new StringBuilder();
    for (String s : words.trim().split("(?<=[.!?])\\s+|\\n+")) {
      while (s.length() > 900) { int at = s.lastIndexOf(' ', 900); if (at < 1) at = 900; all.add(s.substring(0, at)); s = s.substring(at).trim(); }
      if (b.length() + s.length() > 350 && b.length() > 0) { all.add(b.toString()); b.setLength(0); }
      b.append(s).append(' ');
    }
    if (b.toString().trim().length() > 0) all.add(b.toString().trim());
    if (all.isEmpty()) all.add(" ");
    return all;
  }

  void hush() { turn++; after = null; waiting = null; hand.removeCallbacks(late); if (tts != null) tts.stop(); }
  void close() { hush(); hand.removeCallbacksAndMessages(null); if (tts != null) { tts.shutdown(); tts = null; } }

  /** Lets him speak into a file and measures it. A silent voice gives a flat line. */
  void measure(Told loud) {
    if (state == LOADING) { waiting = () -> measure(loud); return; }
    if (tts == null || state == NONE || state == NO_ENGLISH) { loud.on(0); return; }
    File f = new File(c.getCacheDir(), "voice.wav");
    f.delete();
    if (tts.synthesizeToFile("This is the Chairman. Can you hear me?", new Bundle(), f, "file") != TextToSpeech.SUCCESS) { loud.on(0); return; }
    new Thread(() -> {
      int top = 0;
      long size = -1;
      for (int i = 0; i < 40; i++) {
        try { Thread.sleep(300); } catch (InterruptedException e) { return; }
        if (f.length() > 4_000 && f.length() == size) break;
        size = f.length();
      }
      try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
        byte[] b = new byte[(int) Math.min(r.length(), 400_000)];
        r.readFully(b);
        for (int i = 44; i + 1 < b.length; i += 2) top = Math.max(top, Math.abs((short) ((b[i] & 255) | (b[i + 1] << 8))));
      } catch (Exception ignored) { }
      f.delete();
      final int t = top;
      Log.i("Chairman", "voice peak " + t);
      hand.post(() -> loud.on(t));
    }).start();
  }
}
