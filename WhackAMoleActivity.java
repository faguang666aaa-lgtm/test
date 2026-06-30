package com.lovecat.game;

import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.util.SoundManager;
import com.lovecat.game.util.TaskProgressReporter;
import java.util.Random;

public class WhackAMoleActivity extends AppCompatActivity {

    private static final int GRID = 3;
    private static final long REWARD_THRESHOLD = 5 * 60 * 1000L;
    private static final int HOLE_EMPTY  = 0;
    private static final int HOLE_MOLE   = 1;
    private static final int HOLE_HIT    = 2;
    private static final int HOLE_BOMB   = 3;   // 💣 bomb state
    private static final int HOLE_EXPLODE = 4;  // 💥 exploded state
    private static final int MAX_LIVES   = 3;

    // ── Speed curve: spawn interval shrinks as score grows ────────────────────
    // base interval 900ms → floors at 280ms; hide time 1400ms → floors at 600ms
    private static final int  SPAWN_BASE     = 900;
    private static final int  SPAWN_FLOOR    = 280;
    private static final int  HIDE_BASE      = 1400;
    private static final int  HIDE_FLOOR     = 600;
    private static final int  SCORE_PER_STEP = 50;   // every 50 pts, speed ticks up
    private static final int  SPEED_STEP     = 50;   // ms reduction per tick
    // ─────────────────────────────────────────────────────────────────────────

    // Bomb probability: starts at 10%, reaches up to 30% at high scores
    private static final float BOMB_PROB_BASE = 0.10f;
    private static final float BOMB_PROB_MAX  = 0.30f;

    private TextView[] holeViews = new TextView[GRID * GRID];
    private int[]      holes     = new int[GRID * GRID];
    private TextView tvScore, tvTimer, tvLives, tvBestScore, tvSpeed;
    private Button btnStart;

    private int  score      = 0;
    private int  lives      = MAX_LIVES;
    private boolean gameOver   = false;

    private Handler gameHandler  = new Handler(Looper.getMainLooper());
    private Handler timerHandler = new Handler(Looper.getMainLooper());
    private long startTime;
    private boolean rewardClaimed = false;
    private boolean isPlaying     = false;
    private boolean isPaused      = false;
    private long pausedDuration   = 0;
    private int  activeMoles      = 0;
    private Random rng = new Random();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_whack_a_mole);

        tvScore     = findViewById(R.id.tvScore);
        tvTimer     = findViewById(R.id.tvTimer);
        tvLives     = findViewById(R.id.tvLives);
        tvBestScore = findViewById(R.id.tvBestScore);
        tvSpeed     = findViewById(R.id.tvSpeed);
        btnStart    = findViewById(R.id.btnStart);
        Button btnBack  = findViewById(R.id.btnBack);
        Button btnPause = findViewById(R.id.btnPause);
        GridLayout grid = findViewById(R.id.gridMoles);

        int holeSize = (getResources().getDisplayMetrics().widthPixels - 80) / GRID;

        for (int i = 0; i < GRID * GRID; i++) {
            TextView tv = new TextView(this);
            tv.setWidth(holeSize);
            tv.setHeight(holeSize);
            tv.setGravity(Gravity.CENTER);
            tv.setTextSize(40);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.setMargins(6, 6, 6, 6);
            tv.setLayoutParams(lp);
            holes[i] = HOLE_EMPTY;
            updateHoleView(tv, HOLE_EMPTY);

            final int idx = i;
            tv.setOnClickListener(v -> {
                if (!isPlaying || isPaused || gameOver) return;

                if (holes[idx] == HOLE_MOLE) {
                    // ✅ Hit mole → +10 pts
                    holes[idx] = HOLE_HIT;
                    score += 10;
                    tvScore.setText(String.valueOf(score));
                    updateBestScoreIfNeeded();
                    updateSpeedLabel();
                    updateHoleView(holeViews[idx], HOLE_HIT);
                    SoundManager.getInstance().playMatch();
                    gameHandler.postDelayed(() -> {
                        holes[idx] = HOLE_EMPTY;
                        updateHoleView(holeViews[idx], HOLE_EMPTY);
                        activeMoles--;
                    }, 200);

                } else if (holes[idx] == HOLE_BOMB) {
                    // 💣 Tapped a bomb → lose 1 life + explode animation
                    holes[idx] = HOLE_EXPLODE;
                    activeMoles--;
                    updateHoleView(holeViews[idx], HOLE_EXPLODE);
                    SoundManager.getInstance().playClick();
                    gameHandler.postDelayed(() -> {
                        holes[idx] = HOLE_EMPTY;
                        updateHoleView(holeViews[idx], HOLE_EMPTY);
                    }, 400);
                    onBombHit();
                }
            });

            holeViews[i] = tv;
            grid.addView(tv);
        }

        btnBack.setOnClickListener(v -> finish());
        btnStart.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startGame();
        });
        btnPause.setOnClickListener(v -> showPauseDialog());

        startTime = System.currentTimeMillis();
        GameData initData = SaveManager.getInstance().loadGameData();
        tvBestScore.setText(String.valueOf(initData.getHighScoreWhackAMole()));
        updateLivesDisplay();
        updateSpeedLabel();
        startTimer();
    }

    // ─── Speed helpers ────────────────────────────────────────────────────────

    /** Current speed level (0-based); increases every SCORE_PER_STEP points */
    private int speedLevel() {
        return score / SCORE_PER_STEP;
    }

    /** Spawn interval in ms (decreases with score) */
    private long spawnInterval() {
        long v = SPAWN_BASE - (long) speedLevel() * SPEED_STEP;
        return Math.max(v, SPAWN_FLOOR);
    }

    /** Mole/bomb hide delay in ms (decreases with score) */
    private int hideDelay() {
        int v = HIDE_BASE - speedLevel() * SPEED_STEP;
        return Math.max(v, HIDE_FLOOR);
    }

    /** Bomb spawn probability (grows with score, caps at BOMB_PROB_MAX) */
    private float bombProbability() {
        float p = BOMB_PROB_BASE + speedLevel() * 0.02f;
        return Math.min(p, BOMB_PROB_MAX);
    }

    private void updateSpeedLabel() {
        if (tvSpeed == null) return;
        int lv = speedLevel() + 1;
        tvSpeed.setText("速度 x" + lv);
    }

    // ─── Game lifecycle ───────────────────────────────────────────────────────

    private void startGame() {
        if (isPlaying) return;
        isPlaying  = true;
        isPaused   = false;
        gameOver   = false;
        score      = 0;
        lives      = MAX_LIVES;
        activeMoles = 0;
        rewardClaimed  = false;
        pausedDuration = 0;
        startTime = System.currentTimeMillis();
        tvScore.setText("0");
        btnStart.setText("游戏中...");
        btnStart.setEnabled(false);
        updateLivesDisplay();
        updateSpeedLabel();

        for (int i = 0; i < GRID * GRID; i++) {
            holes[i] = HOLE_EMPTY;
            updateHoleView(holeViews[i], HOLE_EMPTY);
        }

        spawnMoleLoop();
    }

    // ─── Lives / damage ───────────────────────────────────────────────────────

    private void updateLivesDisplay() {
        if (tvLives == null) return;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < MAX_LIVES; i++) {
            sb.append(i < lives ? "❤️" : "🖤");
        }
        tvLives.setText(sb.toString());
    }

    private void updateBestScoreIfNeeded() {
        GameData gd = SaveManager.getInstance().loadGameData();
        boolean broke = gd.updateHighScoreWhackAMole(score);
        if (broke) {
            SaveManager.getInstance().saveGameData(gd);
            tvBestScore.setText(String.valueOf(score));
        }
    }

    /** Mole escaped without being hit → lose 1 life */
    private void onMoleEscaped() {
        if (!isPlaying || gameOver) return;
        lives--;
        updateLivesDisplay();
        if (lives <= 0) {
            triggerGameOver();
        } else {
            Toast.makeText(this, "漏掉了！还剩 " + lives + " 条命", Toast.LENGTH_SHORT).show();
        }
    }

    /** Player tapped a bomb → lose 1 life */
    private void onBombHit() {
        if (!isPlaying || gameOver) return;
        lives--;
        updateLivesDisplay();
        if (lives <= 0) {
            triggerGameOver();
        } else {
            Toast.makeText(this, "💣 踩雷！还剩 " + lives + " 条命", Toast.LENGTH_SHORT).show();
        }
    }

    /** Bomb exploded without being tapped → safe, just disappears (no penalty) */
    private void onBombExpired() {
        // Bombs that nobody taps just disappear quietly — no life penalty
    }

    private void triggerGameOver() {
        gameOver  = true;
        isPlaying = false;
        gameHandler.removeCallbacksAndMessages(null);
        timerHandler.removeCallbacksAndMessages(null);
        for (int i = 0; i < GRID * GRID; i++) {
            holes[i] = HOLE_EMPTY;
            updateHoleView(holeViews[i], HOLE_EMPTY);
        }
        showGameOverDialog();
    }

    private void showGameOverDialog() {
        // Coin reward: score/2 capped at 80
        int coinReward = Math.min(80, score / 2);
        GameData gd = SaveManager.getInstance().loadGameData();
        if (coinReward > 0) gd.addCoins(coinReward);
        gd.updateHighScoreWhackAMole(score);
        java.util.List<Integer> newAch = gd.checkAchievements();
        SaveManager.getInstance().saveGameData(gd);
        TaskProgressReporter.report("play_whack", 1);

        String achMsg = newAch.isEmpty() ? "" : "\n\uD83C\uDFC6 \u65B0\u6210\u5C31\u89E3\u9501\uFF01";
        String coinMsg = coinReward > 0 ? "\n\uD83E\uDE99 \u83B7\u5F97\u91D1\u5E01 +" + coinReward : "";

        new AlertDialog.Builder(this)
                .setTitle("\uD83D\uDC94 \u6E38\u620F\u7ED3\u675F")
                .setMessage("\u4E09\u6761\u547D\u5DF2\u8017\u5C3D\uFF01\n\u6700\u7EC8\u5F97\u5206\uFF1A" + score + coinMsg + achMsg)
                .setCancelable(false)
                .setPositiveButton("\u91CD\u65B0\u5F00\u59CB", (d, w) -> {
                    btnStart.setText("\u6E38\u620F\u5F00\u59CB");
                    btnStart.setEnabled(true);
                })
                .setNegativeButton("\u8FD4\u56DE", (d, w) -> finish())
                .show();
    }

    private void showPauseDialog() {
        if (!isPlaying || isPaused || gameOver) return;
        isPaused = true;
        gameHandler.removeCallbacksAndMessages(null);
        timerHandler.removeCallbacksAndMessages(null);
        long pauseStart = System.currentTimeMillis();

        new AlertDialog.Builder(this)
                .setTitle("游戏暂停")
                .setMessage("已暂停，随时可以继续或重新开始")
                .setCancelable(false)
                .setPositiveButton("继续", (d, w) -> {
                    isPaused = false;
                    pausedDuration += System.currentTimeMillis() - pauseStart;
                    spawnMoleLoop();
                    startTimer();
                })
                .setNegativeButton("游戏开始", (d, w) -> {
                    isPaused  = false;
                    isPlaying = false;
                    gameOver  = false;
                    btnStart.setText("游戏开始");
                    btnStart.setEnabled(true);
                    for (int i = 0; i < GRID * GRID; i++) {
                        holes[i] = HOLE_EMPTY;
                        updateHoleView(holeViews[i], HOLE_EMPTY);
                    }
                    activeMoles = 0;
                    score = 0;
                    tvScore.setText("0");
                    lives = MAX_LIVES;
                    updateLivesDisplay();
                    updateSpeedLabel();
                    pausedDuration = 0;
                    startTime = System.currentTimeMillis();
                    startTimer();
                })
                .show();
    }

    // ─── Spawn loop ───────────────────────────────────────────────────────────

    private void spawnMoleLoop() {
        if (!isPlaying || isPaused || gameOver) return;

        long delay = spawnInterval() + rng.nextInt(200) - 100; // slight jitter ±100ms
        delay = Math.max(delay, 150);

        gameHandler.postDelayed(() -> {
            if (!isPlaying || isPaused || gameOver) return;

            // Find empty holes
            int emptyCount = 0;
            for (int h : holes) if (h == HOLE_EMPTY) emptyCount++;

            if (emptyCount > 0 && activeMoles < 4) {
                int pos = rng.nextInt(emptyCount);
                int count = 0;
                for (int i = 0; i < GRID * GRID; i++) {
                    if (holes[i] == HOLE_EMPTY) {
                        if (count == pos) {
                            // Decide: bomb or mole?
                            boolean isBomb = rng.nextFloat() < bombProbability();
                            holes[i] = isBomb ? HOLE_BOMB : HOLE_MOLE;
                            activeMoles++;
                            updateHoleView(holeViews[i], holes[i]);

                            int hide = hideDelay() + rng.nextInt(300);
                            final int hi = i;
                            gameHandler.postDelayed(() -> {
                                if (holes[hi] == HOLE_MOLE) {
                                    // Mole escaped
                                    holes[hi] = HOLE_EMPTY;
                                    activeMoles--;
                                    updateHoleView(holeViews[hi], HOLE_EMPTY);
                                    runOnUiThread(this::onMoleEscaped);
                                } else if (holes[hi] == HOLE_BOMB) {
                                    // Bomb expired safely
                                    holes[hi] = HOLE_EMPTY;
                                    activeMoles--;
                                    updateHoleView(holeViews[hi], HOLE_EMPTY);
                                    onBombExpired();
                                }
                            }, hide);
                            break;
                        }
                        count++;
                    }
                }
            }

            spawnMoleLoop();
        }, delay);
    }

    // ─── Visual ───────────────────────────────────────────────────────────────

    private void updateHoleView(TextView tv, int state) {
        switch (state) {
            case HOLE_EMPTY:
                tv.setText("🕳️");
                tv.setBackgroundColor(0xFF8D6E63);
                break;
            case HOLE_MOLE:
                tv.setText("🐹");
                tv.setBackgroundColor(0xFFFFF176);
                break;
            case HOLE_HIT:
                tv.setText("✨");
                tv.setBackgroundColor(0xFFA5D6A7);
                break;
            case HOLE_BOMB:
                tv.setText("💣");
                tv.setBackgroundColor(0xFFFFCDD2);
                break;
            case HOLE_EXPLODE:
                tv.setText("💥");
                tv.setBackgroundColor(0xFFFF5252);
                break;
        }
    }

    // ─── Timer ────────────────────────────────────────────────────────────────

    private void startTimer() {
        timerHandler.removeCallbacksAndMessages(null);
        timerHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isPaused || gameOver) return;
                long elapsed = System.currentTimeMillis() - startTime - pausedDuration;
                int mins = (int) (elapsed / 60000);
                int secs = (int) ((elapsed % 60000) / 1000);
                tvTimer.setText(String.format("%02d:%02d", mins, secs));

                if (!rewardClaimed && elapsed >= REWARD_THRESHOLD) {
                    rewardClaimed = true;
                    GameData gd = SaveManager.getInstance().loadGameData();
                    gd.addCoins(100);
                    SaveManager.getInstance().saveGameData(gd);
                    Toast.makeText(WhackAMoleActivity.this, "获得100金币奖励!", Toast.LENGTH_LONG).show();
                }
                timerHandler.postDelayed(this, 1000);
            }
        }, 1000);
    }

    // ─── Activity lifecycle ───────────────────────────────────────────────────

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
        isPlaying = false;
        isPaused  = false;
        gameHandler.removeCallbacksAndMessages(null);
        if (!gameOver) {
            btnStart.setText("游戏开始");
            btnStart.setEnabled(true);
        }
        SoundManager.getInstance().pauseBgm();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        isPlaying = false;
        gameHandler.removeCallbacksAndMessages(null);
        timerHandler.removeCallbacksAndMessages(null);
    }
}
