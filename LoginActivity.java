package com.lovecat.game;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.lovecat.game.auth.AuthManager;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.sdk.QQSdkHelper;
import com.tencent.tauth.IUiListener;
import com.tencent.tauth.Tencent;

/**
 * Login page Activity.
 * Handles user authentication and redirects to MainActivity on success.
 * Also supports multi-account switching.
 */
public class LoginActivity extends AppCompatActivity {

    private TextInputLayout tilUsername;
    private TextInputLayout tilPassword;
    private TextInputEditText etUsername;
    private TextInputEditText etPassword;
    private MaterialButton btnLogin;
    private TextView tvGoRegister;
    private TextView tvForgotPassword;
    private TextView tvCurrentAccount;   // shows currently-logged-in account (if any)
    private MaterialButton btnSwitchAccount; // "切换账号" button
    private MaterialButton btnEmailLogin;    // 邮箱登录按钮
    private MaterialButton btnQQLogin;       // QQ 登录按钮
    private AuthManager authManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        authManager = AuthManager.getInstance(this);

        // If already logged in AND we didn't arrive here intentionally for switching,
        // skip straight to MainActivity.
        boolean forceSwitch = getIntent().getBooleanExtra("force_switch", false);
        if (!forceSwitch && authManager.isLoggedIn()) {
            String username = authManager.getCurrentUser();
            if (username != null) {
                SaveManager.getInstance().setCurrentUser(username);
            }
            navigateToMain();
            return;
        }

        setupViews();
    }

    private void setupViews() {
        tilUsername        = findViewById(R.id.tilUsername);
        tilPassword        = findViewById(R.id.tilPassword);
        etUsername         = findViewById(R.id.etUsername);
        etPassword         = findViewById(R.id.etPassword);
        btnLogin           = findViewById(R.id.btnLogin);
        tvGoRegister       = findViewById(R.id.tvGoRegister);
        tvForgotPassword   = findViewById(R.id.tvForgotPassword);
        tvCurrentAccount   = findViewById(R.id.tvCurrentAccount);
        btnSwitchAccount   = findViewById(R.id.btnSwitchAccount);
        btnEmailLogin      = findViewById(R.id.tvEmailLogin);
        btnQQLogin         = findViewById(R.id.btnQQLogin);

        // Show / hide "currently logged in" banner
        String loggedInUser = authManager.getCurrentUser();
        if (loggedInUser != null && authManager.isLoggedIn()) {
            tvCurrentAccount.setVisibility(View.VISIBLE);
            tvCurrentAccount.setText("当前账号：" + loggedInUser);
            btnSwitchAccount.setVisibility(View.VISIBLE);
            // One-tap "continue as current user"
            btnSwitchAccount.setText("继续使用 " + loggedInUser);
            btnSwitchAccount.setOnClickListener(v -> {
                SaveManager.getInstance().setCurrentUser(loggedInUser);
                navigateToMain();
            });
        } else {
            if (tvCurrentAccount != null) tvCurrentAccount.setVisibility(View.GONE);
            if (btnSwitchAccount != null)  btnSwitchAccount.setVisibility(View.GONE);
        }

        // Pre-fill username from registration or intent
        String prefillUsername = getIntent().getStringExtra("prefill_username");
        if (prefillUsername != null && !prefillUsername.isEmpty()) {
            etUsername.setText(prefillUsername);
        }

        // Text watchers for button state
        TextWatcher loginWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                updateLoginButtonState();
            }
        };
        etUsername.addTextChangedListener(loginWatcher);
        etPassword.addTextChangedListener(loginWatcher);

        btnLogin.setOnClickListener(v -> attemptLogin());

        tvGoRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        tvForgotPassword.setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));

        btnEmailLogin.setOnClickListener(v ->
                startActivity(new Intent(this, EmailLoginActivity.class)));

        btnQQLogin.setOnClickListener(v ->
                startActivity(new Intent(this, QQSdkLoginActivity.class)));

        updateLoginButtonState();
    }

    /**
     * onActivityResult 兜底转发：
     * 正常情况下 QQ SDK 回调会到达 QQSdkLoginActivity.onActivityResult，
     * 但如果因系统回收、Activity 栈异常等原因导致回调路由到了 LoginActivity，
     * 此兜底逻辑会将结果转发给 QQ SDK 的 IUiListener，避免静默丢失。
     */
    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        // 兜底：如果 QQSdkHelper 有挂起的 listener，转发 QQ SDK 回调
        IUiListener pendingListener = QQSdkHelper.getPendingListener();
        if (pendingListener != null && data != null) {
            android.util.Log.d("LoginActivity",
                    "Forwarding QQ SDK result to pending listener, requestCode=" + requestCode);
            Tencent.onActivityResultData(requestCode, resultCode, data, pendingListener);
        }
    }

    private void updateLoginButtonState() {
        String username = etUsername.getText() != null ? etUsername.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";
        btnLogin.setEnabled(!username.isEmpty() && !password.isEmpty());
    }

    private void attemptLogin() {
        tilUsername.setError(null);
        tilPassword.setError(null);

        String username = etUsername.getText() != null ? etUsername.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        if (username.isEmpty()) { tilUsername.setError("请输入用户名"); return; }
        if (password.isEmpty()) { tilPassword.setError("请输入密码");   return; }

        btnLogin.setEnabled(false);

        AuthManager.LoginResult result = authManager.login(username, password);

        if (result.isSuccess()) {
            SaveManager.getInstance().migrateOldGameData();
            navigateToMain();
        } else {
            btnLogin.setEnabled(true);
            String error = result.getErrorMessage();
            if ("用户名不存在".equals(error)) {
                tilUsername.setError(error);
            } else if ("密码错误".equals(error)) {
                tilPassword.setError(error);
            } else {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void navigateToMain() {
        // 登入顺序：注册→登入→领猫，无猫则先去领猫
        GameData gameData = SaveManager.getInstance().loadGameData();
        if (gameData == null || gameData.getCats().isEmpty()) {
            Intent intent = new Intent(this, AdoptCatActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } else {
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        }
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh "continue as" banner in case another account just registered
        if (tvCurrentAccount == null) return;
        String user = authManager.getCurrentUser();
        if (user != null && authManager.isLoggedIn()) {
            tvCurrentAccount.setVisibility(View.VISIBLE);
            tvCurrentAccount.setText("当前账号：" + user);
            if (btnSwitchAccount != null) {
                btnSwitchAccount.setVisibility(View.VISIBLE);
                btnSwitchAccount.setText("继续使用 " + user);
                btnSwitchAccount.setOnClickListener(v -> {
                    SaveManager.getInstance().setCurrentUser(user);
                    navigateToMain();
                });
            }
        }
    }
}
