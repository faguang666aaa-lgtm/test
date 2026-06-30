package com.lovecat.game;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * User Agreement display page.
 * Shows the full text of the user service agreement.
 */
public class UserAgreementActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_agreement);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("用户协议");
        }

        TextView tvContent = findViewById(R.id.tvAgreementContent);
        tvContent.setText(getAgreementText());
    }

    /**
     * Returns the full user agreement text.
     *
     * @return User agreement content string
     */
    private String getAgreementText() {
        return "爱心猫咪用户服务协议\n\n"
                + "更新日期：2025年1月1日\n"
                + "生效日期：2025年1月1日\n\n"
                + "欢迎您使用爱心猫咪应用（以下简称\u201c本应用\u201d）。请您在使用本应用前，"
                + "仔细阅读并充分理解本协议各条款。您一旦使用本应用，即视为您已阅读并同意本协议的约束。\n\n"
                + "一、服务内容\n\n"
                + "1.1 本应用是一款爱心猫咪养成类游戏应用，为用户提供猫咪领养、喂养、"
                + "互动等游戏功能。\n\n"
                + "1.2 本应用的所有游戏数据均存储在用户本地设备中，不涉及云端存储。"
                + "如您卸载本应用或清除应用数据，游戏进度将无法恢复。\n\n"
                + "1.3 本应用保留随时修改、中断或终止部分服务的权利，届时将以合理方式通知用户。\n\n"
                + "二、用户账号\n\n"
                + "2.1 您需要注册账号后方可使用本应用的完整功能。注册时需提供用户名和密码，"
                + "手机号和邮箱为选填信息。\n\n"
                + "2.2 您应妥善保管账号和密码，因您个人原因导致账号泄露所引起的一切损失由您自行承担。\n\n"
                + "2.3 您注册的账号仅限本人使用，禁止赠与、借用、租用、转让或售卖。\n\n"
                + "三、用户行为规范\n\n"
                + "3.1 您在使用本应用时，应遵守中华人民共和国相关法律法规。\n\n"
                + "3.2 您不得利用本应用从事任何违法违规活动，包括但不限于：\n"
                + "  （1）发布、传送、传播违反法律法规的内容；\n"
                + "  （2）利用技术手段破解、篡改本应用的程序或数据；\n"
                + "  （3）恶意注册账号、刷量等影响应用正常运行的行为。\n\n"
                + "3.3 如您违反上述规范，本应用有权暂停或终止向您提供服务。\n\n"
                + "四、知识产权\n\n"
                + "4.1 本应用的所有内容，包括但不限于文字、图片、音频、视频、软件、界面设计等，"
                + "其知识产权均归本应用开发者所有。\n\n"
                + "4.2 未经本应用开发者书面许可，您不得以任何形式复制、修改、传播本应用的任何内容。\n\n"
                + "五、免责声明\n\n"
                + "5.1 本应用仅提供本地游戏服务，不保证服务不会中断，对服务的及时性、安全性、"
                + "准确性不作担保。\n\n"
                + "5.2 因不可抗力、系统故障、设备故障等原因导致的服务中断或数据丢失，"
                + "本应用不承担责任。\n\n"
                + "5.3 本应用不对用户间的纠纷承担任何责任。\n\n"
                + "六、协议修改\n\n"
                + "6.1 本应用有权根据需要修改本协议条款，修改后的协议将在应用内公布。\n\n"
                + "6.2 如您在协议修改后继续使用本应用，即视为您同意修改后的协议。\n\n"
                + "七、联系方式\n\n"
                + "如您对本协议有任何疑问或建议，请通过应用内反馈功能与我们联系。\n";
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
