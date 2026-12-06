package com.ahki.bas.la.tahki;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.ahki.bas.la.tahki.ui.BaseActivity;

public class SplashActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout s = screen(false);
        s.setGravity(Gravity.CENTER);

        LinearLayout logo = gradientCard(0xFF8B6BFF, 0xFF5B3FE0, 34);
        logo.setGravity(Gravity.CENTER);
        logo.setPadding(dp(30), dp(26), dp(30), dp(26));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(124), dp(124));
        logo.setLayoutParams(llp);
        TextView emo = tv("🤐", 56, COL_TEXT, false);
        emo.setGravity(Gravity.CENTER);
        logo.addView(emo);
        s.addView(logo);
        s.addView(space(22));

        TextView name = tv("احكي بس لا تحكي", 31, COL_TEXT, true);
        name.setGravity(Gravity.CENTER);
        s.addView(name);
        s.addView(space(6));
        TextView tag = tv("لعبة الكلمات المحظورة للتجمعات", 14, COL_MUTED, false);
        tag.setGravity(Gravity.CENTER);
        s.addView(tag);
        s.addView(space(30));

        TextView dots = tv("● ● ●", 12, COL_PRIMARY, false);
        dots.setGravity(Gravity.CENTER);
        dots.setAlpha(0.7f);
        s.addView(dots);
        dots.animate().alpha(0.25f).setDuration(600).withEndAction(
                () -> dots.animate().alpha(0.9f).setDuration(600).start()).start();

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            startActivity(new Intent(this, HomeActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        }, 1100);
    }

    @Override public void onBackPressed() { }
}
