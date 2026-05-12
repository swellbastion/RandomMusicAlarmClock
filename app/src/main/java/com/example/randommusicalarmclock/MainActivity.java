package com.example.randommusicalarmclock;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final int REQUEST_IMPORT_ZIP = 10;
    private static final int REQUEST_POST_NOTIFICATIONS = 11;

    private TextView statusText1;
    private TextView statusText2;
    private LinearLayout alarmList;
    private TimePicker timePicker;
    private List<Integer> alarmMinutes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestNotificationPermissionIfNeeded();
        alarmMinutes = new ArrayList<>(AlarmStore.getAlarmMinutes(this));
        setContentView(buildContentView());
        refreshUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        alarmMinutes = new ArrayList<>(AlarmStore.getAlarmMinutes(this));
        AlarmScheduler.scheduleAll(this);
        refreshUi();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_IMPORT_ZIP && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) {
                importZip(uri);
            }
        }
    }

    private View buildContentView() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(Color.rgb(248, 250, 252));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(50), dp(20), dp(28));
        scrollView.addView(root, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT
        ));

        TextView title = new TextView(this);
        title.setText("Random Music Alarm Clock");
        title.setTextSize(28);
        title.setTextColor(Color.rgb(15, 23, 42));
        title.setGravity(Gravity.START);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title, matchWrap());

        statusText1 = new TextView(this);
        statusText1.setTextSize(16);
        statusText1.setTextColor(Color.rgb(51, 65, 85));
        statusText1.setPadding(0, dp(10), 0, dp(4));
        root.addView(statusText1, matchWrap());

        statusText2 = new TextView(this);
        statusText2.setTextSize(16);
        statusText2.setTextColor(Color.rgb(51, 65, 85));
        statusText2.setPadding(0, dp(0), 0, dp(18));
        root.addView(statusText2, matchWrap());

        Button importButton = primaryButton("Import ZIP of MP3s");
        importButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openZipPicker();
            }
        });
        root.addView(importButton, matchWrapWithBottom(dp(18)));

        timePicker = new TimePicker(this);
        timePicker.setIs24HourView(true);
        root.addView(timePicker, matchWrapWithBottom(dp(12)));

        Button addButton = primaryButton("Add Alarm Time");
        addButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                addSelectedTime();
            }
        });
        root.addView(addButton, matchWrapWithBottom(dp(18)));

        Button stopAlarmsButton = dangerButton("Stop Alarms");
        stopAlarmsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                stopActiveAlarms();
            }
        });
        root.addView(stopAlarmsButton, matchWrapWithBottom(dp(18)));

        TextView listTitle = new TextView(this);
        listTitle.setText("Alarm times");
        listTitle.setTextSize(20);
        listTitle.setTextColor(Color.rgb(15, 23, 42));
        listTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(listTitle, matchWrapWithBottom(dp(8)));

        alarmList = new LinearLayout(this);
        alarmList.setOrientation(LinearLayout.VERTICAL);
        root.addView(alarmList, matchWrap());

        Button exactAlarmButton = secondaryButton("Enable exact alarm permission");
        exactAlarmButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    startActivity(AlarmScheduler.exactAlarmSettingsIntent(MainActivity.this));
                }
            }
        });
        root.addView(exactAlarmButton, matchWrapWithTop(dp(20)));

        return scrollView;
    }

    private void openZipPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        String[] mimeTypes = new String[]{
                "application/zip",
                "application/x-zip-compressed",
                "application/octet-stream"
        };
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
        startActivityForResult(intent, REQUEST_IMPORT_ZIP);
    }

    private void importZip(Uri uri) {
        try {
            int count = Mp3ZipImporter.importZip(this, uri);
            Toast.makeText(this, "Imported " + count + " MP3 file(s).", Toast.LENGTH_LONG).show();
            refreshUi();
        } catch (IOException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void addSelectedTime() {
        int hour;
        int minute;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            hour = timePicker.getHour();
            minute = timePicker.getMinute();
        } else {
            hour = timePicker.getCurrentHour();
            minute = timePicker.getCurrentMinute();
        }

        int minuteOfDay = hour * 60 + minute;
        if (!alarmMinutes.contains(minuteOfDay)) {
            alarmMinutes.add(minuteOfDay);
            saveAndReschedule();
        } else {
            Toast.makeText(this, "That time is already in the list.", Toast.LENGTH_SHORT).show();
        }
    }

    private void removeTime(int minuteOfDay) {
        alarmMinutes.remove(Integer.valueOf(minuteOfDay));
        saveAndReschedule();
    }

    private void stopActiveAlarms() {
        stopService(new Intent(this, AlarmPlaybackService.class));
        Toast.makeText(this, "Stopped active alarms.", Toast.LENGTH_SHORT).show();
    }

    private void saveAndReschedule() {
        AlarmStore.saveAlarmMinutes(this, alarmMinutes);
        AlarmScheduler.cancelAll(this);
        AlarmScheduler.scheduleAll(this);
        refreshUi();
    }

    private void refreshUi() {
        if (statusText1 == null  || statusText2 == null || alarmList == null) {
            return;
        }

        int trackCount = AlarmStore.getTrackCount(this);
        String alarmStatus = AlarmScheduler.canScheduleExactAlarms(this)
                ? "✅Exact daily alarms are enabled."
                : "⚠️Exact alarm permission is needed for reliable alarm times.";
        String musicImportStatus = (trackCount == 0 ? "⚠️" : "✅") +
                                    trackCount +
                                    " MP3 file(s) imported. ";
        statusText1.setText(musicImportStatus);
        statusText2.setText(alarmStatus);

        alarmMinutes = new ArrayList<>(AlarmStore.getAlarmMinutes(this));
        alarmList.removeAllViews();
        if (alarmMinutes.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No alarm times yet.");
            empty.setTextSize(16);
            empty.setTextColor(Color.rgb(100, 116, 139));
            alarmList.addView(empty, matchWrap());
            return;
        }

        for (final Integer minuteOfDay : alarmMinutes) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(8), 0, dp(8));

            TextView time = new TextView(this);
            time.setText(AlarmStore.formatMinute(minuteOfDay));
            time.setTextSize(22);
            time.setTextColor(Color.rgb(15, 23, 42));
            time.setTypeface(null, android.graphics.Typeface.BOLD);
            row.addView(time, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            Button remove = secondaryButton("Remove");
            remove.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    removeTime(minuteOfDay);
                }
            });
            row.addView(remove, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            ));

            alarmList.addView(row, matchWrap());
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_POST_NOTIFICATIONS);
        }
    }

    private Button primaryButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setTextSize(16);
        button.setBackgroundColor(Color.rgb(15, 118, 110));
        return button;
    }

    private Button secondaryButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(Color.rgb(15, 118, 110));
        button.setTextSize(14);
        return button;
    }

    private Button dangerButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setTextSize(16);
        button.setBackgroundColor(Color.rgb(185, 28, 28));
        return button;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
    }

    private LinearLayout.LayoutParams matchWrapWithBottom(int bottomMargin) {
        LinearLayout.LayoutParams params = matchWrap();
        params.bottomMargin = bottomMargin;
        return params;
    }

    private LinearLayout.LayoutParams matchWrapWithTop(int topMargin) {
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = topMargin;
        return params;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
