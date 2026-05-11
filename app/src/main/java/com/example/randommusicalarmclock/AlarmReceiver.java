package com.example.randommusicalarmclock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        int minuteOfDay = intent.getIntExtra(AlarmScheduler.EXTRA_MINUTE_OF_DAY, -1);
        if (minuteOfDay >= 0) {
            AlarmScheduler.scheduleNext(context, minuteOfDay);
        }

        Intent serviceIntent = new Intent(context, AlarmPlaybackService.class);
        serviceIntent.putExtra(AlarmScheduler.EXTRA_MINUTE_OF_DAY, minuteOfDay);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent);
        } else {
            context.startService(serviceIntent);
        }
    }
}
