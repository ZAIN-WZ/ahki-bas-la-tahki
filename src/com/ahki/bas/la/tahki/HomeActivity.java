package com.ahki.bas.la.tahki;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.ahki.bas.la.tahki.data.GameState;
import com.ahki.bas.la.tahki.data.Pack;
import com.ahki.bas.la.tahki.ui.BaseActivity;

import java.util.List;
import java.util.Random;

public class HomeActivity extends BaseActivity {
    private final Random rnd = new Random();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
    }

    @Override protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        LinearLayout s = screen(true);

        // header
        LinearLayout head = row();
        LinearLayout titles = column();
        titles.addView(tv("أهلاً بكم 👋", 12, COL_MUTED, false));
        titles.addView(tv("احكي بس لا تحكي", 24, COL_TEXT, true));
        head.addView(titles, weight());
        head.addView(iconBubble("⚙️", () -> go(SettingsActivity.class)));
        head.addView(hspace(8));
        head.addView(iconBubble("📖", () -> go(HowToActivity.class)));
        s.addView(head);
        s.addView(space(14));

        // hero
        LinearLayout hero = gradientCard(0xFF3A2A78, 0xFF111A36, 28);
        hero.setPadding(dp(20), dp(18), dp(20), dp(18));
        hero.addView(tv("الكلمة عليك… والكلمات المحظورة عليهم!", 17, 0xFFFFFFFF, true));
        hero.addView(space(4));
        hero.addView(label("اوصف الكلمة لفريقك بدون ما تقول الكلمات الخمس الممنوعة. اضحكوا، تنافسوا، وخلّوا الحكم يفصل!", 12, 0xFFD8D3F7));
        hero.addView(space(12));

        LinearLayout stats = row();
        stats.addView(statPill(String.valueOf(db.packCount()), "باقة"), weight());
        stats.addView(hspace(8));
        stats.addView(statPill(String.valueOf(db.cardCount(0)), "كرت"), weight());
        stats.addView(hspace(8));
        stats.addView(statPill(String.valueOf(db.verdictCount()), "حكم"), weight());
        hero.addView(stats);
        s.addView(hero);
        s.addView(space(14));

        GameState live = GameState.load(this);
        if (live != null && !live.teams.isEmpty()) {
            LinearLayout resume = gradientCard(0xFF163B34, 0xFF101A2C, 20);
            resume.setPadding(dp(16), dp(12), dp(16), dp(12));
            LinearLayout rrow = row();
            rrow.addView(tv("🎮", 22, COL_TEXT, false));
            rrow.addView(hspace(10));
            LinearLayout rt = column();
            rt.addView(tv("لديك لعبة جارية", 14, COL_TEXT, true));
            rt.addView(tv("الجولة " + live.round + " من " + live.rounds + " • " + live.packName, 11, COL_MUTED, false));
            rrow.addView(rt, weight());
            TextView cont = chip("متابعة", true);
            cont.setOnClickListener(v -> { com.ahki.bas.la.tahki.util.Ui.haptic(v); go(GameActivity.class); });
            rrow.addView(cont);
            resume.addView(rrow);
            s.addView(resume);
            s.addView(space(10));
        }

        TextView play = primaryButton("🎯  ابدأ اللعب");
        play.setTextSize(18);
        play.setOnClickListener(v -> { com.ahki.bas.la.tahki.util.Ui.haptic(v); openMode(0); });
        s.addView(play, matchWrap());
        s.addView(space(8));

        TextView random = secondaryButton("🎲  باقة عشوائية");
        random.setOnClickListener(v -> {
            com.ahki.bas.la.tahki.util.Ui.haptic(v);
            List<Pack> packs = db.packs();
            if (packs.isEmpty()) { toast("لا توجد باقات"); return; }
            openMode(packs.get(rnd.nextInt(packs.size())).id);
        });
        s.addView(random, matchWrap());
        s.addView(space(20));

        // packs
        LinearLayout sec = row();
        sec.addView(sectionHeader("اختر باقة", "كل الباقات مجانية"), weight());
        TextView manage = chip("إدارة", false);
        manage.setOnClickListener(v -> { com.ahki.bas.la.tahki.util.Ui.haptic(v); go(PacksActivity.class); });
        sec.addView(manage);
        s.addView(sec);
        s.addView(space(10));

        List<Pack> packs = db.packs();
        LinearLayout grid = column();
        for (int i = 0; i < packs.size(); i += 2) {
            LinearLayout r = row();
            r.setGravity(Gravity.TOP);
            r.addView(packCell(packs.get(i)), new LinearLayout.LayoutParams(0, dp(146), 1f));
            if (i + 1 < packs.size()) {
                r.addView(hspace(10));
                r.addView(packCell(packs.get(i + 1)), new LinearLayout.LayoutParams(0, dp(146), 1f));
            } else {
                r.addView(new View(this), new LinearLayout.LayoutParams(0, dp(146), 1f));
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(10);
            grid.addView(r, rlp);
        }
        s.addView(grid);
        s.addView(space(8));

        // quick actions
        LinearLayout quick = row();
        quick.addView(quickCell("⚖️", "الأحكام", () -> go(VerdictsActivity.class)), weight());
        quick.addView(hspace(10));
        quick.addView(quickCell("📦", "الباقات", () -> go(PacksActivity.class)), weight());
        quick.addView(hspace(10));
        quick.addView(quickCell("✨", "بطاقات AI", () -> go(AiCardsActivity.class)), weight());
        s.addView(quick);
        s.addView(space(18));

        TextView footer = label("بلا إعلانات • كل الباقات مفتوحة • يعمل دون إنترنت", 11, COL_MUTED);
        footer.setGravity(Gravity.CENTER);
        s.addView(footer, matchWrap());
    }

    private TextView iconBubble(String emoji, Runnable action) {
        TextView t = tv(emoji, 19, COL_TEXT, false);
        t.setGravity(Gravity.CENTER);
        t.setBackgroundResource(R.drawable.bg_button_ghost);
        t.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        t.setClickable(true);
        t.setFocusable(true);
        t.setOnClickListener(v -> { com.ahki.bas.la.tahki.util.Ui.haptic(v); action.run(); });
        return t;
    }

    private View packCell(Pack p) {
        LinearLayout c = gradientCard(p.color1, p.color2, 22);
        c.setPadding(dp(14), dp(13), dp(14), dp(12));
        c.setClickable(true);
        c.setFocusable(true);
        c.setOnClickListener(v -> { com.ahki.bas.la.tahki.util.Ui.haptic(v); openMode(p.id); });

        TextView water = tv(p.emoji, 64, Color.WHITE, false);
        water.setAlpha(0.12f);
        water.setGravity(Gravity.END | Gravity.BOTTOM);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        water.setLayoutParams(wlp);
        c.addView(water);

        TextView emoji = tv(p.emoji, 25, Color.WHITE, false);
        c.addView(emoji);
        c.addView(space(2));
        TextView name = tv(p.name, 14, Color.WHITE, true);
        name.setMaxLines(2);
        c.addView(name);
        TextView meta = tv(p.cardCount + " كرت • " + p.difficultyLabel(), 10, 0xCCFFFFFF, false);
        c.addView(meta);
        return c;
    }

    private View quickCell(String emoji, String title, Runnable action) {
        LinearLayout c = cardAlt();
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(8), dp(12), dp(8), dp(12));
        c.setClickable(true);
        c.setFocusable(true);
        c.setOnClickListener(v -> { com.ahki.bas.la.tahki.util.Ui.haptic(v); action.run(); });
        TextView e = tv(emoji, 22, COL_TEXT, false);
        e.setGravity(Gravity.CENTER);
        TextView t = tv(title, 12, COL_TEXT, true);
        t.setGravity(Gravity.CENTER);
        c.addView(e);
        c.addView(space(2));
        c.addView(t);
        return c;
    }

    private void openMode(int packId) {
        Intent i = new Intent(this, ModeActivity.class);
        i.putExtra("packId", packId);
        startActivity(i);
    }
}
