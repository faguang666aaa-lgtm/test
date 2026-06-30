package com.lovecat.game;

import android.app.Application;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.util.Base64;
import android.util.Log;

import com.lovecat.game.auth.AuthDatabase;
import com.tencent.tauth.Tencent;

import java.security.MessageDigest;

public class LoveCatApp extends Application {
    private static final String TAG = "LoveCatApp";
    private static final String QQ_APPID = "1904636029";
    private static Context appContext;
    public static Tencent mTencent;

    @Override
    public void onCreate() {
        super.onCreate();
        appContext = getApplicationContext();
        // Initialize authentication database
        AuthDatabase.getInstance(appContext);
        // Initialize QQ SDK with error protection
        initQQSdk();
    }

    /**
     * 初始化 QQ 互联 SDK，包含异常捕获和详细日志。
     * createInstance 可能因 APPID 无效、签名不匹配、或 SDK jar 缺失而失败。
     */
    private void initQQSdk() {
        try {
            mTencent = Tencent.createInstance(QQ_APPID, this);
            if (mTencent == null) {
                Log.e(TAG, "Tencent.createInstance returned null for APPID=" + QQ_APPID);
                logSignatureInfo();
            } else {
                Log.i(TAG, "QQ SDK initialized successfully, APPID=" + QQ_APPID);
            }
        } catch (Exception e) {
            Log.e(TAG, "Tencent.createInstance failed unexpectedly for APPID=" + QQ_APPID, e);
            logSignatureInfo();
            mTencent = null;
        }
    }

    /**
     * 记录当前 APK 签名信息，方便排查"签名不匹配"类问题。
     * QQ 互联平台要求应用签名 MD5 与后台配置一致。
     */
    private void logSignatureInfo() {
        try {
            PackageManager pm = getPackageManager();
            PackageInfo packageInfo = pm.getPackageInfo(
                    getPackageName(), PackageManager.GET_SIGNATURES);
            if (packageInfo != null && packageInfo.signatures != null) {
                for (int i = 0; i < packageInfo.signatures.length; i++) {
                    Signature sig = packageInfo.signatures[i];
                    MessageDigest md = MessageDigest.getInstance("MD5");
                    md.update(sig.toByteArray());
                    String md5 = Base64.encodeToString(md.digest(), Base64.NO_WRAP);
                    Log.i(TAG, "APK signature[" + i + "] MD5: " + md5);
                    MessageDigest sha1 = MessageDigest.getInstance("SHA1");
                    sha1.update(sig.toByteArray());
                    String sha1Str = Base64.encodeToString(sha1.digest(), Base64.NO_WRAP);
                    Log.i(TAG, "APK signature[" + i + "] SHA1: " + sha1Str);
                    MessageDigest sha256 = MessageDigest.getInstance("SHA256");
                    sha256.update(sig.toByteArray());
                    String sha256Str = Base64.encodeToString(sha256.digest(), Base64.NO_WRAP);
                    Log.i(TAG, "APK signature[" + i + "] SHA256: " + sha256Str);
                }
            }
            Log.i(TAG, "Package name: " + getPackageName() + ", APPID: " + QQ_APPID);
        } catch (Exception e) {
            Log.e(TAG, "Failed to log signature info", e);
        }
    }

    public static Context getAppContext() {
        return appContext;
    }
}
