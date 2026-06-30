package com.lovecat.game;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.app.AlertDialog;
import android.view.ViewGroup;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.lovecat.game.data.Cat;
import com.lovecat.game.data.CatDecoration;
import com.lovecat.game.data.Furniture;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.data.ShopItem;
import com.lovecat.game.util.SoundManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CatHomeActivity extends AppCompatActivity {

    private FrameLayout flRoom, flFurnitureLayer, flDecorationLayer;
    private ImageView ivMainCat, ivCatShadow, ivFoodBowl;
    private Button ivPrevCat, ivNextCat;
    private TextView tvCurrentCatName, tvCatIndex, tvCoins, tvCatNameTitle;
    private android.widget.ProgressBar pbHealth, pbClean;
    // 新增状态条控件
    private android.widget.ProgressBar pbGrowth, pbHunger, pbCleanliness, pbHappiness;
    private TextView tvStageIcon, tvStageName, tvGrowthValue, tvHungerValue, tvCleanlinessValue, tvHappinessValue;
    private Button btnSettingsHome;
    private Button btnWardrobe;
    private Button btnSmartAi;
    private GameData gameData;
    private Handler handler = new Handler(Looper.getMainLooper());
    private Cat mainCat;
    private int currentCatIndex = 0;
    private Random random = new Random();
    private Runnable catWalkRunnable;
    private boolean walkingRight = true;
    private float catX = 0f;
    private static final float WALK_SPEED = 1.5f;
    private static final float WALK_RANGE = 80f; // dp range
    private List<ImageView> decorationViews = new ArrayList<>();
    private LinearLayout llRecycleBin;

    // Cat interaction
    private long lastPetTime = 0;
    private static final long PET_COOLDOWN = 1200; // ms between pets
    private View thoughtBubble = null;
    private Runnable randomEventRunnable;
    private static final int EVENT_MIN_DELAY = 25000; // 25s
    private static final int EVENT_MAX_DELAY = 50000; // 50s
    private String currentEventRewardType = null;
    private int currentEventRewardAmount = 0;

    // ── Cat Emotion System ──────────────────────────────────────────
    private enum CatMood { HAPPY, LAZY, PLAYFUL, WRONGED, ANGRY }
    private CatMood currentMood = CatMood.HAPPY;
    private long lastInteractionTime = System.currentTimeMillis();
    private static final long IDLE_LONELY_THRESHOLD = 30000; // 30s no interaction → lonely
    private static final long IDLE_LAZY_THRESHOLD = 15000;   // 15s no interaction → lazy
    private int teaseCount = 0;           // consecutive tail touches / rude taps
    private long lastTeaseTime = 0;
    private static final int TEASE_THRESHOLD = 3;  // 3 teases → angry
    private static final long TEASE_COOLDOWN = 5000; // 5s without tease → reset
    private boolean isLonely = false;
    private boolean isAngry = false;
    private boolean isSleepyEyes = false;  // for long-press squinting
    private View moodIndicatorView = null;
    private Handler moodHandler = new Handler(Looper.getMainLooper());
    private Runnable moodDecayRunnable;
    private Runnable idleCheckRunnable;

    // Long-press petting (continuous)
    private boolean isLongPressing = false;
    private Handler pressHandler = new Handler(Looper.getMainLooper());
    private Runnable pressRunnable;
    private static final long PRESS_INTERVAL = 600; // ms per "pet" during hold

    // Double-tap detection
    private long lastTapTime = 0;

    // Cat follow touch on room area
    private float touchTargetX = 0f;
    private boolean isFollowingTouch = false;
    private Handler followHandler = new Handler(Looper.getMainLooper());
    private Runnable followRunnable;

    // Random cat event definitions: {emoji, name, rewardType, rewardAmount}
    private static final String[][] CAT_EVENTS = {
        {"\uD83D\uDC1C", "\u8FFD\u877E\u8776",   "coins", "5"},
        {"\uD83D\uDE34", "\u6253\u6EDA",         "happiness", "5"},
        {"\uD83D\uDC30", "\u53D1\u5441\u4E2D\u2026",     "coins", "3"},
        {"\uD83D\uDC38", "\u8214\u6BDB",       "cleanliness", "3"},
        {"\uD83C\uDF36", "\u4F38\u61E6B9EB",      "happiness", "3"},
        {"\uD83C\uDC40", "\u8E42\u4F60",           "happiness", "4"},
        {"\uD83C\u8E82", "\u73A9\u843D\u53F6",       "coins", "4"},
        {"\u2600\uFE0F", "\u6675\u592A\u9633",     "happiness", "6"},
        // NEW events
        {"\uD83E\uDD14", "\u9001\u793C\u793C\u793C!", "coins", "10"},  // cat brings gift!
        {"\uD83D\uDE38", "\u55B5\u55B5\u55B5~",          "happiness", "8"},   // meowing for attention
        {"\uD83D\uDCAE", "zzZ...",              null, "0"},             // sleeping
        {"\uD83C\uDCAA", "\u627E\u85CF\u8EAB!\uD83D\uDC94", "coins", "15"}, // hide & seek found you!
        {"\uD83D\uDC08", "\u54C8B\u5230\u6765\u4E86!", "happiness", "10"}, // knock over furniture
    };

    // Edit mode for furniture drag & zoom
    private boolean isEditMode = false;
    private Button btnEditMode;
    private Button btnRecycle;
    private Furniture editingFurniture = null;
    private ImageView editingView = null;

    // Smart auto-layout constants
    private static final int FURNITURE_SPACING_DP = 50;
    private static final int FURNITURE_MARGIN_X_DP = 5;
    private static final int GRID_SIZE_DP = 8;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cat_home);

        gameData = SaveManager.getInstance().loadGameData();
        flRoom = findViewById(R.id.flRoom);
        flFurnitureLayer = findViewById(R.id.flFurnitureLayer);
        flDecorationLayer = findViewById(R.id.flDecorationLayer);
        ivMainCat = findViewById(R.id.ivMainCat);
        ivCatShadow = findViewById(R.id.ivCatShadow);
        ivFoodBowl = findViewById(R.id.ivFoodBowl);
        // 原有装饰元素(ivWindow, ivWallArt) 已移除 — 背景改用实拍图片

        tvCurrentCatName = findViewById(R.id.tvCurrentCatName);
        tvCatIndex = findViewById(R.id.tvCatIndex);
        ivPrevCat = findViewById(R.id.ivPrevCat);
        ivNextCat = findViewById(R.id.ivNextCat);
        Button btnFeed = findViewById(R.id.btnFeed);
        Button btnClean = findViewById(R.id.btnClean);
        Button btnPlay = findViewById(R.id.btnPlay);
        Button btnPotion = findViewById(R.id.btnPotion);
        // 设置药水按钮图标（优先使用矢量图标，回退到JPG）
        try {
            android.graphics.drawable.Drawable potionIcon = getResources().getDrawable(R.drawable.ic_potion, null);
            int iconSize = dpToPx(26);
            potionIcon.setBounds(0, 0, iconSize, iconSize);
            btnPotion.setCompoundDrawables(null, potionIcon, null, null);
            btnPotion.setCompoundDrawablePadding(dpToPx(2));
        } catch (Exception e) {
            // 回退：尝试加载旧图标
            try {
                android.graphics.drawable.Drawable fallbackIcon = getResources().getDrawable(R.drawable.ic_growth_potion, null);
                int iconSize = dpToPx(26);
                fallbackIcon.setBounds(0, 0, iconSize, iconSize);
                btnPotion.setCompoundDrawables(null, fallbackIcon, null, null);
                btnPotion.setCompoundDrawablePadding(dpToPx(2));
            } catch (Exception ignored) { /* 图标加载失败时忽略，使用XML中定义的drawableTop */ }
        }
        Button btnBack = findViewById(R.id.btnBack);
        btnEditMode = findViewById(R.id.btnEditMode);
        btnRecycle = findViewById(R.id.btnRecycle);
        btnWardrobe = findViewById(R.id.btnWardrobe);
        btnSmartAi = findViewById(R.id.btnSmartAi);
        llRecycleBin = findViewById(R.id.llRecycleBin);
        pbHealth = findViewById(R.id.pbHealth);
        pbClean = findViewById(R.id.pbClean);
        tvCoins = findViewById(R.id.tvCoins);
        btnSettingsHome = findViewById(R.id.btnSettingsHome);
        tvCatNameTitle = findViewById(R.id.tvCatNameTitle);
        // 状态条控件
        pbGrowth = findViewById(R.id.pbGrowth);
        pbHunger = findViewById(R.id.pbHunger);
        pbCleanliness = findViewById(R.id.pbCleanliness);
        pbHappiness = findViewById(R.id.pbHappiness);
        tvStageIcon = findViewById(R.id.tvStageIcon);
        tvStageName = findViewById(R.id.tvStageName);
        tvGrowthValue = findViewById(R.id.tvGrowthValue);
        tvHungerValue = findViewById(R.id.tvHungerValue);
        tvCleanlinessValue = findViewById(R.id.tvCleanlinessValue);
        tvHappinessValue = findViewById(R.id.tvHappinessValue);

        if (!gameData.getCats().isEmpty()) {
            mainCat = gameData.getCats().get(0);
            mainCat.updateStatusOverTime();
            updateCatDisplay();
        }

        setupCatSwitcher();
        setupEditModeButton();
        setupWardrobeButton();
        renderFurniture2D();
        renderDecorations();
        updateComfort();
        startCatWalkAnimation();
        startRandomCatEvents();
        startIdleCheck();
        updateMoodIndicator();
        lastInteractionTime = System.currentTimeMillis();

        // Check for newly adopted cat - show welcome popup
        checkNewCatWelcome();

        ivMainCat.setOnTouchListener((v, event) -> {
            if (mainCat == null) return true;

            // ── Double-tap detection for laser pointer play ──────────────
            if (event.getAction() == MotionEvent.ACTION_UP) {
                long now = System.currentTimeMillis();
                if (now - lastTapTime < 350 && now - lastPetTime < 800) {
                    lastTapTime = 0;
                    SoundManager.getInstance().playClick();
                    triggerLaserPlay();
                    return true;
                }
                lastTapTime = now;
            }

            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                // Record interaction time, pull cat out of loneliness
                lastInteractionTime = System.currentTimeMillis();
                if (isLonely) { isLonely = false; updateMoodIndicator(); }
                if (isAngry) { isAngry = false; updateMoodIndicator(); }
                isLongPressing = false;
                pressHandler.removeCallbacksAndMessages(pressRunnable);
                pressRunnable = () -> {
                    isLongPressing = true;
                    showPurringEffect();
                    mainCat.addHappiness(1);
                    updateCatDisplay();
                    SaveManager.getInstance().saveGameData(gameData);
                    gameData.incrementBond(1);
                    gameData.incrementTotalPet();
                };
                pressHandler.postDelayed(pressRunnable, PRESS_INTERVAL);
                v.postDelayed(() -> {
                    if (!isLongPressing) {
                        // It was a short tap → normal pet
                        handleShortTap(event);
                    } else {
                        stopPurringEffect();
                    }
                }, PRESS_INTERVAL + 100);
                return true;
            }

            if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                pressHandler.removeCallbacksAndMessages(pressRunnable);
                if (isLongPressing) {
                    isLongPressing = false;
                    stopPurringEffect();
                    setMood(CatMood.HAPPY); // long petting makes cat very happy
                    // Long press finished - show completion message
                    int bond = gameData.getBondLevel();
                    String bondEmoji = gameData.getBondLabel();
                    showReactionBubble("呼噜~ " + bondEmoji + " 亲密度+" + bond, 0xFFE91E63);
                }
                isLongPressing = false;
            }

            // Normal tap (ACTION_UP already handled above, but also catch quick taps)
            if (event.getAction() == MotionEvent.ACTION_UP) {
                long now = System.currentTimeMillis();
                if (now - lastPetTime < PET_COOLDOWN) return true;
                lastPetTime = now;

                // If there's a thought bubble, handle event reward
                if (thoughtBubble != null && currentEventRewardType != null) {
                    handleEventReward();
                    return true;
                }

                handleShortTap(event);
            }
            return true;
        });

        // Room area touch: make cat follow finger position
        flRoom.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_MOVE) {
                float relX = event.getX() / v.getWidth(); // 0..1
                float relY = event.getY() / v.getHeight(); // 0..1
                // Only follow when touching lower area (below top bar, above buttons)
                if (relY > 0.2f && relY < 0.85f && !isEditMode) {
                    touchTargetX = (relX - 0.5f); // -0.5 to 0.5 range
                    lastInteractionTime = System.currentTimeMillis(); // room interaction counts
                    startFollowingTouch();
                }
            } else if (event.getAction() == MotionEvent.ACTION_UP) {
                stopFollowingTouch();
            }
            return true;
        });

        btnFeed.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            lastInteractionTime = System.currentTimeMillis();
            if (isLonely) { isLonely = false; updateMoodIndicator(); }
            if (mainCat == null) return;
            if (!gameData.canFeed()) {
                Toast.makeText(this, "今天喂食次数已用完(10次/天)", Toast.LENGTH_SHORT).show();
                return;
            }
            showFoodSelectionDialog();
        });

        btnClean.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            lastInteractionTime = System.currentTimeMillis();
            if (isLonely) { isLonely = false; updateMoodIndicator(); }
            if (mainCat == null) return;
            if (!gameData.canClean()) {
                Toast.makeText(this, "今天清洁次数已用完(10次/天)", Toast.LENGTH_SHORT).show();
                return;
            }
            showCleanSelectionDialog();
        });

        btnPlay.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            lastInteractionTime = System.currentTimeMillis();
            if (isLonely) { isLonely = false; updateMoodIndicator(); }
            setMood(CatMood.PLAYFUL);
            if (mainCat == null) return;
            if (!mainCat.canPlay()) {
                if (mainCat.getHunger() <= 0 && mainCat.getCleanliness() <= 0) {
                    Toast.makeText(this, mainCat.getName() + "又饿又脏，不能陪玩！先喂食和清洁吧", Toast.LENGTH_SHORT).show();
                } else if (mainCat.getHunger() <= 0) {
                    Toast.makeText(this, mainCat.getName() + "太饿了，不能陪玩！先喂食吧", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, mainCat.getName() + "太脏了，不能陪玩！先清洁吧", Toast.LENGTH_SHORT).show();
                }
                return;
            }
            if (!gameData.canPlay()) {
                Toast.makeText(this, "今天陪玩次数已用完(10次/天)", Toast.LENGTH_SHORT).show();
                return;
            }
            gameData.usePlay();
            mainCat.play();
            Toast.makeText(this, mainCat.getName() + "玩得很开心！(今日剩余" + gameData.getPlayRemaining() + "次)", Toast.LENGTH_SHORT).show();
            updateCatDisplay();
            updateComfort();
            updateActionLimits();
            SaveManager.getInstance().saveGameData(gameData);
            showJumpEffect();
        });

        btnPotion.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            if (mainCat == null) {
                Toast.makeText(this, "还没有猫咪哦~", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                usePotion();
            } catch (Exception e) {
                Toast.makeText(this, "药水使用出错，请重试", Toast.LENGTH_SHORT).show();
            }
        });

        btnSmartAi.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            Intent intent = new Intent(CatHomeActivity.this, SmartAiChatActivity.class);
            if (mainCat != null) {
                intent.putExtra("cat_name", mainCat.getName());
                intent.putExtra("cat_hunger", mainCat.getHunger());
                intent.putExtra("cat_cleanliness", mainCat.getCleanliness());
                intent.putExtra("cat_happiness", mainCat.getHappiness());
                intent.putExtra("cat_stage", mainCat.getStageName());
                intent.putExtra("cat_gender", mainCat.isMale() ? "公" : "母");
            }
            intent.putExtra("cat_index", currentCatIndex + 1);
            intent.putExtra("cat_count", gameData.getCats().size());
            startActivity(intent);
        });

        btnBack.setOnClickListener(v -> finish());

        btnSettingsHome.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            Intent intent = new Intent(CatHomeActivity.this, SettingsActivity.class);
            startActivity(intent);
        });
    }

    private void updateCatDisplay() {
        if (mainCat == null) return;
        if (gameData == null) return;
        ivMainCat.setImageResource(getCatImage(mainCat));
        tvCurrentCatName.setText(mainCat.getName());
        tvCatNameTitle.setText(mainCat.getName());
        int total = gameData.getCats().size();
        tvCatIndex.setText((currentCatIndex + 1) + "/" + total);
        // Update top bar progress bars — null-safe
        if (pbHealth != null) pbHealth.setProgress(mainCat.getHappiness());
        if (pbClean != null) pbClean.setProgress(mainCat.getCleanliness());
        if (tvCoins != null) tvCoins.setText(String.valueOf(gameData.getCoins()));
        // Update status bar (阶段/成长/饱腹/清洁/心情)
        updateStatusBar();
        // Update food bowl visibility based on hunger
        updateFoodBowlVisibility();
        // Reset walk animation position
        catX = 0f;
        walkingRight = true;
        ivMainCat.setScaleX(1f);
        ivMainCat.setTranslationX(0f);
        ivMainCat.setTranslationY(0f);
        // Reset mood for new cat
        currentMood = CatMood.HAPPY;
        isAngry = false;
        isLonely = false;
        teaseCount = 0;
        updateMoodIndicator();
    }

    /**
     * 更新底部状态条：阶段图标+名称、成长值、饱腹值、清洁值、心情值
     */
    private void updateStatusBar() {
        if (mainCat == null) return;
        // 阶段
        if (tvStageName != null) {
            String stageName = mainCat.getStageName();
            tvStageName.setText(stageName);
            // 根据阶段变图标
            if (tvStageIcon != null) {
                String icon;
                switch (mainCat.getStage()) {
                    case Cat.STAGE_BABY:  icon = "🐣"; break;
                    case Cat.STAGE_CHILD: icon = "🐱"; break;
                    case Cat.STAGE_TEEN: icon = "😺"; break;
                    case Cat.STAGE_ADULT: icon = "🦁"; break;
                    default:             icon = "🐱"; break;
                }
                tvStageIcon.setText(icon);
            }
        }
        // 成长值
        if (pbGrowth != null) {
            int maxGrowth = mainCat.getMaxGrowth();
            int growth = mainCat.getGrowth();
            pbGrowth.setMax(maxGrowth > 0 ? maxGrowth : 100);
            pbGrowth.setProgress(growth);
        }
        if (tvGrowthValue != null) {
            tvGrowthValue.setText(mainCat.getGrowth() + "/" + mainCat.getMaxGrowth());
        }
        // 饱腹值
        if (pbHunger != null) pbHunger.setProgress(mainCat.getHunger());
        if (tvHungerValue != null) tvHungerValue.setText(String.valueOf(mainCat.getHunger()));
        // 清洁值
        if (pbCleanliness != null) pbCleanliness.setProgress(mainCat.getCleanliness());
        if (tvCleanlinessValue != null) tvCleanlinessValue.setText(String.valueOf(mainCat.getCleanliness()));
        // 心情值
        if (pbHappiness != null) pbHappiness.setProgress(mainCat.getHappiness());
        if (tvHappinessValue != null) tvHappinessValue.setText(String.valueOf(mainCat.getHappiness()));
    }

    /**
     * 根据猫咪饥饿度控制食物碗可见性。
     * 饥饿度 < 50 时显示食物碗（alpha 动画渐变到 1.0），否则隐藏。
     */
    private void updateFoodBowlVisibility() {
        if (ivFoodBowl == null || mainCat == null) return;
        if (mainCat.getHunger() < 50) {
            ivFoodBowl.setVisibility(View.VISIBLE);
            ivFoodBowl.animate().alpha(1.0f).setDuration(300).start();
        } else {
            ivFoodBowl.animate().alpha(0.0f).setDuration(300)
                    .withEndAction(() -> ivFoodBowl.setVisibility(View.GONE)).start();
        }
    }

    private void setupCatSwitcher() {
        if (gameData == null) return;
        List<Cat> cats = gameData.getCats();
        if (cats == null || cats.isEmpty()) {
            if (ivPrevCat != null) ivPrevCat.setVisibility(View.GONE);
            if (ivNextCat != null) ivNextCat.setVisibility(View.GONE);
            return;
        }
        if (cats.size() <= 1) {
            // 只有1只猫时禁用切换按钮，降低透明度
            if (ivPrevCat != null) {
                ivPrevCat.setVisibility(View.VISIBLE);
                ivPrevCat.setEnabled(false);
                ivPrevCat.setAlpha(0.3f);
            }
            if (ivNextCat != null) {
                ivNextCat.setVisibility(View.VISIBLE);
                ivNextCat.setEnabled(false);
                ivNextCat.setAlpha(0.3f);
            }
            return;
        }
        // 多只猫时启用箭头
        if (ivPrevCat != null) {
            ivPrevCat.setVisibility(View.VISIBLE);
            ivPrevCat.setEnabled(true);
            ivPrevCat.setAlpha(1.0f);
        }
        if (ivNextCat != null) {
            ivNextCat.setVisibility(View.VISIBLE);
            ivNextCat.setEnabled(true);
            ivNextCat.setAlpha(1.0f);
        }

        ivPrevCat.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            // 边界保护：确保索引有效
            if (gameData == null) return;
            List<Cat> currentCats = gameData.getCats();
            if (currentCats == null || currentCats.isEmpty()) return;
            if (currentCatIndex < 0) currentCatIndex = 0;
            if (currentCatIndex >= currentCats.size()) currentCatIndex = currentCats.size() - 1;
                if (currentCatIndex > 0) {
                currentCatIndex--;
                mainCat = currentCats.get(currentCatIndex);
                if (mainCat != null) {
                    mainCat.updateStatusOverTime();
                    updateCatDisplay();
                    renderFurniture2D();
                    renderDecorations();
                    updateComfort();
                }
            }
        });

        ivNextCat.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            // 边界保护：确保索引有效
            if (gameData == null) return;
            List<Cat> currentCats = gameData.getCats();
            if (currentCats == null || currentCats.isEmpty()) return;
            if (currentCatIndex < 0) currentCatIndex = 0;
            if (currentCatIndex >= currentCats.size()) currentCatIndex = currentCats.size() - 1;
                if (currentCatIndex < currentCats.size() - 1) {
                currentCatIndex++;
                mainCat = currentCats.get(currentCatIndex);
                if (mainCat != null) {
                    mainCat.updateStatusOverTime();
                    updateCatDisplay();
                    renderFurniture2D();
                    renderDecorations();
                    updateComfort();
                }
            }
        });
    }

    private void setupEditModeButton() {
        btnEditMode.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            isEditMode = !isEditMode;
            if (isEditMode) {
                btnEditMode.setText("完成摆放");
                btnEditMode.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF2E7D32)); // green
                llRecycleBin.setVisibility(View.VISIBLE);
                btnRecycle.setVisibility(View.GONE);
                Toast.makeText(this, "编辑模式：拖拽移动家具，双指缩放大小，点击家具即可回收", Toast.LENGTH_LONG).show();
            } else {
                btnEditMode.setText("编辑摆放");
                btnEditMode.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF5D4037)); // brown
                llRecycleBin.setVisibility(View.GONE);
                SaveManager.getInstance().saveGameData(gameData);
                Toast.makeText(this, "家具摆放已保存", Toast.LENGTH_SHORT).show();
            }
            renderFurniture2D();
        });
    }

    private void showFoodSelectionDialog() {
        if (mainCat == null || gameData == null) return;
        List<ShopItem> foodItems = getInventoryByType(ShopItem.TYPE_FOOD);
        if (foodItems.isEmpty()) {
            Toast.makeText(this, "背包里没有猫粮，去商店购买吧！", Toast.LENGTH_SHORT).show();
            return;
        }

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 4, 24, 8);

        TextView tvTitle = new TextView(this);
        tvTitle.setText("喂食剩余:" + gameData.getFeedRemaining() + "次");
        tvTitle.setTextSize(14);
        tvTitle.setTextColor(0xFF8D6E63);
        tvTitle.setGravity(android.view.Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.setMargins(0, 0, 0, 8);
        tvTitle.setLayoutParams(titleParams);
        layout.addView(tvTitle);

        for (int i = 0; i < foodItems.size(); i++) {
            ShopItem item = foodItems.get(i);
            int stock = countInventoryItem(item.getId());

            // Item row: icon + name + stock
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(8, 6, 8, 6);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowParams.setMargins(0, 3, 0, 3);
            row.setLayoutParams(rowParams);

            ImageView ivIcon = new ImageView(this);
            ivIcon.setImageResource(item.getIconResId());
            ivIcon.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(28), dpToPx(28)));
            row.addView(ivIcon);

            TextView tvName = new TextView(this);
            tvName.setText(item.getName());
            tvName.setTextSize(15);
            tvName.setTextColor(0xFF333333);
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            nameParams.setMarginStart(8);
            tvName.setLayoutParams(nameParams);
            row.addView(tvName);

            TextView tvStock = new TextView(this);
            tvStock.setText("x" + stock);
            tvStock.setTextSize(14);
            tvStock.setTextColor(stock > 0 ? 0xFF2E7D32 : 0xFFD32F2F);
            tvStock.setPadding(8, 0, 8, 0);
            tvStock.setBackgroundResource(stock > 0 ? android.R.drawable.btn_default : android.R.drawable.editbox_background);
            row.addView(tvStock);

            if (stock > 0) {
                final int idx = i;
                row.setOnClickListener(v -> {
                    SoundManager.getInstance().playClick();
                    useFoodItem(foodItems.get(idx));
                    dialogDismiss();
                });
            } else {
                row.setAlpha(0.4f);
            }
            layout.addView(row);
        }

        new AlertDialog.Builder(this)
                .setTitle("喂食 " + mainCat.getName())
                .setView(layout)
                .setNegativeButton("取消", null)
                .show();
    }

    private void showCleanSelectionDialog() {
        if (mainCat == null || gameData == null) return;
        List<ShopItem> cleanItems = getInventoryByType(ShopItem.TYPE_CLEAN);
        if (cleanItems.isEmpty()) {
            Toast.makeText(this, "背包里没有清洁用品，去商店购买吧！", Toast.LENGTH_SHORT).show();
            return;
        }

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 4, 24, 8);

        TextView tvTitle = new TextView(this);
        tvTitle.setText("清洁剩余:" + gameData.getCleanRemaining() + "次");
        tvTitle.setTextSize(14);
        tvTitle.setTextColor(0xFF8D6E63);
        tvTitle.setGravity(android.view.Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.setMargins(0, 0, 0, 8);
        tvTitle.setLayoutParams(titleParams);
        layout.addView(tvTitle);

        for (int i = 0; i < cleanItems.size(); i++) {
            ShopItem item = cleanItems.get(i);
            int stock = countInventoryItem(item.getId());

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(8, 6, 8, 6);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowParams.setMargins(0, 3, 0, 3);
            row.setLayoutParams(rowParams);

            ImageView ivIcon = new ImageView(this);
            ivIcon.setImageResource(item.getIconResId());
            ivIcon.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(28), dpToPx(28)));
            row.addView(ivIcon);

            TextView tvName = new TextView(this);
            tvName.setText(item.getName());
            tvName.setTextSize(15);
            tvName.setTextColor(0xFF333333);
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            nameParams.setMarginStart(8);
            tvName.setLayoutParams(nameParams);
            row.addView(tvName);

            TextView tvStock = new TextView(this);
            tvStock.setText("x" + stock);
            tvStock.setTextSize(14);
            tvStock.setTextColor(stock > 0 ? 0xFF2E7D32 : 0xFFD32F2F);
            tvStock.setPadding(8, 0, 8, 0);
            tvStock.setBackgroundResource(stock > 0 ? android.R.drawable.btn_default : android.R.drawable.editbox_background);
            row.addView(tvStock);

            if (stock > 0) {
                final int idx = i;
                row.setOnClickListener(v -> {
                    SoundManager.getInstance().playClick();
                    useCleanItem(cleanItems.get(idx));
                    dialogDismiss();
                });
            } else {
                row.setAlpha(0.4f);
            }
            layout.addView(row);
        }

        new AlertDialog.Builder(this)
                .setTitle("清洁 " + mainCat.getName())
                .setView(layout)
                .setNegativeButton("取消", null)
                .show();
    }

    private AlertDialog currentDialog;
    private void dialogDismiss() {
        if (currentDialog != null && currentDialog.isShowing()) {
            currentDialog.dismiss();
        }
    }

    private void useFoodItem(ShopItem item) {
        if (mainCat == null || gameData == null) return;
        // Safety check: actually have stock?
        if (countInventoryItem(item.getId()) <= 0) {
            Toast.makeText(this, "没有库存了，去商店购买吧！", Toast.LENGTH_SHORT).show();
            return;
        }
        // Remove one from inventory
        removeInventoryItem(item.getId());
        gameData.useFeed();
        // Apply effect based on grade
        int effect = item.getEffectValue();
        int growthBonus = effect <= 25 ? 3 : (effect <= 60 ? 5 : 8);
        mainCat.feed(effect, growthBonus);
        String grade = item.getName().contains("初级") ? "初级" : (item.getName().contains("中级") ? "中级" : "高级");
        Toast.makeText(this, mainCat.getName() + "吃了" + grade + "猫粮！饱腹+" + effect + " 成长+" + growthBonus + " (剩余" + gameData.getFeedRemaining() + "次)", Toast.LENGTH_LONG).show();
        updateCatDisplay();
        updateComfort();
        updateActionLimits();
        SaveManager.getInstance().saveGameData(gameData);
        showEatEffect();
        setMood(CatMood.HAPPY); // food makes cat happy
    }

    private void useCleanItem(ShopItem item) {
        if (mainCat == null || gameData == null) return;
        // Safety check: actually have stock?
        if (countInventoryItem(item.getId()) <= 0) {
            Toast.makeText(this, "没有库存了，去商店购买吧！", Toast.LENGTH_SHORT).show();
            return;
        }
        removeInventoryItem(item.getId());
        gameData.useClean();
        int effect = item.getEffectValue();
        int growthBonus = effect <= 25 ? 2 : (effect <= 60 ? 4 : 7);
        mainCat.clean(effect, growthBonus);
        String grade = item.getName().contains("初级") ? "初级" : (item.getName().contains("中级") ? "中级" : "高级");
        Toast.makeText(this, mainCat.getName() + "用" + grade + "清洁了！清洁+" + effect + " 成长+" + growthBonus + " (剩余" + gameData.getCleanRemaining() + "次)", Toast.LENGTH_LONG).show();
        updateCatDisplay();
        updateComfort();
        updateActionLimits();
        SaveManager.getInstance().saveGameData(gameData);
        setMood(CatMood.WRONGED); // bath time = not happy cat
    }

    private void usePotion() {
        if (mainCat == null || gameData == null) return;
        // 双重查找策略：先按ID找，找不到再按TYPE找（防止Gson反序列化id丢失）
        int potionCount = 0;
        for (ShopItem item : gameData.getInventory()) {
            if (item.getId() != null && item.getId().equals("growth_potion")) {
                potionCount++;
            } else if (item.getType() == ShopItem.TYPE_POTION) {
                potionCount++;
            }
        }

        if (potionCount <= 0) {
            // 用醒目对话框代替Toast，避免用户忽略
            new AlertDialog.Builder(this)
                    .setTitle("🎒 背包")
                    .setMessage("没有成长药水\n\n去商店 → 猫粮页 → 购买成长药水(1金币)")
                    .setPositiveButton("知道了", null)
                    .show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("🧪 使用药水 - " + mainCat.getName())
                .setMessage("成长药水 x" + potionCount + "\n使用后成长值+270\n\n是否使用？")
                .setPositiveButton("使用", (d, w) -> {
                    SoundManager.getInstance().playClick();
                    // 从 inventory 中移除一个药水（双重查找）
                    boolean removed = false;
                    for (int i = 0; i < gameData.getInventory().size(); i++) {
                        ShopItem item = gameData.getInventory().get(i);
                        if ((item.getId() != null && item.getId().equals("growth_potion"))
                                || item.getType() == ShopItem.TYPE_POTION) {
                            gameData.getInventory().remove(i);
                            removed = true;
                            break;
                        }
                    }
                    if (!removed) {
                        Toast.makeText(this, "药水使用失败，请重试", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    mainCat.addGrowth(270);
                    Toast.makeText(this, mainCat.getName() + "使用了成长药水！成长+270 (当前" + mainCat.getGrowth() + "/" + mainCat.getMaxGrowth() + ")", Toast.LENGTH_LONG).show();
                    updateCatDisplay();
                    updateComfort();
                    updateActionLimits();
                    SaveManager.getInstance().saveGameData(gameData);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private List<ShopItem> getInventoryByType(int type) {
        List<ShopItem> result = new ArrayList<>();
        if (gameData == null) return result;
        // Use LinkedHashMap logic to group unique items
        List<String> seen = new ArrayList<>();
        for (ShopItem item : gameData.getInventory()) {
            if (item.getType() == type && !seen.contains(item.getId())) {
                seen.add(item.getId());
                result.add(item);
            }
        }
        return result;
    }

    private int countInventoryItem(String id) {
        if (gameData == null) return 0;
        int count = 0;
        for (ShopItem item : gameData.getInventory()) {
            if (item.getId().equals(id)) count++;
        }
        return count;
    }

    private void removeInventoryItem(String id) {
        if (gameData == null) return;
        for (int i = 0; i < gameData.getInventory().size(); i++) {
            if (gameData.getInventory().get(i).getId().equals(id)) {
                gameData.getInventory().remove(i);
                return;
            }
        }
    }

    private void updateActionLimits() {
        if (mainCat == null || gameData == null) return;
        int happiness = mainCat.getHappiness();
        if (pbHealth != null) pbHealth.setProgress(happiness);
        if (pbClean != null) pbClean.setProgress(mainCat.getCleanliness());
        if (tvCoins != null) tvCoins.setText(String.valueOf(gameData.getCoins()));
        updateFoodBowlVisibility();
    }

    private void refreshSwitcherVisibility() {
        if (gameData == null) return;
        List<Cat> cats = gameData.getCats();
        if (cats == null || cats.isEmpty() || cats.size() <= 1) {
            if (ivPrevCat != null) {
                ivPrevCat.setVisibility(View.VISIBLE);
                ivPrevCat.setEnabled(false);
                ivPrevCat.setAlpha(0.3f);
            }
            if (ivNextCat != null) {
                ivNextCat.setVisibility(View.VISIBLE);
                ivNextCat.setEnabled(false);
                ivNextCat.setAlpha(0.3f);
            }
        } else {
            if (ivPrevCat != null) {
                ivPrevCat.setVisibility(View.VISIBLE);
                ivPrevCat.setEnabled(true);
                ivPrevCat.setAlpha(1.0f);
            }
            if (ivNextCat != null) {
                ivNextCat.setVisibility(View.VISIBLE);
                ivNextCat.setEnabled(true);
                ivNextCat.setAlpha(1.0f);
            }
        }
    }

    private int getCatImage(Cat cat) {
        switch (cat.getType()) {
            case 0: return R.drawable.cat_black_m;
            case 1: return R.drawable.cat_orange_m;
            case 2: return R.drawable.cat_white_m;
            case 3: return R.drawable.cat_gray_m;
            case 4: return R.drawable.cat_brown_m;
            case 5: return R.drawable.cat_panda_m;
            case 6: return R.drawable.cat_raccoon_m;
            case 7: return R.drawable.cat_golden_m;
            case 8: return R.drawable.cat_silver_m;
            case 9: return R.drawable.cat_milk_m;
            case 10: return R.drawable.cat_calico_m;
            case 11: return R.drawable.cat_siamese_m;
            case 12: return R.drawable.cat_tortie_m;
            case 13: return R.drawable.cat_blue_m;
            case 14: return R.drawable.cat_orangetabby_m;
            case 15: return R.drawable.cat_silvertabby_m;
            case 16: return R.drawable.cat_browntabby_m;
            case 17: return R.drawable.cat_mackerel_m;
            case 18: return R.drawable.cat_cream_m;
            case 19: return R.drawable.cat_lilac_m;
            case 20: return R.drawable.briar_bear;
            case 21: return R.drawable.briar_bear2;
            case 22: return R.drawable.xi_yangyang;
            default: return R.drawable.cat_black_m;
        }
    }

    /**
     * Smart auto-layout: find a valid position for a furniture, starting from
     * the floor area (lower half of room), placing left-to-right, top-to-bottom,
     * checking for overlap with already-placed furniture (spacing-based).
     */
    private int[] autoPlaceFurniture(Furniture newFurniture) {
        // Approximate room dimensions in dp
        int roomWidthDp = 380;
        int roomMinYDp = 160;  // start from floor area (~50% of room)
        int roomMaxYDp = 520;
        int spacing = FURNITURE_SPACING_DP;
        int marginX = FURNITURE_MARGIN_X_DP;
        int baseSize = newFurniture.getType() == Furniture.TYPE_HOUSE ? 50
                : (newFurniture.getType() == Furniture.TYPE_BED ? 45 : 40);

        // Collect already-placed furniture (excluding self)
        List<Furniture> placed = new ArrayList<>();
        for (Furniture f : gameData.getFurnituresForCat(mainCat.getId())) {
            if (f.isPlaced() && !f.getId().equals(newFurniture.getId())) {
                placed.add(f);
            }
        }

        // Scan rows from floor area downward
        for (int rowY = roomMinYDp; rowY + baseSize < roomMaxYDp; rowY += spacing) {
            for (int colX = marginX; colX + baseSize < roomWidthDp; colX += spacing) {
                boolean overlaps = false;
                for (Furniture pf : placed) {
                    int pfSize = pf.getType() == Furniture.TYPE_HOUSE ? 50
                            : (pf.getType() == Furniture.TYPE_BED ? 45 : 40);
                    // Simple rect overlap check with padding
                    if (Math.abs(pf.getPosX() - colX) < spacing &&
                        Math.abs(pf.getPosY() - rowY) < spacing) {
                        overlaps = true;
                        break;
                    }
                }
                if (!overlaps) {
                    return new int[]{colX, rowY};
                }
            }
        }
        // Fallback: place at top-left corner
        return new int[]{marginX, roomMinYDp};
    }

    private void renderFurniture2D() {
        if (flFurnitureLayer == null || gameData == null || mainCat == null) return;
        flFurnitureLayer.removeAllViews();
        List<Furniture> furnitures = gameData.getFurnituresForCat(mainCat.getId());
        int placedCount = 0;
        for (int i = 0; i < furnitures.size(); i++) {
            Furniture f = furnitures.get(i);
            if (f.isPlaced()) {
                // Assign default position via smart auto-layout if uninitialized
                if (f.getPosX() == 0 && f.getPosY() == 0) {
                    int[] pos = autoPlaceFurniture(f);
                    f.setPosX(pos[0]);
                    f.setPosY(pos[1]);
                    if (f.getScale() <= 0f) f.setScale(1.0f);
                }

                // Base size by type, then apply furniture's own scale
                int baseSize = f.getType() == Furniture.TYPE_HOUSE ? 50
                        : (f.getType() == Furniture.TYPE_BED ? 45 : 40);
                float scale = f.getScale() > 0 ? f.getScale() : 1.0f;
                int sizeDp = (int) (baseSize * scale);
                int sizePx = dpToPx(sizeDp);

                // ── Shadow ImageView ──
                ImageView shadowIv = new ImageView(this);
                shadowIv.setImageResource(R.drawable.bg_furniture_shadow);
                int shadowW = dpToPx(60);
                int shadowH = dpToPx(14);
                FrameLayout.LayoutParams shadowParams = new FrameLayout.LayoutParams(shadowW, shadowH);
                int shadowLeft = dpToPx(f.getPosX()) + (sizePx - shadowW) / 2;
                int shadowTop = dpToPx(f.getPosY()) + sizePx - dpToPx(5);
                shadowParams.setMargins(shadowLeft, shadowTop, 0, 0);
                shadowIv.setLayoutParams(shadowParams);
                flFurnitureLayer.addView(shadowIv);

                // ── Furniture ImageView ──
                ImageView iv = new ImageView(this);
                int iconRes = f.getIconResId();
                if (iconRes != 0) {
                    iv.setImageResource(iconRes);
                } else {
                    iv.setImageResource(getFurnitureIcon(f.getType()));
                }

                FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(sizePx, sizePx);
                params.setMargins(dpToPx(f.getPosX()), dpToPx(f.getPosY()), 0, 0);
                iv.setLayoutParams(params);

                // Apply rotation
                iv.setRotation(f.getRotation());

                // Edit mode: add drag & zoom support
                if (isEditMode) {
                    iv.setBackgroundResource(android.R.drawable.editbox_background);
                    iv.setAlpha(0.9f);
                    iv.clearColorFilter();
                    iv.setOnTouchListener(new FurnitureTouchListener(f, iv, baseSize));
                } else {
                    iv.setBackgroundResource(0);
                    iv.setAlpha(1.0f);
                    iv.clearColorFilter();
                    // Non-edit mode: click shows furniture name + bounce animation
                    iv.setOnClickListener(v -> {
                        SoundManager.getInstance().playClick();
                        Toast.makeText(CatHomeActivity.this, f.getName(), Toast.LENGTH_SHORT).show();
                        // Scale bounce animation
                        ObjectAnimator scaleXUp = ObjectAnimator.ofFloat(iv, "scaleX", 1.0f, 1.15f);
                        ObjectAnimator scaleYUp = ObjectAnimator.ofFloat(iv, "scaleY", 1.0f, 1.15f);
                        scaleXUp.setDuration(150);
                        scaleYUp.setDuration(150);
                        ObjectAnimator scaleXDown = ObjectAnimator.ofFloat(iv, "scaleX", 1.15f, 1.0f);
                        ObjectAnimator scaleYDown = ObjectAnimator.ofFloat(iv, "scaleY", 1.15f, 1.0f);
                        scaleXDown.setDuration(150);
                        scaleYDown.setDuration(150);
                        AnimatorSet bounceSet = new AnimatorSet();
                        bounceSet.play(scaleXDown).after(scaleXUp);
                        bounceSet.play(scaleYDown).after(scaleYUp);
                        bounceSet.start();
                    });
                }

                flFurnitureLayer.addView(iv);
                placedCount++;
            }
        }
    }

    private int getFurnitureIcon(int type) {
        switch (type) {
            case Furniture.TYPE_BED: return R.drawable.fur_bed;
            case Furniture.TYPE_FOOD_BOWL: return R.drawable.fur_bowl_simple;
            case Furniture.TYPE_TOY: return R.drawable.fur_tree;
            case Furniture.TYPE_DECORATION: return R.drawable.fur_rug;
            case Furniture.TYPE_HOUSE: return R.drawable.fur_house;
            default: return R.drawable.ic_furniture;
        }
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }

    private void updateComfort() {
        if (gameData == null || mainCat == null) return;
        int comfort = 0;
        for (Furniture f : gameData.getFurnituresForCat(mainCat.getId())) {
            if (f.isPlaced()) comfort += f.getComfortBonus();
        }
        // Comfort is calculated but no longer displayed separately;
        // stats are shown via progress bars in the top bar.
    }

    private void startCatWalkAnimation() {
        catWalkRunnable = new Runnable() {
            @Override
            public void run() {
                if (ivMainCat == null) return;
                if (walkingRight) {
                    catX += WALK_SPEED;
                    if (catX >= WALK_RANGE) {
                        walkingRight = false;
                        ivMainCat.setScaleX(-1f); // flip left
                    }
                } else {
                    catX -= WALK_SPEED;
                    if (catX <= -WALK_RANGE) {
                        walkingRight = true;
                        ivMainCat.setScaleX(1f); // flip right
                    }
                }
                ivMainCat.setTranslationX(dpToPx((int) catX));
                // subtle bounce while walking
                ivMainCat.setTranslationY((float) Math.sin(catX * 0.1) * 4f);
                // Sync decoration positions with cat movement
                for (ImageView dv : decorationViews) {
                    dv.setTranslationX(dpToPx((int) catX));
                    dv.setTranslationY((float) Math.sin(catX * 0.1) * 4f);
                }
                handler.postDelayed(this, 30);
            }
        };
        handler.postDelayed(catWalkRunnable, 30);
    }

    private void showHeartEffect() {
        ImageView heart = new ImageView(this);
        heart.setImageResource(android.R.drawable.btn_star_big_on);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(40, 40);
        params.setMargins(dpToPx(140), dpToPx(200), 0, 0);
        heart.setLayoutParams(params);
        flRoom.addView(heart);
        heart.animate().translationYBy(-60f).alpha(0f).setDuration(800).withEndAction(() -> flRoom.removeView(heart)).start();
    }

    private void showEatEffect() {
        ImageView food = new ImageView(this);
        food.setImageResource(R.drawable.ic_food);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(30, 30);
        params.setMargins(dpToPx(150), dpToPx(220), 0, 0);
        food.setLayoutParams(params);
        flRoom.addView(food);
        food.animate().scaleX(1.5f).scaleY(1.5f).alpha(0f).setDuration(600).withEndAction(() -> flRoom.removeView(food)).start();
    }

    private void showJumpEffect() {
        ivMainCat.animate().translationYBy(-40f).setDuration(200)
            .withEndAction(() -> ivMainCat.animate().translationYBy(40f).setDuration(200).start())
            .start();
    }

    // ===== Cat Petting Interaction =====

    private void handleShortTap(MotionEvent event) {
        if (mainCat == null || gameData == null) return;
        SoundManager.getInstance().playClick();
        float relY = event.getY() / ivMainCat.getHeight();
        float relX = event.getX() / ivMainCat.getWidth();

        int bond = gameData.getBondLevel();
        gameData.incrementBond(1);
        gameData.incrementTotalPet();

        // Reset teasing if not consecutive
        long now = System.currentTimeMillis();
        if (now - lastTeaseTime > TEASE_COOLDOWN) teaseCount = 0;
        lastTeaseTime = now;

        if (relY > 0.8f && relX > 0.5f) {
            // ── Tail touch → teasing ─────────────────────────────
            teaseCount++;
            if (teaseCount >= TEASE_THRESHOLD) {
                // Too many teases → angry!
                triggerAngryReaction();
                return;
            } else if (teaseCount >= 2) {
                // Getting annoyed
                String[] reactions = {"喵嗷！别闹！", "嘶——", "尾巴竖起来了…"};
                showReactionBubble(reactions[random.nextInt(reactions.length)], 0xFFFF5722);
                showFrightEffect();
                ivMainCat.setScaleX(-1f); // turn away
                handler.postDelayed(() -> ivMainCat.setScaleX(1f), 1500);
            } else {
                String[] reactions = {"喵！！炸毛了！", "嘶—别碰尾巴！", "喵嗷！"};
                showReactionBubble(reactions[random.nextInt(reactions.length)], 0xFFF44336);
                showFrightEffect();
            }
        } else if (relY < 0.3f) {
            // ── Head area → happy ─────────────────────────────
            teaseCount = 0; // petting head calms cat down
            setMood(CatMood.HAPPY);
            String[] reactions;
            if (bond >= 60) reactions = new String[]{"呼噜呼噜~ 好舒服！", "蹭蹭你的手~", "眯眼享受中…", "用头蹭你~"};
            else if (bond >= 30) reactions = new String[]{"呼噜呼噜~", "蹭蹭你的手~", "喵呜~ 好舒服", "眯眼享受中…"};
            else reactions = new String[]{"呼噜呼噜~", "喵？", "蹭蹭你的手~", "有点害羞…"};
            String reaction = reactions[random.nextInt(reactions.length)];
            showReactionBubble(reaction, 0xFFE91E63);
            showHeartEffect();
            mainCat.addHappiness(bond >= 40 ? 4 : 2);
            updateCatDisplay();
        } else if (relY < 0.7f) {
            // ── Middle → body/belly ─────────────────────────────
            teaseCount = 0;
            if (relX < 0.5f) {
                setMood(CatMood.PLAYFUL);
                String[] reactions = {"蹭蹭~", "翻肚皮给你摸~", "咕噜咕噜~"};
                showReactionBubble(reactions[random.nextInt(reactions.length)], 0xFF9C27B0);
                showStarEffect();
                mainCat.addHappiness(bond >= 40 ? 3 : 1);
            } else {
                setMood(CatMood.LAZY);
                String[] reactions = {"喵呜~", "不想动…", "再摸摸~", "尾巴摇了摇"};
                showReactionBubble(reactions[random.nextInt(reactions.length)], 0xFFFF9800);
                showStarEffect();
                mainCat.addHappiness(bond >= 40 ? 3 : 1);
            }
            updateCatDisplay();
        } else {
            // ── Bottom chin area ─────────────────────────────
            teaseCount = 0;
            setMood(CatMood.WRONGED);
            String[] reactions = {"舔舔你的手~", "蹭下巴~ 好舒服", "喵喵~"};
            showReactionBubble(reactions[random.nextInt(reactions.length)], 0xFF4CAF50);
            showSparkleEffect();
            mainCat.addHappiness(bond >= 40 ? 5 : 3);
            updateCatDisplay();
        }
        SaveManager.getInstance().saveGameData(gameData);
    }

    // ── Long-press purring effect ───────────────────────────────────────
    private View purringView;
    private boolean purringVisible = false;

    private void showPurringEffect() {
        if (purringVisible) return; // already showing
        purringVisible = true;
        isSleepyEyes = true;

        // ── Squinting eyes: gently squish cat vertically ────────────
        ivMainCat.animate().scaleY(0.75f).setDuration(1500).start();

        // Create floating text "呼呼呼" near cat
        TextView tvPurr = new TextView(this);
        tvPurr.setText("\u547C\u547C\u547C");
        tvPurr.setTextSize(18);
        tvPurr.setTextColor(0xFFFFFFFF);
        tvPurr.setBackgroundColor(0xCCFF69B4);
        tvPurr.setPadding(dpToPx(10), dpToPx(6), dpToPx(10), dpToPx(6));
        tvPurr.setElevation(6f);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM;
        params.setMargins(dpToPx(130), dpToPx(180), 0, 0);
        tvPurr.setLayoutParams(params);

        flRoom.addView(tvPurr);
        purringView = tvPurr;

        // Pulse animation
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(tvPurr, "scaleX", 1f, 1.15f);
        scaleX.setDuration(350);
        scaleX.setRepeatMode(ObjectAnimator.REVERSE);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(tvPurr, "scaleY", 1f, 1.25f);
        scaleY.setDuration(350);
        scaleY.setRepeatMode(ObjectAnimator.REVERSE);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(scaleX, scaleY);
        set.start();

        // Also vibrate for haptic feedback
        try { android.os.Vibrator vib = (android.os.Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null) vib.vibrate(30); } catch (Exception ignored) {}
    }

    private void stopPurringEffect() {
        if (!purringVisible) return;
        purringVisible = false;
        isSleepyEyes = false;
        // Restore cat eyes (scale back to normal)
        ivMainCat.animate().scaleY(1f).scaleX(1f).setDuration(400).start();
        if (purringView != null && purringView.getParent() != null) {
            purringView.animate().scaleX(0f).scaleY(0f).alpha(0f).setDuration(200)
                    .withEndAction(() -> flRoom.removeView(purringView)).start();
        }
        pressHandler.removeCallbacksAndMessages(pressRunnable);
    }

    // ── Double-tap: laser pointer play ───────────────────────────────────────
    private void triggerLaserPlay() {
        if (mainCat == null || gameData == null) return;
        // Cat chases the laser dot
        final ImageView laserDot = new ImageView(this);
        laserDot.setImageResource(android.R.drawable.btn_star_big_on);  // reuse system drawable as small dot
        laserDot.setColorFilter(0xFFFF0000); // red laser color
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(16, 16);
        lp.gravity = Gravity.CENTER | Gravity.TOP;
        lp.setMargins(0, dpToPx(20), 0, 0);
        laserDot.setLayoutParams(lp);
        flRoom.addView(laserDot);

        // Laser moves in a figure-8 / circle pattern
        long duration = 800;
        float cx = 120f, cy = 70f, radius = 60f;

        Runnable laserStep = () -> {
            double angle = System.currentTimeMillis() % 3600 / 180.0 * Math.PI;
            float nx = cx + (float)(Math.cos(angle) * radius);
            float ny = cy + (float)(Math.sin(angle) * radius * 0.7f);
            laserDot.setTranslationX(dpToPx((int)nx));
            laserDot.setTranslationY(dpToPx((int)ny));

            // Cat looks at laser and wiggles slightly
            ivMainCat.setRotation((float)((Math.cos(angle * 3) * 10)));
        };
        Handler lh = new Handler(Looper.getMainLooper());
        for (int i = 0; i < 12; i++) {
            lh.postDelayed(laserStep, i * duration / 12);
        }

        // Auto-remove after animation
        lh.postDelayed(() -> {
            laserDot.animate().alpha(0f).setDuration(200)
                    .withEndAction(() -> flRoom.removeView(laserDot)).start();
            ivMainCat.setRotation(0f);
        }, duration + 400);

        showReactionBubble("\uD83D\uDD34 \u6FC0\u5149\u6FC0\u5149\uFEF7! \u732B\u558A\u558A\u8DD1\u5148!", 0xFFFF5722);
        mainCat.addHappiness(8);
        updateCatDisplay();
        SaveManager.getInstance().saveGameData(gameData);
        lastInteractionTime = System.currentTimeMillis();
        if (isLonely) { isLonely = false; updateMoodIndicator(); }
        setMood(CatMood.PLAYFUL);
    }

    // ── Cat follows touch on room floor ──────────────────────────────────────
    private void startFollowingTouch() {
        if (isFollowingTouch) return;
        isFollowingTouch = true;
        followHandler.removeCallbacksAndMessages(followRunnable);

        followRunnable = () -> {
            if (!isFollowingTouch || isEditMode || mainCat == null) {
                stopFollowingTouch(); return;
            }
            float targetX = touchTargetX * WALK_RANGE; // map -0.5..0.5 to walk range
            float step = Math.max(1f, (targetX - catX) * 0.08f); // faster when far
            catX += step;
            if (Math.abs(catX - targetX) < 2f) catX = targetX; // arrived

            ivMainCat.setTranslationX(dpToPx((int)catX));
            ivMainCat.setScaleX(catX >= 0 ? 1f : -1f);
            // Subtle bounce while moving
            ivMainCat.setTranslationY((float)Math.sin(catX * 0.15) * 5f);
            followHandler.postDelayed(followRunnable, 33);
        };
        followHandler.postDelayed(followRunnable, 16);
    }

    private void stopFollowingTouch() {
        isFollowingTouch = false;
        followHandler.removeCallbacksAndMessages(followRunnable);
    }

    private void showReactionBubble(String text, int color) {
        // Remove previous bubble
        View oldBubble = flRoom.findViewWithTag("reaction_bubble");
        if (oldBubble != null) flRoom.removeView(oldBubble);

        TextView tv = new TextView(this);
        tv.setTag("reaction_bubble");
        tv.setText(text);
        tv.setTextSize(14);
        tv.setTextColor(0xFFFFFFFF);
        tv.setBackgroundColor(color);
        tv.setPadding(dpToPx(10), dpToPx(4), dpToPx(10), dpToPx(4));
        tv.setElevation(4f);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.CENTER_HORIZONTAL | Gravity.TOP;
        params.setMargins(0, dpToPx(30), 0, 0);
        tv.setLayoutParams(params);

        flRoom.addView(tv);
        tv.animate().translationYBy(-30f).alpha(0f).setDuration(1500)
                .withEndAction(() -> flRoom.removeView(tv)).start();
    }

    private void showStarEffect() {
        for (int i = 0; i < 3; i++) {
            ImageView star = new ImageView(this);
            star.setImageResource(android.R.drawable.btn_star_big_on);
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(28, 28);
            int offsetX = dpToPx(120 + random.nextInt(60));
            int offsetY = dpToPx(160 + random.nextInt(40));
            params.setMargins(offsetX, offsetY, 0, 0);
            star.setLayoutParams(params);
            flRoom.addView(star);
            float dx = (random.nextFloat() - 0.5f) * 60f;
            star.animate().translationYBy(-50f - random.nextFloat() * 30f)
                    .translationXBy(dx).alpha(0f).setDuration(900 + i * 200)
                    .withEndAction(() -> flRoom.removeView(star)).start();
        }
    }

    private void showSparkleEffect() {
        int[] colors = {0xFFFFD700, 0xFFFF69B4, 0xFF00BFFF, 0xFF7CFC00};
        for (int i = 0; i < 4; i++) {
            ImageView dot = new ImageView(this);
            dot.setImageResource(android.R.drawable.ic_menu_info_details);
            dot.setColorFilter(colors[i]);
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(20, 20);
            int offsetX = dpToPx(125 + random.nextInt(50));
            int offsetY = dpToPx(170 + random.nextInt(30));
            params.setMargins(offsetX, offsetY, 0, 0);
            dot.setLayoutParams(params);
            flRoom.addView(dot);
            float dx = (random.nextFloat() - 0.5f) * 80f;
            float dy = -40f - random.nextFloat() * 50f;
            dot.animate().translationXBy(dx).translationYBy(dy).alpha(0f)
                    .setDuration(800 + i * 150)
                    .withEndAction(() -> flRoom.removeView(dot)).start();
        }
    }

    private void showFrightEffect() {
        // Cat shakes and jumps
        ivMainCat.animate().translationXBy(-8f).setDuration(50)
                .withEndAction(() -> ivMainCat.animate().translationXBy(16f).setDuration(50)
                        .withEndAction(() -> ivMainCat.animate().translationXBy(-16f).setDuration(50)
                                .withEndAction(() -> ivMainCat.animate().translationXBy(8f).setDuration(50)
                                        .start()).start()).start()).start();
        // Small jump
        ivMainCat.animate().translationYBy(-25f).setDuration(150)
                .withEndAction(() -> ivMainCat.animate().translationYBy(25f).setDuration(150).start())
                .start();
    }

    // ===== Cat Emotion System =====

    private void setMood(CatMood mood) {
        if (currentMood == mood) return;
        currentMood = mood;
        updateMoodIndicator();
        // Auto-decay mood back to happy after some time
        if (moodHandler != null) {
            moodHandler.removeCallbacks(moodDecayRunnable);
        }
        if (mood != CatMood.HAPPY && mood != CatMood.ANGRY) {
            moodDecayRunnable = () -> setMood(CatMood.HAPPY);
            moodHandler.postDelayed(moodDecayRunnable, 8000); // 8s decay
        }
    }

    private void updateMoodIndicator() {
        if (flRoom == null) return;
        // Remove old indicator
        View old = flRoom.findViewWithTag("mood_indicator");
        if (old != null) flRoom.removeView(old);

        String emoji;
        int bgColor;
        switch (currentMood) {
            case HAPPY:  emoji = "\uD83D\uDE38"; bgColor = 0xCCFF69B4; break;
            case LAZY:   emoji = "\uD83D\uDE34"; bgColor = 0xCC9E9E9E; break;
            case PLAYFUL: emoji = "\uD83D\uDE3C"; bgColor = 0xCCFF9800; break;
            case WRONGED: emoji = "\uD83D\uDE3F"; bgColor = 0xCC42A5F5; break;
            case ANGRY:  emoji = "\uD83D\uDE3E"; bgColor = 0xCCF44336; break;
            default:     emoji = "\uD83D\uDC31"; bgColor = 0xCCFF69B4; break;
        }

        if (isLonely) {
            emoji = "\uD83D\uDE3F\uD83D\uDE4F";
            bgColor = 0xCC7B1FA2;
        }
        if (isAngry) {
            emoji = "\uD83D\uDE3E\uD83D\uDCA2";
            bgColor = 0xCCD32F2F;
        }

        TextView tv = new TextView(this);
        tv.setTag("mood_indicator");
        tv.setText(emoji);
        tv.setTextSize(22);
        tv.setPadding(dpToPx(6), dpToPx(3), dpToPx(6), dpToPx(3));
        tv.setBackgroundColor(bgColor);
        tv.setElevation(8f);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.CENTER_HORIZONTAL;
        params.setMargins(0, dpToPx(50), 0, 0);
        tv.setLayoutParams(params);
        tv.setAlpha(0f);
        flRoom.addView(tv);
        tv.animate().alpha(1f).setDuration(300).start();

        moodIndicatorView = tv;
    }

    private void triggerAngryReaction() {
        if (ivMainCat == null) return;
        isAngry = true;
        setMood(CatMood.ANGRY);
        teaseCount = 0;

        // Angry reactions pool
        String[] angryTexts = {
            "\u6EE1\uD83D\uDE3E \u4E0D\u7406\u4F60\u4E86\uFF01",
            "\uD83D\uDCA2 \u8BA8\u538C\uFF01\u8D70\u5F00\uFF01",
            "\uD83D\uDE3E \u54FC\uFF01\u522B\u78B0\u6211\uFF01",
            "\uD83D\uDCA2 \u70B8\u6BDB\u4E86\uFF01\u6C14\u6B7B\u4E86\uFF01",
        };
        showReactionBubble(angryTexts[random.nextInt(angryTexts.length)], 0xFFD32F2F);

        // Puff up fur effect (scale up + shake)
        ivMainCat.animate().scaleX(1.3f).scaleY(1.3f).setDuration(200)
                .withEndAction(() -> ivMainCat.animate().scaleX(1.0f).scaleY(1.0f).setDuration(200).start()).start();
        // Turn away: flip + translate
        ivMainCat.setScaleX(-1f);
        ivMainCat.animate().translationXBy(dpToPx(-30)).setDuration(400).start();
        showFrightEffect();

        // Auto-recover after 5 seconds
        moodHandler.postDelayed(() -> {
            if (isAngry) {
                isAngry = false;
                ivMainCat.setScaleX(1f);
                ivMainCat.animate().translationX(0f).setDuration(600).start();
                setMood(CatMood.WRONGED);
                moodHandler.postDelayed(() -> setMood(CatMood.HAPPY), 6000);
            }
        }, 5000);
    }

    // ===== Idle Check: loneliness behavior =====

    private void startIdleCheck() {
        handler.removeCallbacks(idleCheckRunnable);
        idleCheckRunnable = () -> {
            if (mainCat == null || gameData == null || thoughtBubble != null || isLonely || isAngry) {
                handler.postDelayed(idleCheckRunnable, 5000);
                return;
            }
            long idleTime = System.currentTimeMillis() - lastInteractionTime;
            if (idleTime > IDLE_LAZY_THRESHOLD && currentMood == CatMood.HAPPY) {
                setMood(CatMood.LAZY);
            }
            if (idleTime > IDLE_LONELY_THRESHOLD && !isLonely) {
                triggerLonelyBehavior();
            }
            handler.postDelayed(idleCheckRunnable, 3000);
        };
        handler.postDelayed(idleCheckRunnable, IDLE_LAZY_THRESHOLD);
    }

    private void triggerLonelyBehavior() {
        if (ivMainCat == null) return;
        isLonely = true;
        setMood(CatMood.WRONGED);
        updateMoodIndicator();

        // Cat moves to left edge (door area) and meows
        ivMainCat.setScaleX(-1f);
        ivMainCat.animate().translationX(dpToPx(-60)).setDuration(800).start();

        // Meow callout with pulsing animation
        String[] lonelyCalls = {
            "\uD83D\uDE3F \u55B5\u55B5\u2026\u2026\u4F60\u5728\u54EA\uFF1F",
            "\uD83D\uDE3F \u55B5\uFF5E\u55B5\uFF5E\u55B5\uFF5E\u2026\u2026",
            "\uD83D\uDE3F \u4E0D\u8981\u4E22\u4E0B\u6211\u2026\u2026",
            "\uD83D\uDE3F \u55B5\u2026\u2026\u597D\u5BC2\u5BDE\u2026\u2026",
            "\uD83D\uDE3F \u6765\u966A\u6211\u73A9\u561B\uFF01",
        };
        String call = lonelyCalls[random.nextInt(lonelyCalls.length)];

        View oldCallout = flRoom.findViewWithTag("lonely_callout");
        if (oldCallout != null) flRoom.removeView(oldCallout);

        TextView tvCallout = new TextView(this);
        tvCallout.setTag("lonely_callout");
        tvCallout.setText(call);
        tvCallout.setTextSize(14);
        tvCallout.setTextColor(0xFFFFFFFF);
        tvCallout.setBackgroundColor(0xCC7B1FA2);
        tvCallout.setPadding(dpToPx(12), dpToPx(6), dpToPx(12), dpToPx(6));
        tvCallout.setElevation(6f);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.CENTER_HORIZONTAL;
        params.setMargins(0, dpToPx(20), 0, 0);
        tvCallout.setLayoutParams(params);

        flRoom.addView(tvCallout);

        // Pulsing animation
        ObjectAnimator sx = ObjectAnimator.ofFloat(tvCallout, "scaleX", 0.9f, 1.1f);
        sx.setDuration(600); sx.setRepeatMode(ObjectAnimator.REVERSE); sx.setRepeatCount(ObjectAnimator.INFINITE);
        ObjectAnimator sy = ObjectAnimator.ofFloat(tvCallout, "scaleY", 0.9f, 1.1f);
        sy.setDuration(600); sy.setRepeatMode(ObjectAnimator.REVERSE); sy.setRepeatCount(ObjectAnimator.INFINITE);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(sx, sy);
        set.start();

        // Auto-restore after 12 seconds if still ignored
        handler.postDelayed(() -> {
            View c = flRoom.findViewWithTag("lonely_callout");
            if (c != null) {
                c.animate().alpha(0f).setDuration(500)
                        .withEndAction(() -> flRoom.removeView(c)).start();
            }
            if (isLonely) {
                ivMainCat.animate().translationX(0f).setDuration(800).start();
                ivMainCat.setScaleX(1f);
                updateMoodIndicator();
            }
        }, 12000);
    }

    // ===== Random Cat Events =====

    private void startRandomCatEvents() {
        handler.removeCallbacks(randomEventRunnable);
        int delay = EVENT_MIN_DELAY + random.nextInt(EVENT_MAX_DELAY - EVENT_MIN_DELAY);
        randomEventRunnable = () -> {
            if (mainCat != null && thoughtBubble == null) {
                triggerRandomCatEvent();
            }
            // Schedule next event
            int nextDelay = EVENT_MIN_DELAY + random.nextInt(EVENT_MAX_DELAY - EVENT_MIN_DELAY);
            handler.postDelayed(randomEventRunnable, nextDelay);
        };
        handler.postDelayed(randomEventRunnable, delay);
    }

    private void triggerRandomCatEvent() {
        if (mainCat == null || gameData == null) return;
        String[] event = CAT_EVENTS[random.nextInt(CAT_EVENTS.length)];
        String emoji = event[0];
        String name = event[1];
        currentEventRewardType = event[2];
        currentEventRewardAmount = Integer.parseInt(event[3]);

        showThoughtBubble(emoji, name);

        // Cat does a little animation
        if ("追蝴蝶".equals(name) || "玩落叶".equals(name)) {
            // Run animation
            ivMainCat.animate().translationXBy(dpToPx(20)).setDuration(200)
                    .withEndAction(() -> ivMainCat.animate().translationXBy(dpToPx(-40)).setDuration(300)
                            .withEndAction(() -> ivMainCat.animate().translationXBy(dpToPx(20)).setDuration(200).start()).start()).start();
        } else if ("打滚".equals(name) || "伸懒腰".equals(name) || "晒太阳".equals(name)) {
            // Stretch/roll
            ivMainCat.animate().scaleX(1.15f).setDuration(300)
                    .withEndAction(() -> ivMainCat.animate().scaleX(1f).setDuration(300).start()).start();
        } else if ("舔毛".equals(name) || "蹭你".equals(name)) {
            // Little wiggle
            ivMainCat.animate().translationYBy(-10f).setDuration(150)
                    .withEndAction(() -> ivMainCat.animate().translationYBy(10f).setDuration(150).start()).start();
        }
    }

    private void showThoughtBubble(String emoji, String text) {
        dismissThoughtBubble();

        LinearLayout bubble = new LinearLayout(this);
        bubble.setOrientation(LinearLayout.HORIZONTAL);
        bubble.setGravity(Gravity.CENTER_VERTICAL);
        bubble.setBackgroundColor(0xCCFFFFFF);
        bubble.setPadding(dpToPx(12), dpToPx(6), dpToPx(12), dpToPx(6));
        bubble.setElevation(6f);
        bubble.setTag("thought_bubble");

        TextView tvEmoji = new TextView(this);
        tvEmoji.setText(emoji);
        tvEmoji.setTextSize(20);
        bubble.addView(tvEmoji);

        TextView tvText = new TextView(this);
        tvText.setText(text);
        tvText.setTextSize(14);
        tvText.setTextColor(0xFF5D4037);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        textParams.setMarginStart(dpToPx(6));
        tvText.setLayoutParams(textParams);
        bubble.addView(tvText);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.CENTER_HORIZONTAL;
        params.setMargins(0, dpToPx(10), 0, 0);
        bubble.setLayoutParams(params);

        // Pulsing animation to attract attention
        bubble.setScaleX(0f);
        bubble.setScaleY(0f);
        bubble.setAlpha(0f);

        flRoom.addView(bubble);
        thoughtBubble = bubble;

        bubble.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(300).start();

        // Auto-dismiss after 10 seconds if not tapped
        handler.postDelayed(() -> {
            if (thoughtBubble == bubble) {
                dismissThoughtBubble();
            }
        }, 10000);
    }

    private void dismissThoughtBubble() {
        if (thoughtBubble != null) {
            View b = thoughtBubble;
            thoughtBubble = null;
            b.animate().scaleX(0f).scaleY(0f).alpha(0f).setDuration(200)
                    .withEndAction(() -> flRoom.removeView(b)).start();
        }
        currentEventRewardType = null;
        currentEventRewardAmount = 0;
    }

    private void handleEventReward() {
        if (mainCat == null || gameData == null) return;
        SoundManager.getInstance().playClick();
        String rewardType = currentEventRewardType;
        int rewardAmount = currentEventRewardAmount;

        dismissThoughtBubble();

        if ("coins".equals(rewardType)) {
            gameData.addCoins(rewardAmount);
            showReactionBubble("+" + rewardAmount + "金币!", 0xFFFFD700);
        } else if ("happiness".equals(rewardType)) {
            mainCat.addHappiness(rewardAmount);
            showReactionBubble("快乐+" + rewardAmount + "!", 0xFFE91E63);
            showHeartEffect();
        } else if ("cleanliness".equals(rewardType)) {
            mainCat.addCleanliness(rewardAmount);
            showReactionBubble("清洁+" + rewardAmount + "!", 0xFF00897B);
        }

        updateCatDisplay();
        updateComfort();
        SaveManager.getInstance().saveGameData(gameData);
    }

    @Override
    protected void onPause() {
        super.onPause();
        SoundManager.getInstance().pauseBgm();
        handler.removeCallbacks(catWalkRunnable);
        handler.removeCallbacks(randomEventRunnable);
        handler.removeCallbacks(idleCheckRunnable);
        moodHandler.removeCallbacks(moodDecayRunnable);
        dismissThoughtBubble();
        SaveManager.getInstance().saveGameData(gameData);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 刷新游戏数据（从商店等页面返回后可能有新物品）
        gameData = SaveManager.getInstance().loadGameData();
        SoundManager.getInstance().syncBgmState(gameData);
        SoundManager.getInstance().resumeBgm();
        if (catWalkRunnable != null) {
            handler.postDelayed(catWalkRunnable, 30);
        }
        startRandomCatEvents();
        startIdleCheck();
        lastInteractionTime = System.currentTimeMillis();
        if (isLonely) { isLonely = false; updateMoodIndicator(); }
        // Re-check cats list (new cats may have been added from encyclopedia)
        List<Cat> cats = gameData.getCats();
        if (!cats.isEmpty()) {
            if (mainCat == null || !cats.contains(mainCat)) {
                currentCatIndex = 0;
                mainCat = cats.get(0);
            }
            // Ensure index is valid
            if (currentCatIndex >= cats.size()) {
                currentCatIndex = cats.size() - 1;
            }
            mainCat = cats.get(currentCatIndex);
            mainCat.updateStatusOverTime();
            updateCatDisplay();
        }
        refreshSwitcherVisibility();
        renderFurniture2D();
        renderDecorations();
        updateComfort();
        updateActionLimits();
        checkNewCatWelcome();
    }

    private void checkNewCatWelcome() {
        String pendingName = gameData.getPendingNewCatName();
        if (pendingName != null && !pendingName.isEmpty()) {
            gameData.clearPendingNewCatName();
            SaveManager.getInstance().saveGameData(gameData);

            // Find the new cat to show its image
            int newCatImage = 0;
            for (int i = gameData.getCats().size() - 1; i >= 0; i--) {
                Cat c = gameData.getCats().get(i);
                if (c.getName().equals(pendingName.split("\\(")[0].trim())) {
                    newCatImage = c.getResId();
                    break;
                }
            }

            LinearLayout dialogLayout = new LinearLayout(this);
            dialogLayout.setOrientation(LinearLayout.VERTICAL);
            dialogLayout.setGravity(android.view.Gravity.CENTER);
            dialogLayout.setPadding(24, 24, 24, 16);

            ImageView ivNewCat = new ImageView(this);
            ivNewCat.setImageResource(newCatImage);
            LinearLayout.LayoutParams imgParams = new LinearLayout.LayoutParams(
                    dpToPx(100), dpToPx(100));
            imgParams.gravity = android.view.Gravity.CENTER;
            ivNewCat.setLayoutParams(imgParams);
            dialogLayout.addView(ivNewCat);

            TextView tvWelcome = new TextView(this);
            tvWelcome.setText(pendingName + " 来到了家园!");
            tvWelcome.setTextSize(16);
            tvWelcome.setTextColor(0xFF8B6914);
            tvWelcome.setGravity(android.view.Gravity.CENTER);
            LinearLayout.LayoutParams tvParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            tvParams.setMargins(0, 12, 0, 0);
            tvParams.gravity = android.view.Gravity.CENTER;
            tvWelcome.setLayoutParams(tvParams);
            dialogLayout.addView(tvWelcome);

            new AlertDialog.Builder(this)
                    .setTitle("\uD83C\uDF38 新猫咪加入!")
                    .setView(dialogLayout)
                    .setPositiveButton("欢迎!", null)
                    .setCancelable(false)
                    .show();
        }
    }

    // ===== Furniture Drag & Zoom Touch Listener =====
    private class FurnitureTouchListener implements View.OnTouchListener {
        private final Furniture furniture;
        private final ImageView imageView;
        private final int baseSize;
        private float downRawX, downRawY;
        private int downMarginLeft, downMarginTop;
        private ScaleGestureDetector scaleDetector;
        private boolean isScaling = false;
        private boolean hasMoved = false;
        private static final float CLICK_THRESHOLD = 10f; // px
        private static final int GRID_SIZE = GRID_SIZE_DP; // 8dp grid snap
        // Double-tap detection for rotation
        private long lastDownTime = 0;
        private static final long DOUBLE_TAP_WINDOW = 350; // ms

        FurnitureTouchListener(Furniture f, ImageView iv, int baseSize) {
            this.furniture = f;
            this.imageView = iv;
            this.baseSize = baseSize;
            this.scaleDetector = new ScaleGestureDetector(CatHomeActivity.this,
                    new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                        @Override
                        public boolean onScale(ScaleGestureDetector detector) {
                            float factor = detector.getScaleFactor();
                            float newScale = furniture.getScale() * factor;
                            // Clamp scale between 0.5x and 3.0x
                            newScale = Math.max(0.5f, Math.min(3.0f, newScale));
                            furniture.setScale(newScale);
                            int newSize = (int) (baseSize * newScale);
                            FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) imageView.getLayoutParams();
                            p.width = dpToPx(newSize);
                            p.height = dpToPx(newSize);
                            imageView.setLayoutParams(p);
                            return true;
                        }
                    });
        }

        @Override
        public boolean onTouch(View v, MotionEvent event) {
            // Let scale detector handle multi-touch first
            scaleDetector.onTouchEvent(event);

            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    isScaling = false;
                    hasMoved = false;
                    downRawX = event.getRawX();
                    downRawY = event.getRawY();
                    FrameLayout.LayoutParams pDown = (FrameLayout.LayoutParams) imageView.getLayoutParams();
                    downMarginLeft = pDown.leftMargin;
                    downMarginTop = pDown.topMargin;
                    editingFurniture = furniture;
                    editingView = imageView;

                    // Double-tap detection for rotation
                    long now = System.currentTimeMillis();
                    if (now - lastDownTime < DOUBLE_TAP_WINDOW) {
                        // Double-tap: rotate 90°
                        lastDownTime = 0;
                        furniture.setRotation(furniture.getRotation() + 90);
                        imageView.setRotation(furniture.getRotation());
                        SoundManager.getInstance().playClick();
                        Toast.makeText(CatHomeActivity.this,
                                "旋转: " + (furniture.getRotation() % 360) + "°", Toast.LENGTH_SHORT).show();
                    } else {
                        lastDownTime = now;
                    }
                    break;

                case MotionEvent.ACTION_MOVE:
                    if (scaleDetector.isInProgress()) {
                        isScaling = true;
                        break;
                    }
                    if (isScaling) break;

                    float deltaX = event.getRawX() - downRawX;
                    float deltaY = event.getRawY() - downRawY;
                    if (Math.abs(deltaX) > CLICK_THRESHOLD || Math.abs(deltaY) > CLICK_THRESHOLD) {
                        hasMoved = true;
                    }

                    int newLeft = downMarginLeft + (int) deltaX;
                    int newTop = downMarginTop + (int) deltaY;

                    // Keep within room bounds (roughly)
                    int roomW = flFurnitureLayer.getWidth();
                    int roomH = flFurnitureLayer.getHeight();
                    int viewW = imageView.getWidth();
                    int viewH = imageView.getHeight();
                    if (roomW > 0 && roomH > 0) {
                        newLeft = Math.max(0, Math.min(newLeft, roomW - viewW));
                        newTop = Math.max(0, Math.min(newTop, roomH - viewH));
                    }

                    // Snap to grid (8dp)
                    float density = getResources().getDisplayMetrics().density;
                    int gridPx = (int) (GRID_SIZE * density);
                    newLeft = Math.round((float) newLeft / gridPx) * gridPx;
                    newTop = Math.round((float) newTop / gridPx) * gridPx;

                    FrameLayout.LayoutParams pMove = (FrameLayout.LayoutParams) imageView.getLayoutParams();
                    pMove.setMargins(newLeft, newTop, 0, 0);
                    imageView.setLayoutParams(pMove);

                    // Save position in dp
                    furniture.setPosX((int) (newLeft / density));
                    furniture.setPosY((int) (newTop / density));
                    break;

                case MotionEvent.ACTION_UP:
                    if (isEditMode && !hasMoved && !isScaling) {
                        // Single click in edit mode: recycle furniture
                        recycleFurniture(furniture);
                    }
                    // fall through
                case MotionEvent.ACTION_CANCEL:
                    editingFurniture = null;
                    editingView = null;
                    break;
            }
            return true;
        }
    }

    private void recycleFurniture(Furniture furniture) {
        if (furniture == null) return;
        SoundManager.getInstance().playClick();
        furniture.setPlaced(false);
        furniture.setPosX(0);
        furniture.setPosY(0);
        furniture.setScale(1.0f);
        furniture.setRotation(0);
        SaveManager.getInstance().saveGameData(gameData);
        renderFurniture2D();
        updateComfort();
        Toast.makeText(this, "已回收「" + furniture.getName() + "」", Toast.LENGTH_SHORT).show();
    }

    // ===== Wardrobe: opens DecorationEditActivity =====

    private void setupWardrobeButton() {
        btnWardrobe.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            Intent intent = new Intent(CatHomeActivity.this, DecorationEditActivity.class);
            startActivityForResult(intent, 100);
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == RESULT_OK) {
            // Reload data and re-render decorations
            gameData = SaveManager.getInstance().loadGameData();
            renderDecorations();
            // Re-check cats list
            List<Cat> cats = gameData.getCats();
            if (!cats.isEmpty()) {
                if (currentCatIndex >= cats.size()) {
                    currentCatIndex = 0;
                }
                mainCat = cats.get(currentCatIndex);
                updateCatDisplay();
                renderDecorations();
            }
        }
    }

    // ===== Decoration rendering (read-only on home screen) =====

    private void renderDecorations() {
        if (flDecorationLayer == null || gameData == null) return;
        flDecorationLayer.removeAllViews();
        decorationViews.clear();
        if (mainCat == null) return;
        List<CatDecoration> decorations = gameData.getDecorationsForCat(mainCat.getId());
        for (CatDecoration deco : decorations) {
            for (CatDecoration.EquipInstance inst : deco.getEquipped()) {
                addDecorationView(deco, inst);
            }
        }
    }

    private void addDecorationView(CatDecoration deco, CatDecoration.EquipInstance inst) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(deco.getIconResId());

        float scale = inst.getScale();
        int size = dpToPx((int) (28 * scale));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(size, size);

        // Position relative to cat CENTER (matching editor's coordinate system)
        // ivMainCat is at bottom|center_horizontal, 100dp x 100dp, marginBottom=45dp
        flRoom.post(() -> {
            int catCenterX = flRoom.getWidth() / 2;
            int catBottom = flRoom.getHeight() - dpToPx(45);
            int catCenterY = catBottom - dpToPx(50); // center of 100dp cat

            int decoX = catCenterX + dpToPx((int) inst.getPosX()) - size / 2;
            int decoY = catCenterY + dpToPx((int) inst.getPosY()) - size / 2;
            params.setMargins(decoX, decoY, 0, 0);
            iv.setLayoutParams(params);
        });

        flDecorationLayer.addView(iv);
        decorationViews.add(iv);
    }
}
