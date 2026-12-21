package com.example.happykidlearn.base;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.happykidlearn.R;
import com.example.happykidlearn.utils.SoundManager;


public abstract class BaseGameActivity extends AppCompatActivity {

    protected ImageButton btnHeaderBack;
    protected ImageButton btnHeaderSound;
    protected TextView tvHeaderTitle;
    protected ProgressBar pbHeaderProgress;
    protected TextView tvHeaderProgressText;
    protected android.view.View llHeaderProgressContainer;

    protected boolean isSoundMuted = false;
    protected Dialog victoryDialog;
    protected SoundManager soundManager;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        soundManager = SoundManager.getInstance(this);
        isSoundMuted = soundManager.isBgmMuted() && soundManager.isSfxMuted();
    }
    protected void setupHeader(String gameTitle) {
        btnHeaderBack = findViewById(R.id.btn_header_back);
        btnHeaderSound = findViewById(R.id.btn_header_sound);
        tvHeaderTitle = findViewById(R.id.tv_header_title);
        pbHeaderProgress = findViewById(R.id.pb_header_progress);
        tvHeaderProgressText = findViewById(R.id.tv_header_progress_text);
        llHeaderProgressContainer = findViewById(R.id.ll_header_progress_container);

        if (tvHeaderTitle != null && gameTitle != null) {
            tvHeaderTitle.setText(gameTitle);
        }

        if (btnHeaderBack != null) {
            btnHeaderBack.setOnClickListener(v -> finish());
        }

        if (btnHeaderSound != null) {
            btnHeaderSound.setImageResource(isSoundMuted ? R.drawable.ic_sound_off : R.drawable.ic_sound_on);
            btnHeaderSound.setOnClickListener(v -> toggleSound());
        }
    }

    protected void setHeaderProgressVisible(boolean visible) {
        if (llHeaderProgressContainer != null) {
            llHeaderProgressContainer.setVisibility(visible ? android.view.View.VISIBLE : android.view.View.GONE);
        }
    }
    protected void setGameProgress(int current, int total) {
        if (pbHeaderProgress != null && total > 0) {
            int progressPercent = (int) (((float) current / total) * 100);
            pbHeaderProgress.setProgress(progressPercent);
        }
        if (tvHeaderProgressText != null) {
            tvHeaderProgressText.setText(current + "/" + total);
        }
    }


    protected void setGameProgressPercent(int percent) {
        if (pbHeaderProgress != null) {
            pbHeaderProgress.setProgress(percent);
        }
        if (tvHeaderProgressText != null) {
            tvHeaderProgressText.setText(percent + "%");
        }
    }

    protected void saveGameProgress(String gameId, int completedLevels, int totalLevels, int starsEarned) {
        java.util.concurrent.Executors.newSingleThreadExecutor().execute(() -> {
            try {
                com.example.happykidlearn.db.AppDatabase db = com.example.happykidlearn.db.AppDatabase.getInstance(this);
                com.example.happykidlearn.db.GameProgress current = db.gameProgressDao().getProgressByGameId(gameId);

                int prevCompleted = current != null ? current.getCompletedLevels() : 0;
                int prevStars = current != null ? current.getStarsEarned() : 0;

                int newCompleted = Math.max(prevCompleted, completedLevels);
                int newStars = Math.max(prevStars, starsEarned);

                com.example.happykidlearn.db.GameProgress updated = new com.example.happykidlearn.db.GameProgress(
                        gameId,
                        newCompleted,
                        totalLevels,
                        newStars,
                        true
                );
                db.gameProgressDao().insertOrUpdate(updated);
            } catch (Exception e) {
                android.util.Log.e("BaseGameActivity", "Lỗi lưu tiến độ game " + gameId, e);
            }
        });
    }

    protected void toggleSound() {
        isSoundMuted = !isSoundMuted;
        if (btnHeaderSound != null) {
            btnHeaderSound.setImageResource(isSoundMuted ? R.drawable.ic_sound_off : R.drawable.ic_sound_on);
        }
        onSoundToggled(isSoundMuted);
    }

    protected void onSoundToggled(boolean isMuted) {
        if (soundManager != null) {
            soundManager.setAllMuted(isMuted);
        }
    }

    protected void showVictoryDialog(int stars, @Nullable Runnable onNext, @Nullable Runnable onReplay) {
        dismissVictoryDialog();

        victoryDialog = new Dialog(this);
        victoryDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        victoryDialog.setContentView(R.layout.dialog_victory);
        victoryDialog.setCancelable(false);

        if (victoryDialog.getWindow() != null) {
            victoryDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        ImageView imgStar1 = victoryDialog.findViewById(R.id.img_star1);
        ImageView imgStar2 = victoryDialog.findViewById(R.id.img_star2);
        ImageView imgStar3 = victoryDialog.findViewById(R.id.img_star3);

        int filledStar = R.drawable.ic_star_filled;
        int emptyStar = R.drawable.ic_star_empty;

        if (imgStar1 != null && imgStar2 != null && imgStar3 != null) {
            imgStar1.setImageResource(stars >= 1 ? filledStar : emptyStar);
            imgStar2.setImageResource(stars >= 2 ? filledStar : emptyStar);
            imgStar3.setImageResource(stars >= 3 ? filledStar : emptyStar);
        }

        Button btnReplay = victoryDialog.findViewById(R.id.btn_dialog_replay);
        Button btnNext = victoryDialog.findViewById(R.id.btn_dialog_next);

        if (btnReplay != null) {
            btnReplay.setOnClickListener(v -> {
                victoryDialog.dismiss();
                if (onReplay != null) {
                    onReplay.run();
                }
            });
        }

        if (btnNext != null) {
            btnNext.setOnClickListener(v -> {
                victoryDialog.dismiss();
                if (onNext != null) {
                    onNext.run();
                }
            });
        }

        victoryDialog.show();
    }

    protected void dismissVictoryDialog() {
        if (victoryDialog != null && victoryDialog.isShowing()) {
            victoryDialog.dismiss();
            victoryDialog = null;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (soundManager != null) {
            soundManager.resumeBgm();
        }
        com.example.happykidlearn.utils.ScreenTimeManager.getInstance().onActivityResumed(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (soundManager != null) {
            soundManager.pauseBgm();
        }
        com.example.happykidlearn.utils.ScreenTimeManager.getInstance().onActivityPaused();
    }

    @Override
    protected void onDestroy() {
        dismissVictoryDialog();
        super.onDestroy();
    }
}