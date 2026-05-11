package com.example.randommusicalarmclock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import java.util.Calendar;
import java.util.List;

final class AlarmScheduler {
    static final String EXTRA_MINUTE_OF_DAY = "minute_of_day";

    private AlarmScheduler() {
    }

    static boolean canScheduleExactAlarms(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true;
        }
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        return alarmManager != null && alarmManager.canScheduleExactAlarms();
    }

    static Intent exactAlarmSettingsIntent(Context context) {
        Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
        intent.setData(Uri.parse("package:" + context.getPackageName()));
        return intent;
    }

    static void scheduleAll(Context context) {
        List<Integer> minutes = AlarmStore.getAlarmMinutes(context);
        for (Integer minute : minutes) {
            scheduleNext(context, minute);
        }
    }

    static void cancelAll(Context context) {
        for (int minute = 0; minute < 24 * 60; minute++) {
            cancel(context, minute);
        }
    }

    static void scheduleNext(Context context, int minuteOfDay) {
        if (!canScheduleExactAlarms(context)) {
            return;
        }

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        Calendar when = Calendar.getInstance();
        when.set(Calendar.HOUR_OF_DAY, minuteOfDay / 60);
        when.set(Calendar.MINUTE, minuteOfDay % 60);
        when.set(Calendar.SECOND, 0);
        when.set(Calendar.MILLISECOND, 0);
        if (when.getTimeInMillis() <= System.currentTimeMillis()) {
            when.add(Calendar.DAY_OF_YEAR, 1);
        }

        PendingIntent pendingIntent = pendingIntent(context, minuteOfDay, PendingIntent.FLAG_UPDATE_CURRENT);
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when.getTimeInMillis(), pendingIntent);
    }

    static void cancel(Context context, int minuteOfDay) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pendingIntent = pendingIntent(context, minuteOfDay, PendingIntent.FLAG_NO_CREATE);
        if (alarmManager != null && pendingIntent != null) {
            alarmManager.cancel(pendingIntent);
        }
    }

    private static PendingIntent pendingIntent(Context context, int minuteOfDay, int flag) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra(EXTRA_MINUTE_OF_DAY, minuteOfDay);
        int flags = flag;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(context, minuteOfDay, intent, flags);
    }
}
