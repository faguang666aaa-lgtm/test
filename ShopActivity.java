package com.lovecat.game;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListView;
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

@SuppressLint("SetTextI18n")
public class ShopActivity extends AppCompatActivity {

    private TextView tvShopCoins;
    private ListView lvShop;
    private GameData gameData;
    private List<ShopItem> shopItems;
    private List<Furniture> furnitureItems;
    private List<CatDecoration> decorationItems;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop);

        gameData = SaveManager.getInstance().loadGameData();
        tvShopCoins = findViewById(R.id.tvShopCoins);
        lvShop = findViewById(R.id.lvShop);
        Button btnTabFurniture = findViewById(R.id.btnTabFurniture);
        Button btnTabFood = findViewById(R.id.btnTabFood);
        Button btnTabClean = findViewById(R.id.btnTabClean);
        Button btnTabDeco = findViewById(R.id.btnTabDeco);
        Button btnTabEaster = findViewById(R.id.btnTabEaster);
        Button btnBack = findViewById(R.id.btnBack);

        updateCoins();
        initShopItems();
        showFurnitureTab();

        btnTabFurniture.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            showFurnitureTab();
        });

        btnTabFood.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            showFoodTab();
        });

        btnTabClean.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            showCleanTab();
        });

        btnTabDeco.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            showDecoTab();
        });

        btnTabEaster.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            showEasterTab();
        });

        btnBack.setOnClickListener(v -> finish());
    }

    private void updateCoins() {
        tvShopCoins.setText("金币: " + gameData.getCoins());
    }

    /**
     * Auto-assign a valid position for newly purchased furniture.
     * Places items from floor area, left-to-right, avoiding overlaps.
     */
    private void autoAssignPosition(Furniture newFurniture, String catId) {
        int roomWidthDp = 380;
        int roomMinYDp = 160;
        int roomMaxYDp = 520;
        int spacing = 50;
        int marginX = 5;
        int baseSize = newFurniture.getType() == Furniture.TYPE_HOUSE ? 50
                : (newFurniture.getType() == Furniture.TYPE_BED ? 45 : 40);

        // Collect already-placed furniture positions for this cat
        java.util.List<Furniture> placed = new java.util.ArrayList<>();
        for (Furniture f : gameData.getFurnituresForCat(catId)) {
            if (f.isPlaced() && !f.getId().equals(newFurniture.getId())) {
                placed.add(f);
            }
        }

        for (int rowY = roomMinYDp; rowY + baseSize < roomMaxYDp; rowY += spacing) {
            for (int colX = marginX; colX + baseSize < roomWidthDp; colX += spacing) {
                boolean overlaps = false;
                for (Furniture pf : placed) {
                    if (Math.abs(pf.getPosX() - colX) < spacing &&
                        Math.abs(pf.getPosY() - rowY) < spacing) {
                        overlaps = true;
                        break;
                    }
                }
                if (!overlaps) {
                    newFurniture.setPosX(colX);
                    newFurniture.setPosY(rowY);
                    newFurniture.setScale(1.0f);
                    newFurniture.setRotation(0);
                    return;
                }
            }
        }
        // Fallback
        newFurniture.setPosX(marginX);
        newFurniture.setPosY(roomMinYDp);
        newFurniture.setScale(1.0f);
        newFurniture.setRotation(0);
    }

    /**
     * Show a cat selection dialog for furniture purchase.
     * On selection, clones the template for the chosen cat and adds it to the furniture list.
     */
    private void showCatPickerForFurniture(Furniture template) {
        java.util.List<Cat> cats = gameData.getCats();
        if (cats.isEmpty()) {
            Toast.makeText(this, "还没有猫咪，先去领养吧！", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] catNames = new String[cats.size()];
        for (int i = 0; i < cats.size(); i++) {
            catNames[i] = cats.get(i).getName();
        }

        new android.app.AlertDialog.Builder(this)
                .setTitle("为哪只猫咪购买「" + template.getName() + "」？")
                .setItems(catNames, (dialog, which) -> {
                    Cat selectedCat = cats.get(which);
                    if (!gameData.spendCoins(template.getPrice())) {
                        Toast.makeText(ShopActivity.this, "金币不足!", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Furniture perCat = template.cloneForCat(selectedCat.getId());
                    perCat.setOwned(true);
                    perCat.setPlaced(true);
                    autoAssignPosition(perCat, selectedCat.getId());
                    gameData.getFurnitures().add(perCat);
                    SaveManager.getInstance().saveGameData(gameData);
                    updateCoins();
                    Toast.makeText(ShopActivity.this,
                            "为「" + selectedCat.getName() + "」购买成功! 已自动放置到家园", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /**
     * Show a cat selection dialog for decoration purchase.
     * On selection, clones the template for the chosen cat and adds it to the decoration list.
     */
    private void showCatPickerForDecoration(CatDecoration template) {
        java.util.List<Cat> cats = gameData.getCats();
        if (cats.isEmpty()) {
            Toast.makeText(this, "还没有猫咪，先去领养吧！", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] catNames = new String[cats.size()];
        for (int i = 0; i < cats.size(); i++) {
            catNames[i] = cats.get(i).getName();
        }

        new android.app.AlertDialog.Builder(this)
                .setTitle("为哪只猫咪购买「" + template.getName() + "」？")
                .setItems(catNames, (dialog, which) -> {
                    Cat selectedCat = cats.get(which);
                    if (!gameData.spendCoins(template.getPrice())) {
                        Toast.makeText(ShopActivity.this, "金币不足!", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    // 先更新模板的拥有数量（UI读取模板）
                    template.addOwned();
                    CatDecoration perCat = template.cloneForCat(selectedCat.getId());
                    gameData.getAllDecorations().add(perCat);
                    SaveManager.getInstance().saveGameData(gameData);
                    updateCoins();
                    // 刷新装饰Tab以显示最新数量
                    if (lvShop.getAdapter() instanceof CatDecorationAdapter) {
                        ((CatDecorationAdapter) lvShop.getAdapter()).notifyDataSetChanged();
                    }
                    Toast.makeText(ShopActivity.this,
                            "为「" + selectedCat.getName() + "」购买 " + perCat.getName() + " 成功! ("
                                    + perCat.getOwnedCount() + "/" + CatDecoration.MAX_PER_TYPE + ")",
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /**
     * Auto-gift basic furniture (猫窝 + 食盆) to a newly created cat.
     */
    private void giftBasicFurnitureToCat(String catId) {
        for (Furniture template : gameData.getFurnitureTemplates()) {
            if ("house1".equals(template.getId()) || "bowl1".equals(template.getId())) {
                Furniture perCat = template.cloneForCat(catId);
                perCat.setOwned(true);
                perCat.setPlaced(true);
                autoAssignPosition(perCat, catId);
                gameData.getFurnitures().add(perCat);
            }
        }
    }

    private void initShopItems() {
        shopItems = new ArrayList<>();
        // 猫粮 - 三种等级
        shopItems.add(new ShopItem("food_basic", "初级猫粮", ShopItem.TYPE_FOOD, 20, R.drawable.ic_food_basic, "恢复20点饱腹 +成长3", 20));
        shopItems.add(new ShopItem("food_mid", "中级猫粮", ShopItem.TYPE_FOOD, 50, R.drawable.ic_food_mid, "恢复50点饱腹 +成长5", 50));
        shopItems.add(new ShopItem("food_advanced", "高级猫粮", ShopItem.TYPE_FOOD, 100, R.drawable.ic_food_advanced, "恢复100点饱腹 +成长8", 100));
        // 清洁 - 三种等级
        shopItems.add(new ShopItem("clean_basic", "初级湿巾", ShopItem.TYPE_CLEAN, 20, R.drawable.ic_clean_basic, "恢复20点清洁 +成长2", 20));
        shopItems.add(new ShopItem("clean_mid", "中级香波", ShopItem.TYPE_CLEAN, 50, R.drawable.ic_clean_mid, "恢复50点清洁 +成长4", 50));
        shopItems.add(new ShopItem("clean_advanced", "高级SPA", ShopItem.TYPE_CLEAN, 100, R.drawable.ic_clean_advanced, "恢复100点清洁 +成长7", 100));
        // 成长药水
        shopItems.add(new ShopItem("growth_potion", "成长药水", ShopItem.TYPE_POTION, 2000, R.drawable.ic_growth_potion, "宠物使用后成长值+270", 270));

        furnitureItems = gameData.getFurnitureTemplates();
        decorationItems = gameData.getDecorationTemplates();
    }

    private void showFurnitureTab() {
        lvShop.setAdapter(new FurnitureAdapter());
    }

    private void showFoodTab() {
        List<ShopItem> foodItems = new ArrayList<>();
        for (ShopItem item : shopItems) {
            if (item.getType() == ShopItem.TYPE_FOOD || item.getType() == ShopItem.TYPE_POTION) foodItems.add(item);
        }
        lvShop.setAdapter(new ShopItemAdapter(foodItems));
    }

    private void showCleanTab() {
        List<ShopItem> cleanItems = new ArrayList<>();
        for (ShopItem item : shopItems) {
            if (item.getType() == ShopItem.TYPE_CLEAN) cleanItems.add(item);
        }
        lvShop.setAdapter(new ShopItemAdapter(cleanItems));
    }

    private void showDecoTab() {
        lvShop.setAdapter(new CatDecorationAdapter());
    }

    private void showEasterTab() {
        List<ShopItem> easterItems = new ArrayList<>();
        // BGM 彩蛋商品：10000金币解锁背景音乐(可爱苹果)
        easterItems.add(new ShopItem("easter_bgm", "可爱苹果BGM", ShopItem.TYPE_EASTER_EGG, 1, R.drawable.ic_bgm,
                "解锁专属背景音乐「可爱苹果」", 0));
        // 洛克王国BGM彩蛋：1金币解锁
        easterItems.add(new ShopItem("easter_bgm2", "兜圈·洛克王国BGM", ShopItem.TYPE_EASTER_EGG, 700, R.drawable.ic_bgm,
                "解锁背景音乐「兜圈(洛克王国)」", 1));
        // 月色倒映在西湖 BGM彩蛋：5200金币解锁
        easterItems.add(new ShopItem("easter_bgm3", "月色倒映在西湖BGM", ShopItem.TYPE_EASTER_EGG, 5200, R.drawable.ic_bgm,
                "解锁背景音乐「月色倒映在西湖」", 2));
        // 喜羊羊彩蛋角色：1000金币解锁
        boolean isPleasantGoatClaimed = gameData.hasClaimedType(22);
        String goatDesc = isPleasantGoatClaimed ? "已获得聪明喜羊羊" : "商店购买1000金币解锁聪明喜羊羊";
        int goatPrice = isPleasantGoatClaimed ? 0 : 1000;
        easterItems.add(new ShopItem("easter_goat", "喜羊羊", ShopItem.TYPE_EASTER_EGG, goatPrice, R.drawable.xi_yangyang,
                goatDesc, 22));
        lvShop.setAdapter(new EasterEggAdapter(easterItems));
    }

    @Override
    protected void onResume() {
        super.onResume();
        SoundManager.getInstance().setBgmUnlocked(SaveManager.getInstance().loadGameData().isBgmUnlocked());
        SoundManager.getInstance().setBgm2Unlocked(SaveManager.getInstance().loadGameData().isBgm2Unlocked());
        SoundManager.getInstance().setBgm3Unlocked(SaveManager.getInstance().loadGameData().isBgm3Unlocked());
        SoundManager.getInstance().setCurrentBgmIndex(SaveManager.getInstance().loadGameData().getCurrentBgmIndex());
        SoundManager.getInstance().setMusicEnabled(SaveManager.getInstance().loadGameData().isMusicEnabled());
        SoundManager.getInstance().resumeBgm();
    }

    @Override
    protected void onPause() {
        super.onPause();
        SoundManager.getInstance().pauseBgm();
    }

    private class FurnitureAdapter extends BaseAdapter {
        @Override
        public int getCount() { return furnitureItems.size(); }
        @Override
        public Object getItem(int position) { return furnitureItems.get(position); }
        @Override
        public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Furniture f = furnitureItems.get(position);
            if (convertView == null) {
                convertView = LayoutInflater.from(ShopActivity.this).inflate(R.layout.item_shop, parent, false);
            }

            TextView tvName = convertView.findViewById(R.id.tvItemName);
            TextView tvDesc = convertView.findViewById(R.id.tvItemDesc);
            TextView tvPrice = convertView.findViewById(R.id.tvItemPrice);
            ImageView ivIcon = convertView.findViewById(R.id.ivItemIcon);
            Button btnBuy = convertView.findViewById(R.id.btnBuy);

            tvName.setText(f.getName());
            tvDesc.setText(f.getTypeName() + " | 舒适度+" + f.getComfortBonus());
            int iconRes = f.getIconResId();
            ivIcon.setImageResource(iconRes != 0 ? iconRes : R.drawable.ic_furniture);

            if (f.isOwned()) {
                tvPrice.setText("已拥有");
                btnBuy.setText(f.isPlaced() ? "收起" : "放置");
                btnBuy.setOnClickListener(v -> {
                    SoundManager.getInstance().playClick();
                    f.setPlaced(!f.isPlaced());
                    if (f.isPlaced() && f.getPosX() == 0 && f.getPosY() == 0) {
                        java.util.List<Cat> allCats = gameData.getCats();
                        String defaultCatId = allCats.isEmpty() ? "default" : allCats.get(0).getId();
                        autoAssignPosition(f, defaultCatId);
                    }
                    SaveManager.getInstance().saveGameData(gameData);
                    notifyDataSetChanged();
                    Toast.makeText(ShopActivity.this, f.isPlaced() ? "已放置到家园" : "已收回家具", Toast.LENGTH_SHORT).show();
                });
            } else {
                tvPrice.setText(f.getPrice() + " 金币");
                btnBuy.setText("购买");
                btnBuy.setOnClickListener(v -> {
                    SoundManager.getInstance().playClick();
                    showCatPickerForFurniture(f);
                });
            }

            return convertView;
        }
    }

    private class ShopItemAdapter extends BaseAdapter {
        private final List<ShopItem> items;
        ShopItemAdapter(List<ShopItem> items) { this.items = items; }
        @Override
        public int getCount() { return items.size(); }
        @Override
        public Object getItem(int position) { return items.get(position); }
        @Override
        public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ShopItem item = items.get(position);
            if (convertView == null) {
                convertView = LayoutInflater.from(ShopActivity.this).inflate(R.layout.item_shop, parent, false);
            }

            TextView tvName  = convertView.findViewById(R.id.tvItemName);
            TextView tvDesc  = convertView.findViewById(R.id.tvItemDesc);
            TextView tvPrice = convertView.findViewById(R.id.tvItemPrice);
            ImageView ivIcon = convertView.findViewById(R.id.ivItemIcon);
            Button btnBuy    = convertView.findViewById(R.id.btnBuy);

            boolean onSale = gameData.isDailyItemOnSale(item.getId());
            int finalPrice = onSale ? gameData.getDailySalePrice(item.getPrice()) : item.getPrice();

            tvName.setText(item.getName() + (onSale ? "  \uD83D\uDD25 \u4ECA\u65E5\u7279\u4EF7" : ""));
            tvDesc.setText(item.getDescription());
            if (onSale) {
                tvPrice.setText("\u2702\uFE0F " + finalPrice + " \u91D1\u5E01 (\u539F\u4EF7 " + item.getPrice() + ")");
                tvPrice.setTextColor(0xFFE53935);
            } else {
                tvPrice.setText(item.getPrice() + " \u91D1\u5E01");
                tvPrice.setTextColor(0xFF8B6914);
            }
            ivIcon.setImageResource(item.getIconResId());
            btnBuy.setText("\u8D2D\u4E70");

            btnBuy.setOnClickListener(v -> {
                SoundManager.getInstance().playClick();
                if (gameData.spendCoins(finalPrice)) {
                    gameData.getInventory().add(item);
                    gameData.incrementShopBuyCount();
                    java.util.List<Integer> newAch = gameData.checkAchievements();
                    SaveManager.getInstance().saveGameData(gameData);
                    updateCoins();
                    String achNote = newAch.isEmpty() ? "" : "\uD83C\uDFC6 \u65B0\u6210\u5C31\uFF01";
                    Toast.makeText(ShopActivity.this, "\u8D2D\u4E70 " + item.getName() + " \u6210\u529F! " + achNote, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(ShopActivity.this, "\u91D1\u5E01\u4E0D\u8DB3!", Toast.LENGTH_SHORT).show();
                }
            });

            return convertView;
        }
    }

    private class CatDecorationAdapter extends BaseAdapter {
        @Override
        public int getCount() { return decorationItems.size(); }
        @Override
        public Object getItem(int position) { return decorationItems.get(position); }
        @Override
        public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            CatDecoration deco = decorationItems.get(position);
            if (convertView == null) {
                convertView = LayoutInflater.from(ShopActivity.this).inflate(R.layout.item_shop, parent, false);
            }

            TextView tvName = convertView.findViewById(R.id.tvItemName);
            TextView tvDesc = convertView.findViewById(R.id.tvItemDesc);
            TextView tvPrice = convertView.findViewById(R.id.tvItemPrice);
            ImageView ivIcon = convertView.findViewById(R.id.ivItemIcon);
            Button btnBuy = convertView.findViewById(R.id.btnBuy);

            tvName.setText(deco.getName());
            tvDesc.setText("小猫装饰 | 已拥有: " + deco.getOwnedCount() + "/" + CatDecoration.MAX_PER_TYPE + " | 装备中: " + deco.getEquippedCount());
            ivIcon.setImageResource(deco.getIconResId());

            if (!deco.canBuy()) {
                tvPrice.setText("已满");
                btnBuy.setText("限购" + CatDecoration.MAX_PER_TYPE + "个");
                btnBuy.setEnabled(false);
                btnBuy.setAlpha(0.5f);
            } else {
                tvPrice.setText(deco.getPrice() + " 金币");
                btnBuy.setText("购买");
                btnBuy.setEnabled(true);
                btnBuy.setAlpha(1f);
            }

            btnBuy.setOnClickListener(v -> {
                SoundManager.getInstance().playClick();
                if (!deco.canBuy()) {
                    Toast.makeText(ShopActivity.this, "已达到购买上限(" + CatDecoration.MAX_PER_TYPE + "个)!", Toast.LENGTH_SHORT).show();
                    return;
                }
                showCatPickerForDecoration(deco);
            });

            return convertView;
        }
    }

    private class EasterEggAdapter extends BaseAdapter {
        private final List<ShopItem> items;
        EasterEggAdapter(List<ShopItem> items) { this.items = items; }
        @Override
        public int getCount() { return items.size(); }
        @Override
        public Object getItem(int position) { return items.get(position); }
        @Override
        public long getItemId(int position) { return position; }

        @Override
        @SuppressWarnings("IfCanBeSwitch")
        public View getView(int position, View convertView, ViewGroup parent) {
            ShopItem item = items.get(position);
            if (convertView == null) {
                convertView = LayoutInflater.from(ShopActivity.this).inflate(R.layout.item_shop, parent, false);
            }

            TextView tvName = convertView.findViewById(R.id.tvItemName);
            TextView tvDesc = convertView.findViewById(R.id.tvItemDesc);
            TextView tvPrice = convertView.findViewById(R.id.tvItemPrice);
            ImageView ivIcon = convertView.findViewById(R.id.ivItemIcon);
            Button btnBuy = convertView.findViewById(R.id.btnBuy);

            tvName.setText(item.getName());
            tvDesc.setText(item.getDescription());
            ivIcon.setImageResource(item.getIconResId());

            boolean isBgmUnlocked = gameData.isBgmUnlocked();
            boolean isBgm2Unlocked = gameData.isBgm2Unlocked();
            boolean isBgm3Unlocked = gameData.isBgm3Unlocked();
            boolean isBgmActive = SoundManager.getInstance().isBgmActive();
            int curBgmIndex = SoundManager.getInstance().getCurrentBgmIndex();

            // === BGM1 (可爱苹果) - already unlocked ===
            if (item.getId().equals("easter_bgm") && isBgmUnlocked) {
                boolean isThisBgmPlaying = isBgmActive && curBgmIndex == 0;
                tvPrice.setText("已解锁");
                btnBuy.setEnabled(true);
                btnBuy.setAlpha(1f);
                if (isThisBgmPlaying) {
                    btnBuy.setText("播放中·关闭");
                    btnBuy.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFE53935));
                } else {
                    btnBuy.setText("切换此BGM");
                    btnBuy.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF4CAF50));
                }
                btnBuy.setOnClickListener(v -> {
                    SoundManager.getInstance().playClick();
                    if (isThisBgmPlaying) {
                        // 当前正在播放此BGM → 关闭
                        SoundManager.getInstance().pauseBgm();
                        SoundManager.getInstance().setBgmActive(false);
                    } else {
                        // 切换到可爱苹果BGM
                        SoundManager.getInstance().switchBgm(0);
                        gameData.setCurrentBgmIndex(0);
                        SoundManager.getInstance().setBgmUnlocked(true);
                        SoundManager.getInstance().setMusicEnabled(true);
                        SoundManager.getInstance().setBgmActive(true);
                        SaveManager.getInstance().saveGameData(gameData);
                    }
                    notifyDataSetChanged();
                });
            }
            // === BGM2 (洛克王国) - already unlocked ===
            else if (item.getId().equals("easter_bgm2") && isBgm2Unlocked) {
                boolean isThisBgmPlaying = isBgmActive && curBgmIndex == 1;
                tvPrice.setText("已解锁");
                btnBuy.setEnabled(true);
                btnBuy.setAlpha(1f);
                if (isThisBgmPlaying) {
                    btnBuy.setText("播放中·关闭");
                    btnBuy.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFE53935));
                } else {
                    btnBuy.setText("切换此BGM");
                    btnBuy.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF4CAF50));
                }
                btnBuy.setOnClickListener(v -> {
                    SoundManager.getInstance().playClick();
                    if (isThisBgmPlaying) {
                        SoundManager.getInstance().pauseBgm();
                        SoundManager.getInstance().setBgmActive(false);
                    } else {
                        // 切换到洛克王国BGM
                        SoundManager.getInstance().switchBgm(1);
                        gameData.setCurrentBgmIndex(1);
                        SoundManager.getInstance().setBgmUnlocked(true);
                        SoundManager.getInstance().setMusicEnabled(true);
                        SoundManager.getInstance().setBgmActive(true);
                        SaveManager.getInstance().saveGameData(gameData);
                    }
                    notifyDataSetChanged();
                });
            }
            // === BGM3 (月色倒映在西湖) - already unlocked ===
            else if (item.getId().equals("easter_bgm3") && isBgm3Unlocked) {
                boolean isThisBgmPlaying = isBgmActive && curBgmIndex == 2;
                tvPrice.setText("已解锁");
                btnBuy.setEnabled(true);
                btnBuy.setAlpha(1f);
                if (isThisBgmPlaying) {
                    btnBuy.setText("播放中·关闭");
                    btnBuy.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFE53935));
                } else {
                    btnBuy.setText("切换此BGM");
                    btnBuy.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF4CAF50));
                }
                btnBuy.setOnClickListener(v -> {
                    SoundManager.getInstance().playClick();
                    if (isThisBgmPlaying) {
                        SoundManager.getInstance().pauseBgm();
                        SoundManager.getInstance().setBgmActive(false);
                    } else {
                        SoundManager.getInstance().switchBgm(2);
                        gameData.setCurrentBgmIndex(2);
                        SoundManager.getInstance().setBgmUnlocked(true);
                        SoundManager.getInstance().setBgm3Unlocked(true);
                        SoundManager.getInstance().setMusicEnabled(true);
                        SoundManager.getInstance().setBgmActive(true);
                        SaveManager.getInstance().saveGameData(gameData);
                    }
                    notifyDataSetChanged();
                });
            }
            // === 喜羊羊 - already claimed ===
            else if (item.getId().equals("easter_goat") && gameData.hasClaimedType(22)) {
                tvPrice.setText("已获得");
                btnBuy.setText("已拥有");
                btnBuy.setEnabled(false);
                btnBuy.setAlpha(0.5f);
            }
            // === Not yet unlocked - show purchase ===
            else {
                tvPrice.setText(item.getPrice() + " 金币");
                btnBuy.setText("购买");
                btnBuy.setEnabled(true);
                btnBuy.setAlpha(1f);
                btnBuy.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFE91E63));
                btnBuy.setOnClickListener(v -> {
                    SoundManager.getInstance().playClick();
                    if (gameData.spendCoins(item.getPrice())) {
                        if (item.getId().equals("easter_bgm")) {
                            gameData.setBgmUnlocked(true);
                            gameData.setCurrentBgmIndex(0);
                            SoundManager.getInstance().setBgmUnlocked(true);
                            SoundManager.getInstance().setCurrentBgmIndex(0);
                            SoundManager.getInstance().setBgmActive(true);
                            gameData.setMusicEnabled(true);
                            SoundManager.getInstance().setMusicEnabled(true);
                            SoundManager.getInstance().startBgm();
                        } else if (item.getId().equals("easter_bgm2")) {
                            gameData.setBgm2Unlocked(true);
                            gameData.setCurrentBgmIndex(1);
                            SoundManager.getInstance().setBgm2Unlocked(true);
                            SoundManager.getInstance().setCurrentBgmIndex(1);
                            SoundManager.getInstance().setBgmUnlocked(true);
                            SoundManager.getInstance().setBgmActive(true);
                            gameData.setMusicEnabled(true);
                            SoundManager.getInstance().setMusicEnabled(true);
                            SoundManager.getInstance().startBgm();
                        } else if (item.getId().equals("easter_bgm3")) {
                            gameData.setBgm3Unlocked(true);
                            gameData.setCurrentBgmIndex(2);
                            SoundManager.getInstance().setBgm3Unlocked(true);
                            SoundManager.getInstance().setCurrentBgmIndex(2);
                            SoundManager.getInstance().setBgmUnlocked(true);
                            SoundManager.getInstance().setBgmActive(true);
                            gameData.setMusicEnabled(true);
                            SoundManager.getInstance().setMusicEnabled(true);
                            SoundManager.getInstance().startBgm();
                        } else if (item.getId().equals("easter_goat")) {
                            gameData.unlockCatType(22);
                            gameData.claimCatType(22);
                            gameData.incCatTypeCount(22);
                            Cat goat = new Cat("cat_shop_" + System.currentTimeMillis(), "喜羊羊", 22);
                            gameData.getCats().add(goat);
                            giftBasicFurnitureToCat(goat.getId());
                            gameData.setPendingNewCatName("喜羊羊(喜羊羊)");
                        }
                        SaveManager.getInstance().saveGameData(gameData);
                        updateCoins();
                        notifyDataSetChanged();
                        Toast.makeText(ShopActivity.this, "彩蛋解锁成功!", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(ShopActivity.this, "金币不足!", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            return convertView;
        }
    }
}
