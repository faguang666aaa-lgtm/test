package com.lovecat.game;

import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridView;
import android.widget.BaseAdapter;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.util.SoundManager;
import java.util.Random;

public class SudokuActivity extends AppCompatActivity {

    private static final int SIZE = 9;
    private static final long REWARD_THRESHOLD = 5 * 60 * 1000L; // 5 minutes
    private static final int MAX_LIVES = 3;

    private int[][] solution = new int[SIZE][SIZE];
    private int[][] puzzle = new int[SIZE][SIZE];
    private boolean[][] isFixed = new boolean[SIZE][SIZE];
    private int selectedRow = -1, selectedCol = -1;

    private int lives = MAX_LIVES;
    private boolean gameOver = false;

    private GridView gridView;
    private TextView tvTimer;
    private TextView tvLives;
    private Handler timerHandler = new Handler(Looper.getMainLooper());
    private long startTime;
    private boolean rewardClaimed = false;
    private boolean isPaused = false;
    private long pausedDuration = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sudoku);

        gridView = findViewById(R.id.gvSudoku);
        tvTimer = findViewById(R.id.tvTimer);
        tvLives = findViewById(R.id.tvLives);
        Button btnBack = findViewById(R.id.btnBack);
        Button btnPause = findViewById(R.id.btnPause);
        Button btnNewGame = findViewById(R.id.btnNewGame);

        int cellSize = (getResources().getDisplayMetrics().widthPixels - 40) / SIZE;
        gridView.setColumnWidth(cellSize);

        btnBack.setOnClickListener(v -> finish());
        btnPause.setOnClickListener(v -> showPauseDialog());
        btnNewGame.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            generateNewGame();
        });

        // Number buttons
        int[] numIds = {R.id.btnNum1, R.id.btnNum2, R.id.btnNum3, R.id.btnNum4, R.id.btnNum5,
                R.id.btnNum6, R.id.btnNum7, R.id.btnNum8, R.id.btnNum9};
        for (int i = 0; i < numIds.length; i++) {
            final int num = i + 1;
            findViewById(numIds[i]).setOnClickListener(v -> {
                SoundManager.getInstance().playClick();
                placeNumber(num);
            });
        }
        findViewById(R.id.btnErase).setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            placeNumber(0);
        });

        generateNewGame();
    }

    private void generateNewGame() {
        rewardClaimed = false;
        isPaused = false;
        pausedDuration = 0;
        gameOver = false;
        lives = MAX_LIVES;
        startTime = System.currentTimeMillis();

        updateLivesDisplay();

        // Generate a valid solved board
        for (int i = 0; i < SIZE; i++)
            for (int j = 0; j < SIZE; j++)
                solution[i][j] = 0;
        solveSudoku(solution);

        // Copy and remove cells
        Random rng = new Random();
        for (int i = 0; i < SIZE; i++)
            for (int j = 0; j < SIZE; j++) {
                puzzle[i][j] = solution[i][j];
                isFixed[i][j] = true;
            }

        // Remove about 40 cells
        int removed = 0;
        while (removed < 40) {
            int r = rng.nextInt(SIZE);
            int c = rng.nextInt(SIZE);
            if (puzzle[r][c] != 0) {
                puzzle[r][c] = 0;
                isFixed[r][c] = false;
                removed++;
            }
        }

        selectedRow = -1;
        selectedCol = -1;
        gridView.setAdapter(new SudokuAdapter());

        // Re-enable number buttons
        setInputEnabled(true);

        startTimer();
    }

    /** Enable or disable all number/erase input buttons */
    private void setInputEnabled(boolean enabled) {
        int[] numIds = {R.id.btnNum1, R.id.btnNum2, R.id.btnNum3, R.id.btnNum4, R.id.btnNum5,
                R.id.btnNum6, R.id.btnNum7, R.id.btnNum8, R.id.btnNum9, R.id.btnErase};
        for (int id : numIds) {
            View v = findViewById(id);
            if (v != null) {
                v.setEnabled(enabled);
                v.setAlpha(enabled ? 1.0f : 0.4f);
            }
        }
    }

    /** Update the lives display: ❤️❤️❤️ */
    private void updateLivesDisplay() {
        if (tvLives == null) return;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < MAX_LIVES; i++) {
            sb.append(i < lives ? "❤️" : "🖤");
        }
        tvLives.setText(sb.toString());
    }

    /** Called when a wrong answer is placed; deduct one life */
    private void loseLife() {
        lives--;
        updateLivesDisplay();
        if (lives <= 0) {
            gameOver = true;
            timerHandler.removeCallbacksAndMessages(null);
            setInputEnabled(false);
            showGameOverDialog();
        } else {
            Toast.makeText(this, "填错了！还剩 " + lives + " 条命", Toast.LENGTH_SHORT).show();
            // Auto-clear the wrong cell after 800ms so the player can try again
            final int errRow = selectedRow;
            final int errCol = selectedCol;
            timerHandler.postDelayed(() -> {
                if (!gameOver && puzzle[errRow][errCol] != solution[errRow][errCol]) {
                    puzzle[errRow][errCol] = 0;
                    ((BaseAdapter) gridView.getAdapter()).notifyDataSetChanged();
                }
            }, 800);
        }
    }

    private void showGameOverDialog() {
        new AlertDialog.Builder(this)
                .setTitle("💔 游戏结束")
                .setMessage("三条命已耗尽，无法继续！\n点击\"重新开始\"再挑战一局。")
                .setCancelable(false)
                .setPositiveButton("重新开始", (d, w) -> generateNewGame())
                .setNegativeButton("返回", (d, w) -> finish())
                .show();
    }

    private void showWinDialog() {
        timerHandler.removeCallbacksAndMessages(null);
        setInputEnabled(false);

        // Award coins based on performance (lives remaining)
        int coinReward = 50 + lives * 20;   // 50 base + 20 per remaining life
        GameData gd = SaveManager.getInstance().loadGameData();
        gd.addCoins(coinReward);
        // Check achievements
        gd.awardSudokuWin();
        java.util.List<Integer> newAch = gd.checkAchievements();
        SaveManager.getInstance().saveGameData(gd);

        String achMsg = newAch.isEmpty() ? "" : "\n\uD83C\uDFC6 新成就解锁！";

        new AlertDialog.Builder(this)
                .setTitle("\uD83C\uDF89 \u606D\u559C\u8FC7\u5173\uFF01")
                .setMessage("\u4F60\u6210\u529F\u5B8C\u6210\u4E86\u6570\u72EC\uFF01\n\u5269\u4F59\u751F\u547D\uFF1A" + lives + " / " + MAX_LIVES
                        + "\n\n\uD83E\uDE99 \u83B7\u5F97\u91D1\u5E01 +" + coinReward + achMsg)
                .setCancelable(false)
                .setPositiveButton("\u518D\u6765\u4E00\u5C40", (d, w) -> generateNewGame())
                .setNegativeButton("\u8FD4\u56DE", (d, w) -> finish())
                .show();
    }

    private void showPauseDialog() {
        if (isPaused || gameOver) return;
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
            generateNewGame();
        });
        builder.setCancelable(false);
        builder.show();
    }

    private boolean solveSudoku(int[][] board) {
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                if (board[row][col] == 0) {
                    int[] nums = shuffledNumbers();
                    for (int num : nums) {
                        if (isValid(board, row, col, num)) {
                            board[row][col] = num;
                            if (solveSudoku(board)) return true;
                            board[row][col] = 0;
                        }
                    }
                    return false;
                }
            }
        }
        return true;
    }

    private int[] shuffledNumbers() {
        int[] nums = {1, 2, 3, 4, 5, 6, 7, 8, 9};
        Random rng = new Random();
        for (int i = nums.length - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            int tmp = nums[i]; nums[i] = nums[j]; nums[j] = tmp;
        }
        return nums;
    }

    private boolean isValid(int[][] board, int row, int col, int num) {
        for (int i = 0; i < SIZE; i++) {
            if (board[row][i] == num || board[i][col] == num) return false;
        }
        int br = (row / 3) * 3, bc = (col / 3) * 3;
        for (int i = br; i < br + 3; i++)
            for (int j = bc; j < bc + 3; j++)
                if (board[i][j] == num) return false;
        return true;
    }

    private void placeNumber(int num) {
        if (gameOver) return;
        if (selectedRow < 0 || selectedCol < 0 || isFixed[selectedRow][selectedCol]) return;

        int prevVal = puzzle[selectedRow][selectedCol];
        puzzle[selectedRow][selectedCol] = num;
        ((BaseAdapter) gridView.getAdapter()).notifyDataSetChanged();

        if (num != 0) {
            // Check if this placement is wrong
            if (num != solution[selectedRow][selectedCol]) {
                // Wrong answer – deduct a life
                loseLife();
            } else if (isPuzzleComplete()) {
                SoundManager.getInstance().playWin();
                showWinDialog();
            }
        }
    }

    private boolean isPuzzleComplete() {
        for (int i = 0; i < SIZE; i++)
            for (int j = 0; j < SIZE; j++)
                if (puzzle[i][j] != solution[i][j]) return false;
        return true;
    }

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
                    Toast.makeText(SudokuActivity.this, "获得100金币奖励!", Toast.LENGTH_LONG).show();
                }

                timerHandler.postDelayed(this, 1000);
            }
        }, 1000);
    }

    class SudokuAdapter extends BaseAdapter {
        @Override
        public int getCount() { return SIZE * SIZE; }
        @Override
        public Object getItem(int pos) { return puzzle[pos / SIZE][pos % SIZE]; }
        @Override
        public long getItemId(int pos) { return pos; }

        @Override
        public View getView(int pos, View convertView, android.view.ViewGroup parent) {
            int row = pos / SIZE, col = pos % SIZE;
            TextView tv;
            if (convertView instanceof TextView) {
                tv = (TextView) convertView;
            } else {
                tv = new TextView(SudokuActivity.this);
                int cellSize = (getResources().getDisplayMetrics().widthPixels - 40) / SIZE;
                tv.setLayoutParams(new GridView.LayoutParams(cellSize, cellSize));
                tv.setGravity(Gravity.CENTER);
                tv.setTextSize(16);
            }

            int val = puzzle[row][col];
            tv.setText(val == 0 ? "" : String.valueOf(val));

            boolean isSelected = (row == selectedRow && col == selectedCol);
            boolean isBold = isFixed[row][col];
            boolean isError = val != 0 && !isFixed[row][col] && val != solution[row][col];

            if (isError) {
                tv.setTextColor(0xFFE53935);
            } else if (isBold) {
                tv.setTextColor(0xFF1A237E);
            } else {
                tv.setTextColor(0xFF5C6BC0);
            }

            // Background: 3x3 box borders
            int bgColor = 0xFFFFFFFF;
            int boxRow = row / 3, boxCol = col / 3;
            if ((boxRow + boxCol) % 2 == 1) bgColor = 0xFFE8EAF6;
            if (isSelected) bgColor = 0xFFC5CAE9;

            tv.setBackgroundColor(bgColor);
            tv.setTypeface(null, isBold ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);

            tv.setOnClickListener(v -> {
                if (gameOver) return;
                selectedRow = row;
                selectedCol = col;
                notifyDataSetChanged();
            });

            return tv;
        }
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
