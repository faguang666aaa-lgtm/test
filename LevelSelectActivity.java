package com.lovecat.game;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.util.SoundManager;

public class LevelSelectActivity extends AppCompatActivity {

    private GameData gameData;
    private GridView gvLevels;
    private GridView gvHardLevels;
    private LinearLayout llNormal;
    private LinearLayout llHard;
    private LinearLayout llHardEntry;
    private TextView tvHardLocked;
    private TextView tvStamina;
    private TextView tvProgressText;
    private ProgressBar pbLevelProgress;
    private Button btnEnterHard;
    private Button btnBackNormal;
    private LevelAdapter levelAdapter;
    private LevelAdapter hardLevelAdapter;
    private static final int TOTAL_NORMAL = 100;
    private static final int TOTAL_HARD = 20;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_level_select);

        gameData = SaveManager.getInstance().loadGameData();

        gvLevels     = findViewById(R.id.gvLevels);
        gvHardLevels = findViewById(R.id.gvHardLevels);
        llNormal     = findViewById(R.id.llNormal);
        llHard       = findViewById(R.id.llHard);
        llHardEntry  = findViewById(R.id.llHardEntry);
        tvHardLocked = findViewById(R.id.tvHardLocked);
        tvStamina    = findViewById(R.id.tvStamina);
        tvProgressText  = findViewById(R.id.tvProgressText);
        pbLevelProgress = findViewById(R.id.pbLevelProgress);
        btnEnterHard = findViewById(R.id.btnEnterHard);
        btnBackNormal = findViewById(R.id.btnBackNormal);
        Button btnBack = findViewById(R.id.btnBack);

        levelAdapter = new LevelAdapter(false);
        gvLevels.setAdapter(levelAdapter);
        gvLevels.setNumColumns(4);

        hardLevelAdapter = new LevelAdapter(true);
        gvHardLevels.setAdapter(hardLevelAdapter);
        gvHardLevels.setNumColumns(4);

        updateHardModeVisibility();
        updateStaminaBadge();
        updateProgressBar();

        btnBack.setOnClickListener(v -> finish());

        btnEnterHard.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            switchToHardMode();
        });

        btnBackNormal.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            switchToNormalMode();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        gameData = SaveManager.getInstance().loadGameData();
        SoundManager.getInstance().syncBgmState(gameData);
        SoundManager.getInstance().resumeBgm();
        updateHardModeVisibility();
        updateStaminaBadge();
        updateProgressBar();
        levelAdapter.notifyDataSetChanged();
        hardLevelAdapter.notifyDataSetChanged();
    }

    @Override
    protected void onPause() {
        super.onPause();
        SoundManager.getInstance().pauseBgm();
    }

    private void updateProgressBar() {
        if (pbLevelProgress == null) return;
        // highestLevel starts at 1, so completed = highestLevel - 1
        int completed = Math.max(0, Math.min(TOTAL_NORMAL, gameData.getHighestLevel() - 1));
        pbLevelProgress.setProgress(completed);
        if (tvProgressText != null) {
            tvProgressText.setText(completed + " / " + TOTAL_NORMAL);
        }
    }

    private void updateHardModeVisibility() {
        if (gameData.isHardModeUnlocked()) {
            tvHardLocked.setVisibility(View.GONE);
            btnEnterHard.setVisibility(View.VISIBLE);
        } else {
            tvHardLocked.setVisibility(View.VISIBLE);
            btnEnterHard.setVisibility(View.GONE);
        }
    }

    private void updateStaminaBadge() {
        if (tvStamina == null) return;
        int st  = gameData.getStamina();
        int max = gameData.getMaxStamina();
        tvStamina.setText("\u26A1" + st + "/" + max);
        tvStamina.setTextColor(st >= GameData.getStaminaPerLevel()
                ? getResources().getColor(android.R.color.holo_red_dark)
                : getResources().getColor(android.R.color.darker_gray));
    }

    private void switchToHardMode() {
        llNormal.setVisibility(View.GONE);
        llHard.setVisibility(View.VISIBLE);
        hardLevelAdapter.notifyDataSetChanged();
    }

    private void switchToNormalMode() {
        llHard.setVisibility(View.GONE);
        llNormal.setVisibility(View.VISIBLE);
        levelAdapter.notifyDataSetChanged();
    }

    private void tryStartLevel(int actualLevel) {
        SoundManager.getInstance().playClick();
        gameData = SaveManager.getInstance().loadGameData();

        if (!gameData.canStartLevel()) {
            long sec = gameData.msUntilNextRegen() / 1000;
            new AlertDialog.Builder(this)
                    .setTitle("\u26A1 \u4F53\u529B\u4E0D\u8DB3")
                    .setMessage("\u5F00\u59CB\u5173\u5361\u9700\u8981 " + GameData.getStaminaPerLevel() + " \u70B9\u4F53\u529B\n"
                            + "\u5F53\u524D\u4F53\u529B\uFF1A" + gameData.getStamina() + "/" + gameData.getMaxStamina() + "\n\n"
                            + "\u4F53\u529B\u6BCF\u5206\u949F\u81EA\u52A8\u6062\u590D 1 \u70B9\n"
                            + "\u4E0B\u6B21\u6062\u590D\u8FD8\u9700 " + sec + " \u79D2")
                    .setPositiveButton("\u597D\u7684", null)
                    .show();
            return;
        }

        // 体力在闯关成功后才消耗，此处仅检查不扣除
        SaveManager.getInstance().saveGameData(gameData);
        updateStaminaBadge();

        Intent intent = new Intent(LevelSelectActivity.this, LinkGameActivity.class);
        intent.putExtra("level", actualLevel);
        startActivity(intent);
    }

    // ── LevelAdapter ─────────────────────────────────────────────────────────

    private class LevelAdapter extends BaseAdapter {
        private final boolean isHard;

        LevelAdapter(boolean isHard) { this.isHard = isHard; }

        @Override public int getCount() { return isHard ? TOTAL_HARD : TOTAL_NORMAL; }
        @Override public Object getItem(int position) { return position + 1; }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            int actualLevel  = isHard ? (100 + position + 1) : (position + 1);
            int displayLevel = isHard ? (position + 1) : actualLevel;

            boolean unlocked;
            if (isHard) {
                int hardPos = position + 1;
                int highestHardDisplay = gameData.getHighestHardLevel() - 100;
                unlocked = gameData.isHardModeUnlocked() && hardPos <= highestHardDisplay;
                if (hardPos == 1 && gameData.isHardModeUnlocked()) unlocked = true;
            } else {
                unlocked = displayLevel <= gameData.getHighestLevel();
            }

            if (convertView == null) {
                convertView = LayoutInflater.from(LevelSelectActivity.this)
                        .inflate(R.layout.item_level, parent, false);
            }

            TextView  tvLevel   = convertView.findViewById(R.id.tvLevel);
            ImageView ivLock    = convertView.findViewById(R.id.ivLock);
            TextView  tvStar1   = convertView.findViewById(R.id.tvStar1);
            TextView  tvStar2   = convertView.findViewById(R.id.tvStar2);
            TextView  tvStar3   = convertView.findViewById(R.id.tvStar3);
            View      vDim      = convertView.findViewById(R.id.vStaminaDim);
            LinearLayout llStars = convertView.findViewById(R.id.llStars);

            tvLevel.setText(String.valueOf(displayLevel));

            if (unlocked) {
                convertView.setBackgroundResource(isHard ? R.drawable.bg_level_hard : R.drawable.bg_level);
                ivLock.setVisibility(View.GONE);
                llStars.setVisibility(View.VISIBLE);
                tvLevel.setAlpha(1f);
                tvLevel.setTextColor(getResources().getColor(R.color.bg_soft));

                // Show stars from GameData
                int stars = gameData.getLevelStars(actualLevel);
                int GOLD  = 0xFFFFD700;
                int GRAY  = 0xFFAAAAAA;
                tvStar1.setTextColor(stars >= 1 ? GOLD : GRAY);
                tvStar2.setTextColor(stars >= 2 ? GOLD : GRAY);
                tvStar3.setTextColor(stars >= 3 ? GOLD : GRAY);

                // Dim if stamina insufficient
                boolean hasStamina = gameData.getStamina() >= GameData.getStaminaPerLevel();
                vDim.setVisibility(hasStamina ? View.GONE : View.VISIBLE);

                final int lvl = actualLevel;
                convertView.setOnClickListener(v -> tryStartLevel(lvl));
            } else {
                convertView.setBackgroundResource(R.drawable.bg_level_locked);
                ivLock.setVisibility(View.VISIBLE);
                llStars.setVisibility(View.GONE);
                vDim.setVisibility(View.GONE);
                tvLevel.setAlpha(0.4f);
                tvLevel.setTextColor(getResources().getColor(R.color.purple_500));
                convertView.setOnClickListener(v -> Toast.makeText(LevelSelectActivity.this,
                        isHard ? "\u8BF7\u5148\u901A\u8FC7\u524D\u4E00\u56F0\u96BE\u5173\u5361" : "\u8BF7\u5148\u901A\u8FC7\u524D\u4E00\u5173",
                        Toast.LENGTH_SHORT).show());
            }

            return convertView;
        }
    }
}
