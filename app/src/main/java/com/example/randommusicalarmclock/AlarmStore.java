package com.example.randommusicalarmclock;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class AlarmStore {
    private static final String PREFS = "random_music_alarm_clock";
    private static final String KEY_ALARM_MINUTES = "alarm_minutes";
    private static final String KEY_TRACK_COUNT = "track_count";

    private AlarmStore() {
    }

    static List<Integer> getAlarmMinutes(Context context) {
        String json = prefs(context).getString(KEY_ALARM_MINUTES, "[]");
        List<Integer> minutes = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                int value = array.optInt(i, -1);
                if (value >= 0 && value < 24 * 60 && !minutes.contains(value)) {
                    minutes.add(value);
                }
            }
        } catch (JSONException ignored) {
            // A bad preference should not keep the app from opening.
        }
        Collections.sort(minutes);
        return minutes;
    }

    static void saveAlarmMinutes(Context context, List<Integer> minutes) {
        List<Integer> clean = new ArrayList<>();
        for (Integer minute : minutes) {
            if (minute != null && minute >= 0 && minute < 24 * 60 && !clean.contains(minute)) {
                clean.add(minute);
            }
        }
        Collections.sort(clean);
        JSONArray array = new JSONArray();
        for (Integer minute : clean) {
            array.put(minute);
        }
        prefs(context).edit().putString(KEY_ALARM_MINUTES, array.toString()).apply();
    }

    static int getTrackCount(Context context) {
        return prefs(context).getInt(KEY_TRACK_COUNT, countMp3Files(context));
    }

    static void saveTrackCount(Context context, int count) {
        prefs(context).edit().putInt(KEY_TRACK_COUNT, Math.max(0, count)).apply();
    }

    static File musicDirectory(Context context) {
        File dir = new File(context.getFilesDir(), "alarm_mp3s");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    static List<File> getMp3Files(Context context) {
        File[] files = musicDirectory(context).listFiles();
        List<File> mp3s = new ArrayList<>();
        if (files != null) {
            for (File file : files) {
                if (file.isFile() && file.getName().toLowerCase().endsWith(".mp3")) {
                    mp3s.add(file);
                }
            }
        }
        return mp3s;
    }

    static String formatMinute(int minuteOfDay) {
        int hour = minuteOfDay / 60;
        int minute = minuteOfDay % 60;
        return String.format("%02d:%02d", hour, minute);
    }

    private static int countMp3Files(Context context) {
        return getMp3Files(context).size();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
