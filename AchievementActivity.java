package com.lovecat.game;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.util.SoundManager;

public class AchievementActivity extends AppCompatActivity {

    private GameData gameData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_achievement);

        gameData = SaveManager.getInstance().loadGameData();

        // Auto-check achievements in case something happened since last check
        java.util.List<Integer> newOnes = gameData.checkAchievements();
        if (!newOnes.isEmpty()) {
            SaveManager.getInstance().saveGameData(gameData);
        }

        Button btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        TextView tvSummary = findViewById(R.id.tvAchievementSummary);
        int unlocked = gameData.getUnlockedAchievementCount();
        int total = GameData.ACH_NAMES.length;
        tvSummary.setText("已解锁 " + unlocked + " / " + total + " 个成就");

        GridView gv = findViewById(R.id.gvAchievements);
        gv.setAdapter(new AchAdapter());
        gv.setNumColumns(2);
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

    private class AchAdapter extends BaseAdapter {
        @Override public int getCount() { return GameData.ACH_NAMES.length; }
        @Override public Object getItem(int pos) { return pos; }
        @Override public long getItemId(int pos) { return pos; }

        @Override
        public View getView(int pos, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(AchievementActivity.this)
                        .inflate(R.layout.item_achievement, parent, false);
            }
            TextView tvIcon   = convertView.findViewById(R.id.tvAchIcon);
            TextView tvName   = convertView.findViewById(R.id.tvAchName);
            TextView tvDesc   = convertView.findViewById(R.id.tvAchDesc);
            TextView tvReward = convertView.findViewById(R.id.tvAchReward);

            boolean unlocked = gameData.isAchievementUnlocked(pos);
            tvIcon.setText(unlocked ? GameData.ACH_ICONS[pos] : "\uD83D\uDD12");
            tvName.setText(GameData.ACH_NAMES[pos]);
            tvDesc.setText(GameData.ACH_DESC[pos]);
            tvReward.setText("+\uD83E\uDE99" + GameData.ACH_REWARDS[pos]);

            if (unlocked) {
                convertView.setAlpha(1f);
                convertView.setBackgroundColor(0xFFFFF8E1);  // warm gold tint
                tvName.setTextColor(0xFF8B6914);
            } else {
                convertView.setAlpha(0.5f);
                convertView.setBackgroundColor(0xFFF5F5F5);
                tvName.setTextColor(0xFF888888);
            }

            return convertView;
        }
    }
}
