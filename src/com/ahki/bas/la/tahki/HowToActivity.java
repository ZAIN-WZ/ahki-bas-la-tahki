package com.ahki.bas.la.tahki;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.ahki.bas.la.tahki.ui.BaseActivity;

public class HowToActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout s = screen(true);
        addTopBar(s, "كيف تلعب؟");

        LinearLayout hero = gradientCard(0xFF32235C, 0xFF101426, 26);
        hero.setPadding(dp(18), dp(18), dp(18), dp(18));
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.addView(tv("🤐", 40, COL_TEXT, false));
        hero.addView(space(6));
        hero.addView(tv("اوصف… بس لا تحكي الكلمة!", 20, 0xFFFFFFFF, true));
        hero.addView(space(4));
        hero.addView(label("لعبة كلمات جماعية: توصف الكلمة لفريقك بدون ذكر الكلمات الخمس المحظورة.", 12, 0xFFD8D3F7));
        s.addView(hero);
        s.addView(space(16));

        section(s, "🎯 الهدف", "اجمعوا أكبر عدد من النقاط قبل انتهاء الجولات. الفريق صاحب أعلى مجموع يفوز.");
        section(s, "🕹️ خطوات اللعب", "١. اختر باقة واضغط «ابدأ اللعب».\n" +
                "٢. اختر وضع اللعب وأسماء الفرق وعدد الجولات والمؤقت.\n" +
                "٣. في دورك: اقرأ الكلمة الرئيسية واوصفها لفريقك.\n" +
                "٤. ممنوع ذكر أي كلمة من الكلمات الخمس المحظورة.\n" +
                "٥. اضغط «صح» عند الإجابة، أو «تخطي»، أو «مخالفة» عند تجاوز القواعد.\n" +
                "٦. عند انتهاء الوقت تظهر النتيجة، ثم ينتقل الدور للفريق التالي.");
        section(s, "🎮 الأوضاع الأربعة", "👥 كلاسيكي: فريقان يتناوبان.\n" +
                "🎯 فردي: العب وحدك وحاول تكسر رقمك.\n" +
                "💀 موت مفاجئ: أي مخالفة تنهي الجولة فورًا.\n" +
                "🎭 تمثيل: مثّل الكلمة بالحركات والأصوات — ممنوع الكلام.");
        section(s, "🚫 القواعد", "• لا تقل أي كلمة من الكلمات الخمس المحظورة.\n" +
                "• لا تقل كلمة تقفي مع الكلمة (قافية).\n" +
                "• لا تقل أول حرف من الكلمة.\n" +
                "• لا تقل «يبدأ بـ» أو «ينتهي بـ».\n" +
                "• في الوضع العادي: لا تستخدم الإشارات أو الحركات.\n" +
                "• يمكنك استخدام الأمثلة والمواقف والمرادفات.");
        section(s, "🏅 النقاط", "• إجابة صحيحة: +1 نقطة.\n" +
                "• تخطي البطاقة: لا يخصم أي نقاط.\n" +
                "• مخالفة (ذكر كلمة محظورة): -1 نقطة.\n" +
                "• في الموت المفاجئ: المخالفة تنهي الجولة مباشرة.");
        section(s, "⚖️ الأحكام", "بعد انتهاء كل الجولات يظهر حكم للفريق الخاسر:\n" +
                "• الحكم دائمًا على الفريق الخاسر.\n" +
                "• اختر الحكم بعجلة عشوائية أو يدويًا أو أوقفه.\n" +
                "• كل حكم يحتوي {team} ويُستبدل باسم الفريق تلقائيًا.\n" +
                "• أضف أحكامك من «مكتبة الأحكام»، أو ولّدها بالذكاء الاصطناعي.");
        section(s, "✨ بطاقات بالذكاء الاصطناعي", "١. افتح باقة ← «بطاقات AI»، أو أنشئ باقة جديدة من الشاشة نفسها.\n" +
                "٢. اكتب الموضوع والعدد واللهجة والصعوبة.\n" +
                "٣. اضغط «انسخ البرومبت» والصقه في أي تطبيق ذكاء اصطناعي.\n" +
                "٤. انسخ الرد، ارجع للتطبيق، والصقه في خانة «رد الذكاء الاصطناعي».\n" +
                "٥. راجع المعاينة ثم اضغط «حفظ البطاقات».\n\n" +
                "البرومبت يطلب مجموعة بطاقات دفعة واحدة بصيغة JSON، وكل بطاقة تحتوي كلمة رئيسية + 5 كلمات محظورة بالضبط. لا يوجد اتصال بالإنترنت ولا مفاتيح API.");
        section(s, "💡 نصائح", "• ابدأ بالباقات السهلة مع الأطفال.\n" +
                "• استخدموا المؤقت القصير لزيادة الحماس.\n" +
                "• الحكم على الخاسر يخفف حدة المنافسة ويصنع ضحكًا.\n" +
                "• أضيفوا باقة مخصصة بأسماء أصدقائكم وأماكنكم المفضلة.");

        LinearLayout foot = gradientCard(0xFF241C4A, 0xFF101426, 22);
        foot.setPadding(dp(16), dp(14), dp(16), dp(14));
        foot.setGravity(Gravity.CENTER);
        foot.addView(tv("بلا إعلانات • كل الباقات مجانية • يعمل دون إنترنت", 12, 0xFFD8D3F7, true));
        s.addView(foot);
        s.addView(space(12));
    }

    private void section(LinearLayout parent, String title, String body) {
        LinearLayout c = card();
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        c.addView(tv(title, 16, COL_TEXT, true));
        c.addView(space(5));
        c.addView(label(body, 13, 0xFFC9D1EA));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        parent.addView(c, lp);
    }
}
