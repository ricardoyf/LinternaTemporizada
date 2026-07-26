package com.ricardo.linternatemporizada;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQUEST_PERMISSIONS = 41;
    private static final int MAX_MINUTES = 1440;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            refreshStatus();
            handler.postDelayed(this, 500);
        }
    };

    private EditText minutesInput;
    private TextView countdown;
    private TextView status;
    private Button startButton;
    private Button stopButton;
    private int pendingMinutes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
        refreshStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(refreshRunnable);
        handler.post(refreshRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(refreshRunnable);
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(28), dp(36), dp(28), dp(28));
        root.setBackgroundColor(Color.rgb(16, 17, 20));

        TextView title = new TextView(this);
        title.setText("Linterna temporizada");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("Introduce los minutos y enciende la linterna.");
        subtitle.setTextColor(Color.rgb(190, 193, 200));
        subtitle.setTextSize(16);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleParams = matchWrap();
        subtitleParams.setMargins(0, dp(10), 0, dp(30));
        root.addView(subtitle, subtitleParams);

        countdown = new TextView(this);
        countdown.setText("00:00");
        countdown.setTextColor(Color.rgb(255, 193, 7));
        countdown.setTextSize(58);
        countdown.setGravity(Gravity.CENTER);
        root.addView(countdown, matchWrap());

        status = new TextView(this);
        status.setText("Linterna apagada");
        status.setTextColor(Color.rgb(205, 208, 215));
        status.setTextSize(17);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.setMargins(0, dp(8), 0, dp(28));
        root.addView(status, statusParams);

        minutesInput = new EditText(this);
        minutesInput.setHint("Minutos");
        minutesInput.setTextColor(Color.WHITE);
        minutesInput.setHintTextColor(Color.rgb(145, 148, 156));
        minutesInput.setTextSize(22);
        minutesInput.setGravity(Gravity.CENTER);
        minutesInput.setSingleLine(true);
        minutesInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(64));
        inputParams.setMargins(0, 0, 0, dp(18));
        root.addView(minutesInput, inputParams);

        startButton = new Button(this);
        startButton.setText("Encender");
        startButton.setAllCaps(false);
        startButton.setTextSize(18);
        startButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                requestStart();
            }
        });
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(58));
        root.addView(startButton, buttonParams);

        stopButton = new Button(this);
        stopButton.setText("Apagar");
        stopButton.setAllCaps(false);
        stopButton.setTextSize(18);
        stopButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                stopTorch();
            }
        });
        LinearLayout.LayoutParams stopParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(58));
        stopParams.setMargins(0, dp(12), 0, 0);
        root.addView(stopButton, stopParams);

        setContentView(root);
    }

    private void requestStart() {
        String raw = minutesInput.getText().toString().trim();
        if (raw.isEmpty()) {
            Toast.makeText(this, "Introduce los minutos.", Toast.LENGTH_SHORT).show();
            return;
        }

        int minutes;
        try {
            minutes = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Minutos no válidos.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (minutes < 1 || minutes > MAX_MINUTES) {
            Toast.makeText(
                    this,
                    "Introduce entre 1 y " + MAX_MINUTES + " minutos.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        pendingMinutes = minutes;
        if (checkSelfPermission(Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            requestRequiredPermissions();
            return;
        }

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQUEST_PERMISSIONS);
            return;
        }

        pendingMinutes = 0;
        startTorch(minutes);
    }

    private void requestRequiredPermissions() {
        ArrayList<String> permissions = new ArrayList<String>();
        permissions.add(Manifest.permission.CAMERA);
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        requestPermissions(
                permissions.toArray(new String[permissions.size()]),
                REQUEST_PERMISSIONS);
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_PERMISSIONS) return;

        if (checkSelfPermission(Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED
                && pendingMinutes > 0) {
            int minutes = pendingMinutes;
            pendingMinutes = 0;
            startTorch(minutes);
        } else if (checkSelfPermission(Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            pendingMinutes = 0;
            Toast.makeText(
                    this,
                    "La app necesita permiso de cámara para controlar la linterna.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void startTorch(int minutes) {
        Intent intent = new Intent(this, TorchTimerService.class);
        intent.setAction(TorchTimerService.ACTION_START);
        intent.putExtra(
                TorchTimerService.EXTRA_DURATION_MS,
                minutes * 60_000L);
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
        minutesInput.clearFocus();
        refreshStatus();
    }

    private void stopTorch() {
        Intent intent = new Intent(this, TorchTimerService.class);
        intent.setAction(TorchTimerService.ACTION_STOP);
        startService(intent);
        refreshStatus();
    }

    private void refreshStatus() {
        SharedPreferences preferences = getSharedPreferences(
                TorchTimerService.PREFS,
                MODE_PRIVATE);
        boolean torchOn = preferences.getBoolean(
                TorchTimerService.KEY_TORCH_ON,
                false);
        long endTime = preferences.getLong(
                TorchTimerService.KEY_END_TIME,
                0L);
        String error = preferences.getString(
                TorchTimerService.KEY_ERROR,
                "");

        long remaining = torchOn
                ? Math.max(0L, endTime - System.currentTimeMillis())
                : 0L;
        countdown.setText(formatRemaining(remaining));
        status.setText(torchOn
                ? "Linterna encendida"
                : error.isEmpty()
                ? "Linterna apagada"
                : error);
        startButton.setText(torchOn ? "Reiniciar temporizador" : "Encender");
        stopButton.setEnabled(torchOn);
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

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
