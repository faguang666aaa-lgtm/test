package com.lovecat.game;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.os.Bundle;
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
import com.lovecat.game.util.TaskProgressReporter;

public class CheckInActivity extends AppCompatActivity {

    private GameData gameData;
    private Button btnCheckIn;
    private TextView tvTitle, tvSubtitle, tvRewardResult, tvConsecutive;
    private LinearLayout llDayCards;
    private View rewardOverlay;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_check_in);

        gameData = SaveManager.getInstance().loadGameData();

        tvTitle       = findViewById(R.id.tvCheckInTitle);
        tvSubtitle    = findViewById(R.id.tvCheckInSubtitle);
        tvRewardResult = findViewById(R.id.tvRewardResult);
        tvConsecutive = findViewById(R.id.tvConsecutive);
        llDayCards    = findViewById(R.id.llDayCards);
        btnCheckIn    = findViewById(R.id.btnCheckIn);
        rewardOverlay = findViewById(R.id.rewardOverlay);

        Button btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        buildDayCards();
        updateState();

        btnCheckIn.setOnClickListener(v -> {
            SoundManager.getInstance().playClick();
            int[] reward = gameData.doCheckIn();
            if (reward != null) {
                SaveManager.getInstance().saveGameData(gameData);
                buildDayCards();
                updateState();
                showRewardAnim(reward);
                TaskProgressReporter.report("check_in", 1);
            }
        });
    }

    private void buildDayCards() {
        llDayCards.removeAllViews();
        int nextDayIndex = gameData.getNextCheckInDayIndex();
        boolean checkedToday = gameData.hasCheckedInToday();

        // Days already claimed = checkInDay (wraps 0-6), but if checked today then (nextDayIndex-1+7)%7 was just done
        // "claimed up to" index
        int claimedUpTo; // how many in current cycle are claimed
        if (checkedToday) {
            claimedUpTo = nextDayIndex == 0 ? 7 : nextDayIndex; // nextDayIndex was already incremented after claim
        } else {
            claimedUpTo = nextDayIndex; // 0 = nothing claimed yet in this cycle, or start of new cycle
        }

        String[] dayLabels = {"第1天","第2天","第3天","第4天","第5天","第6天","第7天"};
        String[] rewardLabels = rewardLabels();

        for (int i = 0; i < 7; i++) {
            View card = getLayoutInflater().inflate(R.layout.item_checkin_day, llDayCards, false);
            TextView tvDay     = card.findViewById(R.id.tvDayLabel);
            TextView tvReward  = card.findViewById(R.id.tvDayReward);
            TextView tvStatus  = card.findViewById(R.id.tvDayStatus);
            CardView cv        = card.findViewById(R.id.cvDay);

            tvDay.setText(dayLabels[i]);
            tvReward.setText(rewardLabels[i]);

            boolean isClaimed = i < claimedUpTo;
            boolean isToday   = (i == nextDayIndex % 7) && !checkedToday;

            if (isClaimed) {
                tvStatus.setText("✓");
                tvStatus.setTextColor(0xFF4CAF50);
                cv.setCardBackgroundColor(0xFFE8F5E9);
            } else if (isToday) {
                tvStatus.setText("今天");
                tvStatus.setTextColor(0xFFE91E63);
                cv.setCardBackgroundColor(0xFFFCE4EC);
                // Pulse animation on today's card
                ObjectAnimator pulse = ObjectAnimator.ofFloat(card, "scaleX", 1f, 1.06f, 1f);
                pulse.setDuration(900);
                pulse.setRepeatCount(ObjectAnimator.INFINITE);
                ObjectAnimator pulseY = ObjectAnimator.ofFloat(card, "scaleY", 1f, 1.06f, 1f);
                pulseY.setDuration(900);
                pulseY.setRepeatCount(ObjectAnimator.INFINITE);
                AnimatorSet set = new AnimatorSet();
                set.playTogether(pulse, pulseY);
                set.start();
                card.setTag(set);
            } else {
                tvStatus.setText("");
                cv.setCardBackgroundColor(0xFFF5F5F5);
            }

            llDayCards.addView(card);
        }
    }

    private String[] rewardLabels() {
        String[] labels = new String[7];
        for (int i = 0; i < 7; i++) {
            int[] r = GameData.CHECK_IN_REWARDS[i];
            switch (r[0]) {
                case 0: labels[i] = "\uD83E\uDE99 " + r[1]; break;   // 🪙
                case 1: labels[i] = "\u26A1 " + r[1]; break;          // ⚡
                case 2: labels[i] = "\uD83D\uDC1F\u00D7" + r[1]; break; // 🐟
                default: labels[i] = "?"; break;
            }
        }
        return labels;
    }

    private void updateState() {
        int consecutive = gameData.getConsecutiveDays();
        tvConsecutive.setText("已连续签到 " + consecutive + " 天");

        if (gameData.hasCheckedInToday()) {
            btnCheckIn.setEnabled(false);
            btnCheckIn.setText("今日已签到 ✓");
            btnCheckIn.setAlpha(0.6f);
            tvSubtitle.setText("明天再来领取新奖励哦～");
        } else {
            btnCheckIn.setEnabled(true);
            btnCheckIn.setText("立即签到");
            btnCheckIn.setAlpha(1.0f);
            int nextIdx = gameData.getNextCheckInDayIndex();
            int[] nextReward = GameData.CHECK_IN_REWARDS[nextIdx];
            tvSubtitle.setText("今日奖励：" + rewardDesc(nextReward));
        }
    }

    private String rewardDesc(int[] reward) {
        switch (reward[0]) {
            case 0: return "\uD83E\uDE99 金币 ×" + reward[1];
            case 1: return "\u26A1 体力 +" + reward[1];
            case 2: return "\uD83D\uDC1F 猫粮 ×" + reward[1] + "（价值" + (reward[1]*100) + "金币）";
            default: return "神秘奖励";
        }
    }

    private void showRewardAnim(int[] reward) {
        rewardOverlay.setVisibility(View.VISIBLE);
        rewardOverlay.setAlpha(0f);

        TextView tvRewardBig = rewardOverlay.findViewById(R.id.tvRewardBig);
        TextView tvRewardSmall = rewardOverlay.findViewById(R.id.tvRewardSmall);

        String emoji, line1, line2;
        switch (reward[0]) {
            case 0:
                emoji  = "\uD83E\uDE99";  // 🪙
                line1  = "+" + reward[1] + " 金币";
                line2  = "金币已存入钱包！";
                break;
            case 1:
                emoji  = "\u26A1";         // ⚡
                line1  = "+" + reward[1] + " 体力";
                line2  = "体力已恢复！";
                break;
            default:
                emoji  = "\uD83D\uDC1F";   // 🐟
                line1  = "猫粮 ×" + reward[1];
                line2  = "+" + (reward[1]*100) + " 金币已入账！";
                break;
        }

        tvRewardBig.setText(emoji + "\n" + line1);
        tvRewardSmall.setText(line2);

        // Animate overlay in
        ObjectAnimator fadeIn = ObjectAnimator.ofFloat(rewardOverlay, "alpha", 0f, 1f);
        fadeIn.setDuration(300);
        fadeIn.setInterpolator(new DecelerateInterpolator());

        ObjectAnimator scaleX = ObjectAnimator.ofFloat(tvRewardBig, "scaleX", 0.3f, 1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(tvRewardBig, "scaleY", 0.3f, 1f);
        scaleX.setDuration(500);
        scaleY.setDuration(500);
        scaleX.setInterpolator(new BounceInterpolator());
        scaleY.setInterpolator(new BounceInterpolator());

        AnimatorSet set = new AnimatorSet();
        set.play(fadeIn);
        set.play(scaleX).after(fadeIn);
        set.play(scaleY).with(scaleX);
        set.start();

        // Dismiss on tap
        rewardOverlay.setOnClickListener(v -> {
            rewardOverlay.setVisibility(View.GONE);
        });

        // Auto-dismiss after 3 seconds
        rewardOverlay.postDelayed(() -> rewardOverlay.setVisibility(View.GONE), 3000);
    }
}
