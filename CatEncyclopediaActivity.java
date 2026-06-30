package com.lovecat.game;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.lovecat.game.data.Cat;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.util.SoundManager;

public class CatEncyclopediaActivity extends AppCompatActivity {

    private GridView gridCats;
    private TextView tvProgress;
    private GameData gameData;

    public static final String[] CAT_TYPE_NAMES = {
        "黑猫", "橘猫", "白猫", "灰猫", "棕猫",
        "熊猫猫", "浣熊猫", "金渐层", "银渐层", "牛奶猫",
        "三花猫", "暹罗猫", "玳瑁", "蓝猫", "橘子猫",
        "银色古典斑猫", "棕色虎斑猫", "橘色鱼骨斑猫", "奶油猫", "紫晶猫",
        "熊大", "熊二", "喜羊羊"
    };

    public static final String[] CAT_TYPE_DESC = {
        "神秘黑猫", "贪吃的橘猫", "优雅白猫", "沉稳灰猫", "可爱棕猫",
        "国宝熊猫猫", "调皮浣熊猫", "高贵金渐层", "冷艳银渐层", "可爱牛奶猫",
        "幸运三花猫", "优雅暹罗猫", "稀有玳瑁", "英短蓝猫", "活力橘子猫",
        "优雅银斑猫", "霸气虎斑猫", "活泼鱼骨猫", "温柔奶油猫", "神秘紫晶猫",
        "勇敢熊大 · 通关连连看100关解锁", "憨厚熊二 · 通关连连看50关解锁", "聪明喜羊羊 · 商店购买1000金币解锁"
    };

    public static final int[] CAT_TYPE_IMAGES = {
        R.drawable.cat_black_m, R.drawable.cat_orange_m, R.drawable.cat_white_m,
        R.drawable.cat_gray_m, R.drawable.cat_brown_m,
        R.drawable.cat_panda_m, R.drawable.cat_raccoon_m, R.drawable.cat_golden_m,
        R.drawable.cat_silver_m, R.drawable.cat_milk_m,
        R.drawable.cat_calico_m, R.drawable.cat_siamese_m, R.drawable.cat_tortie_m,
        R.drawable.cat_blue_m, R.drawable.cat_orangetabby_m,
        R.drawable.cat_silvertabby_m, R.drawable.cat_browntabby_m, R.drawable.cat_mackerel_m,
        R.drawable.cat_cream_m, R.drawable.cat_lilac_m,
        R.drawable.briar_bear, R.drawable.briar_bear2, R.drawable.xi_yangyang
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cat_encyclopedia);

        gameData = SaveManager.getInstance().loadGameData();
        gridCats = findViewById(R.id.gridCats);
        tvProgress = findViewById(R.id.tvProgress);
        Button btnBack = findViewById(R.id.btnBack);

        tvProgress.setText(gameData.getClaimedCount() + "/23");
        gridCats.setAdapter(new EncyclopediaAdapter());
        autoClaimUnlockedCats();

        btnBack.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            finish();
        });
    }

    private class EncyclopediaAdapter extends BaseAdapter {
        @Override
        public int getCount() { return 23; }
        @Override
        public Object getItem(int position) { return null; }
        @Override
        public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(CatEncyclopediaActivity.this)
                        .inflate(R.layout.item_encyclopedia, parent, false);
            }

            ImageView ivCat = convertView.findViewById(R.id.ivEncCat);
            LinearLayout llLock = convertView.findViewById(R.id.llLockOverlay);
            TextView tvLockHint = convertView.findViewById(R.id.tvEncLockHint);
            TextView tvName = convertView.findViewById(R.id.tvEncCatName);
            TextView tvStatus = convertView.findViewById(R.id.tvEncStatus);
            ImageView ivBadge = convertView.findViewById(R.id.ivNewBadge);

            boolean unlocked = gameData.isCatTypeUnlocked(position);
            boolean claimed = gameData.hasClaimedType(position);

            ivCat.setImageResource(CAT_TYPE_IMAGES[position]);
            tvName.setText(CAT_TYPE_NAMES[position]);

            if (claimed) {
                // Already claimed - show fully
                ivCat.setAlpha(1f);
                llLock.setVisibility(View.GONE);
                ivBadge.setVisibility(View.GONE);
                tvStatus.setText(CAT_TYPE_DESC[position]);
                tvStatus.setTextColor(0xFF8B6914);

                // Click to view details
                convertView.setOnClickListener(v -> showCatDetail(position));
            } else if (unlocked) {
                // Unlocked but not claimed
                ivCat.setAlpha(0.6f);
                llLock.setVisibility(View.GONE);
                ivBadge.setVisibility(View.VISIBLE);
                ivBadge.setImageResource(R.drawable.ic_new_badge);

                // Pleasant Goat (type 22) - shop purchase
                if (position == 22) {
                    tvStatus.setText("商店购买 1000金币");
                    tvStatus.setTextColor(0xFFFFA000);
                    convertView.setOnClickListener(v -> showBuyDialog(position));
                } else {
                    tvStatus.setText("可领养!");
                    tvStatus.setTextColor(0xFFE57373);
                    convertView.setOnClickListener(v -> showAdoptDialog(position));
                }
            } else {
                // Locked
                ivCat.setAlpha(0.2f);
                llLock.setVisibility(View.VISIBLE);
                int needLevel = gameData.getNextUnlockLevel(position);
                if (needLevel < 0) {
                    tvLockHint.setText("商店");
                } else {
                    tvLockHint.setText("第" + needLevel + "关");
                }
                ivBadge.setVisibility(View.GONE);
                tvStatus.setText("未解锁");
                tvStatus.setTextColor(0xFFAAAAAA);
                convertView.setOnClickListener(null);
            }

            return convertView;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        SoundManager.getInstance().syncBgmState(SaveManager.getInstance().loadGameData());
        SoundManager.getInstance().resumeBgm();
    }

    @Override
    protected void onPause() {
        super.onPause();
        SoundManager.getInstance().pauseBgm();
    }

    private void showCatDetail(int type) {
        // Find owned cat of this type
        String ownedInfo = "";
        for (Cat c : gameData.getCats()) {
            if (c.getType() == type) {
                ownedInfo += c.getName() + " (" + (c.isMale() ? "公" : "母") + " " + c.getStageName() + ")\n";
            }
        }
        if (ownedInfo.isEmpty()) ownedInfo = "你认领过这种猫咪，但目前不在家园中";

        new AlertDialog.Builder(this)
                .setTitle(CAT_TYPE_NAMES[type])
                .setMessage(CAT_TYPE_DESC[type] + "\n\n" + ownedInfo.trim())
                .setPositiveButton("确定", null)
                .show();
    }

    private void showAdoptDialog(int type) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_adopt, null);
        ImageView ivPreview = dialogView.findViewById(R.id.ivAdoptPreview);

        ivPreview.setImageResource(CAT_TYPE_IMAGES[type]);

        new AlertDialog.Builder(this)
                .setTitle("领养 " + CAT_TYPE_NAMES[type] + "?")
                .setView(dialogView)
                .setPositiveButton("领养!", (d, w) -> {
                    adoptCat(type);
                })
                .setNegativeButton("下次再说", null)
                .show();
    }

    private void showBuyDialog(int type) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_adopt, null);
        ImageView ivPreview = dialogView.findViewById(R.id.ivAdoptPreview);
        ivPreview.setImageResource(CAT_TYPE_IMAGES[type]);

        new AlertDialog.Builder(this)
                .setTitle("购买 " + CAT_TYPE_NAMES[type])
                .setMessage("需要 1000 金币购买这只宠物\n当前金币: " + gameData.getCoins())
                .setView(dialogView)
                .setPositiveButton("购买!", (d, w) -> {
                    if (gameData.spendCoins(1000)) {
                        adoptCat(type);
                    } else {
                        Toast.makeText(this, "金币不足! 去连连看赚金币吧~", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("下次再说", null)
                .show();
    }

    private void autoClaimUnlockedCats() {
        String[] defaultNames = {"小黑", "元宝", "雪球", "灰灰", "小棕",
                "团团", "圆圆", "金金", "银银", "牛奶",
                "花花", "暹暹", "瑁瑁", "蓝蓝", "橘子",
                "银斑", "虎子", "鱼骨", "奶油", "紫晶", "熊大", "熊二", "喜羊羊"};
        int claimedCount = 0;
        StringBuilder names = new StringBuilder();

        for (int type = 0; type < 23; type++) {
            // 跳过已认领、未解锁、喜羊羊(需金币购买)
            if (gameData.hasClaimedType(type) || !gameData.isCatTypeUnlocked(type) || type == 22) {
                continue;
            }

            // 复用 adoptCat 的逻辑：创建Cat对象 + claimCatType + 存档
            String name = defaultNames[type];
            Cat cat = new Cat("cat_ency_" + System.currentTimeMillis() + "_" + type, name, type);
            gameData.getCats().add(cat);
            gameData.claimCatType(type);

            if (claimedCount > 0) names.append("、");
            names.append(name);
            claimedCount++;
        }

        if (claimedCount > 0) {
            SaveManager.getInstance().saveGameData(gameData);
            tvProgress.setText(gameData.getClaimedCount() + "/23");
            gridCats.invalidateViews();

            if (claimedCount == 1) {
                Toast.makeText(this, "自动领养了 " + names + "!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "自动领养了 " + claimedCount + "只猫咪: " + names, Toast.LENGTH_LONG).show();
            }
        }
    }

    private void adoptCat(int type) {
        String[] defaultNames = {"小黑", "元宝", "雪球", "灰灰", "小棕",
                "团团", "圆圆", "金金", "银银", "牛奶",
                "花花", "暹暹", "瑁瑁", "蓝蓝", "橘子",
                "银斑", "虎子", "鱼骨", "奶油", "紫晶", "熊大", "熊二", "喜羊羊"};
        String name = defaultNames[type];

        Cat cat = new Cat("cat_ency_" + System.currentTimeMillis(), name, type);
        gameData.getCats().add(cat);
        gameData.claimCatType(type);
        gameData.setPendingNewCatName(name + "(" + CAT_TYPE_NAMES[type] + ")");
        SaveManager.getInstance().saveGameData(gameData);

        tvProgress.setText(gameData.getClaimedCount() + "/23");
        gridCats.invalidateViews();

        Toast.makeText(this, "恭喜领养了 " + name + "!", Toast.LENGTH_LONG).show();
    }
}