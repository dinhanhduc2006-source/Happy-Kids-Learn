package com.example.happykidlearn.member3.coloring;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.happykidlearn.R;
import com.example.happykidlearn.base.BaseGameActivity;
import com.example.happykidlearn.member3.sound.M3SoundManager;
import com.example.happykidlearn.member3.view.BaseCanvasView;
import com.example.happykidlearn.member3.view.FloodFillView;

public class ColoringActivity extends BaseGameActivity {

    private FloodFillView floodFillView;
    private BaseCanvasView freehandCanvas;
    private ImageView imgOutline;
    private View viewWhiteBg;
    private Button btnSwitchMode;
    private Button btnEraser;

    private M3SoundManager m3SoundManager;

    private boolean isFreehandMode = false;
    private int currentPictureIndex = 0;
    private int completedPictures = 0;

    private final int[] pictures = {
            R.drawable.m3_coloring_house,
            R.drawable.m3_coloring_fish,
            R.drawable.m3_coloring_flower
    };

    private final ImageView[] imgThumbs = new ImageView[3];

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_m3_coloring);

        setupHeader(getString(R.string.m3_game_coloring_title));
        m3SoundManager = new M3SoundManager(this);

        floodFillView = findViewById(R.id.view_m3_flood_fill);
        freehandCanvas = findViewById(R.id.view_m3_freehand_canvas);
        imgOutline = findViewById(R.id.img_m3_coloring_outline);
        viewWhiteBg = findViewById(R.id.view_m3_white_bg);

        imgThumbs[0] = findViewById(R.id.img_thumb_0);
        imgThumbs[1] = findViewById(R.id.img_thumb_1);
        imgThumbs[2] = findViewById(R.id.img_thumb_2);

        setupControls();
        loadPicture(currentPictureIndex);

        // Phát lời chào mừng khi vào game Tô màu
        m3SoundManager.speak("Chào mừng bé đến với xưởng Tô màu! Hãy chọn màu bé thích nhé.");
    }

    private void setupControls() {
        btnSwitchMode = findViewById(R.id.btn_m3_switch_mode);
        Button btnFinishPic = findViewById(R.id.btn_m3_finish_pic);
        Button btnClear = findViewById(R.id.btn_m3_clear);
        btnEraser = findViewById(R.id.btn_m3_eraser);

        for (int i = 0; i < 3; i++) {
            final int index = i;
            imgThumbs[i].setOnClickListener(v -> {
                playSoundTap();
                currentPictureIndex = index;
                loadPicture(currentPictureIndex);
            });
        }

        btnSwitchMode.setOnClickListener(v -> {
            playSoundTap();
            isFreehandMode = !isFreehandMode;
            updateMode();
        });

        btnFinishPic.setOnClickListener(v -> {
            if (m3SoundManager != null) {
                m3SoundManager.playSfx(R.raw.m2_sfx_correct);
                m3SoundManager.speak("Bức tranh tô màu đẹp quá! Bé giỏi lắm!");
            }
            completedPictures++;
            setGameProgress(completedPictures, pictures.length);

            if (completedPictures >= pictures.length) {
                saveGameProgress("coloring", pictures.length, pictures.length, 3);
                showVictoryDialog(3, this::finish, this::resetGame);
            } else {
                currentPictureIndex = (currentPictureIndex + 1) % pictures.length;
                loadPicture(currentPictureIndex);
            }
        });

        btnClear.setOnClickListener(v -> {
            playSoundTap();
            if (isFreehandMode) {
                freehandCanvas.clearCanvas();
            } else {
                floodFillView.resetCanvas();
            }
        });

        btnEraser.setOnClickListener(v -> {
            playSoundTap();
            if (isFreehandMode) {
                freehandCanvas.setEraserMode(true);
            }
        });

        floodFillView.setOnFillListener(this::playSoundTap);
        setupColorPalette();
    }

    private void setupColorPalette() {
        int[] colorIds = {
                R.id.color_red, R.id.color_orange, R.id.color_yellow,
                R.id.color_green, R.id.color_blue, R.id.color_purple,
                R.id.color_pink, R.id.color_brown
        };
        int[] colors = {
                ContextCompat.getColor(this, R.color.m3_color_red),
                ContextCompat.getColor(this, R.color.m3_color_orange),
                ContextCompat.getColor(this, R.color.m3_color_yellow),
                ContextCompat.getColor(this, R.color.m3_color_green),
                ContextCompat.getColor(this, R.color.m3_color_blue),
                ContextCompat.getColor(this, R.color.m3_color_purple),
                ContextCompat.getColor(this, R.color.m3_color_pink),
                ContextCompat.getColor(this, R.color.m3_color_brown)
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

                if (isFreehandMode) {
                    freehandCanvas.setStrokeColor(c);
                } else {
                    floodFillView.setFillColor(c);
                }
            });
        }
    }

    private void updateMode() {
        if (isFreehandMode) {
            btnSwitchMode.setText("Chế độ: Tô tự do");
            floodFillView.setVisibility(View.GONE);
            viewWhiteBg.setVisibility(View.VISIBLE);
            freehandCanvas.setVisibility(View.VISIBLE);
            imgOutline.setVisibility(View.VISIBLE);
            btnEraser.setVisibility(View.VISIBLE);
        } else {
            btnSwitchMode.setText("Chế độ: Đổ màu");
            floodFillView.setVisibility(View.VISIBLE);
            viewWhiteBg.setVisibility(View.GONE);
            freehandCanvas.setVisibility(View.GONE);
            imgOutline.setVisibility(View.GONE);
            btnEraser.setVisibility(View.GONE);
        }
    }

    private void loadPicture(int index) {
        int resId = pictures[index];

        for (int i = 0; i < 3; i++) {
            if (i == index) {
                imgThumbs[i].setBackgroundResource(R.drawable.m3_bg_item_tile_selected);
            } else {
                imgThumbs[i].setBackgroundResource(R.drawable.m3_bg_item_tile);
            }
        }

        floodFillView.setDrawableRes(resId);
        freehandCanvas.clearCanvas();
        imgOutline.setImageResource(resId);

        setGameProgress(completedPictures, pictures.length);
    }

    private void playSoundTap() {
        if (m3SoundManager != null) {
            m3SoundManager.playSfx(R.raw.m2_sfx_tap);
        }
    }

    private void resetGame() {
        currentPictureIndex = 0;
        completedPictures = 0;
        loadPicture(currentPictureIndex);
    }

    @Override
    protected void onDestroy() {
        if (m3SoundManager != null) {
            m3SoundManager.onDestroy();
        }
        super.onDestroy();
    }
}
