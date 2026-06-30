package com.lovecat.game;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.InputFilter;
import android.text.Spanned;
import android.util.Patterns;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.network.AuthApi;
import com.lovecat.game.network.HttpClient;
import com.lovecat.game.network.TokenManager;

/**
 * 邮箱验证码登录页面
 * 校园网环境适配：发送前检查网络、更详细的错误提示、失败后可重试
 */
public class EmailLoginActivity extends AppCompatActivity {

    private TextInputLayout tilEmail;
    private TextInputLayout tilCode;
    private TextInputEditText etEmail;
    private TextInputEditText etCode;
    private MaterialButton btnSendCode;
    private MaterialButton btnEmailLogin;
    private TextView tvGoBack;

    private CountDownTimer countDownTimer;
    private boolean isCountingDown = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_phone_login);

        tilEmail = findViewById(R.id.tilEmail);
        tilCode = findViewById(R.id.tilCode);
        etEmail = findViewById(R.id.etEmail);
        etCode = findViewById(R.id.etCode);
        btnSendCode = findViewById(R.id.btnSendCode);
        btnEmailLogin = findViewById(R.id.btnEmailLogin);
        tvGoBack = findViewById(R.id.tvGoBack);

        // 文本监听：控制登录按钮状态
        TextWatcher loginWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                updateLoginButtonState();
            }
        };
        etEmail.addTextChangedListener(loginWatcher);
        etCode.addTextChangedListener(loginWatcher);

        // 发送验证码
        btnSendCode.setOnClickListener(v -> sendCode());

        // 登录
        btnEmailLogin.setOnClickListener(v -> attemptLogin());

        // 返回
        tvGoBack.setOnClickListener(v -> finish());

        updateLoginButtonState();
    }

    /**
     * 检查当前网络是否可用
     * 在校园网环境下，Wi-Fi 已连接但可能无法访问外网，此处做基础可达性检查
     */
    private boolean isNetworkAvailable() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true; // 无法获取服务时假定网络可用，由后续请求自行判断
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            return activeNetwork != null && activeNetwork.isConnectedOrConnecting();
        } catch (SecurityException e) {
            // ACCESS_NETWORK_STATE 权限被拒绝时降级：假定网络可用，让 OkHttp 层处理连接失败
            android.util.Log.w("EmailLogin", "isNetworkAvailable: permission denied, assuming network available", e);
            return true;
        } catch (Exception e) {
            // 其他异常也降级为假定网络可用，避免因网络检查本身导致崩溃
            android.util.Log.w("EmailLogin", "isNetworkAvailable: unexpected error, assuming network available", e);
            return true;
        }
    }

    private void updateLoginButtonState() {
        String email = getEmail();
        String code = getCode();
        btnEmailLogin.setEnabled(Patterns.EMAIL_ADDRESS.matcher(email).matches() && code.length() >= 4);
    }

    private String getEmail() {
        return etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
    }

    private String getCode() {
        return etCode.getText() != null ? etCode.getText().toString().trim() : "";
    }

    /** 发送验证码 */
    private void sendCode() {
        tilEmail.setError(null);
        String email = getEmail();

        if (email.isEmpty()) {
            tilEmail.setError("请输入邮箱");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("邮箱格式不正确");
            return;
        }

        // 校园网适配：发送前检查网络连接状态
        if (!isNetworkAvailable()) {
            Toast.makeText(this, "当前无网络连接，请检查 Wi-Fi 或移动网络", Toast.LENGTH_LONG).show();
            return;
        }

        // 立即禁用按钮 + 显示发送状态（防止重复点击 + 给用户即时反馈）
        btnSendCode.setEnabled(false);
        btnSendCode.setText("发送中...");

        AuthApi.sendCode(email, new HttpClient.ApiCallback<AuthApi.SendCodeData>() {
            @Override
            public void onSuccess(AuthApi.SendCodeData data) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(EmailLoginActivity.this, "验证码已发送到邮箱", Toast.LENGTH_SHORT).show();
                startCountDown();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                // 恢复按钮状态
                btnSendCode.setEnabled(true);
                btnSendCode.setText("获取验证码");

                // 分析错误消息并展示友好中文提示
                String lowerMsg = message.toLowerCase();

                if (message.contains("4001") || message.contains("冷却")) {
                    Toast.makeText(EmailLoginActivity.this, "发送太频繁，请稍后再试", Toast.LENGTH_SHORT).show();
                } else if (message.contains("4002") || message.contains("超限") || message.contains("上限")) {
                    Toast.makeText(EmailLoginActivity.this, "今日发送次数已达上限，请明天再试", Toast.LENGTH_SHORT).show();
                } else if (message.contains("5001") || message.contains("邮箱服务异常")) {
                    Toast.makeText(EmailLoginActivity.this, "邮箱服务异常，请稍后再试", Toast.LENGTH_SHORT).show();
                } else if (message.contains("4005") || message.contains("请求体过大")) {
                    Toast.makeText(EmailLoginActivity.this, "请求数据异常，请稍后重试", Toast.LENGTH_SHORT).show();
                } else if (message.contains("4006") || message.contains("请求格式异常") || message.contains("请求数据异常")) {
                    Toast.makeText(EmailLoginActivity.this, "网络波动，请稍后重试", Toast.LENGTH_SHORT).show();
                } else if (message.contains("length too long") || message.contains("input length")) {
                    // body parser 错误（Content-Length 不匹配等）
                    Toast.makeText(EmailLoginActivity.this, "网络波动，请稍后重试", Toast.LENGTH_SHORT).show();
                } else if (message.contains("DNS") || message.contains("域名")) {
                    Toast.makeText(EmailLoginActivity.this, "DNS 解析失败，请尝试切换网络（如关闭 Wi-Fi 使用移动网络）", Toast.LENGTH_LONG).show();
                } else if (message.contains("超时") || message.contains("timeout")) {
                    Toast.makeText(EmailLoginActivity.this, "网络超时（校园网可能较慢），请稍后重试", Toast.LENGTH_LONG).show();
                } else if (message.contains("重置") || message.contains("被中断") || message.contains("代理")) {
                    Toast.makeText(EmailLoginActivity.this, "连接被校园网代理中断，请尝试切换网络", Toast.LENGTH_LONG).show();
                } else if (message.contains("SSL") || message.contains("证书") || message.contains("handshake")) {
                    Toast.makeText(EmailLoginActivity.this, "SSL 连接被拦截（常见于校园网），请切换网络", Toast.LENGTH_LONG).show();
                } else if (message.contains("拒绝连接") || message.contains("refused")) {
                    Toast.makeText(EmailLoginActivity.this, "服务器拒绝连接，请确认后端服务是否已启动", Toast.LENGTH_LONG).show();
                } else if (message.contains("无法连接") || message.contains("无法找到")) {
                    Toast.makeText(EmailLoginActivity.this, "无法连接服务器，请确认后端服务已启动并检查网络", Toast.LENGTH_LONG).show();
                } else if (message.contains("unreachable") || message.contains("不可达") || message.contains("无法路由")) {
                    Toast.makeText(EmailLoginActivity.this, "服务器网络不可达，请确认 IP 地址和网络环境是否正确", Toast.LENGTH_LONG).show();
                } else if (message.contains("网络")) {
                    Toast.makeText(EmailLoginActivity.this, "网络连接失败，请检查网络后重试", Toast.LENGTH_SHORT).show();
                } else if (message.contains("网关") || message.contains("502") || message.contains("504")) {
                    Toast.makeText(EmailLoginActivity.this, "校园网出口异常，请稍后重试", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(EmailLoginActivity.this, message, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    /** 开始60秒倒计时 */
    private void startCountDown() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        isCountingDown = true;
        countDownTimer = new CountDownTimer(60_000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int seconds = (int) (millisUntilFinished / 1000);
                btnSendCode.setText(seconds + "s后重发");
            }

            @Override
            public void onFinish() {
                btnSendCode.setText("获取验证码");
                btnSendCode.setEnabled(true);
                isCountingDown = false;
            }
        };
        countDownTimer.start();
    }

    /** 执行登录 */
    private void attemptLogin() {
        tilCode.setError(null);
        String email = getEmail();
        String code = getCode();

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("请输入正确的邮箱");
            return;
        }
        if (code.length() < 4) {
            tilCode.setError("请输入验证码");
            return;
        }

        // 校园网适配：登录前检查网络
        if (!isNetworkAvailable()) {
            Toast.makeText(this, "当前无网络连接，请检查 Wi-Fi 或移动网络", Toast.LENGTH_LONG).show();
            return;
        }

        btnEmailLogin.setEnabled(false);
        btnEmailLogin.setText("登录中...");

        AuthApi.login(email, code, new HttpClient.ApiCallback<AuthApi.LoginData>() {
            @Override
            public void onSuccess(AuthApi.LoginData data) {
                if (isFinishing() || isDestroyed()) return;

                // 保存 Token
                TokenManager.getInstance().saveTokens(
                        data.accessToken,
                        data.refreshToken,
                        email
                );

                // 检查是否有本地存档需要上传
                String currentUser = "email_" + email;
                SaveManager.getInstance().setCurrentUser(currentUser);
                // 迁移旧本地存档到邮箱账号
                SaveManager.getInstance().migrateOldGameData();
                GameData localData = SaveManager.getInstance().loadGameData();

                // 先尝试从云端同步
                SaveManager.getInstance().autoSync(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    navigateToMain();
                });
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                btnEmailLogin.setEnabled(true);
                btnEmailLogin.setText("登  录");

                if (message.contains("4003") || message.contains("验证码错误") || message.contains("验证码已过期")) {
                    tilCode.setError("验证码错误或已过期，请重新获取");
                } else if (message.contains("4004") || message.contains("邮箱格式")) {
                    tilEmail.setError("邮箱格式不正确");
                } else if (message.contains("DNS") || message.contains("域名")) {
                    Toast.makeText(EmailLoginActivity.this, "DNS 解析失败，请尝试切换网络", Toast.LENGTH_LONG).show();
                } else if (message.contains("超时") || message.contains("timeout")) {
                    Toast.makeText(EmailLoginActivity.this, "网络超时，校园网可能较慢，请稍后重试", Toast.LENGTH_LONG).show();
                } else if (message.contains("代理") || message.contains("被中断") || message.contains("重置")) {
                    Toast.makeText(EmailLoginActivity.this, "连接被校园网代理中断，请切换网络后重试", Toast.LENGTH_LONG).show();
                } else if (message.contains("拒绝连接") || message.contains("refused")) {
                    Toast.makeText(EmailLoginActivity.this, "服务器拒绝连接，请确认后端服务是否已启动", Toast.LENGTH_LONG).show();
                } else if (message.contains("无法连接") || message.contains("无法找到")) {
                    Toast.makeText(EmailLoginActivity.this, "无法连接服务器，请确认后端服务已启动并检查网络", Toast.LENGTH_LONG).show();
                } else if (message.contains("unreachable") || message.contains("不可达") || message.contains("无法路由")) {
                    Toast.makeText(EmailLoginActivity.this, "服务器网络不可达，请确认 IP 地址和网络环境是否正确", Toast.LENGTH_LONG).show();
                } else if (message.contains("网关") || message.contains("502") || message.contains("504")) {
                    Toast.makeText(EmailLoginActivity.this, "校园网出口拥堵，请稍后重试", Toast.LENGTH_LONG).show();
                } else if (message.contains("网络")) {
                    Toast.makeText(EmailLoginActivity.this, "网络连接失败，请稍后重试", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(EmailLoginActivity.this, message, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    /** 跳转到主界面 */
    private void navigateToMain() {
        // 防御性检查：Activity 可能已被销毁
        if (isFinishing() || isDestroyed()) return;

        try {
            GameData gameData = SaveManager.getInstance().loadGameData();
            if (gameData == null || gameData.getCats() == null || gameData.getCats().isEmpty()) {
                Intent intent = new Intent(this, AdoptCatActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
            } else {
                Intent intent = new Intent(this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
            }
            finish();
        } catch (Exception e) {
            android.util.Log.e("EmailLogin", "navigateToMain crash: " + e.getMessage(), e);
            // 即使跳转失败也尝试回到登录页
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}
