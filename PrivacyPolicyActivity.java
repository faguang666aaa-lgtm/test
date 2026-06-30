package com.lovecat.game;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Privacy Policy display page.
 * Shows the full text of the privacy policy.
 */
public class PrivacyPolicyActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_privacy_policy);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("隐私政策");
        }

        TextView tvContent = findViewById(R.id.tvPrivacyContent);
        tvContent.setText(getPrivacyPolicyText());
    }

    /**
     * Returns the full privacy policy text.
     *
     * @return Privacy policy content string
     */
    private String getPrivacyPolicyText() {
        return "爱心猫咪隐私政策\n\n"
                + "更新日期：2025年1月1日\n"
                + "生效日期：2025年1月1日\n\n"
                + "爱心猫咪（以下简称\u201c本应用\u201d）非常重视用户隐私保护。本隐私政策旨在向您说明"
                + "我们如何收集、使用、存储和保护您的个人信息。\n\n"
                + "一、信息收集范围\n\n"
                + "1.1 注册信息：当您注册账号时，我们会收集以下信息：\n"
                + "  - 用户名（必填）：用于标识您的账号\n"
                + "  - 密码（必填）：经SHA-256加密后存储，我们无法获取您的明文密码\n"
                + "  - 手机号（选填）：用于账号验证和找回密码\n"
                + "  - 邮箱地址（选填）：用于账号验证和找回密码\n\n"
                + "1.2 游戏数据：包括您的游戏进度、猫咪信息、金币数据、设置偏好等，"
                + "均存储在您的本地设备中。\n\n"
                + "1.3 设备信息：为防止恶意注册，我们会收集设备标识符（ANDROID_ID）"
                + "用于注册频率限制。\n\n"
                + "二、信息使用目的\n\n"
                + "2.1 我们收集的信息仅用于以下目的：\n"
                + "  - 提供并维护游戏服务\n"
                + "  - 保障账号安全，防止恶意注册\n"
                + "  - 实现多用户数据隔离，确保各用户游戏进度独立\n"
                + "  - 改善用户体验和服务质量\n\n"
                + "2.2 我们不会将您的个人信息用于本隐私政策未载明的其他目的。\n\n"
                + "三、信息存储方式\n\n"
                + "3.1 所有用户数据均存储在您的本地设备中，包括：\n"
                + "  - 用户账号信息：存储在本地SQLite数据库中\n"
                + "  - 游戏存档数据：存储在本地SharedPreferences中\n"
                + "  - 登录状态：存储在本地SharedPreferences中\n\n"
                + "3.2 本应用不涉及任何云端数据传输和存储，您的数据不会上传至任何服务器。\n\n"
                + "3.3 重要提示：由于数据仅存储在本地，卸载应用、清除应用数据或更换设备"
                + "将导致数据永久丢失且无法恢复。\n\n"
                + "四、信息安全保障\n\n"
                + "4.1 密码安全：您的密码使用SHA-256算法加盐加密后存储，"
                + "我们无法获取您的明文密码。\n\n"
                + "4.2 数据隔离：不同用户的游戏数据通过独立键值隔离，互不可见。\n\n"
                + "4.3 输入防护：所有用户输入均经过HTML转义处理，防止跨站脚本攻击。"
                + "数据库查询均使用参数化查询，防止SQL注入。\n\n"
                + "五、信息共享与披露\n\n"
                + "5.1 我们不会将您的个人信息共享给任何第三方。\n\n"
                + "5.2 在以下法定情形下，我们可能会依法披露您的个人信息：\n"
                + "  - 根据法律法规或政府主管部门的强制性要求\n"
                + "  - 为维护社会公共利益\n"
                + "  - 为保护本应用的合法权益\n\n"
                + "六、您的权利\n\n"
                + "6.1 您有权随时查看、更正您的个人信息。\n\n"
                + "6.2 您有权通过\u201c退出登录\u201d功能清除登录状态。\n\n"
                + "6.3 您有权通过\u201c重置游戏数据\u201d功能删除您的游戏存档数据。\n\n"
                + "6.4 您有权卸载本应用以删除所有本地存储的数据。\n\n"
                + "七、未成年人保护\n\n"
                + "7.1 本应用重视未成年人个人信息保护。如果您是未满14周岁的未成年人，"
                + "请在监护人指导下使用本应用。\n\n"
                + "7.2 我们不会主动收集未成年人的个人信息。如发现误收集，我们将及时删除。\n\n"
                + "八、隐私政策更新\n\n"
                + "8.1 本应用可能会不时更新本隐私政策，更新后的政策将在应用内公布。\n\n"
                + "8.2 如您在政策更新后继续使用本应用，即视为您同意更新后的隐私政策。\n\n"
                + "九、联系我们\n\n"
                + "如您对本隐私政策有任何疑问或建议，请通过应用内反馈功能与我们联系。\n";
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
