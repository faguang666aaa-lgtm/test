package com.lovecat.game;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.lovecat.game.data.Cat;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.util.SoundManager;
import java.util.ArrayList;
import java.util.List;

public class AdoptCatActivity extends AppCompatActivity {

    private ImageView ivCatPreview;
    private EditText etCatName;
    private TextView tvTypeName;
    private TextView tvUnlockHint;
    private int selectedIndex = 0;
    private List<Integer> availableTypes = new ArrayList<>();
    private List<String> typeNames = new ArrayList<>();
    private List<Integer> typeImages = new ArrayList<>();
    private Handler handler = new Handler(Looper.getMainLooper());
    private boolean bounceToggle = false;

    private static final String[] ALL_NAMES = {
        "黑猫警长", "橘猫元宝", "雪球", "灰灰", "棕熊",
        "熊猫猫", "浣熊猫", "金渐层", "银渐层", "牛奶猫",
        "三花猫", "暹罗猫", "玳瑁", "蓝猫", "橘子猫",
        "银色古典斑猫", "棕色虎斑猫", "橘色鱼骨斑猫", "奶油猫", "紫晶猫",
        "熊大", "熊二", "喜羊羊"
    };

    private static final int[] ALL_IMAGES = {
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
        setContentView(R.layout.activity_adopt_cat);

        ivCatPreview = findViewById(R.id.ivCatPreview);
        etCatName = findViewById(R.id.etCatName);
        tvTypeName = findViewById(R.id.tvTypeName);
        tvUnlockHint = findViewById(R.id.tvUnlockHint);
        Button btnPrev = findViewById(R.id.btnPrev);
        Button btnNext = findViewById(R.id.btnNext);
        Button btnAdopt = findViewById(R.id.btnAdopt);

        GameData gameData = SaveManager.getInstance().loadGameData();
        buildAvailableList(gameData);

        updatePreview();

        btnPrev.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            selectedIndex = (selectedIndex - 1 + availableTypes.size()) % availableTypes.size();
            updatePreview();
        });

        btnNext.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            selectedIndex = (selectedIndex + 1) % availableTypes.size();
            updatePreview();
        });

        btnAdopt.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            String name = etCatName.getText().toString().trim();
            if (name.isEmpty()) {
                etCatName.setError("请给你的小猫取个名字~");
                return;
            }

            int type = availableTypes.get(selectedIndex);
            if (!gameData.isCatTypeUnlocked(type)) {
                Toast.makeText(this, "该猫咪尚未解锁！", Toast.LENGTH_SHORT).show();
                return;
            }

            Cat cat = new Cat("cat_" + System.currentTimeMillis(), name, type);
            gameData.getCats().add(cat);
            SaveManager.getInstance().saveGameData(gameData);

            Toast.makeText(this, "恭喜获得 " + name + "！", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });

        startBounceAnimation();
    }

    private void buildAvailableList(GameData gameData) {
        availableTypes.clear();
        typeNames.clear();
        typeImages.clear();
        for (int i = 0; i < 23; i++) {
            availableTypes.add(i);
            typeNames.add(ALL_NAMES[i]);
            typeImages.add(ALL_IMAGES[i]);
        }
    }

    private void updatePreview() {
        int type = availableTypes.get(selectedIndex);
        GameData gameData = SaveManager.getInstance().loadGameData();
        boolean unlocked = gameData.isCatTypeUnlocked(type);

        ivCatPreview.setImageResource(typeImages.get(selectedIndex));
        tvTypeName.setText(typeNames.get(selectedIndex));

        if (!unlocked) {
            int needLevel = gameData.getNextUnlockLevel(type);
            if (needLevel < 0) {
                tvUnlockHint.setText("商店购买解锁");
            } else {
                tvUnlockHint.setText("通关第 " + needLevel + " 关解锁");
            }
            tvUnlockHint.setVisibility(android.view.View.VISIBLE);
            ivCatPreview.setAlpha(0.4f);
        } else {
            tvUnlockHint.setVisibility(android.view.View.GONE);
            ivCatPreview.setAlpha(1f);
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

    private void startBounceAnimation() {
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                ivCatPreview.setTranslationY(bounceToggle ? -15f : 0f);
                ivCatPreview.setScaleX(bounceToggle ? 1.05f : 1f);
                ivCatPreview.setScaleY(bounceToggle ? 1.05f : 1f);
                bounceToggle = !bounceToggle;
                handler.postDelayed(this, 700);
            }
        }, 700);
    }
}
