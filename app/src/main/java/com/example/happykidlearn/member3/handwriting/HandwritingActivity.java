package com.example.happykidlearn.member3.handwriting;

import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.happykidlearn.R;
import com.example.happykidlearn.base.BaseGameActivity;
import com.example.happykidlearn.member3.sound.M3SoundManager;

public class HandwritingActivity extends BaseGameActivity {

    private static class Lesson {
        String letter;
        String emoji;
        String label;

        Lesson(String letter, String emoji, String label) {
            this.letter = letter;
            this.emoji = emoji;
            this.label = label;
        }
    }

    private HandwritingBoardView boardView;
    private TextView tvBanner;
    private LinearLayout layoutLessonContainer;
    private HorizontalScrollView scrollLessons;
    private View layoutBoardContainer;
    private TextView tvEncourageToast;

    private M3SoundManager m3SoundManager;

    // 29 Lesson CHỮ THƯỜNG Tiếng Việt
    private final Lesson[] lessons = {
            new Lesson("a", "👕", "Cái áo"),
            new Lesson("ă", "🌙", "Mặt trăng"),
            new Lesson("â", "🐻", "Con gấu"),
            new Lesson("b", "⚽", "Quả bóng"),
            new Lesson("c", "🐟", "Con cá"),
            new Lesson("d", "🐐", "Con dê"),
            new Lesson("đ", "🚦", "Đèn đỏ"),
            new Lesson("e", "👶", "Em bé"),
            new Lesson("ê", "🐸", "Con ếch"),
            new Lesson("g", "🐔", "Con gà"),
            new Lesson("h", "🌸", "Bông hoa"),
            new Lesson("i", "🔮", "Viên bi"),
            new Lesson("k", "🍦", "Cây kem"),
            new Lesson("l", "🍃", "Chiếc lá"),
            new Lesson("m", "🐱", "Con mèo"),
            new Lesson("n", "🍄", "Cây nấm"),
            new Lesson("o", "🐝", "Con ong"),
            new Lesson("ô", "☂️", "Cái ô"),
            new Lesson("ơ", "🎀", "Cái nơ"),
            new Lesson("p", "🔦", "Đèn pin"),
            new Lesson("q", "🎁", "Hộp quà"),
            new Lesson("r", "🐢", "Con rùa"),
            new Lesson("s", "🦁", "Sư tử"),
            new Lesson("t", "🍎", "Quả táo"),
            new Lesson("u", "🎡", "Đu quay"),
            new Lesson("ư", "✉️", "Bức thư"),
            new Lesson("v", "🦆", "Con vịt"),
            new Lesson("x", "🚲", "Xe đạp"),
            new Lesson("y", "🩺", "Y tá")
    };

    private final boolean[] lessonCompleted = new boolean[29];
    private int currentIndex = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_m3_handwriting);

        setupHeader(getString(R.string.m3_game_handwriting_title));
        m3SoundManager = new M3SoundManager(this);

        boardView = findViewById(R.id.view_m3_handwriting_board);
        tvBanner = findViewById(R.id.tv_m3_banner);
        layoutLessonContainer = findViewById(R.id.layout_m3_lesson_container);
        scrollLessons = findViewById(R.id.scroll_m3_lessons);
        layoutBoardContainer = findViewById(R.id.layout_m3_board_container);
        tvEncourageToast = findViewById(R.id.tv_m3_encourage_toast);

        setupControls();
        loadLesson(currentIndex);

        m3SoundManager.speak("Chào mừng bé đến với phòng Tập viết! Cùng tô các chữ cái thật đẹp nhé.");
    }

    private void speakCurrentLesson() {
        if (m3SoundManager != null) {
            Lesson lesson = lessons[currentIndex];
            m3SoundManager.speak("Chữ " + lesson.letter + ", " + lesson.label);
        }
    }

    private void setupControls() {
        ImageButton btnPrev = findViewById(R.id.btn_m3_prev);
        ImageButton btnNext = findViewById(R.id.btn_m3_next);
        View btnSpeak = findViewById(R.id.btn_m3_speak);
        View btnUndo = findViewById(R.id.btn_m3_undo);

        Button btnClear = findViewById(R.id.btn_m3_clear);
        Button btnFinish = findViewById(R.id.btn_m3_finish_letter);

        btnPrev.setOnClickListener(v -> {
            playSoundTap();
            if (currentIndex > 0) {
                currentIndex--;
                loadLesson(currentIndex);
            }
        });

        btnNext.setOnClickListener(v -> {
            playSoundTap();
            if (currentIndex < lessons.length - 1) {
                currentIndex++;
                loadLesson(currentIndex);
            }
        });

        btnSpeak.setOnClickListener(v -> {
            playSoundTap();
            speakCurrentLesson();
        });

        if (btnUndo != null) {
            btnUndo.setOnClickListener(v -> {
                playSoundTap();
                boardView.undoLastStroke();
            });
        }

        btnClear.setOnClickListener(v -> {
            playSoundTap();
            boardView.clearCanvas();
        });

        btnFinish.setOnClickListener(v -> checkAndFinishLesson());

        boardView.setOnStrokeFinishListener(this::playSoundTap);

        setupColorPalette();
    }

    private void setupColorPalette() {
        int[] colorIds = {
                R.id.color_red, R.id.color_orange, R.id.color_green,
                R.id.color_blue, R.id.color_purple, R.id.color_black
        };
        int[] colors = {
                ContextCompat.getColor(this, R.color.m3_color_red),
                ContextCompat.getColor(this, R.color.m3_color_orange),
                ContextCompat.getColor(this, R.color.m3_color_green),
                ContextCompat.getColor(this, R.color.m3_color_blue),
                ContextCompat.getColor(this, R.color.m3_color_purple),
                ContextCompat.getColor(this, R.color.m3_color_black)
        };

        for (int i = 0; i < colorIds.length; i++) {
            final int c = colors[i];
            final View colorView = findViewById(colorIds[i]);

            colorView.setOnClickListener(v -> {
                playSoundTap();

                for (int id : colorIds) {
                    findViewById(id).setScaleX(1.0f);
                    findViewById(id).setScaleY(1.0f);
                }

                colorView.setScaleX(1.3f);
                colorView.setScaleY(1.3f);

                boardView.setStrokeColor(c);
            });
        }
    }

    private void setupLessonSelector() {
        layoutLessonContainer.removeAllViews();
        float density = getResources().getDisplayMetrics().density;

        for (int i = 0; i < lessons.length; i++) {
            final int index = i;
            Lesson lesson = lessons[i];

            TextView tvTile = new TextView(this);
            String titleText = lesson.letter + (lessonCompleted[i] ? " ✓" : "");
            tvTile.setText(titleText);
            tvTile.setTextSize(18f);
            tvTile.setTypeface(null, android.graphics.Typeface.BOLD);
            tvTile.setGravity(Gravity.CENTER);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    (int) (52 * density), (int) (48 * density));
            params.setMargins((int) (4 * density), 0, (int) (4 * density), 0);
            tvTile.setLayoutParams(params);

            if (i == currentIndex) {
                tvTile.setBackgroundResource(R.drawable.m3_bg_item_tile_selected);
                tvTile.setTextColor(ContextCompat.getColor(this, R.color.m3_btn_green));
            } else if (lessonCompleted[i]) {
                tvTile.setBackgroundResource(R.drawable.m3_bg_item_tile);
                tvTile.setTextColor(ContextCompat.getColor(this, R.color.m3_btn_green));
            } else {
                tvTile.setBackgroundResource(R.drawable.m3_bg_item_tile);
                tvTile.setTextColor(ContextCompat.getColor(this, R.color.m3_text_main));
            }

            tvTile.setOnClickListener(v -> {
                playSoundTap();
                currentIndex = index;
                loadLesson(currentIndex);
            });

            layoutLessonContainer.addView(tvTile);
        }

        if (scrollLessons != null) {
            scrollLessons.post(() -> {
                View tile = layoutLessonContainer.getChildAt(currentIndex);
                if (tile != null) {
                    int scrollX = tile.getLeft() - (scrollLessons.getWidth() / 2) + (tile.getWidth() / 2);
                    scrollLessons.smoothScrollTo(Math.max(0, scrollX), 0);
                }
            });
        }
    }

    private void loadLesson(int index) {
        Lesson lesson = lessons[index];
        boardView.setGuideText(lesson.letter);

        if (tvBanner != null) {
            tvBanner.setText(String.format("✏️ Bé tô chữ %s — %s %s", lesson.letter, lesson.emoji, lesson.label));
        }

        setupLessonSelector();
        setGameProgress(countCompleted(), lessons.length);
        speakCurrentLesson();
    }

    private void checkAndFinishLesson() {
        if (boardView.isEmpty()) {
            if (m3SoundManager != null) {
                m3SoundManager.playSfx(R.raw.m2_sfx_gentle_try);
                m3SoundManager.speak("Bé hãy tô nét chữ trước nhé!");
            }
            showEncouragement("Bé hãy tô nét chữ trước nhé!");
            shakeBoard();
            return;
        }

        float coverage = boardView.calculateCoveragePercentage();

        if (coverage < 42f) {
            if (m3SoundManager != null) {
                m3SoundManager.playSfx(R.raw.m2_sfx_gentle_try);
                m3SoundManager.speak("Bé hãy tô liền nét cho kín chữ nhé!");
            }
            showEncouragement("Bé hãy tô liền nét cho kín chữ nhé!");
            shakeBoard();
        } else {
            if (m3SoundManager != null) {
                m3SoundManager.playSfx(R.raw.m2_sfx_correct);
                m3SoundManager.speak("🌟 Giỏi quá!");
            }

            lessonCompleted[currentIndex] = true;
            int completedCount = countCompleted();
            int stars = (completedCount >= lessons.length) ? 3 : (completedCount >= 15 ? 2 : 1);

            setGameProgress(completedCount, lessons.length);
            saveGameProgress("handwriting", completedCount, lessons.length, stars);

            showEncouragement("🌟 Giỏi quá!");

            handler.postDelayed(() -> {
                tvEncourageToast.setVisibility(View.GONE);
                if (completedCount >= lessons.length) {
                    showVictoryDialog(3, this::finish, this::resetGame);
                } else {
                    int nextUncompleted = findNextUncompletedIndex();
                    if (nextUncompleted != -1) {
                        currentIndex = nextUncompleted;
                    } else if (currentIndex < lessons.length - 1) {
                        currentIndex++;
                    }
                    loadLesson(currentIndex);
                }
            }, 1000);
        }
    }

    private int findNextUncompletedIndex() {
        for (int i = 0; i < lessons.length; i++) {
            int idx = (currentIndex + i + 1) % lessons.length;
            if (!lessonCompleted[idx]) {
                return idx;
            }
        }
        return -1;
    }

    private int countCompleted() {
        int count = 0;
        for (boolean c : lessonCompleted) {
            if (c) count++;
        }
        return count;
    }

    private void shakeBoard() {
        ObjectAnimator shakeAnim = ObjectAnimator.ofFloat(
                layoutBoardContainer, "translationX", 0, 15, -15, 10, -10, 0);
        shakeAnim.setDuration(400);
        shakeAnim.start();
    }

    private void showEncouragement(String message) {
        tvEncourageToast.setText(message);
        tvEncourageToast.setVisibility(View.VISIBLE);

        handler.removeCallbacks(hideToastRunnable);
        handler.postDelayed(hideToastRunnable, 2000);
    }

    private final Runnable hideToastRunnable = () -> tvEncourageToast.setVisibility(View.GONE);

    private void playSoundTap() {
        if (m3SoundManager != null) {
            m3SoundManager.playSfx(R.raw.m2_sfx_tap);
        }
    }

    private void resetGame() {
        java.util.Arrays.fill(lessonCompleted, false);
        currentIndex = 0;
        loadLesson(currentIndex);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (m3SoundManager != null) {
            m3SoundManager.onDestroy();
        }
        super.onDestroy();
    }
}
