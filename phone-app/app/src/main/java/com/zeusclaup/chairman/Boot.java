package com.zeusclaup.chairman;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class Boot extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent i) {
    Tick.next(c, 20_000);
    Watch.listen(c);
  }
}
