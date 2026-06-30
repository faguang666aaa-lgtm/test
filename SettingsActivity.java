package com.lovecat.game;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.lovecat.game.auth.AuthManager;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.util.SoundManager;

public class SettingsActivity extends AppCompatActivity {

    private SeekBar sbBrightness;
    private Switch switchSound, switchMusic;
    private ImageView ivSettingsAvatar;
    private GameData gameData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        gameData = SaveManager.getInstance().loadGameData();

        sbBrightness = findViewById(R.id.sbBrightness);
        switchSound = findViewById(R.id.switchSound);
        switchMusic = findViewById(R.id.switchMusic);
        ivSettingsAvatar = findViewById(R.id.ivSettingsAvatar);
        Button btnLogout = findViewById(R.id.btnLogout);
        Button btnReset = findViewById(R.id.btnReset);
        Button btnBack = findViewById(R.id.btnBack);

        sbBrightness.setProgress((int)(gameData.getBrightness() * 100));
        switchSound.setChecked(gameData.isSoundEnabled());
        switchMusic.setChecked(gameData.isMusicEnabled());
        ivSettingsAvatar.setImageResource(gameData.getAvatarResId());

        // 头像点击 → 弹出选择器
        ivSettingsAvatar.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            showAvatarPicker();
        });

        sbBrightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float brightness = progress / 100f;
                gameData.setBrightness(brightness);
                setScreenBrightness(brightness);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                SaveManager.getInstance().saveGameData(gameData);
            }
        });

        switchSound.setOnCheckedChangeListener((buttonView, isChecked) -> {
            gameData.setSoundEnabled(isChecked);
            SoundManager.getInstance().setSoundEnabled(isChecked);
            SaveManager.getInstance().saveGameData(gameData);
        });

        switchMusic.setOnCheckedChangeListener((buttonView, isChecked) -> {
            gameData.setMusicEnabled(isChecked);
            SoundManager.getInstance().syncBgmState(gameData);
            SaveManager.getInstance().saveGameData(gameData);
        });

        btnLogout.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            String cur = AuthManager.getInstance(this).getCurrentUser();
            String msg = cur != null
                    ? "当前账号：" + cur + "\n退出后可登录其他账号"
                    : "确定要退出当前账号吗？";
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("切换账号 / 退出登录")
                    .setMessage(msg)
                    .setPositiveButton("退出并切换", (dialog, which) -> {
                        // Logout first, then go to login with force_switch flag
                        // so LoginActivity does NOT auto-forward back to MainActivity
                        AuthManager.getInstance(this).logout();
                        Intent intent = new Intent(this, RegisterActivity.class);
                        intent.putExtra("force_switch", true);
                        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        finish();
                    })
                    .setNegativeButton("取消", null)
                    .show();
        });

        btnReset.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("重置游戏")
                    .setMessage("确定要删除所有存档数据吗?此操作不可恢复!")
                    .setPositiveButton("确定", (d, w) -> {
                        SaveManager.getInstance().clearSave();
                        Toast.makeText(this, "已重置，请重新启动游戏", Toast.LENGTH_LONG).show();
                        finishAffinity();
                    })
                    .setNegativeButton("取消", null)
                    .show();
        });

        btnBack.setOnClickListener(v -> finish());
    }

    private void setScreenBrightness(float brightness) {
        android.view.WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = brightness;
        getWindow().setAttributes(lp);
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }

    /**
     * 头像选择器 — 与 MainActivity 相同逻辑
     */
    private void showAvatarPicker() {
        android.widget.GridLayout grid = new android.widget.GridLayout(this);
        grid.setColumnCount(4);
        grid.setRowCount(2);
        grid.setPadding(dpToPx(12), dpToPx(8), dpToPx(12), dpToPx(8));

        int currentIdx = gameData.getAvatarIndex();
        final AlertDialog[] dialogRef = new AlertDialog[1];
        String[] avatarLabels = {"猫咪", "肉垫", "小鱼", "星星", "爱心", "皇冠", "月亮", "花朵"};

        for (int i = 0; i < 8; i++) {
            final int idx = i;

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(android.view.Gravity.CENTER);
            android.widget.GridLayout.LayoutParams itemParams = new android.widget.GridLayout.LayoutParams();
            itemParams.width = dpToPx(80);
            itemParams.height = dpToPx(96);
            itemParams.setMargins(dpToPx(4), dpToPx(6), dpToPx(4), dpToPx(6));
            item.setLayoutParams(itemParams);
            item.setPadding(dpToPx(2), dpToPx(2), dpToPx(2), dpToPx(2));

            ImageView iv = new ImageView(this);
            LinearLayout.LayoutParams ivParams = new LinearLayout.LayoutParams(dpToPx(64), dpToPx(64));
            iv.setLayoutParams(ivParams);
            iv.setImageResource(GameData.AVATAR_RES_IDS[i]);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setPadding(dpToPx(3), dpToPx(3), dpToPx(3), dpToPx(3));

            if (i == currentIdx) {
                android.graphics.drawable.GradientDrawable border = new android.graphics.drawable.GradientDrawable();
                border.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                border.setStroke(dpToPx(3), 0xFF7EC8E3);
                border.setColor(0xFFFFFFFF);
                iv.setBackground(border);
            }

            TextView label = new TextView(this);
            label.setText(avatarLabels[i]);
            label.setTextSize(10);
            label.setTextColor(0xFF666666);
            label.setGravity(android.view.Gravity.CENTER);

            item.addView(iv);
            item.addView(label);

            item.setOnClickListener(v -> {
                gameData.setAvatarIndex(idx);
                ivSettingsAvatar.setImageResource(gameData.getAvatarResId());
                SaveManager.getInstance().saveGameData(gameData);
                if (dialogRef[0] != null) dialogRef[0].dismiss();
                Toast.makeText(SettingsActivity.this, "头像已更换~", Toast.LENGTH_SHORT).show();
            });

            grid.addView(item);
        }

        dialogRef[0] = new AlertDialog.Builder(this)
                .setTitle("选择你的头像")
                .setView(grid)
                .setNegativeButton("取消", null)
                .show();
    }
}
