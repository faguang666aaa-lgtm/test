package com.lovecat.game;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.lovecat.game.data.Cat;
import com.lovecat.game.data.Furniture;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.game.LinkGameView;
import com.lovecat.game.util.SoundManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class LinkGameActivity extends AppCompatActivity implements LinkGameView.GameCallback {

    private LinkGameView gameView;
    private TextView tvLevel, tvScore, tvTime;
    private Button btnPause, btnHint, btnShuffle;
    private int level;
    private int hintsUsed = 0;
    private int shufflesUsed = 0;
    private GameData gameData;
    private Handler handler = new Handler(Looper.getMainLooper());
    private Runnable uiTimerRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_link_game);

        level = getIntent().getIntExtra("level", 1);
        gameData = SaveManager.getInstance().loadGameData();

        gameView = findViewById(R.id.gameView);
        tvLevel = findViewById(R.id.tvLevel);
        tvScore = findViewById(R.id.tvScore);
        tvTime = findViewById(R.id.tvTime);
        btnPause = findViewById(R.id.btnPause);
        btnHint = findViewById(R.id.btnHint);
        btnShuffle = findViewById(R.id.btnShuffle);

        tvLevel.setText("第 " + level + " 关" + (level > 100 ? "(困难)" : ""));
        gameView.setCallback(this);
        gameView.startLevel(level);

        btnPause.setOnClickListener(v -> showPauseDialog());

        btnHint.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            if (hintsUsed < 3) {
                boolean used = gameView.useHint();
                if (used) {
                    hintsUsed++;
                    btnHint.setText("提示(" + (3 - hintsUsed) + ")");
                }
            } else {
                Toast.makeText(this, "本关提示次数已用完", Toast.LENGTH_SHORT).show();
                gameView.checkStuck();
            }
        });

        btnShuffle.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            if (shufflesUsed < 2) {
                boolean ok = gameView.shuffleBoard();
                shufflesUsed++;
                btnShuffle.setText("重排(" + (2 - shufflesUsed) + ")");
                if (!ok) {
                    Toast.makeText(this, "重排后仍无解，自动清除剩余方块!", Toast.LENGTH_SHORT).show();
                    gameView.forceComplete();
                }
            } else {
                Toast.makeText(this, "本关重排次数已用完", Toast.LENGTH_SHORT).show();
                gameView.checkStuck();
            }
        });

        updateUI();
        startUITimer();
    }

    private void startUITimer() {
        if (uiTimerRunnable != null) handler.removeCallbacks(uiTimerRunnable);
        uiTimerRunnable = new Runnable() {
            @Override
            public void run() {
                tvTime.setText("时间: " + gameView.getTimeLeft() + "s");
                tvScore.setText("分数: " + gameView.getScore());
                if (gameView.isGameActive()) {
                    handler.postDelayed(this, 500);
                }
            }
        };
        handler.postDelayed(uiTimerRunnable, 500);
    }

    private void updateUI() {
        tvTime.setText("时间: " + gameView.getTimeLeft() + "s");
        tvScore.setText("分数: " + gameView.getScore());
        btnHint.setText("提示(3)");
        btnShuffle.setText("重排(2)");
    }

    @Override
    public void onMatch(int score) {
        SoundManager.getInstance().playMatch();
    }

    private static final String[] CAT_TYPE_NAMES = {
        "黑猫", "橘猫", "白猫", "灰猫", "棕猫",
        "熊猫猫", "浣熊猫", "金渐层", "银渐层", "牛奶猫",
        "三花猫", "暹罗猫", "玳瑁", "蓝猫", "橘子猫",
        "银色古典斑猫", "棕色虎斑猫", "橘色鱼骨斑猫", "奶油猫", "紫晶猫",
        "熊大", "熊二", "喜羊羊"
    };

    @Override
    public void onGameComplete(int totalScore) {
        SoundManager.getInstance().playWin();

        // 闯关成功才消耗体力（失败不扣）
        gameData.useStamina();

        boolean isHard = level > 100;
        int displayLevel = isHard ? (level - 100) : level;
        int coinsEarned = totalScore / 10 + displayLevel * 5;
        if (isHard) coinsEarned = (int)(coinsEarned * 1.5); // Hard mode gives 1.5x coins
        int bonusFurniture = (displayLevel % 3 == 0) ? 1 : 0;
        int unlockedType = -1;

        gameData.addCoins(coinsEarned);
        gameData.addTotalScore(totalScore);

        if (bonusFurniture > 0) {
            unlockRandomFurniture();
        }

        // 通关奖励成长值：每关+5，家具关卡额外+10（合计+15）
        if (!gameData.getCats().isEmpty()) {
            Cat cat = gameData.getCats().get(0);
            int growthBonus = 5;
            if (bonusFurniture > 0) {
                growthBonus += 10;
            }
            cat.addGrowth(growthBonus);
        }

        // Random cat unlock: every 5 levels (5,10,15,...,50), normal mode
        // Exclude special cats (20=熊大, 21=熊二, 22=喜羊羊) — they unlock at fixed levels
        int obtainedType = -1;
        if (!isHard && displayLevel % 5 == 0 && displayLevel <= 50) {
            Random random = new Random();
            List<Integer> eligibleTypes = new ArrayList<>();
            for (int t = 0; t < 20; t++) { // only 0-19, exclude special cats
                if (!gameData.isCatTypeUnlocked(t)) {
                    eligibleTypes.add(t);
                }
            }
            if (!eligibleTypes.isEmpty()) {
                int chosenType = eligibleTypes.get(random.nextInt(eligibleTypes.size()));
                obtainedType = chosenType;
                gameData.getUnlockedCatTypes()[chosenType] = true;
            }
        }

        if (!isHard && level >= gameData.getCurrentLevel()) {
            int oldLevel = gameData.getCurrentLevel();
            gameData.unlockNextLevel();
            // Every 5 levels unlocks a new cat type for adoption (exclude special cats 20-22)
            if (oldLevel % 5 == 0) {
                int newType = (oldLevel / 5) + 2;
                if (newType >= 3 && newType < 20) {
                    unlockedType = newType;
                }
            }
        }

        // Hard mode: track highest hard level
        if (isHard) {
            gameData.unlockNextHardLevel(level);
        }

        // 根据剩余时间比例计算星星
        float timeRatio = (float) gameView.getTimeLeft() / gameView.getMaxTime();
        int stars;
        if (timeRatio >= 0.75f) {
            stars = 3;  // 剩3/4以上
        } else if (timeRatio >= 0.5f) {
            stars = 2;  // 剩1/2以上
        } else if (timeRatio >= 0.25f) {
            stars = 1;  // 剩1/4以上
        } else {
            stars = 0;
        }
        gameData.setLevelStars(level, stars);

        SaveManager.getInstance().saveGameData(gameData);

        StringBuilder msg = new StringBuilder();
        msg.append("得分: ").append(totalScore).append("\n金币: +").append(coinsEarned);
        // 显示星星评级
        String[] starStrings = {"☆☆☆", "★☆☆", "★★☆", "★★★"};
        msg.append("\n评级: ").append(starStrings[stars]);
        if (bonusFurniture > 0) msg.append("\n获得新家具!");
        if (obtainedType >= 0) {
            msg.append("\n\n解锁新猫咪: ");
            msg.append(CAT_TYPE_NAMES[obtainedType]);
            msg.append("!\n去「图鉴」领养它吧~");
        }
        if (unlockedType >= 0) {
            msg.append("\n\n解锁新猫咪: ");
            msg.append(CAT_TYPE_NAMES[unlockedType]);
            msg.append("!\n去「图鉴」领养它吧~");
        }

        // Level 50: unlock Briar Bear 2
        if (level == 50) {
            if (!gameData.isCatTypeUnlocked(21)) {
                gameData.unlockCatType(21);
                msg.append("\n\n\uD83D\uDC3B 解锁隐藏宠物: 熊二!\n去「图鉴」领养它吧~");
            }
            SaveManager.getInstance().saveGameData(gameData);
        }

        // Level 100 (last normal level): unlock hard mode + Briar Bear popup
        if (level == 100) {
            gameData.setHardModeUnlocked(true);
            // Unlock Briar Bear (type 20)
            if (!gameData.isCatTypeUnlocked(20)) {
                gameData.unlockCatType(20);
                msg.append("\n\n\uD83D\uDC3B 解锁隐藏宠物: 熊大!\n去「图鉴」领养它吧~");
            }
            SaveManager.getInstance().saveGameData(gameData);
            new AlertDialog.Builder(this)
                    .setTitle("\uD83C\uDFC6 通关全部普通关卡!")
                    .setMessage(msg.toString() + "\n\n\uD83D\uDD25 恭喜解锁【困难关卡】!\n困难模式共20关，难度更高，奖励更丰厚!")
                    .setPositiveButton("挑战困难关卡", (d, w) -> {
                        level = 101;
                        startNewLevel();
                    })
                    .setNegativeButton("返回", (d, w) -> finish())
                    .setCancelable(false)
                    .show();
            return;
        }

        // Level 120 (last hard level): final congratulations + unlock 喜羊羊
        if (level == 120) {
            if (!gameData.isCatTypeUnlocked(22)) {
                gameData.unlockCatType(22);
                msg.append("\n\n\uD83D\uDC11 解锁隐藏宠物: 喜羊羊!\n去「图鉴」领养它吧~");
            }
            SaveManager.getInstance().saveGameData(gameData);
            new AlertDialog.Builder(this)
                    .setTitle("\uD83C\uDF1F 全部通关!")
                    .setMessage(msg.toString() + "\n\n恭喜你通关了全部120关!\n你是真正的连连看大师!")
                    .setPositiveButton("返回", (d, w) -> finish())
                    .setCancelable(false)
                    .show();
            return;
        }

        // Normal flow: next level
        int nextLevel = level + 1;

        new AlertDialog.Builder(this)
                .setTitle("\u2705 关卡完成!")
                .setMessage(msg.toString())
                .setPositiveButton("下一关", (d, w) -> {
                    level = nextLevel;
                    startNewLevel();
                })
                .setNegativeButton("返回", (d, w) -> finish())
                .setCancelable(false)
                .show();
    }

    private void startNewLevel() {
        hintsUsed = 0;
        shufflesUsed = 0;
        int displayLevel = level > 100 ? (level - 100) : level;
        tvLevel.setText("第 " + displayLevel + " 关" + (level > 100 ? "(困难)" : ""));
        gameView.startLevel(level);
        updateUI();
        startUITimer();
    }

    @Override
    public void onTimeUp() {
        SoundManager.getInstance().playLose();
        new AlertDialog.Builder(this)
                .setTitle("\u23F0 时间到!")
                .setMessage("本关失败，要再试一次吗?")
                .setPositiveButton("重试", (d, w) -> {
                    hintsUsed = 0;
                    shufflesUsed = 0;
                    gameView.startLevel(level);
                    updateUI();
                    startUITimer();
                })
                .setNegativeButton("返回", (d, w) -> finish())
                .setCancelable(false)
                .show();
    }

    @Override
    public void onNoMatch() {
        if (shufflesUsed >= 2) {
            // No shuffles left but board stuck -> emergency force-complete
            Toast.makeText(this, "没有可消除的方块，自动清除剩余方块!", Toast.LENGTH_SHORT).show();
            gameView.forceComplete();
        } else {
            Toast.makeText(this, "没有可消除的方块，自动重排!", Toast.LENGTH_SHORT).show();
            boolean ok = gameView.shuffleBoard();
            shufflesUsed++;
            btnShuffle.setText("重排(" + (2 - shufflesUsed) + ")");
            if (!ok) {
                Toast.makeText(this, "重排后仍无解，自动清除剩余方块!", Toast.LENGTH_SHORT).show();
                gameView.forceComplete();
            }
        }
    }

    private void unlockRandomFurniture() {
        for (Furniture f : gameData.getFurnitures()) {
            if (!f.isOwned()) {
                f.setOwned(true);
                f.setPlaced(true);
                break;
            }
        }
    }

    private void showPauseDialog() {
        gameView.pauseGame();
        new AlertDialog.Builder(this)
                .setTitle("\u23F8 暂停")
                .setPositiveButton("继续", (d, w) -> gameView.resumeGame())
                .setNegativeButton("重开", (d, w) -> {
                    hintsUsed = 0;
                    shufflesUsed = 0;
                    gameView.startLevel(level);
                    updateUI();
                    startUITimer();
                })
                .setNeutralButton("退出", (d, w) -> finish())
                .setOnCancelListener(d -> gameView.resumeGame())
                .show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        SoundManager.getInstance().pauseBgm();
        gameView.pauseGame();
    }

    @Override
    protected void onResume() {
        super.onResume();
        SoundManager.getInstance().syncBgmState(SaveManager.getInstance().loadGameData());
        SoundManager.getInstance().resumeBgm();
        gameView.resumeGame();
        startUITimer(); // Restart UI timer to fix freeze after screen switch
    }
}
