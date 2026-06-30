package com.lovecat.game;

import android.app.AlertDialog;
import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;
import androidx.appcompat.app.AppCompatActivity;
import com.lovecat.game.auth.AuthManager;
import com.lovecat.game.data.Cat;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.network.TokenManager;
import com.lovecat.game.util.SoundManager;

public class MainActivity extends AppCompatActivity {

    private GameData gameData;
    private TextView tvCoins, tvStamina, tvStaminaTimer;
    private ImageView ivCatLeft, ivCatCenter, ivCatRight, ivUserAvatar;
    private Handler handler = new Handler(Looper.getMainLooper());
    private Runnable staminaTimerRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // ── Login guard: only run on first create ─────────────────────────────
        AuthManager authManager = AuthManager.getInstance(this);
        boolean isLocalLoggedIn = authManager.isLoggedIn();
        boolean isPhoneLoggedIn = TokenManager.getInstance().isLoggedIn();

        if (!isLocalLoggedIn && !isPhoneLoggedIn) {
            goToLogin();
            return;
        }

        // Sync SaveManager with the authenticated user
        if (isLocalLoggedIn) {
            String currentUser = authManager.getCurrentUser();
            if (currentUser != null) {
                SaveManager.getInstance().setCurrentUser(currentUser);
            }
        } else if (isPhoneLoggedIn) {
            String email = TokenManager.getInstance().getEmail();
            if (email != null) {
                SaveManager.getInstance().setCurrentUser("email_" + email);
            }
        }
        // ─────────────────────────────────────────────────────────────────────

        setContentView(R.layout.activity_main);

        gameData = SaveManager.getInstance().loadGameData();
        SoundManager.getInstance().init(this);
        SoundManager.getInstance().syncBgmState(gameData);
        SoundManager.getInstance().startBgm();

        // 如果已通过邮箱登录，自动检查云端存档更新
        if (isPhoneLoggedIn) {
            SaveManager.getInstance().autoSync(() -> {
                // 防御性检查：Activity 可能已经销毁或跳走
                if (isFinishing() || isDestroyed()) return;
                // 云同步完成后刷新本地数据
                gameData = SaveManager.getInstance().loadGameData();
                runOnUiThread(this::updateUI);
            });
        }

        tvCoins = findViewById(R.id.tvCoins);
        tvStamina = findViewById(R.id.tvStamina);
        tvStaminaTimer = findViewById(R.id.tvStaminaTimer);
        ivCatLeft = findViewById(R.id.ivCatLeft);
        ivCatCenter = findViewById(R.id.ivCatCenter);
        ivCatRight = findViewById(R.id.ivCatRight);
        ivUserAvatar = findViewById(R.id.ivUserAvatar);
        Button btnPlay = findViewById(R.id.btnPlay);
        Button btnHome = findViewById(R.id.btnHome);
        Button btnShop = findViewById(R.id.btnShop);
        Button btnCats = findViewById(R.id.btnCats);
        Button btnSettings = findViewById(R.id.btnSettings);
        Button btnEncyclopedia = findViewById(R.id.btnEncyclopedia);
        Button btnMiniGame    = findViewById(R.id.btnMiniGame);
        Button btnCheckIn     = findViewById(R.id.btnCheckIn);
        Button btnVip         = findViewById(R.id.btnVip);
        Button btnVideo       = findViewById(R.id.btnVideo);
        Button btnAchievement = findViewById(R.id.btnAchievement);

        if (gameData.getCats().isEmpty()) {
            startActivity(new Intent(this, AdoptCatActivity.class));
            finish();
            return;
        }

        updateUI();

        btnPlay.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startActivity(new Intent(this, LevelSelectActivity.class));
        });

        btnHome.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startActivity(new Intent(this, CatHomeActivity.class));
        });

        btnShop.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startActivity(new Intent(this, ShopActivity.class));
        });

        btnCats.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startActivity(new Intent(this, CatListActivity.class));
        });

        btnEncyclopedia.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startActivity(new Intent(this, CatEncyclopediaActivity.class));
        });

        btnSettings.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startActivity(new Intent(this, SettingsActivity.class));
        });

        btnMiniGame.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startActivity(new Intent(this, MiniGameSelectActivity.class));
        });

        btnCheckIn.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startActivity(new Intent(this, CheckInActivity.class));
        });

        btnVip.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startActivity(new Intent(this, VipActivity.class));
        });

        btnVideo.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            playPromoVideo();
        });

        btnAchievement.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startActivity(new Intent(this, AchievementActivity.class));
        });

        // 头像点击 → 弹出选择器
        ivUserAvatar.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            showAvatarPicker();
        });

        startCatAnimation();
        startStaminaTimer();
        updateCheckInBadge(btnCheckIn);
        updateVipBadge(btnVip);
    }

    private void updateUI() {
        if (gameData == null) return;
        tvCoins.setText(String.valueOf(gameData.getCoins()));
        if (gameData.getCats() != null && !gameData.getCats().isEmpty()) {
            Cat cat = gameData.getCats().get(0);
            ivCatCenter.setImageResource(getCatAnimResource(cat));
        }
        // 加载用户头像
        ivUserAvatar.setImageResource(gameData.getAvatarResId());
        updateStaminaUI();
        // Refresh check-in badge if button is present
        Button btnCheckIn = findViewById(R.id.btnCheckIn);
        if (btnCheckIn != null) updateCheckInBadge(btnCheckIn);
        Button btnVip = findViewById(R.id.btnVip);
        if (btnVip != null) updateVipBadge(btnVip);
    }

    /** Shows VIP level badge on the VIP button */
    private void updateVipBadge(Button btn) {
        if (btn == null || gameData == null) return;
        if (gameData.isVip()) {
            int level = Math.max(1, gameData.getVipLevel()); // 防止 vipLevel=0 时数组越界
            String badge = new String[]{"\uD83E\uDD49","\uD83E\uDD48","\uD83E\uDD47","\uD83D\uDC8E"}[Math.min(level - 1, 3)];
            btn.setText(badge + " VIP" + level + " \u5DF2\u5F00\u901A  \u2728");
        } else {
            btn.setText("\uD83D\uDC51 VIP\u5145\u5024\u901A\u9053  \u2728\u795E\u79D8\u5927\u5956");
        }
    }

    /** Shows "📅 每日签到 ●" with a red dot when not yet claimed today */
    private void updateCheckInBadge(Button btn) {
        if (btn == null || gameData == null) return;
        if (!gameData.hasCheckedInToday()) {
            btn.setText("\uD83D\uDCC5 签到 \u2022");  // 📅 签到 •
            btn.setAlpha(1.0f);
        } else {
            btn.setText("\uD83D\uDCC5 已签到");
            btn.setAlpha(0.75f);
        }
    }

    private void updateStaminaUI() {
        if (gameData == null || tvStamina == null) return;
        int st = gameData.getStamina();
        int max = gameData.getMaxStamina();
        tvStamina.setText(st + "/" + max);
        if (st >= max) {
            tvStaminaTimer.setText("已满");
        } else {
            long ms = gameData.msUntilNextRegen();
            long sec = ms / 1000;
            tvStaminaTimer.setText("+" + 1 + " 还需 " + sec + "s");
        }
    }

    private int getCatAnimResource(Cat cat) {
        switch (cat.getType()) {
            case 0:  return cat.isMale() ? R.drawable.cat_black_m        : R.drawable.cat_black_f;
            case 1:  return cat.isMale() ? R.drawable.cat_orange_m       : R.drawable.cat_orange_f;
            case 2:  return cat.isMale() ? R.drawable.cat_white_m        : R.drawable.cat_white_f;
            case 3:  return cat.isMale() ? R.drawable.cat_gray_m         : R.drawable.cat_gray_f;
            case 4:  return cat.isMale() ? R.drawable.cat_brown_m        : R.drawable.cat_brown_f;
            case 5:  return cat.isMale() ? R.drawable.cat_panda_m        : R.drawable.cat_panda_f;
            case 6:  return cat.isMale() ? R.drawable.cat_raccoon_m      : R.drawable.cat_raccoon_f;
            case 7:  return cat.isMale() ? R.drawable.cat_golden_m       : R.drawable.cat_golden_f;
            case 8:  return cat.isMale() ? R.drawable.cat_silver_m       : R.drawable.cat_silver_f;
            case 9:  return cat.isMale() ? R.drawable.cat_milk_m         : R.drawable.cat_milk_f;
            case 10: return cat.isMale() ? R.drawable.cat_calico_m       : R.drawable.cat_calico_f;
            case 11: return cat.isMale() ? R.drawable.cat_siamese_m      : R.drawable.cat_siamese_f;
            case 12: return cat.isMale() ? R.drawable.cat_tortie_m       : R.drawable.cat_tortie_f;
            case 13: return cat.isMale() ? R.drawable.cat_blue_m         : R.drawable.cat_blue_f;
            case 14: return cat.isMale() ? R.drawable.cat_orangetabby_m  : R.drawable.cat_orangetabby_f;
            case 15: return cat.isMale() ? R.drawable.cat_silvertabby_m  : R.drawable.cat_silvertabby_f;
            case 16: return cat.isMale() ? R.drawable.cat_browntabby_m   : R.drawable.cat_browntabby_f;
            case 17: return cat.isMale() ? R.drawable.cat_mackerel_m     : R.drawable.cat_mackerel_f;
            case 18: return cat.isMale() ? R.drawable.cat_cream_m        : R.drawable.cat_cream_f;
            case 19: return cat.isMale() ? R.drawable.cat_lilac_m        : R.drawable.cat_lilac_f;
            default: return R.drawable.cat_black_m;
        }
    }

    private void startCatAnimation() {
        if (ivCatLeft == null || ivCatCenter == null || ivCatRight == null) return;
        handler.postDelayed(new Runnable() {
            boolean toggle = false;
            @Override
            public void run() {
                float offset = toggle ? -8f : 0f;
                ivCatLeft.setTranslationY(offset);
                ivCatCenter.setTranslationY(toggle ? -12f : 0f);
                ivCatRight.setTranslationY(offset);
                toggle = !toggle;
                handler.postDelayed(this, 900);
            }
        }, 900);
    }

    /** Refresh the stamina timer label every second so countdown is live */
    private void startStaminaTimer() {
        if (staminaTimerRunnable != null) handler.removeCallbacks(staminaTimerRunnable);
        staminaTimerRunnable = new Runnable() {
            @Override
            public void run() {
                if (gameData == null) return;
                // Re-tick regen in case a minute passed while on this screen
                gameData.tickStaminaRegen();
                updateStaminaUI();
                handler.postDelayed(this, 1000);
            }
        };
        handler.postDelayed(staminaTimerRunnable, 1000);
    }

    /** Called from Settings or anywhere that wants to switch / logout. */
    public void switchAccount() {
        AuthManager authManager = AuthManager.getInstance(this);
        String current = authManager.getCurrentUser();
        if (current == null) {
            // 可能是邮箱登录的用户
            String email = TokenManager.getInstance().getEmail();
            if (email != null) current = "email_" + email;
        }
        String msg = current != null
                ? "当前账号：" + current + "\n退出登录后可切换其他账号"
                : "确定要退出登录吗？";

        new AlertDialog.Builder(this)
                .setTitle("切换账号")
                .setMessage(msg)
                .setPositiveButton("退出并切换", (d, w) -> {
                    AuthManager.getInstance(this).logout();
                    TokenManager.getInstance().clearTokens();
                    goToLogin();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void goToLogin() {
        // 清除邮箱登录的 Token
        TokenManager.getInstance().clearTokens();
        Intent intent = new Intent(this, RegisterActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // ⚠️ DO NOT call checkLoginState() here — it causes false redirects when
        // returning from sub-activities (mini-games, settings, etc.).
        // Login is enforced only in onCreate (and SplashActivity).
        if (gameData != null) {
            gameData = SaveManager.getInstance().loadGameData(); // includes tickStaminaRegen
            updateUI();
        }
        SoundManager.getInstance().resumeBgm();
        startStaminaTimer(); // restart live countdown
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (staminaTimerRunnable != null) handler.removeCallbacks(staminaTimerRunnable);
        SoundManager.getInstance().pauseBgm();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }

    /**
     * 播放 VIP 宣传视频（全屏弹窗）
     */
    private void playPromoVideo() {
        try {
            VideoView videoView = new VideoView(this);
            videoView.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(220)));

            String videoPath = "android.resource://" + getPackageName() + "/" + R.raw.vip_video;
            videoView.setVideoURI(Uri.parse(videoPath));
            videoView.setOnPreparedListener(mp -> {
                mp.setLooping(true);
                videoView.start();
            });
            videoView.setOnErrorListener((mp, what, extra) -> {
                Toast.makeText(this, "视频播放失败", Toast.LENGTH_SHORT).show();
                return true;
            });

            AlertDialog dialog = new AlertDialog.Builder(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
                    .setView(videoView)
                    .setCancelable(true)
                    .create();

            videoView.setOnClickListener(v -> {
                if (videoView.isPlaying()) {
                    videoView.pause();
                    Toast.makeText(this, "已暂停，再次点击继续", Toast.LENGTH_SHORT).show();
                } else {
                    videoView.start();
                }
            });
            videoView.setOnLongClickListener(v -> {
                dialog.dismiss();
                return true;
            });

            dialog.show();

            dialog.setOnDismissListener(d -> {
                videoView.stopPlayback();
            });
        } catch (Exception e) {
            Toast.makeText(this, "视频加载失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }

    /**
     * 弹出头像选择器 — Grid 4列展示8款预设头像
     * 点击即可更换，即时生效并自动保存
     */
    private void showAvatarPicker() {
        android.widget.GridLayout grid = new android.widget.GridLayout(this);
        grid.setColumnCount(4);
        grid.setRowCount(2);
        grid.setPadding(dpToPx(12), dpToPx(8), dpToPx(12), dpToPx(8));

        int currentIdx = gameData.getAvatarIndex();

        // 用数组持有 dialog 引用，方便在点击事件中关闭
        final AlertDialog[] dialogRef = new AlertDialog[1];

        // 头像标签
        String[] avatarLabels = {"猫咪", "肉垫", "小鱼", "星星", "爱心", "皇冠", "月亮", "花朵"};

        for (int i = 0; i < 8; i++) {
            final int idx = i;

            // 每个头像项的容器
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(android.view.Gravity.CENTER);
            android.widget.GridLayout.LayoutParams itemParams = new android.widget.GridLayout.LayoutParams();
            itemParams.width = dpToPx(80);
            itemParams.height = dpToPx(96);
            itemParams.setMargins(dpToPx(4), dpToPx(6), dpToPx(4), dpToPx(6));
            item.setLayoutParams(itemParams);
            item.setPadding(dpToPx(2), dpToPx(2), dpToPx(2), dpToPx(2));

            // 头像图片
            ImageView iv = new ImageView(this);
            LinearLayout.LayoutParams ivParams = new LinearLayout.LayoutParams(dpToPx(64), dpToPx(64));
            iv.setLayoutParams(ivParams);
            iv.setImageResource(GameData.AVATAR_RES_IDS[i]);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setPadding(dpToPx(3), dpToPx(3), dpToPx(3), dpToPx(3));

            // 当前选中的加蓝色边框
            if (i == currentIdx) {
                android.graphics.drawable.GradientDrawable border = new android.graphics.drawable.GradientDrawable();
                border.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                border.setStroke(dpToPx(3), 0xFF7EC8E3);
                border.setColor(0xFFFFFFFF);
                iv.setBackground(border);
            }

            // 标签
            TextView label = new TextView(this);
            label.setText(avatarLabels[i]);
            label.setTextSize(10);
            label.setTextColor(0xFF666666);
            label.setGravity(android.view.Gravity.CENTER);

            item.addView(iv);
            item.addView(label);

            item.setOnClickListener(v -> {
                gameData.setAvatarIndex(idx);
                ivUserAvatar.setImageResource(gameData.getAvatarResId());
                SaveManager.getInstance().saveGameData(gameData);
                if (dialogRef[0] != null) dialogRef[0].dismiss();
                Toast.makeText(MainActivity.this, "头像已更换~", Toast.LENGTH_SHORT).show();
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
