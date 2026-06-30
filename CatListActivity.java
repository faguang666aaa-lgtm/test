package com.lovecat.game;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.lovecat.game.data.Cat;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.util.SoundManager;

public class CatListActivity extends AppCompatActivity {

    private ListView lvCats;
    private GameData gameData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cat_list);

        gameData = SaveManager.getInstance().loadGameData();
        lvCats = findViewById(R.id.lvCats);
        Button btnBreed = findViewById(R.id.btnBreed);
        Button btnBack = findViewById(R.id.btnBack);
        Button btnEncyclopedia = findViewById(R.id.btnEncyclopedia);

        lvCats.setAdapter(new CatAdapter());

        btnEncyclopedia.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startActivity(new Intent(this, CatEncyclopediaActivity.class));
        });

        btnBreed.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            startActivity(new Intent(this, BreedingActivity.class));
        });

        btnBack.setOnClickListener(v -> finish());
    }

    private String moodEmoji(Cat cat) {
        int h = cat.getHappiness();
        if      (h >= 80) return "\uD83D\uDE0A";  // 😊
        else if (h >= 50) return "\uD83D\uDE10";  // 😐
        else               return "\uD83D\uDE3F";  // 😿
    }

    private class CatAdapter extends BaseAdapter {
        @Override
        public int getCount() { return gameData.getCats().size(); }
        @Override
        public Object getItem(int position) { return gameData.getCats().get(position); }
        @Override
        public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Cat cat = gameData.getCats().get(position);
            if (convertView == null) {
                convertView = LayoutInflater.from(CatListActivity.this).inflate(R.layout.item_cat, parent, false);
            }

            ImageView ivCat = convertView.findViewById(R.id.ivCatItem);
            TextView tvName = convertView.findViewById(R.id.tvCatItemName);
            TextView tvInfo = convertView.findViewById(R.id.tvCatItemInfo);

            ivCat.setImageResource(getCatImage(cat));
            tvName.setText(cat.getName() + (cat.isMale() ? " \u2642" : " \u2640") + "  " + moodEmoji(cat));
            tvInfo.setText(cat.getStageName()
                    + " | \uD83D\uDC93" + cat.getHappiness()
                    + " | \uD83C\uDF56" + cat.getHunger()
                    + " | \uD83D\uDEBF" + cat.getCleanliness()
                    + " | \uD83C\uDF31" + cat.getGrowth() + "/" + cat.getMaxGrowth()
                    + getBreedStatus(cat));

            // Color row by mood
            int h = cat.getHappiness();
            if      (h >= 80) convertView.setBackgroundColor(0xFFE8F5E9);  // light green
            else if (h >= 50) convertView.setBackgroundColor(0xFFFFFDE7);  // light yellow
            else               convertView.setBackgroundColor(0xFFFFEBEE);  // light red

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

    private int getCatImage(Cat cat) {
        switch (cat.getType()) {
            case 0: return cat.isMale() ? R.drawable.cat_black_m : R.drawable.cat_black_f;
            case 1: return cat.isMale() ? R.drawable.cat_orange_m : R.drawable.cat_orange_f;
            case 2: return cat.isMale() ? R.drawable.cat_white_m : R.drawable.cat_white_f;
            case 3: return cat.isMale() ? R.drawable.cat_gray_m : R.drawable.cat_gray_f;
            case 4: return cat.isMale() ? R.drawable.cat_brown_m : R.drawable.cat_brown_f;
            case 5: return cat.isMale() ? R.drawable.cat_panda_m : R.drawable.cat_panda_f;
            case 6: return cat.isMale() ? R.drawable.cat_raccoon_m : R.drawable.cat_raccoon_f;
            case 7: return cat.isMale() ? R.drawable.cat_golden_m : R.drawable.cat_golden_f;
            case 8: return cat.isMale() ? R.drawable.cat_silver_m : R.drawable.cat_silver_f;
            case 9: return cat.isMale() ? R.drawable.cat_milk_m : R.drawable.cat_milk_f;
            case 10: return cat.isMale() ? R.drawable.cat_calico_m : R.drawable.cat_calico_f;
            case 11: return cat.isMale() ? R.drawable.cat_siamese_m : R.drawable.cat_siamese_f;
            case 12: return cat.isMale() ? R.drawable.cat_tortie_m : R.drawable.cat_tortie_f;
            case 13: return cat.isMale() ? R.drawable.cat_blue_m : R.drawable.cat_blue_f;
            case 14: return cat.isMale() ? R.drawable.cat_orangetabby_m : R.drawable.cat_orangetabby_f;
            case 15: return cat.isMale() ? R.drawable.cat_silvertabby_m : R.drawable.cat_silvertabby_f;
            case 16: return cat.isMale() ? R.drawable.cat_browntabby_m : R.drawable.cat_browntabby_f;
            case 17: return cat.isMale() ? R.drawable.cat_mackerel_m : R.drawable.cat_mackerel_f;
            case 18: return cat.isMale() ? R.drawable.cat_cream_m : R.drawable.cat_cream_f;
            case 19: return cat.isMale() ? R.drawable.cat_lilac_m : R.drawable.cat_lilac_f;
            case 20: return R.drawable.briar_bear;
            case 21: return R.drawable.briar_bear2;
            case 22: return R.drawable.xi_yangyang;
            default: return R.drawable.cat_black_m;
        }
    }

    private String getBreedStatus(Cat cat) {
        if (cat.isCanBreed()) {
            return " | \u2764\uFE0F\u53EF\u7E41\u6B96(" + (3 - cat.getBreedCount()) + "/3)";
        }
        if (cat.getStage() >= Cat.STAGE_ADULT && cat.getBreedCount() >= 3) {
            return " | \uD83D\uDD12\u5DF2\u6EE1";
        }
        return "";
    }
}
