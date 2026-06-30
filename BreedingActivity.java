package com.lovecat.game;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.lovecat.game.data.Cat;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.util.SoundManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class BreedingActivity extends AppCompatActivity {

    private static final String[] CAT_TYPE_NAMES = {
        "\u9ED1\u732B", "\u6A58\u732B", "\u767D\u732B", "\u7070\u732B", "\u68D5\u732B",
        "\u718A\u732B\u732B", "\u6D63\u718A\u732B", "\u91D1\u6E10\u5C42", "\u9280\u6E10\u5C42", "\u725B\u5976\u732B",
        "\u4E09\u82B1\u732B", "\u6691\u7F57\u732B", "\u7479\u7519", "\u84DD\u732B", "\u6A58\u5B50\u732B",
        "\u9280\u8272\u53E4\u5178\u6591\u732B", "\u68D5\u8272\u864E\u6591\u732B", "\u6A58\u8272\u9C7C\u9AA8\u6591\u732B", "\u5976\u6CB9\u732B", "\u7D2B\u6676\u732B",
        "\u718A\u5927", "\u718A\u4E8C", "\u559C\u7F8A\u7F8A"
    };

    // Suggested name pools for random picks
    private static final String[][] NAME_POOLS = {
        // cute food names
        {"\u5C0F\u56E2\u5B50", "\u7C73\u7C92", "\u6C64\u5706", "\u68C9\u82B1", "\u5E03\u4E01",
         "\u8C46\u8150", "\u9EA6\u7247", "\u82B1\u751F", "\u82B9\u679C", "\u8461\u8404"},
        // personality names
        {"\u5C0F\u9B41\u7CBE", "\u5C0F\u6DE1\u5B9A", "\u5C0F\u6D6E\u8499", "\u5C0F\u6E29\u67D4", "\u5C0F\u706B\u70ED",
         "\u5C0F\u51B0\u9732", "\u5C0F\u6661\u664F", "\u5C0F\u5916\u5411", "\u5C0F\u5185\u6577", "\u5C0F\u751F\u52C7"},
        // color-based
        {"\u96EA\u5757\u5757", "\u82B1\u82B1", "\u6591\u70B9\u70B9", "\u9ED1\u767D\u767D", "\u91D1\u6BDB\u6BDB",
         "\u7070\u6E7F\u6E7F", "\u6A59\u8272\u5976\u8336", "\u767D\u96EA\u5B50", "\u5956\u4E4C\u4E4C", "\u5C0F\u82B1\u732B"}
    };

    private Spinner spinnerMale, spinnerFemale;
    private ImageView ivMale, ivFemale, ivBabyPreview;
    private TextView tvResult, tvBabyTypeHint;
    private GameData gameData;
    private List<Cat> maleCats, femaleCats;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_breeding);

        gameData = SaveManager.getInstance().loadGameData();

        spinnerMale    = findViewById(R.id.spinnerMale);
        spinnerFemale  = findViewById(R.id.spinnerFemale);
        ivMale         = findViewById(R.id.ivMale);
        ivFemale       = findViewById(R.id.ivFemale);
        ivBabyPreview  = findViewById(R.id.ivBabyPreview);
        tvBabyTypeHint = findViewById(R.id.tvBabyTypeHint);
        tvResult       = findViewById(R.id.tvResult);
        Button btnBreed = findViewById(R.id.btnBreed);
        Button btnBack  = findViewById(R.id.btnBack);

        if (!gameData.isBreedingUnlocked()) {
            tvResult.setText("\u7E41\u6B96\u529F\u80FD\u5728\u7B2C7\u5173\u89E3\u9501!");
            btnBreed.setEnabled(false);
        }

        loadCats();
        updateBabyPreview();

        btnBreed.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            showNamingDialog();
        });

        btnBack.setOnClickListener(v -> finish());
    }

    // ── Spinner listeners update baby preview ────────────────────────────────
    private void loadCats() {
        maleCats = new ArrayList<>();
        femaleCats = new ArrayList<>();
        for (Cat cat : gameData.getCats()) {
            if (cat.isCanBreed()) {
                if (cat.isMale()) maleCats.add(cat);
                else femaleCats.add(cat);
            }
        }

        ArrayAdapter<String> maleAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item);
        for (Cat c : maleCats) maleAdapter.add(c.getName() + " (\u5DF2\u914D" + c.getBreedCount() + "/3)");
        maleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMale.setAdapter(maleAdapter);

        ArrayAdapter<String> femaleAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item);
        for (Cat c : femaleCats) femaleAdapter.add(c.getName() + " (\u5DF2\u914D" + c.getBreedCount() + "/3)");
        femaleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFemale.setAdapter(femaleAdapter);

        spinnerMale.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                ivMale.setImageResource(getCatImage(maleCats.get(position)));
                updateBabyPreview();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        spinnerFemale.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                ivFemale.setImageResource(getCatImage(femaleCats.get(position)));
                updateBabyPreview();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    /** Show a live preview of what baby type will be produced */
    private void updateBabyPreview() {
        if (ivBabyPreview == null || tvBabyTypeHint == null) return;
        if (maleCats.isEmpty() || femaleCats.isEmpty()) {
            ivBabyPreview.setVisibility(View.GONE);
            tvBabyTypeHint.setText("\u9700\u8981\u4E00\u53EA\u6210\u5E74\u516C\u732B\u548C\u6BCD\u732B");
            return;
        }
        int mIdx = spinnerMale.getSelectedItemPosition();
        int fIdx = spinnerFemale.getSelectedItemPosition();
        if (mIdx < 0 || fIdx < 0 || mIdx >= maleCats.size() || fIdx >= femaleCats.size()) return;

        Cat male   = maleCats.get(mIdx);
        Cat female = femaleCats.get(fIdx);
        int babyType = (male.getType() + female.getType()) % 23;

        ivBabyPreview.setVisibility(View.VISIBLE);
        ivBabyPreview.setImageResource(getBabyImage(babyType));
        tvBabyTypeHint.setText("\u9884\u6D4B\u540E\u4EE3\uFF1A" + CAT_TYPE_NAMES[babyType] + " \u2728");
    }

    // ── Naming dialog ────────────────────────────────────────────────────────
    private void showNamingDialog() {
        if (maleCats.isEmpty() || femaleCats.isEmpty()) {
            Toast.makeText(this, "\u9700\u8981\u4E00\u53EA\u6210\u5E74\u516C\u732B\u548C\u4E00\u53EA\u6210\u5E74\u6BCD\u732B!", Toast.LENGTH_SHORT).show();
            return;
        }
        if (gameData.getCoins() < 200) {
            Toast.makeText(this, "\u7E41\u6B96\u9700\u8981200\u91D1\u5E01!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Inflate naming dialog view
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_name_cat, null);
        EditText etName = dialogView.findViewById(R.id.etBabyName);
        Button   btnRandom = dialogView.findViewById(R.id.btnRandomName);
        ImageView ivPreview = dialogView.findViewById(R.id.ivDialogCatPreview);
        TextView tvTypeLabel = dialogView.findViewById(R.id.tvDialogTypeLabel);

        // Limit name length to 8 characters
        etName.setFilters(new InputFilter[]{new InputFilter.LengthFilter(8)});

        // Show baby type preview in dialog
        Cat male   = maleCats.get(spinnerMale.getSelectedItemPosition());
        Cat female = femaleCats.get(spinnerFemale.getSelectedItemPosition());
        int babyType = (male.getType() + female.getType()) % 23;
        ivPreview.setImageResource(getBabyImage(babyType));
        tvTypeLabel.setText(CAT_TYPE_NAMES[babyType]);

        // Set a random suggested name by default
        etName.setText(getRandomName());

        btnRandom.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            etName.setText(getRandomName());
            etName.setSelection(etName.getText().length()); // cursor to end
        });

        new AlertDialog.Builder(this)
                .setTitle("\uD83D\uDC76 \u7ED9\u5C0F\u732B\u53D6\u4E2A\u540D\u5B57\uFF01")
                .setView(dialogView)
                .setCancelable(false)
                .setPositiveButton("\u786E\u8BA4\u53D6\u540D", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) name = getRandomName();
                    doBreed(name, babyType);
                })
                .setNegativeButton("\u518D\u60F3\u60F3", null)
                .show();
    }

    private void doBreed(String babyName, int babyType) {
        gameData.spendCoins(200);

        // Increment breed count for both parents (max 3 each)
        int mIdx = spinnerMale.getSelectedItemPosition();
        int fIdx = spinnerFemale.getSelectedItemPosition();
        if (mIdx >= 0 && mIdx < maleCats.size()) maleCats.get(mIdx).incrementBreedCount();
        if (fIdx >= 0 && fIdx < femaleCats.size()) femaleCats.get(fIdx).incrementBreedCount();

        Cat baby = new Cat("cat_baby_" + System.currentTimeMillis(), babyName, babyType);
        gameData.getCats().add(baby);
        gameData.unlockCatType(babyType);
        gameData.claimCatType(babyType);
        gameData.setPendingNewCatName(babyName + "(" + CAT_TYPE_NAMES[babyType] + ")");
        gameData.awardBreed();
        java.util.List<Integer> newAch = gameData.checkAchievements();
        SaveManager.getInstance().saveGameData(gameData);

        String achNote = newAch.isEmpty() ? "" : "\n\uD83C\uDFC6 \u65B0\u6210\u5C31\u89E3\u9501\uFF01";
        tvResult.setText("\u2728 \u7E41\u6B96\u6210\u529F\uFF01" + babyName + " \u51FA\u751F\u4E86\uFF01\u5DF2\u52A0\u5165\u56FE\u9274\u548C\u5BB6\u56ED!" + achNote);
        Toast.makeText(this, "\u606D\u559C\u83B7\u5F97\u65B0\u5C0F\u732B " + babyName + "!", Toast.LENGTH_LONG).show();

        // Reload cat lists to update spinners with new breed counts
        loadCats();

        // Allow user to rename the newborn kitten
        showRenameDialog(baby);
    }

    /** Allow user to rename the newborn kitten after breeding */
    private void showRenameDialog(Cat baby) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_name_cat, null);
        EditText etName = dialogView.findViewById(R.id.etBabyName);
        Button btnRandom = dialogView.findViewById(R.id.btnRandomName);
        ImageView ivPreview = dialogView.findViewById(R.id.ivDialogCatPreview);
        TextView tvTypeLabel = dialogView.findViewById(R.id.tvDialogTypeLabel);

        etName.setFilters(new InputFilter[]{new InputFilter.LengthFilter(8)});
        ivPreview.setImageResource(getBabyImage(baby.getType(), baby.isMale()));
        tvTypeLabel.setText(CAT_TYPE_NAMES[baby.getType()]);
        etName.setText(baby.getName());

        btnRandom.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            etName.setText(getRandomName());
            etName.setSelection(etName.getText().length());
        });

        new AlertDialog.Builder(this)
                .setTitle("\u270F\uFE0F \u8981\u4FEE\u6539\u5C0F\u732B\u540D\u5B57\u5417\uFF1F")
                .setView(dialogView)
                .setPositiveButton("\u786E\u8BA4\u4FEE\u6539", (d, w) -> {
                    String newName = etName.getText().toString().trim();
                    if (!newName.isEmpty() && !newName.equals(baby.getName())) {
                        baby.setName(newName);
                        gameData.setPendingNewCatName(newName + "(" + CAT_TYPE_NAMES[baby.getType()] + ")");
                        SaveManager.getInstance().saveGameData(gameData);
                        tvResult.setText("\u2728 \u7E41\u6B96\u6210\u529F\uFF01" + newName + " \u51FA\u751F\u4E86\uFF01\u5DF2\u52A0\u5165\u56FE\u9274\u548C\u5BB6\u56ED!");
                        Toast.makeText(this, "\u5C0F\u732B\u5DF2\u6539\u540D\u4E3A " + newName + "!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("\u5C31\u8FD9\u6837\u5427", null)
                .show();
    }

    private String getRandomName() {
        Random rnd = new Random();
        String[] pool = NAME_POOLS[rnd.nextInt(NAME_POOLS.length)];
        return pool[rnd.nextInt(pool.length)];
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
        return getBabyImage(cat.getType(), cat.isMale());
    }

    private int getBabyImage(int type) {
        return getBabyImage(type, new Random().nextBoolean());
    }

    private int getBabyImage(int type, boolean male) {
        switch (type) {
            case 0:  return male ? R.drawable.cat_black_m        : R.drawable.cat_black_f;
            case 1:  return male ? R.drawable.cat_orange_m       : R.drawable.cat_orange_f;
            case 2:  return male ? R.drawable.cat_white_m        : R.drawable.cat_white_f;
            case 3:  return male ? R.drawable.cat_gray_m         : R.drawable.cat_gray_f;
            case 4:  return male ? R.drawable.cat_brown_m        : R.drawable.cat_brown_f;
            case 5:  return male ? R.drawable.cat_panda_m        : R.drawable.cat_panda_f;
            case 6:  return male ? R.drawable.cat_raccoon_m      : R.drawable.cat_raccoon_f;
            case 7:  return male ? R.drawable.cat_golden_m       : R.drawable.cat_golden_f;
            case 8:  return male ? R.drawable.cat_silver_m       : R.drawable.cat_silver_f;
            case 9:  return male ? R.drawable.cat_milk_m         : R.drawable.cat_milk_f;
            case 10: return male ? R.drawable.cat_calico_m       : R.drawable.cat_calico_f;
            case 11: return male ? R.drawable.cat_siamese_m      : R.drawable.cat_siamese_f;
            case 12: return male ? R.drawable.cat_tortie_m       : R.drawable.cat_tortie_f;
            case 13: return male ? R.drawable.cat_blue_m         : R.drawable.cat_blue_f;
            case 14: return male ? R.drawable.cat_orangetabby_m  : R.drawable.cat_orangetabby_f;
            case 15: return male ? R.drawable.cat_silvertabby_m  : R.drawable.cat_silvertabby_f;
            case 16: return male ? R.drawable.cat_browntabby_m   : R.drawable.cat_browntabby_f;
            case 17: return male ? R.drawable.cat_mackerel_m     : R.drawable.cat_mackerel_f;
            case 18: return male ? R.drawable.cat_cream_m        : R.drawable.cat_cream_f;
            case 19: return male ? R.drawable.cat_lilac_m        : R.drawable.cat_lilac_f;
            case 20: return R.drawable.briar_bear;
            case 21: return R.drawable.briar_bear2;
            case 22: return R.drawable.xi_yangyang;
            default: return R.drawable.cat_black_m;
        }
    }
}
