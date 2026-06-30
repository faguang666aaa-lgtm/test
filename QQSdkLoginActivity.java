package com.lovecat.game;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.network.HttpClient;
import com.lovecat.game.network.QqAuthApi;
import com.lovecat.game.network.TokenManager;
import com.lovecat.game.sdk.QQSdkHelper;
import com.tencent.tauth.Tencent;

import org.json.JSONObject;

/**
 * QQ SDK 原生登录 Activity
 * 使用 QQ Open SDK 唤起 QQ 应用完成授权，无需 WebView
 *
 * QQ SDK 登录中转 Activity，负责唤起 QQ 客户端授权及回调处理。
 * 生命周期：startActivity → QQ 授权 → onActivityResult → 后端登录 → 跳转主页。
 */
public class QQSdkLoginActivity extends AppCompatActivity {
    private static final String TAG = "QQSdkLogin";
    private static final String KEY_LOGIN_STATE = "qq_sdk_login_state";
    private static final int STATE_IDLE = 0;
    private static final int STATE_IN_PROGRESS = 1;
    private static final int STATE_DONE = 2;

    private int mLoginState = STATE_IDLE;
    private QQSdkHelper mSdkHelper;

    /**
     * ActivityResultLauncher — 用于兼容 AndroidX Activity Result API。
     * 注意：QQ Open SDK v3.5.x 内部使用 startActivityForResult() 发起授权，
     * 其回调请求码由 SDK 内部管理，不经过此 Launcher。
     * 此 Launcher 保留用于未来 SDK 升级后的兼容路径，
     * 实际的 QQ SDK 回调仍通过 onActivityResult() 接收。
     */
    private final ActivityResultLauncher<Intent> mFallbackLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                Log.d(TAG, "Fallback launcher received result: resultCode=" + result.getResultCode());
                // 如果 QQ SDK 未来改用 Activity Result API，回调会到达这里
                if (mSdkHelper != null && result.getData() != null) {
                    Tencent.onActivityResultData(0, result.getResultCode(),
                            result.getData(), mSdkHelper.getCurrentListener());
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qq_sdk_login);
        mSdkHelper = new QQSdkHelper();

        // 从 savedInstanceState 恢复登录状态，防止 Activity 重建后重复发起登录
        if (savedInstanceState != null) {
            mLoginState = savedInstanceState.getInt(KEY_LOGIN_STATE, STATE_IDLE);
        }

        if (mLoginState == STATE_IDLE) {
            mLoginState = STATE_IN_PROGRESS;
            launchQQLogin();
        } else {
            Log.d(TAG, "Activity recreated, login state=" + mLoginState + ", skip re-launch");
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_LOGIN_STATE, mLoginState);
    }

    /**
     * 通过 QQ SDK 发起登录
     */
    private void launchQQLogin() {
        mSdkHelper.login(this, new QQSdkHelper.SdkLoginCallback() {
            @Override
            public void onSuccess(Object response) {
                if (mLoginState == STATE_DONE || isFinishing()) return;
                mLoginState = STATE_DONE;
                try {
                    JSONObject json = (JSONObject) response;
                    String accessToken = json.getString("access_token");
                    String openId = json.getString("openid");
                    Log.d(TAG, "SDK login success, openid=" + openId);
                    sdkLoginToServer(accessToken, openId);
                } catch (Exception e) {
                    Log.e(TAG, "Parse SDK response failed", e);
                    onLoginFail("解析授权结果失败");
                }
            }

            @Override
            public void onError(String message) {
                if (mLoginState == STATE_DONE || isFinishing()) return;
                mLoginState = STATE_DONE;
                Log.e(TAG, "SDK login error: " + message);
                onLoginFail(message);
            }

            @Override
            public void onCancel() {
                if (mLoginState == STATE_DONE || isFinishing()) return;
                mLoginState = STATE_DONE;
                Log.d(TAG, "SDK login cancelled");
                Toast.makeText(QQSdkLoginActivity.this, "已取消登录", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    /**
     * 将 SDK 获取的 access_token 和 openid 发送到后端完成登录
     */
    private void sdkLoginToServer(String accessToken, String openId) {
        QqAuthApi.qqSdkLogin(accessToken, openId, new HttpClient.ApiCallback<QqAuthApi.QqLoginData>() {
            @Override
            public void onSuccess(QqAuthApi.QqLoginData data) {
                if (isFinishing()) return;
                TokenManager.getInstance().saveTokens(data.accessToken, data.refreshToken, "qq_" + data.userId);
                String currentUser = "qq_" + data.userId;
                SaveManager.getInstance().setCurrentUser(currentUser);
                SaveManager.getInstance().migrateOldGameData();
                SaveManager.getInstance().loadGameData();
                SaveManager.getInstance().autoSync(() -> navigateToMain());
            }

            @Override
            public void onError(String message) {
                if (isFinishing()) return;
                onLoginFail("服务器登录失败: " + message);
            }
        });
    }

    /**
     * 登录失败处理
     */
    private void onLoginFail(String message) {
        runOnUiThread(() -> {
            Toast.makeText(QQSdkLoginActivity.this, message, Toast.LENGTH_LONG).show();
            finish();
        });
    }

    /**
     * 登录成功后跳转主界面
     */
    private void navigateToMain() {
        GameData gameData = SaveManager.getInstance().loadGameData();
        Intent intent;
        if (gameData == null || gameData.getCats().isEmpty()) {
            intent = new Intent(this, AdoptCatActivity.class);
        } else {
            intent = new Intent(this, MainActivity.class);
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * 接收 QQ SDK 的 Activity 结果回调。
     * QQ Open SDK v3.5.x 内部使用 startActivityForResult() 发起 QQ 授权，
     * 因此必须保留 onActivityResult() 来接收回调。
     * onActivityResult 在 API 30+ 已标记为 @Deprecated，但 QQ SDK 内部
     * 使用自有 requestCode，无法通过 registerForActivityResult 拦截，
     * 故保留此方法并显式抑制弃用警告。
     */
    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (mSdkHelper != null) {
            Tencent.onActivityResultData(requestCode, resultCode, data, mSdkHelper.getCurrentListener());
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 清理 SDK 帮助类引用，防止 Activity 泄漏
        if (mSdkHelper != null) {
            mSdkHelper.release();
            mSdkHelper = null;
        }
    }
}
