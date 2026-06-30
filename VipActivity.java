package com.lovecat.game;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.BounceInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.util.SoundManager;

public class VipActivity extends AppCompatActivity {

    private GameData gameData;
    private TextView tvVipStatus, tvCoinsNow, tvRechargedTotal;
    private View rewardOverlay;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vip);

        gameData = SaveManager.getInstance().loadGameData();

        tvVipStatus      = findViewById(R.id.tvVipStatus);
        tvCoinsNow       = findViewById(R.id.tvCoinsNow);
        tvRechargedTotal = findViewById(R.id.tvRechargedTotal);
        rewardOverlay    = findViewById(R.id.rewardOverlay);

        Button btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        buildPackCards();
        refreshHeader();
    }

    private void refreshHeader() {
        tvCoinsNow.setText("当前金币：" + gameData.getCoins());
        tvRechargedTotal.setText("累计充值：" + gameData.getTotalRecharged() + " 金币");
        if (gameData.isVip()) {
            tvVipStatus.setText(vipBadge(gameData.getVipLevel()) + "  VIP" + gameData.getVipLevel() + " 会员");
            tvVipStatus.setTextColor(vipColor(gameData.getVipLevel()));
        } else {
            tvVipStatus.setText("✨ 首次充值即享神秘大奖！");
            tvVipStatus.setTextColor(0xFF8B6914);
        }
    }

    private void buildPackCards() {
        LinearLayout container = findViewById(R.id.llPacks);
        container.removeAllViews();

        String[] packNames   = GameData.PACK_NAMES;
        int[][]  packs       = GameData.RECHARGE_PACKS;
        String[] tierLabels  = GameData.TIER_NAMES;
        String[] tierEmojis  = {"🎁","🌟","💫","👑"};
        int[]    tierColors  = {0xFF78909C, 0xFF26A69A, 0xFF7E57C2, 0xFFFFA000};

        for (int i = 0; i < packs.length; i++) {
            final int idx = i;
            int[] p = packs[i];
            int price    = p[0];
            int coinR    = p[1];
            int staminaR = p[2];
            int tier     = p[3];

            View card = LayoutInflater.from(this).inflate(R.layout.item_vip_pack, container, false);

            TextView tvName    = card.findViewById(R.id.tvPackName);
            TextView tvPrice   = card.findViewById(R.id.tvPackPrice);
            TextView tvCoins   = card.findViewById(R.id.tvPackCoins);
            TextView tvStamina = card.findViewById(R.id.tvPackStamina);
            TextView tvTier    = card.findViewById(R.id.tvPackTier);
            Button   btnBuy    = card.findViewById(R.id.btnBuyPack);
            CardView cv        = card.findViewById(R.id.cvPack);

            tvName.setText(packNames[i]);
            tvPrice.setText("花费 " + price + " 金币");
            tvCoins.setText("🪙 +" + coinR + " 金币");
            tvStamina.setText("⚡ +" + staminaR + " 体力");
            tvTier.setText(tierEmojis[tier] + " " + tierLabels[tier] + "神秘奖励");
            tvTier.setTextColor(tierColors[tier]);

            // Highlight premium packs with gradient-like tint
            if (tier == 3) {
                cv.setCardBackgroundColor(0xFFFFF8E1);
            } else if (tier == 2) {
                cv.setCardBackgroundColor(0xFFF3E5F5);
            }

            btnBuy.setOnClickListener(v -> {
                SoundManager.getInstance().playClick();
                onBuyPack(idx);
            });

            container.addView(card);
        }
    }

    private void onBuyPack(int packIndex) {
        int[] pack = GameData.RECHARGE_PACKS[packIndex];
        int price = pack[0];
        if (gameData.getCoins() < price) {
            new AlertDialog.Builder(this)
                    .setTitle("金币不足")
                    .setMessage("当前金币 " + gameData.getCoins() + "，需要 " + price + " 金币。\n\n可以通过完成关卡、每日签到来赚取更多金币！")
                    .setPositiveButton("好的", null)
                    .show();
            return;
        }

        // Confirm dialog
        String tierEmoji = new String[]{"🎁","🌟","💫","👑"}[pack[3]];
        new AlertDialog.Builder(this)
                .setTitle("确认充值 — " + GameData.PACK_NAMES[packIndex])
                .setMessage("花费 " + price + " 金币\n" +
                        "获得 🪙 " + pack[1] + " 金币 + ⚡ " + pack[2] + " 体力\n" +
                        tierEmoji + " 随机" + GameData.TIER_NAMES[pack[3]] + "神秘大奖\n\n确定充值吗？")
                .setPositiveButton("立即充值 ✨", (d, w) -> performRecharge(packIndex))
                .setNegativeButton("取消", null)
                .show();
    }

    private void performRecharge(int packIndex) {
        int[] prize = gameData.doRecharge(packIndex);
        if (prize == null) return;

        SaveManager.getInstance().saveGameData(gameData);
        refreshHeader();

        // Show prize animation
        showPrizeOverlay(prize, packIndex);
    }

    private void showPrizeOverlay(int[] prize, int packIndex) {
        rewardOverlay.setVisibility(View.VISIBLE);
        rewardOverlay.setAlpha(0f);

        TextView tvBig   = rewardOverlay.findViewById(R.id.tvPrizeBig);
        TextView tvSmall = rewardOverlay.findViewById(R.id.tvPrizeSmall);
        TextView tvTier  = rewardOverlay.findViewById(R.id.tvPrizeTier);
        TextView tvPack  = rewardOverlay.findViewById(R.id.tvPrizePack);

        int tier = GameData.RECHARGE_PACKS[packIndex][3];
        String[] tierEmojis = {"🎁","🌟","💫","👑"};
        String[] tierColors = {"#78909C","#26A69A","#7E57C2","#FFA000"};

        tvTier.setText(tierEmojis[tier] + " " + GameData.TIER_NAMES[tier] + "神秘大奖");
        tvTier.setTextColor(android.graphics.Color.parseColor(tierColors[tier]));
        tvPack.setText("— " + GameData.PACK_NAMES[packIndex] + " —");

        String emoji, line1, line2;
        switch (prize[0]) {
            case 0:
                emoji = "🪙"; line1 = "额外 +" + prize[1] + " 金币！"; line2 = "金币已入账，快去消费吧～";
                break;
            case 1:
                emoji = "⚡"; line1 = "体力 +" + prize[1] + "！"; line2 = "满血出发，继续闯关！";
                break;
            case 2:
                emoji = "🐟"; line1 = "猫粮 ×" + prize[1] + "！"; line2 = "+" + (prize[1]*100) + " 金币已入账！";
                break;
            case 3:
                emoji = "🐱"; line1 = "稀有猫咪解锁！"; line2 = "图鉴中出现新猫种，快去看看！";
                break;
            default:
                emoji = "✨"; line1 = "特殊道具 ×" + prize[1] + "！"; line2 = "+" + (prize[1]*200) + " 金币已入账！";
                break;
        }

        tvBig.setText(emoji + "\n" + line1);
        tvSmall.setText(line2);

        // Animate
        ObjectAnimator fadeIn = ObjectAnimator.ofFloat(rewardOverlay, "alpha", 0f, 1f);
        fadeIn.setDuration(350).setInterpolator(new DecelerateInterpolator());

        ObjectAnimator sx = ObjectAnimator.ofFloat(tvBig, "scaleX", 0.2f, 1.1f, 1f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(tvBig, "scaleY", 0.2f, 1.1f, 1f);
        sx.setDuration(600); sx.setInterpolator(new BounceInterpolator());
        sy.setDuration(600); sy.setInterpolator(new BounceInterpolator());

        AnimatorSet anim = new AnimatorSet();
        anim.play(fadeIn);
        anim.play(sx).after(200);
        anim.play(sy).with(sx);
        anim.start();

        rewardOverlay.setOnClickListener(v -> rewardOverlay.setVisibility(View.GONE));
        rewardOverlay.postDelayed(() -> rewardOverlay.setVisibility(View.GONE), 4000);
    }

    private String vipBadge(int level) {
        switch (level) {
            case 1: return "🥉";
            case 2: return "🥈";
            case 3: return "🥇";
            case 4: return "💎";
            default: return "✨";
        }
    }

    private int vipColor(int level) {
        switch (level) {
            case 1: return 0xFFBF8970;   // bronze
            case 2: return 0xFF78909C;   // silver
            case 3: return 0xFFFFA000;   // gold
            case 4: return 0xFF7E57C2;   // diamond purple
            default: return 0xFF8B6914;
        }
    }
}
