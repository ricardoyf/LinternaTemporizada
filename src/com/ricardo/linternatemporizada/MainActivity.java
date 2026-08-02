package com.ricardo.linternatemporizada;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQUEST_PERMISSIONS = 41;
    private static final int DEFAULT_MINUTES = 15;
    private static final int MIN_MINUTES = 1;
    private static final int MAX_MINUTES = 1440;
    private static final int STEP_MINUTES = 1;
    private static final String STATE_SELECTED_MINUTES = "selected_minutes";
    private static final int[] PRESET_MINUTES = {
            1, 2, 3, 4,
            5, 10, 15, 20,
            25, 30, 35, 40,
            45, 50, 55, 60,
            90, 120, 180, 240
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Button> presetButtons = new ArrayList<Button>();
    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            refreshStatus();
            handler.postDelayed(this, 500);
        }
    };

    private TextView countdown;
    private TextView status;
    private TextView selectedMinutesText;
    private Button startButton;
    private Button stopButton;
    private Switch alarmSwitch;
    private boolean suppressAlarmSwitch;
    private int selectedMinutes = DEFAULT_MINUTES;
    private int pendingMinutes;
    private boolean pendingAlarmMode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            selectedMinutes = savedInstanceState.getInt(
                    STATE_SELECTED_MINUTES,
                    DEFAULT_MINUTES);
        }
        buildUi();
        refreshStatus();

        if (savedInstanceState == null && !isTorchActive() && !isAlarmActive()) {
            countdown.setText(formatRemaining(DEFAULT_MINUTES * 60_000L));
            status.setText("Iniciando linterna…");
            handler.post(new Runnable() {
                @Override
                public void run() {
                    requestStart();
                }
            });
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(STATE_SELECTED_MINUTES, selectedMinutes);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(refreshRunnable);
        handler.postDelayed(refreshRunnable, 500);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(refreshRunnable);
    }

    private void buildUi() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(Color.rgb(16, 17, 20));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(18));

        TextView title = new TextView(this);
        title.setText("Linterna temporizada");
        title.setTextColor(Color.WHITE);
        title.setTextSize(24);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("Arranque automático: 15 minutos");
        subtitle.setTextColor(Color.rgb(180, 183, 190));
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleParams = matchWrap();
        subtitleParams.setMargins(0, dp(3), 0, dp(8));
        root.addView(subtitle, subtitleParams);

        countdown = new TextView(this);
        countdown.setText("15:00");
        countdown.setTextColor(Color.rgb(255, 193, 7));
        countdown.setTextSize(50);
        countdown.setGravity(Gravity.CENTER);
        root.addView(countdown, matchWrap());

        status = new TextView(this);
        status.setText("Linterna apagada");
        status.setTextColor(Color.rgb(205, 208, 215));
        status.setTextSize(15);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.setMargins(0, 0, 0, dp(10));
        root.addView(status, statusParams);

        LinearLayout adjustRow = new LinearLayout(this);
        adjustRow.setOrientation(LinearLayout.HORIZONTAL);
        adjustRow.setGravity(Gravity.CENTER);

        Button minusButton = makeControlButton("−");
        minusButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                applyDuration(Math.max(
                        MIN_MINUTES,
                        selectedMinutes - STEP_MINUTES));
            }
        });
        adjustRow.addView(minusButton, new LinearLayout.LayoutParams(
                dp(64),
                dp(50)));

        selectedMinutesText = new TextView(this);
        selectedMinutesText.setText(selectedMinutes + " min");
        selectedMinutesText.setTextColor(Color.WHITE);
        selectedMinutesText.setTextSize(24);
        selectedMinutesText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams selectedParams = new LinearLayout.LayoutParams(
                0,
                dp(50),
                1f);
        selectedParams.setMargins(dp(8), 0, dp(8), 0);
        adjustRow.addView(selectedMinutesText, selectedParams);

        Button plusButton = makeControlButton("+");
        plusButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                applyDuration(Math.min(
                        MAX_MINUTES,
                        selectedMinutes + STEP_MINUTES));
            }
        });
        adjustRow.addView(plusButton, new LinearLayout.LayoutParams(
                dp(64),
                dp(50)));

        root.addView(adjustRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        alarmSwitch = new Switch(this);
        alarmSwitch.setText("Encender al terminar");
        alarmSwitch.setTextColor(Color.WHITE);
        alarmSwitch.setTextSize(17);
        alarmSwitch.setPadding(0, dp(8), 0, dp(4));
        alarmSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (suppressAlarmSwitch) return;
                if (isChecked) {
                    requestDelayStart();
                } else {
                    requestStart();
                }
            }
        });
        root.addView(alarmSwitch, matchWrap());

        TextView presetsLabel = new TextView(this);
        presetsLabel.setText("TIEMPOS PREDEFINIDOS · MINUTOS");
        presetsLabel.setTextColor(Color.rgb(150, 153, 160));
        presetsLabel.setTextSize(11);
        presetsLabel.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams labelParams = matchWrap();
        labelParams.setMargins(0, dp(10), 0, dp(3));
        root.addView(presetsLabel, labelParams);

        GridLayout presetGrid = new GridLayout(this);
        presetGrid.setColumnCount(4);
        presetGrid.setRowCount(5);
        presetGrid.setUseDefaultMargins(false);
        presetGrid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);

        for (final int minutes : PRESET_MINUTES) {
            Button button = new Button(this);
            button.setText(String.valueOf(minutes));
            button.setAllCaps(false);
            button.setTextSize(15);
            button.setMinWidth(0);
            button.setMinimumWidth(0);
            button.setMinHeight(0);
            button.setMinimumHeight(0);
            button.setPadding(0, 0, 0, 0);
            button.setTag(minutes);
            button.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    applyDuration(minutes);
                }
            });
            presetButtons.add(button);

            GridLayout.LayoutParams presetParams = new GridLayout.LayoutParams();
            presetParams.width = 0;
            presetParams.height = dp(43);
            presetParams.columnSpec = GridLayout.spec(
                    GridLayout.UNDEFINED,
                    1f);
            presetParams.setMargins(dp(3), dp(3), dp(3), dp(3));
            presetGrid.addView(button, presetParams);
        }
        root.addView(presetGrid, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        startButton = new Button(this);
        startButton.setAllCaps(false);
        startButton.setTextSize(17);
        startButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                requestStart();
            }
        });
        LinearLayout.LayoutParams startParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(50));
        startParams.setMargins(0, dp(8), 0, 0);
        root.addView(startButton, startParams);

        stopButton = new Button(this);
        stopButton.setText("Apagar");
        stopButton.setAllCaps(false);
        stopButton.setTextSize(17);
        stopButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                stopTorch();
            }
        });
        LinearLayout.LayoutParams stopParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(50));
        stopParams.setMargins(0, dp(6), 0, 0);
        root.addView(stopButton, stopParams);

        scrollView.addView(root, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));
        setContentView(scrollView);
        refreshPresetStyles();
    }

    private Button makeControlButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(28);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(0, 0, 0, 0);
        return button;
    }

    private void applyDuration(int minutes) {
        selectedMinutes = minutes;
        selectedMinutesText.setText(selectedMinutes + " min");
        refreshPresetStyles();
        if (isAlarmActive()) {
            requestDelayStart();
        } else {
            requestStart();
        }
    }

    private void refreshPresetStyles() {
        int selectedColor = Color.rgb(255, 193, 7);
        int normalColor = Color.rgb(54, 57, 64);
        for (Button button : presetButtons) {
            int minutes = (Integer) button.getTag();
            boolean selected = minutes == selectedMinutes;
            button.setBackgroundTintList(ColorStateList.valueOf(
                    selected ? selectedColor : normalColor));
            button.setTextColor(selected ? Color.BLACK : Color.WHITE);
        }
    }

    private void requestStart() {
        pendingAlarmMode = false;
        pendingMinutes = selectedMinutes;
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
        setAlarmSwitchChecked(false);
        startTorch(selectedMinutes);
    }

    private void requestDelayStart() {
        pendingAlarmMode = true;
        pendingMinutes = selectedMinutes;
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
        setAlarmSwitchChecked(true);
        startDelay(selectedMinutes);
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
            boolean alarm = pendingAlarmMode;
            pendingMinutes = 0;
            pendingAlarmMode = false;
            if (alarm) {
                startDelay(minutes);
            } else {
                startTorch(minutes);
            }
        } else if (checkSelfPermission(Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            pendingMinutes = 0;
            status.setText("Falta el permiso de cámara");
            Toast.makeText(
                    this,
                    "La app necesita permiso de cámara para controlar la linterna.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void startTorch(int minutes) {
        countdown.setText(formatRemaining(minutes * 60_000L));
        status.setText("Encendiendo linterna…");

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
    }

    private void startDelay(int minutes) {
        countdown.setText(formatRemaining(minutes * 60_000L));
        status.setText("Alarma activa: linterna apagada");

        Intent intent = new Intent(this, TorchTimerService.class);
        intent.setAction(TorchTimerService.ACTION_DELAY_START);
        intent.putExtra(
                TorchTimerService.EXTRA_DURATION_MS,
                minutes * 60_000L);
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    private void stopTorch() {
        status.setText("Apagando linterna…");
        stopButton.setEnabled(false);
        Intent intent = new Intent(this, TorchTimerService.class);
        intent.setAction(TorchTimerService.ACTION_STOP);
        startService(intent);
    }

    private boolean isTorchActive() {
        SharedPreferences preferences = getSharedPreferences(
                TorchTimerService.PREFS,
                MODE_PRIVATE);
        return preferences.getBoolean(TorchTimerService.KEY_TORCH_ON, false)
                && preferences.getLong(TorchTimerService.KEY_END_TIME, 0L)
                > System.currentTimeMillis();
    }

    private boolean isAlarmActive() {
        SharedPreferences preferences = getSharedPreferences(
                TorchTimerService.PREFS,
                MODE_PRIVATE);
        return preferences.getBoolean(TorchTimerService.KEY_DELAY_ON, false)
                && preferences.getLong(TorchTimerService.KEY_END_TIME, 0L)
                > System.currentTimeMillis();
    }

    private void refreshStatus() {
        SharedPreferences preferences = getSharedPreferences(
                TorchTimerService.PREFS,
                MODE_PRIVATE);
        boolean torchOn = preferences.getBoolean(
                TorchTimerService.KEY_TORCH_ON,
                false);
        boolean alarmOn = preferences.getBoolean(
                TorchTimerService.KEY_DELAY_ON,
                false);
        long endTime = preferences.getLong(
                TorchTimerService.KEY_END_TIME,
                0L);
        String error = preferences.getString(
                TorchTimerService.KEY_ERROR,
                "");

        long remaining = (torchOn || alarmOn)
                ? Math.max(0L, endTime - System.currentTimeMillis())
                : 0L;
        countdown.setText(formatRemaining(remaining));
        status.setText(alarmOn
                ? "Alarma activa: encenderá al llegar a cero"
                : torchOn
                ? "Linterna encendida"
                : error.isEmpty()
                ? "Linterna apagada"
                : error);
        startButton.setText(alarmOn
                ? "Encender ahora"
                : torchOn
                ? "Reiniciar con " + selectedMinutes + " min"
                : "Encender " + selectedMinutes + " min");
        stopButton.setText(alarmOn ? "Cancelar alarma" : "Apagar");
        stopButton.setEnabled(torchOn || alarmOn);
        setAlarmSwitchChecked(alarmOn);
    }

    private void setAlarmSwitchChecked(boolean checked) {
        if (alarmSwitch == null || alarmSwitch.isChecked() == checked) return;
        suppressAlarmSwitch = true;
        alarmSwitch.setChecked(checked);
        suppressAlarmSwitch = false;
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
