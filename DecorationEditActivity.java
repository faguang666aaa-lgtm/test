package com.lovecat.game;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.lovecat.game.data.Cat;
import com.lovecat.game.data.CatDecoration;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.util.SoundManager;
import java.util.ArrayList;
import java.util.List;

public class DecorationEditActivity extends AppCompatActivity {

    private GameData gameData;
    private List<Cat> cats;
    private Cat selectedCat;
    private int selectedCatIndex = 0;
    private LinearLayout llCatList;
    private FrameLayout flCatDisplay;
    private FrameLayout flDecoLayer;
    private ImageView ivCat;
    private LinearLayout llDecoGrid;
    private LinearLayout llEquippedItems;
    private TextView tvSelectedCat;
    private TextView tvTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_decoration_edit);

        gameData = SaveManager.getInstance().loadGameData();
        cats = gameData.getCats();

        if (cats.isEmpty()) {
            Toast.makeText(this, "还没有猫咪，先去领养吧！", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Init views
        llCatList = findViewById(R.id.llCatList);
        flCatDisplay = findViewById(R.id.flCatDisplay);
        flDecoLayer = findViewById(R.id.flDecoLayer);
        ivCat = findViewById(R.id.ivCat);
        llDecoGrid = findViewById(R.id.llDecoGrid);
        llEquippedItems = findViewById(R.id.llEquippedItems);
        tvSelectedCat = findViewById(R.id.tvSelectedCat);
        tvTitle = findViewById(R.id.tvTitle);
        Button btnBack = findViewById(R.id.btnBack);
        Button btnSave = findViewById(R.id.btnSave);

        btnBack.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            SaveManager.getInstance().saveGameData(gameData);
            Toast.makeText(this, "装扮已保存！", Toast.LENGTH_SHORT).show();
            // Send result back so CatHomeActivity refreshes
            setResult(RESULT_OK);
            finish();
        });

        Button btnRecycle = findViewById(R.id.btnRecycle);
        btnRecycle.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            showRecycleDialog();
        });

        // Select first cat by default
        selectedCat = cats.get(0);
        updateCatDisplay();

        buildCatList();
        buildDecoGrid();
        updateEquippedBar();
    }

    // ===== Left Panel: Cat List =====

    private void buildCatList() {
        llCatList.removeAllViews();
        for (int i = 0; i < cats.size(); i++) {
            Cat cat = cats.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setGravity(Gravity.CENTER);
            row.setPadding(dpToPx(4), dpToPx(6), dpToPx(4), dpToPx(6));
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowParams.setMargins(0, dpToPx(2), 0, dpToPx(2));
            row.setLayoutParams(rowParams);

            ImageView ivIcon = new ImageView(this);
            ivIcon.setImageResource(cat.getResId());
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dpToPx(48), dpToPx(48));
            ivIcon.setLayoutParams(iconParams);
            row.addView(ivIcon);

            TextView tvName = new TextView(this);
            tvName.setText(cat.getName());
            tvName.setTextSize(10);
            tvName.setTextColor(0xFF3E2723);
            tvName.setGravity(Gravity.CENTER);
            tvName.setMaxLines(1);
            tvName.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(tvName);

            final int idx = i;
            row.setOnClickListener(v -> {
                SoundManager.getInstance().playClick();
                selectedCat = cats.get(idx);
                selectedCatIndex = idx;
                updateCatDisplay();
                buildDecoGrid();
                updateEquippedBar();
                highlightCatRow(idx);
            });

            if (i == selectedCatIndex) {
                row.setBackgroundColor(0xFFBCAAA4);
            }

            llCatList.addView(row);
        }
    }

    private void highlightCatRow(int index) {
        for (int i = 0; i < llCatList.getChildCount(); i++) {
            View child = llCatList.getChildAt(i);
            if (i == index) {
                child.setBackgroundColor(0xFFBCAAA4);
            } else {
                child.setBackgroundColor(Color.TRANSPARENT);
            }
        }
        tvSelectedCat.setText(cats.get(index).getName());
        tvTitle.setText("装饰编辑 - " + cats.get(index).getName());
    }

    // ===== Center: Cat Display =====

    private void updateCatDisplay() {
        if (selectedCat == null) return;
        ivCat.setImageResource(selectedCat.getResId());
        renderDecorationsOnCat();
    }

    private void renderDecorationsOnCat() {
        flDecoLayer.removeAllViews();
        if (selectedCat == null) return;

        List<CatDecoration> decorations = gameData.getDecorationsForCat(selectedCat.getId());
        for (CatDecoration deco : decorations) {
            for (CatDecoration.EquipInstance inst : deco.getEquipped()) {
                addDecoOverlay(deco, inst);
            }
        }
    }

    private void addDecoOverlay(CatDecoration deco, CatDecoration.EquipInstance inst) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(deco.getIconResId());

        float scale = inst.getScale();
        int size = dpToPx((int) (28 * scale));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(size, size);

        // Get cat image center
        flCatDisplay.post(() -> {
            int catCenterX = flCatDisplay.getWidth() / 2;
            int catCenterY = flCatDisplay.getHeight() / 2;
            int decoX = catCenterX + dpToPx((int) inst.getPosX()) - size / 2;
            int decoY = catCenterY + dpToPx((int) inst.getPosY()) - size / 2;
            params.setMargins(decoX, decoY, 0, 0);
            iv.setLayoutParams(params);
        });

        // Attach touch handler for drag, pinch-zoom, and long-press unequip
        iv.setTag(new DecoTag(deco, inst));
        iv.setOnTouchListener(new DecoOverlayTouchListener(deco, inst, iv));

        flDecoLayer.addView(iv);
    }

    /** Tag object to store decoration reference on the ImageView */
    private static class DecoTag {
        CatDecoration decoration;
        CatDecoration.EquipInstance instance;
        DecoTag(CatDecoration d, CatDecoration.EquipInstance i) {
            this.decoration = d;
            this.instance = i;
        }
    }

    /**
     * Find a per-cat decoration copy for the given template and selected cat
     * (without creating if missing). Returns null if no per-cat copy exists yet.
     */
    private CatDecoration findPerCatDecoration(CatDecoration template) {
        if (selectedCat == null) return null;
        String catId = selectedCat.getId();
        for (CatDecoration d : gameData.getAllDecorations()) {
            if (template.getId().equals(d.getId()) && catId.equals(d.getOwnerCatId())) {
                return d;
            }
        }
        return null;
    }

    /**
     * Find a per-cat decoration copy for the given template and selected cat.
     * Returns the per-cat copy if it exists, or creates one via cloneForCat if not.
     */
    private CatDecoration findOrCreatePerCatDecoration(CatDecoration template) {
        CatDecoration existing = findPerCatDecoration(template);
        if (existing != null) return existing;
        if (selectedCat == null) return template;
        String catId = selectedCat.getId();
        CatDecoration perCat = template.cloneForCat(catId);
        gameData.getAllDecorations().add(perCat);
        return perCat;
    }

    /** Touch listener for decoration overlays: drag, pinch-zoom, long-press to unequip */
    private class DecoOverlayTouchListener implements View.OnTouchListener {
        private final CatDecoration decoration;
        private final CatDecoration.EquipInstance instance;
        private final ImageView imageView;
        private float downRawX, downRawY;
        private int downMarginLeft, downMarginTop;
        private float downScale;
        private ScaleGestureDetector scaleDetector;
        private boolean isScaling = false;
        private boolean hasMoved = false;
        private long downTime;
        private static final float MOVE_THRESHOLD = 8f;
        private static final float MIN_SCALE = 0.3f;
        private static final float MAX_SCALE = 3.0f;

        DecoOverlayTouchListener(CatDecoration d, CatDecoration.EquipInstance i, ImageView iv) {
            this.decoration = d;
            this.instance = i;
            this.imageView = iv;
            this.scaleDetector = new ScaleGestureDetector(DecorationEditActivity.this,
                    new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                        @Override
                        public boolean onScaleBegin(ScaleGestureDetector detector) {
                            isScaling = true;
                            hasMoved = true;
                            return true;
                        }
                        @Override
                        public boolean onScale(ScaleGestureDetector detector) {
                            float factor = detector.getScaleFactor();
                            float newScale = instance.getScale() * factor;
                            newScale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, newScale));
                            instance.setScale(newScale);
                            int newSize = dpToPx((int) (28 * newScale));
                            FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) imageView.getLayoutParams();
                            int oldW = p.width;
                            int oldH = p.height;
                            int cx = p.leftMargin + oldW / 2;
                            int cy = p.topMargin + oldH / 2;
                            p.width = newSize;
                            p.height = newSize;
                            p.setMargins(cx - newSize / 2, cy - newSize / 2, 0, 0);
                            imageView.setLayoutParams(p);
                            return true;
                        }
                        @Override
                        public void onScaleEnd(ScaleGestureDetector detector) {
                            isScaling = false;
                        }
                    });
        }

        @Override
        public boolean onTouch(View v, MotionEvent event) {
            scaleDetector.onTouchEvent(event);

            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    isScaling = false;
                    hasMoved = false;
                    downTime = System.currentTimeMillis();
                    downRawX = event.getRawX();
                    downRawY = event.getRawY();
                    FrameLayout.LayoutParams pDown = (FrameLayout.LayoutParams) imageView.getLayoutParams();
                    downMarginLeft = pDown.leftMargin;
                    downMarginTop = pDown.topMargin;
                    downScale = instance.getScale();
                    break;

                case MotionEvent.ACTION_MOVE:
                    if (scaleDetector.isInProgress() || isScaling) break;

                    float deltaX = event.getRawX() - downRawX;
                    float deltaY = event.getRawY() - downRawY;
                    if (Math.abs(deltaX) > MOVE_THRESHOLD || Math.abs(deltaY) > MOVE_THRESHOLD) {
                        hasMoved = true;
                    }

                    int newLeft = downMarginLeft + (int) deltaX;
                    int newTop = downMarginTop + (int) deltaY;

                    // Constrain within cat display area
                    int catCenterX = flCatDisplay.getWidth() / 2;
                    int catCenterY = flCatDisplay.getHeight() / 2;
                    int rangeX = dpToPx(60);
                    int rangeY = dpToPx(70);
                    newLeft = Math.max(catCenterX - rangeX, Math.min(newLeft, catCenterX + rangeX));
                    newTop = Math.max(catCenterY - rangeY, Math.min(newTop, catCenterY + rangeY));

                    FrameLayout.LayoutParams pMove = (FrameLayout.LayoutParams) imageView.getLayoutParams();
                    pMove.setMargins(newLeft, newTop, 0, 0);
                    imageView.setLayoutParams(pMove);

                    // Update instance position (convert px offset from center to dp)
                    float density = getResources().getDisplayMetrics().density;
                    instance.setPosX((newLeft + pMove.width / 2 - catCenterX) / density);
                    instance.setPosY((newTop + pMove.height / 2 - catCenterY) / density);
                    break;

                case MotionEvent.ACTION_UP:
                    long duration = System.currentTimeMillis() - downTime;
                    if (!hasMoved && !isScaling && duration > 600) {
                        // Long press: unequip
                        showUnequipDialog(decoration, instance, imageView);
                    }
                    break;

                case MotionEvent.ACTION_CANCEL:
                    break;
            }
            return true;
        }
    }

    private void showUnequipDialog(CatDecoration deco, CatDecoration.EquipInstance inst, ImageView iv) {
        new AlertDialog.Builder(this)
                .setTitle("取下装饰")
                .setMessage("将「" + deco.getName() + "」收回衣柜？")
                .setPositiveButton("确定", (dialog, which) -> {
                    SoundManager.getInstance().playClick();
                    deco.getEquipped().remove(inst);
                    flDecoLayer.removeView(iv);
                    SaveManager.getInstance().saveGameData(gameData);
                    buildDecoGrid();
                    updateEquippedBar();
                    Toast.makeText(this, "已回收「" + deco.getName() + "」", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    // ===== Right Panel: Decoration Grid =====

    private void buildDecoGrid() {
        llDecoGrid.removeAllViews();

        List<CatDecoration> allDecorations = gameData.getDecorationTemplates();

        // 3 columns grid
        LinearLayout currentRow = null;
        for (int i = 0; i < allDecorations.size(); i++) {
            if (i % 3 == 0) {
                currentRow = new LinearLayout(this);
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                currentRow.setGravity(Gravity.CENTER);
                llDecoGrid.addView(currentRow);
            }

            CatDecoration deco = allDecorations.get(i);
            currentRow.addView(createDecoItem(deco));
        }
    }

    private View createDecoItem(CatDecoration deco) {
        CatDecoration perCat = findPerCatDecoration(deco);
        int available = perCat != null ? perCat.getAvailableCount() : 0;
        boolean isEquipped = perCat != null && perCat.getEquippedCount() > 0 && perCat.getOwnedCount() > 0;

        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setPadding(dpToPx(3), dpToPx(4), dpToPx(3), dpToPx(4));
        LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(
                dpToPx(36), dpToPx(56));
        itemParams.setMargins(dpToPx(1), dpToPx(2), dpToPx(1), dpToPx(2));
        item.setLayoutParams(itemParams);

        ImageView ivIcon = new ImageView(this);
        ivIcon.setImageResource(deco.getIconResId());
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dpToPx(24), dpToPx(24));
        ivIcon.setLayoutParams(iconParams);
        if (available <= 0 && !isEquipped) {
            ivIcon.setAlpha(0.35f);
        }
        item.addView(ivIcon);

        TextView tvName = new TextView(this);
        tvName.setText(deco.getName());
        tvName.setTextSize(8);
        tvName.setTextColor(isEquipped ? 0xFF2E7D32 : 0xFF3E2723);
        tvName.setGravity(Gravity.CENTER);
        tvName.setMaxLines(1);
        item.addView(tvName);

        TextView tvCount = new TextView(this);
        if (isEquipped) {
            tvCount.setText("已戴");
            tvCount.setTextColor(0xFF2E7D32);
        } else {
            tvCount.setText("x" + available);
            tvCount.setTextColor(available > 0 ? 0xFF8D6E63 : 0xFFD32F2F);
        }
        tvCount.setTextSize(9);
        tvCount.setGravity(Gravity.CENTER);
        item.addView(tvCount);

        // Highlight if equipped
        if (isEquipped) {
            item.setBackgroundColor(0xFFC8E6C9);
        } else if (available > 0) {
            item.setBackgroundColor(Color.TRANSPARENT);
        } else {
            item.setAlpha(0.5f);
        }

        item.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            if (isEquipped) {
                unequipDecoration(deco);
            } else if (available > 0) {
                equipDecoration(deco);
            } else {
                Toast.makeText(this, "该装饰已全部穿戴，去商店购买吧！", Toast.LENGTH_SHORT).show();
            }
        });

        return item;
    }

    private boolean isEquippedOnCat(CatDecoration deco) {
        CatDecoration perCat = findPerCatDecoration(deco);
        return perCat != null && perCat.getEquippedCount() > 0 && perCat.getOwnedCount() > 0;
    }

    private void equipDecoration(CatDecoration deco) {
        // Unequip any existing decoration of the same category first
        unequipCategory(deco.getCategory());

        CatDecoration perCat = findOrCreatePerCatDecoration(deco);
        CatDecoration.EquipInstance inst = perCat.equipAtPreset();
        if (inst == null) {
            Toast.makeText(this, "该装饰已全部穿戴!", Toast.LENGTH_SHORT).show();
            return;
        }
        SaveManager.getInstance().saveGameData(gameData);
        renderDecorationsOnCat();
        buildDecoGrid();
        updateEquippedBar();
        Toast.makeText(this, "已戴上「" + deco.getName() + "」", Toast.LENGTH_SHORT).show();
    }

    private void unequipCategory(int category) {
        for (CatDecoration deco : gameData.getDecorationsForCat(selectedCat.getId())) {
            if (deco.getCategory() == category && deco.getEquippedCount() > 0) {
                deco.getEquipped().clear();
                return;
            }
        }
    }

    private void unequipDecoration(CatDecoration deco) {
        CatDecoration perCat = findOrCreatePerCatDecoration(deco);
        if (!perCat.getEquipped().isEmpty()) {
            perCat.getEquipped().clear();
            SaveManager.getInstance().saveGameData(gameData);
            renderDecorationsOnCat();
            buildDecoGrid();
            updateEquippedBar();
            Toast.makeText(this, "已取下「" + deco.getName() + "」", Toast.LENGTH_SHORT).show();
        }
    }

    // ===== Bottom Bar: Equipped Items =====

    private void updateEquippedBar() {
        llEquippedItems.removeAllViews();

        List<CatDecoration> equipped = new ArrayList<>();
        for (CatDecoration deco : gameData.getDecorationsForCat(selectedCat.getId())) {
            if (deco.getEquippedCount() > 0) {
                equipped.add(deco);
            }
        }

        if (equipped.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("尚未穿戴装饰");
            tv.setTextSize(11);
            tv.setTextColor(0x66FFFFFF);
            tv.setPadding(dpToPx(4), 0, dpToPx(4), 0);
            llEquippedItems.addView(tv);
            return;
        }

        for (CatDecoration deco : equipped) {
            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setGravity(Gravity.CENTER_VERTICAL);
            chip.setBackgroundColor(0xFFA1887F);
            chip.setPadding(dpToPx(6), dpToPx(2), dpToPx(6), dpToPx(2));
            LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chipParams.setMargins(0, 0, dpToPx(6), 0);
            chip.setLayoutParams(chipParams);

            ImageView iv = new ImageView(this);
            iv.setImageResource(deco.getIconResId());
            LinearLayout.LayoutParams ivParams = new LinearLayout.LayoutParams(dpToPx(18), dpToPx(18));
            iv.setLayoutParams(ivParams);
            chip.addView(iv);

            TextView tv = new TextView(this);
            tv.setText(deco.getName());
            tv.setTextSize(10);
            tv.setTextColor(Color.WHITE);
            tv.setPadding(dpToPx(3), 0, dpToPx(3), 0);
            chip.addView(tv);

            // Remove button
            Button btnRemove = new Button(this);
            btnRemove.setText("X");
            btnRemove.setTextSize(9);
            btnRemove.setAllCaps(false);
            btnRemove.setBackgroundColor(0x00FFFFFF);
            btnRemove.setTextColor(0xFFFFCC80);
            btnRemove.setPadding(dpToPx(2), 0, dpToPx(2), 0);
            btnRemove.setOnClickListener(v -> {
                SoundManager.getInstance().playClick();
                unequipDecoration(deco);
            });
            chip.addView(btnRemove);

            llEquippedItems.addView(chip);
        }
    }

    // ===== Recycle / Sell Decorations =====

    private void showRecycleDialog() {
        List<CatDecoration> ownedDecorations = new ArrayList<>();
        for (CatDecoration deco : gameData.getDecorationsForCat(selectedCat.getId())) {
            if (deco.getOwnedCount() > 0) {
                ownedDecorations.add(deco);
            }
        }

        if (ownedDecorations.isEmpty()) {
            Toast.makeText(this, "没有可回收的装饰", Toast.LENGTH_SHORT).show();
            return;
        }

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dpToPx(12), dpToPx(8), dpToPx(12), dpToPx(8));

        TextView tvInfo = new TextView(this);
        tvInfo.setText("点击装饰可回收，获得原价50%金币");
        tvInfo.setTextSize(12);
        tvInfo.setTextColor(0xFF8D6E63);
        tvInfo.setPadding(0, 0, 0, dpToPx(8));
        container.addView(tvInfo);

        for (CatDecoration deco : ownedDecorations) {
            int recyclePrice = Math.max(1, deco.getPrice() / 2);
            boolean hasEquipped = deco.getEquippedCount() > 0;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dpToPx(6), 0, dpToPx(6));

            ImageView iv = new ImageView(this);
            iv.setImageResource(deco.getIconResId());
            LinearLayout.LayoutParams ivParams = new LinearLayout.LayoutParams(dpToPx(32), dpToPx(32));
            iv.setLayoutParams(ivParams);
            row.addView(iv);

            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            textCol.setPadding(dpToPx(8), 0, 0, 0);
            LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            textCol.setLayoutParams(textParams);

            TextView tvName = new TextView(this);
            tvName.setText(deco.getName() + (hasEquipped ? " (已穿戴x" + deco.getEquippedCount() + ")" : ""));
            tvName.setTextSize(13);
            tvName.setTextColor(0xFF3E2723);
            textCol.addView(tvName);

            TextView tvDetail = new TextView(this);
            tvDetail.setText("拥有x" + deco.getOwnedCount() + " | 回收价: " + recyclePrice + "金币");
            tvDetail.setTextSize(11);
            tvDetail.setTextColor(0xFF8D6E63);
            textCol.addView(tvDetail);

            row.addView(textCol);

            Button btnSell = new Button(this);
            btnSell.setText("回收");
            btnSell.setTextSize(11);
            btnSell.setTextColor(Color.WHITE);
            btnSell.setBackgroundColor(0xFFD84315);
            btnSell.setPadding(dpToPx(8), dpToPx(2), dpToPx(8), dpToPx(2));
            btnSell.setOnClickListener(v -> {
                SoundManager.getInstance().playClick();
                // Unequip all first if any equipped
                if (deco.getEquippedCount() > 0) {
                    deco.getEquipped().clear();
                }
                deco.setOwnedCount(deco.getOwnedCount() - 1);
                gameData.addCoins(recyclePrice);
                SaveManager.getInstance().saveGameData(gameData);
                Toast.makeText(this, "回收「" + deco.getName() + "」获得" + recyclePrice + "金币", Toast.LENGTH_SHORT).show();
                renderDecorationsOnCat();
                buildDecoGrid();
                updateEquippedBar();
                // Refresh dialog
                showRecycleDialog();
            });
            row.addView(btnSell);

            container.addView(row);

            // Divider
            View divider = new View(this);
            divider.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
            divider.setBackgroundColor(0xFFBCAAA4);
            container.addView(divider);
        }

        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(container);

        new AlertDialog.Builder(this)
                .setTitle("回收装饰")
                .setView(scrollView)
                .setNegativeButton("关闭", null)
                .show();
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onPause() {
        super.onPause();
        SoundManager.getInstance().pauseBgm();
        SaveManager.getInstance().saveGameData(gameData);
    }

    @Override
    protected void onResume() {
        super.onResume();
        SoundManager.getInstance().syncBgmState(SaveManager.getInstance().loadGameData());
        SoundManager.getInstance().resumeBgm();
        gameData = SaveManager.getInstance().loadGameData();
        cats = gameData.getCats();
        if (cats.isEmpty()) {
            finish();
            return;
        }
        if (selectedCatIndex >= cats.size()) {
            selectedCatIndex = 0;
        }
        selectedCat = cats.get(selectedCatIndex);
        updateCatDisplay();
        buildCatList();
        buildDecoGrid();
        updateEquippedBar();
    }
}
