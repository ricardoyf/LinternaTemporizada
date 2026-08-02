package com.ricardo.linternatemporizada;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Build;
import android.os.CountDownTimer;
import android.os.IBinder;
import android.os.PowerManager;

import java.util.Locale;

public class TorchTimerService extends Service {
    public static final String ACTION_START =
            "com.ricardo.linternatemporizada.action.START";
    public static final String ACTION_STOP =
            "com.ricardo.linternatemporizada.action.STOP";
    public static final String ACTION_DELAY_START =
            "com.ricardo.linternatemporizada.action.DELAY_START";
    public static final String EXTRA_DURATION_MS = "duration_ms";

    public static final String PREFS = "linterna_temporizada_estado";
    public static final String KEY_TORCH_ON = "torch_on";
    public static final String KEY_DELAY_ON = "delay_on";
    public static final String KEY_END_TIME = "end_time";
    public static final String KEY_ERROR = "error";

    private static final String CHANNEL_ID = "linterna_temporizada";
    private static final int NOTIFICATION_ID = 73;
    private static final long DEFAULT_LIGHT_DURATION_MS = 15L * 60L * 1000L;

    private CameraManager cameraManager;
    private String cameraId;
    private CountDownTimer countDownTimer;
    private PowerManager.WakeLock wakeLock;
    private boolean torchRequested;
    private boolean delayRequested;

    @Override
    public void onCreate() {
        super.onCreate();
        cameraManager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            stopSession();
            return START_NOT_STICKY;
        }

        if (ACTION_START.equals(action)) {
            long duration = intent.getLongExtra(EXTRA_DURATION_MS, 0L);
            if (duration > 0L) {
                startSession(duration);
                return START_STICKY;
            }
        }

        if (ACTION_DELAY_START.equals(action)) {
            long duration = intent.getLongExtra(EXTRA_DURATION_MS, 0L);
            if (duration > 0L) {
                startDelay(duration);
                return START_STICKY;
            }
        }

        SharedPreferences preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
        boolean shouldResume = preferences.getBoolean(KEY_TORCH_ON, false);
        boolean shouldResumeDelay = preferences.getBoolean(KEY_DELAY_ON, false);
        long endTime = preferences.getLong(KEY_END_TIME, 0L);
        long remaining = endTime - System.currentTimeMillis();
        if (shouldResumeDelay && remaining > 0L) {
            startDelay(remaining);
            return START_STICKY;
        }
        if (shouldResumeDelay) {
            startSession(DEFAULT_LIGHT_DURATION_MS);
            return START_STICKY;
        }
        if (shouldResume && remaining > 0L) {
            startSession(remaining);
            return START_STICKY;
        }

        stopSession();
        return START_NOT_STICKY;
    }

    private void startSession(long durationMs) {
        cancelTimer();
        releaseWakeLock();
        delayRequested = false;

        long endTime = System.currentTimeMillis() + durationMs;
        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_TORCH_ON, false)
                .putBoolean(KEY_DELAY_ON, false)
                .putLong(KEY_END_TIME, endTime)
                .putString(KEY_ERROR, "")
                .apply();

        Notification notification = buildNotification(durationMs, false);
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }

        try {
            cameraId = findTorchCameraId();
            cameraManager.setTorchMode(cameraId, true);
            torchRequested = true;
            acquireWakeLock(durationMs + 60_000L);
        } catch (Exception e) {
            failSession("No se pudo encender la linterna.");
            return;
        }

        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_TORCH_ON, true)
                .putLong(KEY_END_TIME, endTime)
                .putString(KEY_ERROR, "")
                .apply();

        countDownTimer = new CountDownTimer(durationMs, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                updateNotification(millisUntilFinished);
            }

            @Override
            public void onFinish() {
                stopSession();
            }
        };
        countDownTimer.start();
    }

    private void startDelay(long durationMs) {
        cancelTimer();
        cleanupTorchOnly();
        delayRequested = true;

        long endTime = System.currentTimeMillis() + durationMs;
        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_TORCH_ON, false)
                .putBoolean(KEY_DELAY_ON, true)
                .putLong(KEY_END_TIME, endTime)
                .putString(KEY_ERROR, "")
                .apply();

        startForeground(NOTIFICATION_ID, buildNotification(durationMs, true));
        acquireWakeLock(durationMs + 60_000L);

        countDownTimer = new CountDownTimer(durationMs, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                updateNotification(millisUntilFinished);
            }

            @Override
            public void onFinish() {
                countDownTimer = null;
                getSharedPreferences(PREFS, MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_DELAY_ON, false)
                        .apply();
                startSession(DEFAULT_LIGHT_DURATION_MS);
            }
        };
        countDownTimer.start();
    }

    private String findTorchCameraId() throws CameraAccessException {
        String fallback = null;
        for (String id : cameraManager.getCameraIdList()) {
            CameraCharacteristics characteristics =
                    cameraManager.getCameraCharacteristics(id);
            Boolean flashAvailable = characteristics.get(
                    CameraCharacteristics.FLASH_INFO_AVAILABLE);
            if (!Boolean.TRUE.equals(flashAvailable)) continue;

            Integer lensFacing = characteristics.get(
                    CameraCharacteristics.LENS_FACING);
            if (lensFacing != null
                    && lensFacing == CameraCharacteristics.LENS_FACING_BACK) {
                return id;
            }
            if (fallback == null) fallback = id;
        }
        if (fallback != null) return fallback;
        throw new CameraAccessException(
                CameraAccessException.CAMERA_ERROR,
                "No hay cámara con flash");
    }

    private Notification buildNotification(long remainingMs, boolean delayMode) {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent openPendingIntent = PendingIntent.getActivity(
                this,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent stopIntent = new Intent(this, TorchTimerService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPendingIntent = PendingIntent.getService(
                this,
                1,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        return builder
                .setSmallIcon(com.ricardo.linternatemporizada.R.drawable.ic_flashlight)
                .setContentTitle(delayMode ? "Alarma de linterna activa" : "Linterna encendida")
                .setContentText(delayMode
                        ? "Se encenderá en " + formatRemaining(remainingMs)
                        : "Se apagará en " + formatRemaining(remainingMs))
                .setContentIntent(openPendingIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .addAction(
                        com.ricardo.linternatemporizada.R.drawable.ic_flashlight,
                        "Apagar",
                        stopPendingIntent)
                .build();
    }

    private void updateNotification(long remainingMs) {
        NotificationManager manager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        manager.notify(NOTIFICATION_ID, buildNotification(remainingMs, delayRequested));
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Linterna temporizada",
                NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("Mantiene activo el temporizador de la linterna.");
        NotificationManager manager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        manager.createNotificationChannel(channel);
    }

    private void acquireWakeLock(long timeoutMs) {
        PowerManager powerManager =
                (PowerManager) getSystemService(Context.POWER_SERVICE);
        wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "LinternaTemporizada::Temporizador");
        wakeLock.acquire(timeoutMs);
    }

    private void releaseWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
        wakeLock = null;
    }

    private void cancelTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
    }

    private void failSession(String message) {
        cleanupTorch();
        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_TORCH_ON, false)
                .putBoolean(KEY_DELAY_ON, false)
                .putLong(KEY_END_TIME, 0L)
                .putString(KEY_ERROR, message)
                .apply();
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void stopSession() {
        cleanupTorch();
        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_TORCH_ON, false)
                .putBoolean(KEY_DELAY_ON, false)
                .putLong(KEY_END_TIME, 0L)
                .putString(KEY_ERROR, "")
                .apply();
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void cleanupTorch() {
        cancelTimer();
        cleanupTorchOnly();
        delayRequested = false;
        releaseWakeLock();
    }

    private void cleanupTorchOnly() {
        if (torchRequested && cameraManager != null && cameraId != null) {
            try {
                cameraManager.setTorchMode(cameraId, false);
            } catch (Exception ignored) {
            }
        }
        torchRequested = false;
    }

    private String formatRemaining(long milliseconds) {
        long totalSeconds = (milliseconds + 999L) / 1000L;
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        return String.format(
                Locale.getDefault(),
                "%02d:%02d",
                minutes,
                seconds);
    }

    @Override
    public void onDestroy() {
        cleanupTorch();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
