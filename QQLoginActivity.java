package com.lovecat.game;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.lovecat.game.data.GameData;
import com.lovecat.game.data.SaveManager;
import com.lovecat.game.network.HttpClient;
import com.lovecat.game.network.QqAuthApi;
import com.lovecat.game.network.TokenManager;

/**
 * QQ WebView OAuth 登录 Activity（已废弃）
 * 已被 QQSdkLoginActivity 替代，新版本使用 QQ Open SDK 原生登录
 *
 * @deprecated 使用 {@link QQSdkLoginActivity} 代替
 */
@SuppressLint("SetTextI18n")
@Deprecated
public class QQLoginActivity extends AppCompatActivity {

    private WebView webView;
    private ProgressBar progressBar;
    private boolean isCallbackHandled = false;
    // QQ 隐式授权回调地址（移动应用固定值，与后端 qqAuthService 中保持一致）
    private static final String QQ_CALLBACK_PREFIX = "https://graph.qq.com/oauth2.0/login_jump";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qq_login);

        webView = findViewById(R.id.webQQLogin);
        progressBar = findViewById(R.id.progressQQLogin);
        configureWebView();
        loadQQAuthPage();
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void configureWebView() {
        WebSettings settings = webView.getSettings();

        // 基础设置
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);

        // 混合内容
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);

        // 文件访问
        settings.setAllowFileAccess(false);

        // 浏览器缓存（关闭以获取最新内容）
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);

        // === 真机兼容性 ===
        // 数据库存储（QQ 登录页可能使用）
        settings.setDatabaseEnabled(true);

        // AppCache（某些旧 WebView 页面依赖）
        settings.setAppCacheEnabled(true);
        settings.setAppCachePath(getCacheDir().getAbsolutePath());

        // 允许内容 URL 访问（兼容 redirect 页面）
        settings.setAllowContentAccess(true);

        // ========================================
        // iPad UA：介于桌面和移动之间，QQ 返回平板适配页（通常有密码框，无强一键登录）
        String ipadUA = "Mozilla/5.0 (iPad; CPU OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1";
        settings.setUserAgentString(ipadUA);
        // ========================================

        // 硬件加速（API 11+）
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);

        // 远程调试（仅在 debuggable 时有效）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            WebView.setWebContentsDebuggingEnabled(true);
        }

        // 清除所有缓存数据
        webView.clearCache(true);
        webView.clearHistory();
        CookieManager.getInstance().removeAllCookies(null);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                progressBar.setVisibility(View.VISIBLE);
                Log.d("QQLogin", "onPageStarted: " + url);

                // 拦截 QQ 隐式授权回调（access_token 在 URL fragment 中）
                if (url.startsWith(QQ_CALLBACK_PREFIX) && !isCallbackHandled) {
                    String accessToken = extractFragmentParam(url, "access_token");
                    if (accessToken != null && !accessToken.isEmpty()) {
                        isCallbackHandled = true;
                        webView.stopLoading();
                        handleQQCallback(accessToken);
                    }
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                progressBar.setVisibility(View.GONE);
                Log.d("QQLogin", "onPageFinished: " + url + ", title=" + view.getTitle());
                // 诊断：页面加载完成但标题为空 = 空白页
                if (view.getTitle() == null || view.getTitle().isEmpty()) {
                    Log.w("QQLogin", "Page loaded but title is empty — possible blank page");
                }
                // QQ 登录页动态渲染，一次性注入可能太早失效
                // 使用延迟注入在 500ms、1500ms、3000ms 三个时间点执行 JS
                final int[] delays = {500, 1500, 3000};
                for (int delay : delays) {
                    webView.postDelayed(() -> {
                        injectSSOHidingScript(view);
                    }, delay);
                }
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                Log.d("QQLogin", "shouldOverrideUrlLoading: " + url);

                // 拦截 QQ 隐式授权回调（在 WebView 内完成授权）
                if (url.startsWith(QQ_CALLBACK_PREFIX) && !isCallbackHandled) {
                    String accessToken = extractFragmentParam(url, "access_token");
                    if (accessToken != null && !accessToken.isEmpty()) {
                        isCallbackHandled = true;
                        handleQQCallback(accessToken);
                        return true;
                    }
                }

                // 拦截自定义 scheme
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    // QQ SSO scheme 白名单 — 这些 scheme 会唤起 QQ 应用，
                    // 但授权完成后回调会进入 QQ 应用的 WebView 而非我们的应用，
                    // 因此阻止这些 scheme 并让用户使用账号密码登录（已在页面加载后注入JS隐藏SSO按钮）
                    if (url.startsWith("wtloginmqq://")
                            || url.startsWith("mqqapi://")
                            || url.startsWith("mqq://")
                            || url.startsWith("tencent://")) {
                        Log.w("QQLogin", "Blocked QQ SSO scheme (SSO not supported): " + url);
                        // 静默拦截，不弹 Toast —— JS 延迟注入已处理 UI 隐藏
                        // 即使 JS 全部失效用户误触，静默返回避免 crash
                        return true;
                    }

                    // 其他自定义 scheme — 尝试用 Intent 唤起对应应用
                    Log.d("QQLogin", "Handling custom scheme: " + url);
                    try {
                        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        Log.d("QQLogin", "Launched intent for scheme: " + url);
                    } catch (ActivityNotFoundException e) {
                        Log.w("QQLogin", "No app found to handle scheme: " + url);
                        Toast.makeText(QQLoginActivity.this,
                                "未找到可处理此链接的应用", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Log.e("QQLogin", "Error handling scheme " + url + ": " + e.getMessage());
                    }
                    return true;
                }
                return false;
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request,
                                         WebResourceError error) {
                Log.e("QQLogin", "onReceivedError: " + error.getDescription()
                        + " for " + request.getUrl()
                        + " (mainFrame=" + request.isForMainFrame() + ")");
                if (request.isForMainFrame()) {
                    progressBar.setVisibility(View.GONE);
                    String errorMsg = error.getDescription() != null
                            ? error.getDescription().toString() : "未知错误";
                    Toast.makeText(QQLoginActivity.this,
                            "页面加载失败: " + errorMsg, Toast.LENGTH_LONG).show();
                }
            }

            // API 23+ 的 HTTP 错误回（替代已废弃的 onReceivedError(int,..)）
            @Override
            public void onReceivedHttpError(WebView view, WebResourceRequest request,
                                            android.webkit.WebResourceResponse errorResponse) {
                Log.e("QQLogin", "onReceivedHttpError: " + errorResponse.getStatusCode()
                        + " for " + request.getUrl());
            }
        });
    }

    private void loadQQAuthPage() {
        progressBar.setVisibility(View.VISIBLE);
        QqAuthApi.getQQAuthUrl(new HttpClient.ApiCallback<QqAuthApi.QqAuthUrlData>() {
            @Override
            public void onSuccess(QqAuthApi.QqAuthUrlData data) {
                if (isFinishing() || isDestroyed()) return;
                Log.d("QQLogin", "QQ auth URL: " + data.url);
                webView.loadUrl(data.url);
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                progressBar.setVisibility(View.GONE);
                Log.e("QQLogin", "Failed to get QQ auth URL: " + message);
                Toast.makeText(QQLoginActivity.this,
                        "获取QQ授权地址失败: " + message, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void handleQQCallback(String accessToken) {
        Log.d("QQLogin", "QQ callback received, access_token=" + accessToken);
        Toast.makeText(QQLoginActivity.this, "QQ授权成功，正在登录...", Toast.LENGTH_SHORT).show();

        QqAuthApi.qqLoginByToken(accessToken, new HttpClient.ApiCallback<QqAuthApi.QqLoginData>() {
            @Override
            public void onSuccess(QqAuthApi.QqLoginData data) {
                if (isFinishing() || isDestroyed()) return;
                Log.d("QQLogin", "QQ login success, userId=" + data.userId);

                // 保存 Token
                TokenManager.getInstance().saveTokens(
                        data.accessToken,
                        data.refreshToken,
                        "qq_" + data.userId
                );

                // 设置当前用户
                String currentUser = "qq_" + data.userId;
                SaveManager.getInstance().setCurrentUser(currentUser);
                SaveManager.getInstance().migrateOldGameData();
                SaveManager.getInstance().loadGameData();

                // 云端同步
                SaveManager.getInstance().autoSync(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    navigateToMain();
                });
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                Log.e("QQLogin", "QQ login failed: " + message);
                runOnUiThread(() -> {
                    Toast.makeText(QQLoginActivity.this,
                            "QQ登录失败: " + message, Toast.LENGTH_LONG).show();
                    finish();
                });
            }
        });
    }

    /**
     * 从 URL fragment（# 之后的部分）中提取参数值
     * Android 的 Uri.getQueryParameter() 无法获取 fragment 中的参数，
     * 而 QQ 隐式授权模式下 access_token 位于 fragment 中，需要手动解析
     *
     * @param url  完整 URL，如 https://graph.qq.com/oauth2.0/login_jump#access_token=xxx&expires_in=3600
     * @param key  要提取的参数名
     * @return 参数值，未找到返回 null
     */
    private String extractFragmentParam(String url, String key) {
        if (url == null || key == null) return null;
        int fragmentIndex = url.indexOf('#');
        if (fragmentIndex < 0 || fragmentIndex >= url.length() - 1) return null;

        String fragment = url.substring(fragmentIndex + 1);
        String[] pairs = fragment.split("&");
        for (String pair : pairs) {
            int eqIndex = pair.indexOf('=');
            if (eqIndex > 0) {
                String k = pair.substring(0, eqIndex);
                String v = pair.substring(eqIndex + 1);
                if (key.equals(k)) {
                    return v;
                }
            }
        }
        return null;
    }

    /**
     * 处理通过 qqconnect:// scheme 回调的意图（供 QQ SDK 集成时使用）
     * 当 QQLoginActivity 以 singleTask 模式启动时，新的 scheme 回调会通过此方法传入
     */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        Uri uri = intent.getData();
        if (uri != null) {
            Log.d("QQLogin", "onNewIntent received: " + uri.toString());
            String accessToken = uri.getQueryParameter("access_token");
            if (accessToken != null && !accessToken.isEmpty() && !isCallbackHandled) {
                isCallbackHandled = true;
                handleQQCallback(accessToken);
            }
        }
    }

    /**
     * 注入 JavaScript 隐藏 QQ OAuth 页面的"一键登录"(SSO)按钮
     *
     * 背景：QQ 互联 OAuth 页面在移动端 WebView 中会显示"一键登录"按钮，
     * 点击后会通过 wtloginmqq:// / mqqapi:// 等 scheme 唤起手机 QQ 应用。
     * 但用户在 QQ 应用中授权后，回调会落入 QQ 应用自身的 WebView，
     * 无法回到本应用，导致登录流程中断。
     *
     * 因此注入 JS 隐藏 SSO 按钮，让用户使用账号密码登录。
     * 账号密码授权完全在 WebView 内完成，回调 URL 可以被正确拦截。
     *
     * 采用多层覆盖策略，因为 QQ 移动授权页的 DOM 结构与 PC 端不同：
     * - 方法1: 通过 id/class 选择器隐藏已知的 SSO 容器
     * - 方法2: 暴力隐藏所有 iframe（一键登录通常在 iframe 中渲染）
     * - 方法3: 遍历所有 <a> 标签，隐藏 scheme 链接的祖先元素
     * - 方法4: 拦截 window.open 防止 scheme 唤起
     */
    private void injectSSOHidingScript(WebView view) {
        String js = "javascript:(function() {"
                + "  try {"
                // 方法1：隐藏所有可能是 SSO 的容器
                + "    var ids = ['bottom_qlogin','qlogin','ptlogin_iframe','qq_login','onekey_login','qrcode_login'];"
                + "    var classes = ['qlogin','quick_login','onekey','ptlogin_sso','sso_btn','social-login'];"
                + "    ids.forEach(function(id) {"
                + "      var el = document.getElementById(id);"
                + "      if(el) el.style.display = 'none';"
                + "    });"
                + "    classes.forEach(function(cls) {"
                + "      var els = document.getElementsByClassName(cls);"
                + "      for(var i=0; i<els.length; i++) els[i].style.display = 'none';"
                + "    });"
                // 方法2：暴力隐藏所有 iframe（一键登录通常在 iframe 中）
                + "    var iframes = document.getElementsByTagName('iframe');"
                + "    for(var i=0; i<iframes.length; i++) iframes[i].style.display = 'none';"
                // 方法3：隐藏所有 mqqapi/wtloginmqq 链接所在的行
                + "    var links = document.getElementsByTagName('a');"
                + "    for(var i=0; i<links.length; i++) {"
                + "      var href = links[i].getAttribute('href') || '';"
                + "      if(href.indexOf('mqqapi')>-1 || href.indexOf('wtloginmqq')>-1 || href.indexOf('mqq://')>-1 || href.indexOf('tencent://')>-1) {"
                + "        var p = links[i].parentElement;"
                + "        for(var j=0; j<6 && p; j++) { p.style.display = 'none'; p = p.parentElement; }"
                + "      }"
                + "    }"
                // 方法4：拦截 window.open
                + "    var oldOpen = window.open;"
                + "    window.open = function(url) {"
                + "      if(url && (url.indexOf('mqqapi')>-1 || url.indexOf('wtloginmqq')>-1 || url.indexOf('mqq://')>-1 || url.indexOf('tencent://')>-1)) {"
                + "        return null;"
                + "      }"
                + "      return oldOpen.apply(this, arguments);"
                + "    };"
                + "  } catch(e) { console.log('SSO hide script error: ' + e); }"
                + "})();";

        view.loadUrl(js);
        Log.d("QQLogin", "Injected SSO hiding script (delayed)");
    }

    private void navigateToMain() {
        GameData gameData = SaveManager.getInstance().loadGameData();
        if (gameData != null && gameData.getCats().isEmpty()) {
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
}
