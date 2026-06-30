package com.lovecat.game;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.lovecat.game.auth.AuthManager;
import com.lovecat.game.auth.CaptchaGenerator;
import com.lovecat.game.auth.InputValidator;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.sdk.QQSdkHelper;
import com.tencent.tauth.IUiListener;
import com.tencent.tauth.Tencent;

/**
 * Registration page Activity.
 * Handles new user registration with form validation, CAPTCHA, and agreement.
 */
public class RegisterActivity extends AppCompatActivity {

    private TextInputLayout tilUsername;
    private TextInputLayout tilPhone;
    private TextInputLayout tilEmail;
    private TextInputLayout tilQQ;
    private TextInputLayout tilPassword;
    private TextInputLayout tilConfirmPassword;
    private TextInputLayout tilCaptcha;
    private TextInputEditText etUsername;
    private TextInputEditText etPhone;
    private TextInputEditText etEmail;
    private TextInputEditText etRegisterQQ;
    private TextInputEditText etPassword;
    private TextInputEditText etConfirmPassword;
    private TextInputEditText etCaptcha;
    private ImageView ivCaptcha;
    private ImageButton btnRefreshCaptcha;
    private CheckBox cbAgreement;
    private TextView tvAgreement;
    private MaterialButton btnRegister;
    private MaterialButton btnQQLogin;       // QQ 登录按钮

    private CaptchaGenerator captchaGenerator;
    private AuthManager authManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // Setup toolbar with back button
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("注册账号");
        }

        authManager = AuthManager.getInstance(this);
        captchaGenerator = new CaptchaGenerator();

        setupViews();
        setupCaptcha();
        setupTextWatchers();
        setupAgreementText();
        updateRegisterButtonState();
    }

    /**
     * Initializes view references and click listeners.
     */
    private void setupViews() {
        tilUsername = findViewById(R.id.tilUsername);
        tilPhone = findViewById(R.id.tilPhone);
        tilEmail = findViewById(R.id.tilEmail);
        tilQQ = findViewById(R.id.tilQQ);
        tilPassword = findViewById(R.id.tilPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        tilCaptcha = findViewById(R.id.tilCaptcha);
        etUsername = findViewById(R.id.etUsername);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        etRegisterQQ = findViewById(R.id.etRegisterQQ);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        etCaptcha = findViewById(R.id.etCaptcha);
        ivCaptcha = findViewById(R.id.ivCaptcha);
        btnRefreshCaptcha = findViewById(R.id.btnRefreshCaptcha);
        cbAgreement = findViewById(R.id.cbAgreement);
        tvAgreement = findViewById(R.id.tvAgreement);
        btnRegister = findViewById(R.id.btnRegister);
        btnQQLogin = findViewById(R.id.btnQQLogin);
        TextView tvGoLogin = findViewById(R.id.tvGoLogin);

        // Register button click
        btnRegister.setOnClickListener(v -> attemptRegister());

        // "已有账号？去登录" link
        if (tvGoLogin != null) {
            tvGoLogin.setOnClickListener(v ->
                    startActivity(new Intent(this, LoginActivity.class)));
        }

        // QQ 登录
        btnQQLogin.setOnClickListener(v ->
                startActivity(new Intent(this, QQSdkLoginActivity.class)));

        // Agreement checkbox change
        cbAgreement.setOnCheckedChangeListener((buttonView, isChecked) ->
                updateRegisterButtonState());
    }

    /**
     * Sets up the CAPTCHA image and refresh functionality.
     */
    private void setupCaptcha() {
        // Convert dp to pixels for CAPTCHA size
        float density = getResources().getDisplayMetrics().density;
        int widthPx = (int) (120 * density);
        int heightPx = (int) (40 * density);

        Bitmap captchaBitmap = captchaGenerator.generateCaptcha(widthPx, heightPx);
        ivCaptcha.setImageBitmap(captchaBitmap);

        // Click CAPTCHA image to refresh
        ivCaptcha.setOnClickListener(v -> refreshCaptcha());

        // Click refresh button
        btnRefreshCaptcha.setOnClickListener(v -> refreshCaptcha());
    }

    /**
     * Refreshes the CAPTCHA image.
     */
    private void refreshCaptcha() {
        Bitmap newBitmap = captchaGenerator.refresh();
        ivCaptcha.setImageBitmap(newBitmap);
        etCaptcha.setText("");
    }

    /**
     * Sets up TextWatchers for real-time form validation.
     */
    private void setupTextWatchers() {
        // Username validation
        etUsername.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                String username = s != null ? s.toString().trim() : "";
                if (!username.isEmpty()) {
                    InputValidator.ValidationResult result = InputValidator.validateUsername(username);
                    if (!result.isValid()) {
                        tilUsername.setError(result.getErrorMessage());
                    } else {
                        tilUsername.setError(null);
                    }
                } else {
                    tilUsername.setError(null);
                }
                updateRegisterButtonState();
            }
        });

        // Phone validation
        etPhone.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                String phone = s != null ? s.toString().trim() : "";
                if (!phone.isEmpty()) {
                    InputValidator.ValidationResult result = InputValidator.validatePhone(phone);
                    if (!result.isValid()) {
                        tilPhone.setError(result.getErrorMessage());
                    } else {
                        tilPhone.setError(null);
                    }
                } else {
                    tilPhone.setError(null);
                }
                updateRegisterButtonState();
            }
        });

        // Email validation
        etEmail.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                String email = s != null ? s.toString().trim() : "";
                if (!email.isEmpty()) {
                    InputValidator.ValidationResult result = InputValidator.validateEmail(email);
                    if (!result.isValid()) {
                        tilEmail.setError(result.getErrorMessage());
                    } else {
                        tilEmail.setError(null);
                    }
                } else {
                    tilEmail.setError(null);
                }
                updateRegisterButtonState();
            }
        });

        // Password validation
        etPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                String password = s != null ? s.toString() : "";
                if (!password.isEmpty()) {
                    InputValidator.ValidationResult result = InputValidator.validatePassword(password);
                    if (!result.isValid()) {
                        tilPassword.setError(result.getErrorMessage());
                    } else {
                        tilPassword.setError(null);
                    }
                } else {
                    tilPassword.setError(null);
                }
                // Also re-validate confirm password
                String confirmPwd = etConfirmPassword.getText() != null
                        ? etConfirmPassword.getText().toString() : "";
                if (!confirmPwd.isEmpty()) {
                    if (!confirmPwd.equals(password)) {
                        tilConfirmPassword.setError("两次密码输入不一致");
                    } else {
                        tilConfirmPassword.setError(null);
                    }
                }
                updateRegisterButtonState();
            }
        });

        // Confirm password validation
        etConfirmPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                String confirmPwd = s != null ? s.toString() : "";
                String password = etPassword.getText() != null
                        ? etPassword.getText().toString() : "";
                if (!confirmPwd.isEmpty() && !password.isEmpty()) {
                    if (!confirmPwd.equals(password)) {
                        tilConfirmPassword.setError("两次密码输入不一致");
                    } else {
                        tilConfirmPassword.setError(null);
                    }
                } else {
                    tilConfirmPassword.setError(null);
                }
                updateRegisterButtonState();
            }
        });

        // Captcha and other fields
        etCaptcha.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                updateRegisterButtonState();
            }
        });
    }

    /**
     * Sets up the agreement text with clickable links.
     */
    private void setupAgreementText() {
        SpannableString spannableString = new SpannableString("已阅读并同意《用户协议》和《隐私政策》");

        // User Agreement clickable span
        ClickableSpan agreementSpan = new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                startActivity(new Intent(RegisterActivity.this, UserAgreementActivity.class));
            }
        };

        // Privacy Policy clickable span
        ClickableSpan privacySpan = new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                startActivity(new Intent(RegisterActivity.this, PrivacyPolicyActivity.class));
            }
        };

        // Find the positions of the link texts
        String text = "已阅读并同意《用户协议》和《隐私政策》";
        int agreementStart = text.indexOf("《用户协议》");
        int agreementEnd = agreementStart + "《用户协议》".length();
        int privacyStart = text.indexOf("《隐私政策》");
        int privacyEnd = privacyStart + "《隐私政策》".length();

        spannableString.setSpan(agreementSpan, agreementStart, agreementEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        spannableString.setSpan(privacySpan, privacyStart, privacyEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        tvAgreement.setText(spannableString);
        tvAgreement.setMovementMethod(LinkMovementMethod.getInstance());
    }

    /**
     * Enables or disables the register button based on form state.
     */
    private void updateRegisterButtonState() {
        String username = etUsername.getText() != null ? etUsername.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";
        String confirmPassword = etConfirmPassword.getText() != null
                ? etConfirmPassword.getText().toString() : "";
        String captchaInput = etCaptcha.getText() != null ? etCaptcha.getText().toString().trim() : "";

        boolean allRequiredFilled = !username.isEmpty()
                && !password.isEmpty()
                && !confirmPassword.isEmpty()
                && !captchaInput.isEmpty()
                && cbAgreement.isChecked();

        btnRegister.setEnabled(allRequiredFilled);
    }

    /**
     * Validates all inputs and attempts registration.
     */
    private void attemptRegister() {
        if (!validateAllInputs()) {
            return;
        }

        // Prevent duplicate submission
        btnRegister.setEnabled(false);

        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString();
        String phone = etPhone.getText() != null ? etPhone.getText().toString().trim() : "";
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String qq = etRegisterQQ.getText() != null ? etRegisterQQ.getText().toString().trim() : "";

        AuthManager.RegisterResult result = authManager.register(username, password, phone, email, qq);

        if (result.isSuccess()) {
            // 注册成功不自动登录，让用户在登录页手动登入（流程：注册→登入→领猫）
            // authManager.setLoggedIn(username); // ← removed: 不自动登录

            // Check for old game data migration
            SaveManager.getInstance().setCurrentUser(username);
            SaveManager.getInstance().migrateOldGameData();

            Toast.makeText(this, "注册成功", Toast.LENGTH_SHORT).show();

            // 注册成功后跳转到登录页（登入顺序：注册→登入→领猫）
            Intent intent = new Intent(this, LoginActivity.class);
            intent.putExtra("prefill_username", username);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        } else {
            // Restore button
            btnRegister.setEnabled(true);

            // Show error
            String error = result.getErrorMessage();
            if (error != null && error.contains("用户名")) {
                tilUsername.setError(error);
            } else if (error != null && error.contains("密码")) {
                tilPassword.setError(error);
            } else if (error != null && error.contains("手机")) {
                tilPhone.setError(error);
            } else if (error != null && error.contains("邮箱")) {
                tilEmail.setError(error);
            } else if (error != null && error.contains("QQ")) {
                tilQQ.setError(error);
            } else {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
            }

            // Refresh CAPTCHA on failure
            refreshCaptcha();
        }
    }

    /**
     * Validates all input fields.
     *
     * @return true if all validations pass, false otherwise
     */
    private boolean validateAllInputs() {
        boolean allValid = true;

        // Validate username
        String username = etUsername.getText() != null
                ? etUsername.getText().toString().trim() : "";
        InputValidator.ValidationResult usernameResult = InputValidator.validateUsername(username);
        if (!usernameResult.isValid()) {
            tilUsername.setError(usernameResult.getErrorMessage());
            allValid = false;
        } else {
            tilUsername.setError(null);
        }

        // Validate phone (optional)
        String phone = etPhone.getText() != null ? etPhone.getText().toString().trim() : "";
        if (!phone.isEmpty()) {
            InputValidator.ValidationResult phoneResult = InputValidator.validatePhone(phone);
            if (!phoneResult.isValid()) {
                tilPhone.setError(phoneResult.getErrorMessage());
                allValid = false;
            } else {
                tilPhone.setError(null);
            }
        }

        // Validate email (optional)
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        if (!email.isEmpty()) {
            InputValidator.ValidationResult emailResult = InputValidator.validateEmail(email);
            if (!emailResult.isValid()) {
                tilEmail.setError(emailResult.getErrorMessage());
                allValid = false;
            } else {
                tilEmail.setError(null);
            }
        }

        // Validate QQ (optional)
        String qq = etRegisterQQ.getText() != null ? etRegisterQQ.getText().toString().trim() : "";
        if (!qq.isEmpty()) {
            InputValidator.ValidationResult qqResult = InputValidator.validateQQ(qq);
            if (!qqResult.isValid()) {
                tilQQ.setError(qqResult.getErrorMessage());
                allValid = false;
            } else {
                tilQQ.setError(null);
            }
        }

        // Validate password
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";
        InputValidator.ValidationResult passwordResult = InputValidator.validatePassword(password);
        if (!passwordResult.isValid()) {
            tilPassword.setError(passwordResult.getErrorMessage());
            allValid = false;
        } else {
            tilPassword.setError(null);
        }

        // Validate confirm password
        String confirmPassword = etConfirmPassword.getText() != null
                ? etConfirmPassword.getText().toString() : "";
        if (confirmPassword.isEmpty()) {
            tilConfirmPassword.setError("请确认密码");
            allValid = false;
        } else if (!confirmPassword.equals(password)) {
            tilConfirmPassword.setError("两次密码输入不一致");
            allValid = false;
        } else {
            tilConfirmPassword.setError(null);
        }

        // Validate CAPTCHA
        String captchaInput = etCaptcha.getText() != null
                ? etCaptcha.getText().toString().trim() : "";
        if (captchaInput.isEmpty()) {
            tilCaptcha.setError("请输入验证码");
            allValid = false;
        } else if (!captchaGenerator.verify(captchaInput)) {
            tilCaptcha.setError("验证码错误");
            // CaptchaGenerator.verify() already auto-refreshes (one-time use)
            // Update the ImageView with the new captcha
            ivCaptcha.setImageBitmap(captchaGenerator.getCaptchaBitmap());
            allValid = false;
        } else {
            tilCaptcha.setError(null);
            // CaptchaGenerator.verify() already auto-refreshes (one-time use)
            // Update the ImageView with the new captcha
            ivCaptcha.setImageBitmap(captchaGenerator.getCaptchaBitmap());
        }

        // Validate agreement
        if (!cbAgreement.isChecked()) {
            Toast.makeText(this, "请阅读并同意用户协议和隐私政策", Toast.LENGTH_SHORT).show();
            allValid = false;
        }

        return allValid;
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }

    /**
     * onActivityResult 兜底转发 QQ SDK 回调
     */
    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        IUiListener pendingListener = QQSdkHelper.getPendingListener();
        if (pendingListener != null && data != null) {
            android.util.Log.d("RegisterActivity",
                    "Forwarding QQ SDK result to pending listener, requestCode=" + requestCode);
            Tencent.onActivityResultData(requestCode, resultCode, data, pendingListener);
        }
    }

}
