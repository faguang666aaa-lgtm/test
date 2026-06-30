package com.lovecat.game;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import androidx.appcompat.app.AppCompatActivity;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.util.SoundManager;

public class MiniGameSelectActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mini_game_select);

        LinearLayout cardSudoku = findViewById(R.id.cardSudoku);
        LinearLayout card2048 = findViewById(R.id.card2048);
        LinearLayout cardWhack = findViewById(R.id.cardWhack);
        Button btnBack = findViewById(R.id.btnBack);

        cardSudoku.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startActivity(new Intent(this, SudokuActivity.class));
        });

        card2048.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startActivity(new Intent(this, Game2048Activity.class));
        });

        cardWhack.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startActivity(new Intent(this, WhackAMoleActivity.class));
        });

        btnBack.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        GameData gd = SaveManager.getInstance().loadGameData();
        SoundManager.getInstance().syncBgmState(gd);
        SoundManager.getInstance().resumeBgm();
    }

    @Override
    protected void onPause() {
        super.onPause();
        SoundManager.getInstance().pauseBgm();
    }
}
