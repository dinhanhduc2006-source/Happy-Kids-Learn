package com.example.happykidlearn.utils;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Window;
import android.widget.Button;

import com.example.happykidlearn.R;
import com.example.happykidlearn.db.AppDatabase;
import com.example.happykidlearn.db.AppSettings;

import java.lang.ref.WeakReference;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.Executors;

public class ScreenTimeManager {

    private static final String PREF_NAME = "screen_time_prefs";
    private static volatile ScreenTimeManager instance;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private WeakReference<Activity> currentActivityRef;

    private boolean isTracking = false;
    private int elapsedSecondsToday = 0;
    private int extraGrantedMinutesToday = 0;
    private int timeLimitMinutes = 30;
    private Dialog expiredDialog;

    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            if (isTracking && currentActivityRef != null && currentActivityRef.get() != null) {
                Activity activity = currentActivityRef.get();
                if (!activity.isFinishing() && !activity.isDestroyed()) {
                    elapsedSecondsToday++;
                    saveTodayElapsedSeconds(activity, elapsedSecondsToday);

                    if (elapsedSecondsToday >= timeLimitMinutes * 60) {
                        showExpiredDialog(activity);
                    } else {
                        handler.postDelayed(this, 1000);
                    }
                }
            }
        }
    };

    private ScreenTimeManager() {
    }

    public static ScreenTimeManager getInstance() {
        if (instance == null) {
            synchronized (ScreenTimeManager.class) {
                if (instance == null) {
                    instance = new ScreenTimeManager();
                }
            }
        }
        return instance;
    }

    public void onActivityResumed(Activity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }

        currentActivityRef = new WeakReference<>(activity);

        loadLimitAndTodayTime(activity, () -> {
            if (elapsedSecondsToday >= timeLimitMinutes * 60) {
                showExpiredDialog(activity);
            } else if (!isTracking) {
                isTracking = true;
                handler.removeCallbacks(timerRunnable);
                handler.postDelayed(timerRunnable, 1000);
            }
        });
    }

    public void onActivityPaused() {
        isTracking = false;
        handler.removeCallbacks(timerRunnable);
    }

    private void loadLimitAndTodayTime(Context context, Runnable onLoaded) {
        String todayKey = getTodayDateKey();
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        elapsedSecondsToday = prefs.getInt(todayKey, 0);

        Executors.newSingleThreadExecutor().execute(() -> {
            AppSettings settings = AppDatabase.getInstance(context).appSettingsDao().getSettings();
            int baseLimit = (settings != null) ? settings.getScreenTimeLimitMinutes() : 30;
            timeLimitMinutes = baseLimit + extraGrantedMinutesToday;
            handler.post(onLoaded);
        });
    }

    private void saveTodayElapsedSeconds(Context context, int seconds) {
        String todayKey = getTodayDateKey();
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(todayKey, seconds).apply();
    }

    private String getTodayDateKey() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return "time_played_" + sdf.format(new Date());
    }

    private void showExpiredDialog(Activity activity) {
        if (expiredDialog != null && expiredDialog.isShowing()) {
            return;
        }

        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        isTracking = false;
        handler.removeCallbacks(timerRunnable);

        expiredDialog = new Dialog(activity);
        expiredDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        expiredDialog.setContentView(R.layout.dialog_time_limit_expired);
        expiredDialog.setCancelable(false);

        if (expiredDialog.getWindow() != null) {
            expiredDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        Button btnParentExtend = expiredDialog.findViewById(R.id.btn_parent_extend);
        Button btnExitApp = expiredDialog.findViewById(R.id.btn_exit_app);

        if (btnParentExtend != null) {
            btnParentExtend.setOnClickListener(v -> {
                ParentalGateDialog gateDialog = new ParentalGateDialog(activity, () -> {
                    addExtraMinutes(activity, 15);
                    if (expiredDialog != null && expiredDialog.isShowing()) {
                        expiredDialog.dismiss();
                        expiredDialog = null;
                    }
                    isTracking = true;
                    handler.removeCallbacks(timerRunnable);
                    handler.postDelayed(timerRunnable, 1000);
                });
                gateDialog.show();
            });
        }

        if (btnExitApp != null) {
            btnExitApp.setOnClickListener(v -> {
                if (expiredDialog != null && expiredDialog.isShowing()) {
                    expiredDialog.dismiss();
                    expiredDialog = null;
                }
                activity.finishAffinity();
            });
        }

        expiredDialog.show();
    }

    public void addExtraMinutes(Context context, int extraMinutes) {
        extraGrantedMinutesToday += extraMinutes;
        timeLimitMinutes += extraMinutes;
    }
}