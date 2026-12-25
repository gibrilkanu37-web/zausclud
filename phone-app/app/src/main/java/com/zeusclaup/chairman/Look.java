package com.zeusclaup.chairman;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.widget.Button;
import android.widget.TextView;

/** Small helpers for the two screens. */
final class Look {
  static int dp(Activity a, float n) { return Math.round(n * a.getResources().getDisplayMetrics().density); }
  static TextView text(Activity a, String s, float size, boolean bold) {
    TextView t = new TextView(a);
    t.setText(s); t.setTextSize(size); t.setTextColor(Color.WHITE); t.setGravity(Gravity.CENTER);
    if (bold) t.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
    return t;
  }
  static Button button(Activity a, String s, int color) {
    Button b = new Button(a);
    b.setText(s); b.setAllCaps(false); b.setTextSize(17); b.setTextColor(Color.WHITE); b.setStateListAnimator(null);
    GradientDrawable g = new GradientDrawable();
    g.setColor(color); g.setCornerRadius(dp(a, 28));
    b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), g, null));
    b.setMinHeight(dp(a, 56)); b.setPadding(dp(a, 20), 0, dp(a, 20), 0);
    return b;
  }
}
