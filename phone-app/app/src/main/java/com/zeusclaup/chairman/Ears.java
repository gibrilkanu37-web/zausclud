package com.zeusclaup.chairman;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;

/** Listens to Gibril with the phone's own speech service, without leaving the app. */
final class Ears implements RecognitionListener {
  interface Heard { void part(String words); void all(String words); void nothing(String why); }

  private final Context c;
  private final Heard heard;
  private SpeechRecognizer r;
  private String tongue = "en-NG";
  private boolean open;
  private int again;

  Ears(Context c, Heard heard) { this.c = c; this.heard = heard; }

  void listen() { again = 0; start(); }

  private void start() {
    if (!SpeechRecognizer.isRecognitionAvailable(c)) { heard.nothing("Your phone has no speech service, so I cannot hear you. Type to me below."); return; }
    stop();
    r = SpeechRecognizer.createSpeechRecognizer(c);
    r.setRecognitionListener(this);
    Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true).putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, c.getPackageName())
        .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1_800L);
    if (tongue != null) i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, tongue);
    open = true;
    r.startListening(i);
  }

  void stop() { open = false; if (r != null) { try { r.destroy(); } catch (RuntimeException ignored) { } r = null; } }

  private static String first(Bundle b) {
    ArrayList<String> l = b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
    return l == null || l.isEmpty() ? "" : l.get(0).trim();
  }

  @Override public void onPartialResults(Bundle b) { String s = first(b); if (open && !s.isEmpty()) heard.part(s); }
  @Override public void onResults(Bundle b) {
    if (!open) return;
    String s = first(b);
    stop();
    if (s.isEmpty()) quiet(); else heard.all(s);
  }
  private void quiet() { if (again++ < 1) start(); else heard.nothing("I did not hear you. Tap Speak, or type to me."); }
  @Override public void onError(int e) {
    if (!open) return;
    stop();
    if ((e == 12 || e == 13) && tongue != null) { tongue = "en-NG".equals(tongue) ? "en-GB" : null; start(); }
    else if (e == SpeechRecognizer.ERROR_NO_MATCH || e == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) quiet();
    else if ((e == SpeechRecognizer.ERROR_RECOGNIZER_BUSY || e == SpeechRecognizer.ERROR_CLIENT) && again++ < 2) start();
    else if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) heard.nothing("I may not use the microphone yet. Allow it for Chairman and for the Google app, or type to me.");
    else if (e == SpeechRecognizer.ERROR_NETWORK || e == SpeechRecognizer.ERROR_NETWORK_TIMEOUT || e == SpeechRecognizer.ERROR_SERVER) heard.nothing("Your phone needs internet to understand speech. Try again, or type to me.");
    else heard.nothing("The microphone did not work this time. Tap Speak again, or type to me.");
  }
  @Override public void onReadyForSpeech(Bundle b) { }
  @Override public void onBeginningOfSpeech() { }
  @Override public void onRmsChanged(float v) { }
  @Override public void onBufferReceived(byte[] b) { }
  @Override public void onEndOfSpeech() { }
  @Override public void onEvent(int t, Bundle b) { }
}
