package com.example.randommusicalarmclock;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Random;

public class AlarmPlaybackService extends Service {
    private static final String CHANNEL_ID = "alarm_playback";
    private static final int NOTIFICATION_ID = 1001;
    private static final long ALARM_DURATION_MS = 5 * 60 * 1000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private MediaPlayer mediaPlayer;

    private final Runnable stopRunnable = new Runnable() {
        @Override
        public void run() {
            stopSelf();
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        int minuteOfDay = intent == null ? -1 : intent.getIntExtra(AlarmScheduler.EXTRA_MINUTE_OF_DAY, -1);
        startForeground(NOTIFICATION_ID, buildNotification(minuteOfDay));
        playRandomTrack();
        handler.removeCallbacks(stopRunnable);
        handler.postDelayed(stopRunnable, ALARM_DURATION_MS);
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(stopRunnable);
        stopPlayback();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void playRandomTrack() {
        List<File> tracks = AlarmStore.getMp3Files(this);
        if (tracks.isEmpty()) {
            stopSelf();
            return;
        }

        stopPlayback();
        File track = tracks.get(random.nextInt(tracks.size()));
        mediaPlayer = new MediaPlayer();
        mediaPlayer.setLooping(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            mediaPlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
        } else {
            mediaPlayer.setAudioStreamType(AudioManager.STREAM_ALARM);
        }

        try {
            mediaPlayer.setDataSource(this, Uri.fromFile(track));
            mediaPlayer.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override
                public void onPrepared(MediaPlayer player) {
                    player.start();
                }
            });
            mediaPlayer.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer mp, int what, int extra) {
                    stopSelf();
                    return true;
                }
            });
            mediaPlayer.prepareAsync();
        } catch (IOException | IllegalArgumentException e) {
            stopSelf();
        }
    }

    private void stopPlayback() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
            } catch (IllegalStateException ignored) {
            }
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }

    private Notification buildNotification(int minuteOfDay) {
        Intent openApp = new Intent(this, MainActivity.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, openApp, flags);

        String time = minuteOfDay >= 0 ? AlarmStore.formatMinute(minuteOfDay) : "now";
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        builder.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Random Music Alarm Clock")
                .setContentText("Playing alarm for " + time)
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .setPriority(Notification.PRIORITY_HIGH)
                .setCategory(Notification.CATEGORY_ALARM);
        return builder.build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Alarm playback",
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription("Shows while a random MP3 alarm is playing.");
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.createNotificationChannel(channel);
        }
    }
}
