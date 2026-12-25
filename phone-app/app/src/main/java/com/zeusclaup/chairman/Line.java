package com.zeusclaup.chairman;

import android.content.Context;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** The private line to the Chairman's own server. The phone proves itself with a token that it got once, for a code. */
final class Line {
  static JSONObject body(String what) { try { return new JSONObject().put("do", what); } catch (JSONException e) { throw new IllegalStateException(e); } }

  static JSONObject ask(Context c, JSONObject o, int wait) throws IOException {
    HttpURLConnection h = (HttpURLConnection) new URL(Store.SERVER).openConnection();
    try {
      h.setConnectTimeout(10_000);
      h.setReadTimeout(wait);
      h.setRequestMethod("POST");
      h.setDoOutput(true);
      h.setRequestProperty("Content-Type", "application/json");
      h.setRequestProperty("x-chairman", Store.token(c));
      try (OutputStream out = h.getOutputStream()) { out.write(o.toString().getBytes("UTF-8")); }
      int code = h.getResponseCode();
      ByteArrayOutputStream all = new ByteArrayOutputStream();
      try (InputStream in = code < 400 ? h.getInputStream() : h.getErrorStream()) {
        byte[] b = new byte[4096];
        int n;
        while (in != null && (n = in.read(b)) > 0 && all.size() < 200_000) all.write(b, 0, n);
      }
      JSONObject r = new JSONObject(all.toString("UTF-8"));
      if (code == 401 && "pair".equals(r.optString("error"))) Store.token(c, "");
      return r;
    } catch (JSONException e) { throw new IOException(e); } finally { h.disconnect(); }
  }
}
