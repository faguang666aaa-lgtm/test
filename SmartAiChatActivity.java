package com.lovecat.game;

import android.os.Bundle;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.lovecat.game.network.SmartAiApi;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * 猫咪聊天界面
 *
 * 特性：
 * - RecyclerView 展示聊天记录（用户消息右侧蓝色气泡，猫咪回复左侧灰色气泡）
 * - 发送时显示"猫咪正在思考..."加载状态
 * - 自动滚动到最新消息
 * - 上下文对话支持（通过固定 userId + 猫咪名字实现）
 * - 猫咪角色扮演：根据猫咪状态自动生成撒娇/抱怨/提醒消息
 * - 使用硬编码的默认 API Key
 */
public class SmartAiChatActivity extends AppCompatActivity {

    // ═══════════════════════════════════════════════════════════
    // 用户可在此填入自己的 API Key
    // ═══════════════════════════════════════════════════════════
    private static final String DEFAULT_API_KEY = "PmkCzihqXWSDJQsduot";

    /** 固定的用户标识前缀，加上猫咪名字用于猫咪聊天上下文记忆 */
    private static final String FIXED_USER_ID = "lovecat_user";

    // ── 猫咪数据（从 Intent 接收）──────────────────────────
    private String catName = "猫咪";
    private int catHunger = 100;
    private int catCleanliness = 100;
    private int catHappiness = 100;
    private String catStage = "成年期";
    private String catGender = "公";
    private int catIndex = 1;
    private int catCount = 1;

    // ── UI 组件 ────────────────────────────────────────────
    private RecyclerView rvChatMessages;
    private EditText etMessage;
    private ImageButton btnSend;
    private ImageButton btnBack;
    private LinearLayout layoutLoading;
    private TextView tvLoadingText;

    // ── 数据 ────────────────────────────────────────────────
    private final List<ChatMessage> messageList = new ArrayList<>();
    private ChatMessageAdapter adapter;

    /** 是否正在等待猫咪回复（防止重复发送） */
    private boolean isWaitingForReply = false;

    /** 聊天历史 SharedPreferences 文件名 */
    private static final String CHAT_HISTORY_PREFS = "lovecat_chat_history";
    private final Gson gson = new Gson();

    // ── 生命周期 ────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_smartai_chat);

        // 读取猫咪数据
        readCatIntent();

        // 设置标题
        setTitle(catName + " 的聊天");

        initViews();
        initRecyclerView();
        initListeners();

        // 更新标题栏文字
        updateTitleBar();

        // 加载聊天历史，如果是第一次打开则显示欢迎+状态提醒
        boolean hasHistory = loadChatHistory();
        if (!hasHistory) {
            addAiMessage("喵~ 我是" + catName + "，有什么想对我说的吗？😸");
            generateStatusReminders();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveChatHistory();
    }

    // ── 聊天历史持久化 ───────────────────────────────────────

    /** 保存聊天记录到 SharedPreferences */
    private void saveChatHistory() {
        if (messageList.isEmpty()) return;
        String key = "history_" + catName;
        String json = gson.toJson(messageList);
        getSharedPreferences(CHAT_HISTORY_PREFS, Context.MODE_PRIVATE)
                .edit().putString(key, json).apply();
    }

    /** 加载聊天记录，返回 true 表示有历史 */
    private boolean loadChatHistory() {
        String key = "history_" + catName;
        String json = getSharedPreferences(CHAT_HISTORY_PREFS, Context.MODE_PRIVATE)
                .getString(key, null);
        if (json == null || json.isEmpty()) return false;

        try {
            Type listType = new TypeToken<List<ChatMessage>>(){}.getType();
            List<ChatMessage> saved = gson.fromJson(json, listType);
            if (saved != null && !saved.isEmpty()) {
                messageList.addAll(saved);
                adapter.notifyDataSetChanged();
                scrollToBottom();
                return true;
            }
        } catch (Exception e) {
            // 反序列化异常，清除损坏的历史
            getSharedPreferences(CHAT_HISTORY_PREFS, Context.MODE_PRIVATE)
                    .edit().remove(key).apply();
        }
        return false;
    }

    // ── 读取 Intent 中的猫咪数据 ──────────────────────────────

    private void readCatIntent() {
        String name = getIntent().getStringExtra("cat_name");
        if (name != null && !name.isEmpty()) {
            catName = name;
        }
        catHunger = getIntent().getIntExtra("cat_hunger", 100);
        catCleanliness = getIntent().getIntExtra("cat_cleanliness", 100);
        catHappiness = getIntent().getIntExtra("cat_happiness", 100);
        String stage = getIntent().getStringExtra("cat_stage");
        if (stage != null && !stage.isEmpty()) {
            catStage = stage;
        }
        String gender = getIntent().getStringExtra("cat_gender");
        if (gender != null && !gender.isEmpty()) {
            catGender = gender;
        }
        catIndex = getIntent().getIntExtra("cat_index", 1);
        catCount = getIntent().getIntExtra("cat_count", 1);
    }

    // ── 更新标题栏文字 ──────────────────────────────────────

    private void updateTitleBar() {
        TextView tvTitle = findViewById(R.id.tvTitle);
        if (tvTitle != null) {
            tvTitle.setText("🐱 " + catName + " 的聊天");
        }
    }

    // ── 自动生成状态提醒消息 ────────────────────────────────

    private void generateStatusReminders() {
        // 饥饿提醒
        if (catHunger < 50) {
            String msg = catHunger < 20
                    ? "主人我好饿呀，快要饿晕了喵~ 可以给我些吃的吗？😿"
                    : "主人，我的肚子有点饿了，想吃点东西喵~ 🐟";
            addAiMessage(msg);
        }

        // 清洁提醒
        if (catCleanliness < 50) {
            String msg = catCleanliness < 20
                    ? "主人！我的毛都打结了，好难受，帮我洗洗吧~ 😿"
                    : "主人，我身上有点脏脏的，能帮我洗个澡吗？🛁";
            addAiMessage(msg);
        }

        // 快乐提醒
        if (catHappiness < 30) {
            addAiMessage("主人，我好无聊呀，陪我玩一会好不好？🎾");
        }

        // 状态优秀时的开心消息
        if (catHunger >= 80 && catCleanliness >= 80 && catHappiness >= 80) {
            addAiMessage("主人，我现在状态超好的！好开心喵~ ❤️");
        }
    }

    // ── 构建猫咪角色上下文 ──────────────────────────────────

    /**
     * 构建猫咪角色扮演的系统上下文提示词
     */
    private String buildCatContext() {
        StringBuilder sb = new StringBuilder();
        sb.append("【角色设定】你现在是一只名叫「");
        sb.append(catName);
        sb.append("」的");
        sb.append(catStage);
        sb.append(catGender);
        sb.append("猫，正在和你的主人聊天。");
        sb.append("当前状态：饥饿度");
        sb.append(catHunger);
        sb.append("/100，清洁度");
        sb.append(catCleanliness);
        sb.append("/100，快乐度");
        sb.append(catHappiness);
        sb.append("/100。");
        sb.append("注意：数值越低表示越糟糕。");
        sb.append(generateMoodHint());
        sb.append("请用可爱的猫咪口吻回复主人，适当使用「喵~」「咪~」等语气词。回复尽量简短（2-4句话）。");
        return sb.toString();
    }

    /**
     * 根据猫咪当前状态生成情绪提示
     */
    private String generateMoodHint() {
        StringBuilder sb = new StringBuilder();
        if (catHunger < 30) {
            sb.append("你现在非常饿，需要吃东西。");
        }
        if (catCleanliness < 30) {
            sb.append("你现在身上脏脏的，想洗澡。");
        }
        if (catHappiness < 30) {
            sb.append("你现在很不开心，想主人陪你玩。");
        }
        return sb.toString();
    }

    // ── 初始化 ──────────────────────────────────────────────

    private void initViews() {
        rvChatMessages = findViewById(R.id.rvChatMessages);
        etMessage = findViewById(R.id.etMessage);
        btnSend = findViewById(R.id.btnSend);
        btnBack = findViewById(R.id.btnBack);
        layoutLoading = findViewById(R.id.layoutLoading);
        tvLoadingText = findViewById(R.id.tvLoadingText);
    }

    private void initRecyclerView() {
        adapter = new ChatMessageAdapter(messageList, catName);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true); // 从底部开始显示
        rvChatMessages.setLayoutManager(layoutManager);
        rvChatMessages.setAdapter(adapter);
    }

    private void initListeners() {
        // 返回按钮
        btnBack.setOnClickListener(v -> finish());

        // 发送按钮
        btnSend.setOnClickListener(v -> sendMessage());

        // 键盘发送键
        etMessage.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND
                    || (event != null
                        && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                        && event.getAction() == KeyEvent.ACTION_DOWN)) {
                sendMessage();
                return true;
            }
            return false;
        });
    }

    // ── 发送消息 ────────────────────────────────────────────

    private void sendMessage() {
        String content = etMessage.getText().toString().trim();
        if (TextUtils.isEmpty(content)) {
            return;
        }

        // 防止重复发送
        if (isWaitingForReply) {
            Toast.makeText(this, "请等待猫咪回复后再发送新消息", Toast.LENGTH_SHORT).show();
            return;
        }

        // 添加用户消息到列表
        addUserMessage(content);

        // 清空输入框
        etMessage.setText("");

        // 显示加载状态
        showLoading(true);
        isWaitingForReply = true;

        // 构建带猫咪上下文的消息
        String fullMessage = buildCatContext() + "\n【主人说】" + content;
        String userId = FIXED_USER_ID + "_" + catName;

        // 调用 API
        SmartAiApi.getInstance().chat(
                DEFAULT_API_KEY,
                fullMessage,
                userId,
                new SmartAiApi.SmartAiCallback() {
                    @Override
                    public void onReply(String reply) {
                        showLoading(false);
                        isWaitingForReply = false;
                        addAiMessage(reply);
                    }

                    @Override
                    public void onError(String error) {
                        showLoading(false);
                        isWaitingForReply = false;
                        addAiMessage("抱歉，出了点问题：😿\n" + error);
                        Toast.makeText(SmartAiChatActivity.this, error, Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    // ── 消息列表操作 ────────────────────────────────────────

    private void addUserMessage(String content) {
        messageList.add(new ChatMessage(content, ChatMessage.Sender.USER));
        adapter.notifyItemInserted(messageList.size() - 1);
        scrollToBottom();
    }

    private void addAiMessage(String content) {
        messageList.add(new ChatMessage(content, ChatMessage.Sender.AI));
        adapter.notifyItemInserted(messageList.size() - 1);
        scrollToBottom();
    }

    private void scrollToBottom() {
        rvChatMessages.postDelayed(() -> {
            if (!messageList.isEmpty()) {
                rvChatMessages.smoothScrollToPosition(messageList.size() - 1);
            }
        }, 100);
    }

    private void showLoading(boolean show) {
        layoutLoading.setVisibility(show ? View.VISIBLE : View.GONE);
        if (tvLoadingText != null && show) {
            tvLoadingText.setText("猫咪正在思考...");
        }
    }

    // ═══════════════════════════════════════════════════════════
    // RecyclerView.Adapter — 聊天消息适配器
    // ═══════════════════════════════════════════════════════════

    private class ChatMessageAdapter extends RecyclerView.Adapter<ChatMessageAdapter.ViewHolder> {

        private final List<ChatMessage> messages;
        private final String catName;

        ChatMessageAdapter(List<ChatMessage> messages, String catName) {
            this.messages = messages;
            this.catName = (catName != null && !catName.isEmpty()) ? catName : "猫咪";
        }

        @Override
        public int getItemViewType(int position) {
            // 使用 ViewType 区分左右气泡布局
            return messages.get(position).isFromUser() ? 0 : 1;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_chat_message, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            ChatMessage message = messages.get(position);

            if (message.isFromUser()) {
                // 用户消息：靠右、蓝色气泡、不显示发送者标签
                holder.layoutBubbleContainer.setGravity(android.view.Gravity.END);
                holder.tvSender.setVisibility(View.GONE);
                holder.tvMessage.setBackgroundResource(R.drawable.bg_bubble_user);
                holder.tvMessage.setTextColor(0xFFFFFFFF); // 白色文字
                holder.tvMessage.setText(message.getContent());
            } else {
                // 猫咪消息：靠左、灰色气泡、显示猫咪名字
                holder.layoutBubbleContainer.setGravity(android.view.Gravity.START);
                holder.tvSender.setVisibility(View.VISIBLE);
                holder.tvSender.setText("🐱 " + catName);
                holder.tvMessage.setBackgroundResource(R.drawable.bg_bubble_ai);
                holder.tvMessage.setTextColor(0xFF333333); // 深色文字
                holder.tvMessage.setText(message.getContent());
            }
        }

        @Override
        public int getItemCount() {
            return messages.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            final LinearLayout layoutBubbleContainer;
            final TextView tvSender;
            final TextView tvMessage;

            ViewHolder(View itemView) {
                super(itemView);
                layoutBubbleContainer = itemView.findViewById(R.id.layoutBubbleContainer);
                tvSender = itemView.findViewById(R.id.tvSender);
                tvMessage = itemView.findViewById(R.id.tvMessage);
            }
        }
    }
}
