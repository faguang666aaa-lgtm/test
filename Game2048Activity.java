package com.lovecat.game;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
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

public class Game2048Activity extends AppCompatActivity {

    private static final int SIZE = 4;
    private static final long REWARD_THRESHOLD = 5 * 60 * 1000L;

    private int[][] board = new int[SIZE][SIZE];
    private final TextView[][] cells = new TextView[SIZE][SIZE];
    private TextView tvScore, tvTimer, tvBestScore;
    private int score = 0;
    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private long startTime;
    private boolean rewardClaimed = false;
    private boolean isPaused = false;
    private long pausedDuration = 0;
    private float touchStartX, touchStartY;

    private static final int[][] BG_COLORS = {
            {0, 0xFFCDC1B4}, {2, 0xFFEEE4DA}, {4, 0xFFEDE0C8}, {8, 0xFFF2B179},
            {16, 0xFFF59563}, {32, 0xFFF67C5F}, {64, 0xFFF65E3B}, {128, 0xFFEDCF72},
            {256, 0xFFEDCC61}, {512, 0xFFEDC850}, {1024, 0xFFEDC53F}, {2048, 0xFFEDC22E}
    };

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game2048);

        tvScore = findViewById(R.id.tvScore);
        tvTimer = findViewById(R.id.tvTimer);
        tvBestScore = findViewById(R.id.tvBestScore);
        Button btnBack = findViewById(R.id.btnBack);
        Button btnPause = findViewById(R.id.btnPause);
        Button btnNewGame = findViewById(R.id.btnNewGame);
        GridLayout grid = findViewById(R.id.grid2048);

        float density = getResources().getDisplayMetrics().density;
        int gapPx = (int) (4 * density); // 4dp gap between cells

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                TextView tv = new TextView(this);

                // Use columnSpec/rowSpec with weight=1 so GridLayout auto-distributes widths equally
                GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                        GridLayout.spec(r, 1, GridLayout.FILL, 1f),
                        GridLayout.spec(c, 1, GridLayout.FILL, 1f)
                );
                lp.width = 0;
                lp.height = 0;   // will be overridden after view tree; set square in onGlobalLayout
                lp.setMargins(gapPx / 2, gapPx / 2, gapPx / 2, gapPx / 2);
                tv.setLayoutParams(lp);

                tv.setGravity(Gravity.CENTER);
                tv.setTextSize(20);
                tv.setTypeface(null, android.graphics.Typeface.BOLD);
                cells[r][c] = tv;
                grid.addView(tv);
            }
        }

        // After layout pass, make each cell square (height = measured width)
        grid.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                grid.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                if (cells[0][0] == null) return;
                int cellW = cells[0][0].getWidth();
                if (cellW <= 0) return;
                for (int row = 0; row < SIZE; row++) {
                    for (int col = 0; col < SIZE; col++) {
                        GridLayout.LayoutParams lp2 = (GridLayout.LayoutParams) cells[row][col].getLayoutParams();
                        lp2.height = cellW;
                        cells[row][col].setLayoutParams(lp2);
                    }
                }
            }
        });

        btnBack.setOnClickListener(v -> finish());
        btnPause.setOnClickListener(v -> showPauseDialog());
        btnNewGame.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            initGame();
        });

        // Swipe detection on the grid
        grid.setOnTouchListener((v, event) -> {
            if (isPaused) return true;
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    touchStartX = event.getX();
                    touchStartY = event.getY();
                    return true;
                case MotionEvent.ACTION_UP:
                    float dx = event.getX() - touchStartX;
                    float dy = event.getY() - touchStartY;
                    float absDx = Math.abs(dx), absDy = Math.abs(dy);
                    if (Math.max(absDx, absDy) < 30) {
                        v.performClick();
                        return true;
                    }
                    if (absDx > absDy) {
                        if (dx > 0) moveRight(); else moveLeft();
                    } else {
                        if (dy > 0) moveDown(); else moveUp();
                    }
                    return true;
            }
            return false;
        });

        initGame();

        // Show persisted best score on launch
        GameData initGd = SaveManager.getInstance().loadGameData();
        tvBestScore.setText(String.valueOf(initGd.getHighScore2048()));
    }

    private void showPauseDialog() {
        if (isPaused) return;
        isPaused = true;
        timerHandler.removeCallbacksAndMessages(null);
        long pauseStart = System.currentTimeMillis();

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("游戏暂停");
        builder.setMessage("已暂停，随时可以继续或重新开始");
        builder.setPositiveButton("继续", (d, w) -> {
            isPaused = false;
            pausedDuration += System.currentTimeMillis() - pauseStart;
            startTimer();
        });
        builder.setNegativeButton("游戏开始", (d, w) -> {
            isPaused = false;
            pausedDuration = 0;
            initGame();
        });
        builder.setCancelable(false);
        builder.show();
    }

    private void initGame() {
        score = 0;
        rewardClaimed = false;
        isPaused = false;
        pausedDuration = 0;
        startTime = System.currentTimeMillis();
        for (int r = 0; r < SIZE; r++)
            for (int c = 0; c < SIZE; c++)
                board[r][c] = 0;
        spawnTile();
        spawnTile();
        updateUI();
        startTimer();
    }

    private void spawnTile() {
        Random rng = new Random();
        int empty = 0;
        for (int r = 0; r < SIZE; r++)
            for (int c = 0; c < SIZE; c++)
                if (board[r][c] == 0) empty++;
        if (empty == 0) return;
        int pos = rng.nextInt(empty);
        int count = 0;
        for (int r = 0; r < SIZE; r++)
            for (int c = 0; c < SIZE; c++)
                if (board[r][c] == 0) {
                    if (count == pos) {
                        board[r][c] = rng.nextDouble() < 0.9 ? 2 : 4;
                        return;
                    }
                    count++;
                }
    }

    private void moveLeft() {
        boolean moved = false;
        for (int r = 0; r < SIZE; r++) {
            int[] row = board[r].clone();
            int[] merged = compress(row);
            for (int c = 0; c < SIZE; c++) {
                if (board[r][c] != merged[c]) moved = true;
                board[r][c] = merged[c];
            }
        }
        if (moved) { spawnTile(); updateUI(); }
    }

    private void moveRight() {
        reverseRows();
        boolean moved = moveLeftInternal();
        reverseRows();
        if (moved) { spawnTile(); updateUI(); }
    }

    private void moveUp() {
        transpose();
        boolean moved = moveLeftInternal();
        transpose();
        if (moved) { spawnTile(); updateUI(); }
    }

    private void moveDown() {
        transpose();
        reverseRows();
        boolean moved = moveLeftInternal();
        reverseRows();
        transpose();
        if (moved) { spawnTile(); updateUI(); }
    }

    private boolean moveLeftInternal() {
        boolean moved = false;
        for (int r = 0; r < SIZE; r++) {
            int[] row = board[r].clone();
            int[] merged = compress(row);
            for (int c = 0; c < SIZE; c++) {
                if (board[r][c] != merged[c]) moved = true;
                board[r][c] = merged[c];
            }
        }
        return moved;
    }

    private int[] compress(int[] row) {
        // Remove zeros
        int[] tmp = new int[SIZE];
        int pos = 0;
        for (int v : row) if (v != 0) tmp[pos++] = v;
        // Merge
        for (int i = 0; i < SIZE - 1; i++) {
            if (tmp[i] != 0 && tmp[i] == tmp[i + 1]) {
                tmp[i] *= 2;
                score += tmp[i];
                tmp[i + 1] = 0;
            }
        }
        // Remove zeros again
        int[] result = new int[SIZE];
        pos = 0;
        for (int v : tmp) if (v != 0) result[pos++] = v;
        return result;
    }

    private void transpose() {
        int[][] t = new int[SIZE][SIZE];
        for (int r = 0; r < SIZE; r++)
            for (int c = 0; c < SIZE; c++)
                t[c][r] = board[r][c];
        board = t;
    }

    private void reverseRows() {
        for (int r = 0; r < SIZE; r++) {
            for (int i = 0; i < SIZE / 2; i++) {
                int tmp = board[r][i];
                board[r][i] = board[r][SIZE - 1 - i];
                board[r][SIZE - 1 - i] = tmp;
            }
        }
    }

    private void updateUI() {
        tvScore.setText(String.valueOf(score));
        // Check & update best score
        GameData gd = SaveManager.getInstance().loadGameData();
        if (gd.updateHighScore2048(score)) {
            SaveManager.getInstance().saveGameData(gd);
            tvBestScore.setText(String.valueOf(score));
        }
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                int val = board[r][c];
                cells[r][c].setText(val == 0 ? "" : String.valueOf(val));
                cells[r][c].setTextColor(val <= 4 ? 0xFF776E65 : 0xFFF9F6F2);
                cells[r][c].setBackgroundColor(getTileColor(val));
            }
        }

        // Check if no moves remain
        if (!canMove()) {
            showGameOverDialog();
        }
    }

    private boolean canMove() {
        // Any empty cell?
        for (int r = 0; r < SIZE; r++)
            for (int c = 0; c < SIZE; c++)
                if (board[r][c] == 0) return true;
        // Any adjacent match?
        for (int r = 0; r < SIZE; r++)
            for (int c = 0; c < SIZE; c++) {
                if (r + 1 < SIZE && board[r][c] == board[r+1][c]) return true;
                if (c + 1 < SIZE && board[r][c] == board[r][c+1]) return true;
            }
        return false;
    }

    private void showGameOverDialog() {
        timerHandler.removeCallbacksAndMessages(null);
        // Coin reward: score/20 capped at 100
        int coinReward = Math.min(100, score / 20);
        GameData gd = SaveManager.getInstance().loadGameData();
        if (coinReward > 0) gd.addCoins(coinReward);
        gd.updateHighScore2048(score);
        java.util.List<Integer> newAch = gd.checkAchievements();
        SaveManager.getInstance().saveGameData(gd);
        TaskProgressReporter.report("play_2048", 1);

        String achMsg = newAch.isEmpty() ? "" : "\n\uD83C\uDFC6 \u65B0\u6210\u5C31\u89E3\u9501\uFF01";
        String coinMsg = coinReward > 0 ? "\n\uD83E\uDE99 \u83B7\u5F97\u91D1\u5E01 +" + coinReward : "";

        new AlertDialog.Builder(this)
                .setTitle("\uD83C\uDFAE \u6E38\u620F\u7ED3\u675F")
                .setMessage("\u6700\u7EC8\u5F97\u5206\uFF1A" + score + coinMsg + achMsg)
                .setCancelable(false)
                .setPositiveButton("\u518D\u6765\u4E00\u5C40", (d, w) -> initGame())
                .setNegativeButton("\u8FD4\u56DE", (d, w) -> finish())
                .show();
    }

    private int getTileColor(int val) {
        for (int[] pair : BG_COLORS) {
            if (pair[0] == val) return pair[1];
        }
        return 0xFF3C3A32; // beyond 2048
    }

    private void startTimer() {
        timerHandler.removeCallbacksAndMessages(null);
        timerHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isPaused) return;
                long elapsed = System.currentTimeMillis() - startTime - pausedDuration;
                int minutes = (int) (elapsed / 60000);
                int secs = (int) ((elapsed % 60000) / 1000);
                tvTimer.setText(String.format(java.util.Locale.getDefault(), "%02d:%02d", minutes, secs));

                if (!rewardClaimed && elapsed >= REWARD_THRESHOLD) {
                    rewardClaimed = true;
                    GameData gd = SaveManager.getInstance().loadGameData();
                    gd.addCoins(100);
                    SaveManager.getInstance().saveGameData(gd);
                    Toast.makeText(Game2048Activity.this, "获得100金币奖励!", Toast.LENGTH_LONG).show();
                }
                timerHandler.postDelayed(this, 1000);
            }
        }, 1000);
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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        timerHandler.removeCallbacksAndMessages(null);
    }
}
