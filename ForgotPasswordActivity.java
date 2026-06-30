package com.lovecat.game;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.lovecat.game.auth.AuthManager;

/**
 * Forgot password page Activity.
 * Allows users to reset their password by providing username and new password.
 */
public class ForgotPasswordActivity extends AppCompatActivity {

    private TextInputLayout tilUsername;
    private TextInputLayout tilNewPassword;
    private TextInputLayout tilConfirmPassword;
    private TextInputEditText etUsername;
    private TextInputEditText etNewPassword;
    private TextInputEditText etConfirmPassword;
    private MaterialButton btnResetPassword;
    private TextView tvBackToLogin;
    private AuthManager authManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        authManager = AuthManager.getInstance(this);
        setupViews();
    }

    private void setupViews() {
        tilUsername        = findViewById(R.id.tilUsername);
        tilNewPassword     = findViewById(R.id.tilNewPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        etUsername         = findViewById(R.id.etUsername);
        etNewPassword      = findViewById(R.id.etNewPassword);
        etConfirmPassword  = findViewById(R.id.etConfirmPassword);
        btnResetPassword   = findViewById(R.id.btnResetPassword);
        tvBackToLogin      = findViewById(R.id.tvBackToLogin);

        // Text watchers for button state
        TextWatcher resetWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                updateResetButtonState();
            }
        };
        etUsername.addTextChangedListener(resetWatcher);
        etNewPassword.addTextChangedListener(resetWatcher);
        etConfirmPassword.addTextChangedListener(resetWatcher);

        btnResetPassword.setOnClickListener(v -> attemptReset());

        tvBackToLogin.setOnClickListener(v -> finish());

        updateResetButtonState();
    }

    private void updateResetButtonState() {
        String username       = etUsername.getText() != null ? etUsername.getText().toString().trim() : "";
        String newPassword    = etNewPassword.getText() != null ? etNewPassword.getText().toString() : "";
        String confirmPassword = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString() : "";
        btnResetPassword.setEnabled(!username.isEmpty() && !newPassword.isEmpty() && !confirmPassword.isEmpty());
    }

    private void attemptReset() {
        // Clear previous errors
        tilUsername.setError(null);
        tilNewPassword.setError(null);
        tilConfirmPassword.setError(null);

        String username        = etUsername.getText() != null ? etUsername.getText().toString().trim() : "";
        String newPassword     = etNewPassword.getText() != null ? etNewPassword.getText().toString() : "";
        String confirmPassword = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString() : "";

        // Validate inputs
        if (username.isEmpty()) {
            tilUsername.setError("请输入用户名");
            return;
        }

        if (newPassword.isEmpty()) {
            tilNewPassword.setError("请输入新密码");
            return;
        }

        if (confirmPassword.isEmpty()) {
            tilConfirmPassword.setError("请再次输入新密码");
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            tilConfirmPassword.setError("两次输入的密码不一致");
            return;
        }

        btnResetPassword.setEnabled(false);

        // Call AuthManager to reset password
        AuthManager.ResetPasswordResult result = authManager.resetPassword(username, newPassword);

        if (result.isSuccess()) {
            Toast.makeText(this, "密码重置成功，请重新登录", Toast.LENGTH_LONG).show();
            finish();
        } else {
            btnResetPassword.setEnabled(true);
            String error = result.getErrorMessage();
            if ("用户名不存在".equals(error)) {
                tilUsername.setError(error);
            } else if (error != null && error.contains("密码")) {
                tilNewPassword.setError(error);
            } else {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
            }
        }
    }
}
