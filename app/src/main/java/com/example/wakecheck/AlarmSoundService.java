
package com.example.wakecheck;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.core.app.NotificationCompat;

public class AlarmSoundService extends Service {

    private static final String CHANNEL_ID = "wakecheck_service";
    private static final int NOTIFICATION_ID = 2001;

    // Durasi alarm: 5 menit
    private static final long ALARM_DURATION = 5 * 60 * 1000;

    private MediaPlayer mediaPlayer;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private boolean timerStarted = false;
    private boolean alarmExpired = false;

    private final Runnable stopAlarmRunnable = () -> {
        alarmExpired = true;
        stopSelf();
    };

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        Intent alarmIntent = new Intent(this, AlarmActivity.class);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                2,
                alarmIntent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                        PendingIntent.FLAG_IMMUTABLE
        );

        Notification notification =
                new NotificationCompat.Builder(this, CHANNEL_ID)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle("WakeCheck")
                        .setContentText("Alarm sedang berbunyi")
                        .setContentIntent(pendingIntent)
                        .setCategory(NotificationCompat.CATEGORY_ALARM)
                        .setOngoing(true)
                        .setSilent(true)
                        .build();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            );
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }

        // Timer hanya dimulai satu kali.
        if (!timerStarted) {
            timerStarted = true;
            handler.postDelayed(stopAlarmRunnable, ALARM_DURATION);
        }

        // Jangan membuat pemutar baru jika alarm sudah berjalan.
        if (mediaPlayer == null && !alarmExpired) {
            playAlarm();
        }

        return START_NOT_STICKY;
    }

    private void playAlarm() {
        releaseMediaPlayer();

        try {
            mediaPlayer = new MediaPlayer();

            mediaPlayer.setAudioAttributes(
                    new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
            );

            android.content.res.AssetFileDescriptor afd =
                    getResources().openRawResourceFd(R.raw.alarm1);

            if (afd == null) {
                releaseMediaPlayer();
                stopSelf();
                return;
            }

            mediaPlayer.setDataSource(
                    afd.getFileDescriptor(),
                    afd.getStartOffset(),
                    afd.getLength()
            );

            afd.close();

            mediaPlayer.setLooping(true);

            mediaPlayer.setOnPreparedListener(mp -> {
                if (!alarmExpired && mediaPlayer == mp) {
                    mp.start();
                } else {
                    releaseMediaPlayer();
                }
            });

            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                releaseMediaPlayer();
                stopSelf();
                return true;
            });

            mediaPlayer.prepareAsync();

        } catch (Exception e) {
            e.printStackTrace();
            releaseMediaPlayer();
            stopSelf();
        }
    }

    private void releaseMediaPlayer() {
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

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "WakeCheck Alarm Service",
                    NotificationManager.IMPORTANCE_LOW
            );

            channel.setDescription("Layanan pemutar suara alarm WakeCheck");
            channel.setSound(null, null);

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(stopAlarmRunnable);
        releaseMediaPlayer();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
