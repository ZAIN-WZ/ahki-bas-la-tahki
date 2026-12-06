package com.ahki.bas.la.tahki;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.ahki.bas.la.tahki.data.GameState;
import com.ahki.bas.la.tahki.data.Team;
import com.ahki.bas.la.tahki.ui.BaseActivity;
import com.ahki.bas.la.tahki.util.SoundFx;

import java.util.ArrayList;
import java.util.List;

public class GameOverActivity extends BaseActivity {
    private GameState st;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        st = GameState.load(this);
        if (st == null) { go(HomeActivity.class); finish(); return; }
        SoundFx.win(this);
        build();
    }

    private void build() {
        LinearLayout s = screen(true);

        LinearLayout head = row();
        LinearLayout t = column();
        t.addView(tv("انتهت اللعبة", 12, COL_MUTED, false));
        t.addView(tv("النتيجة النهائية", 24, COL_TEXT, true));
        head.addView(t, weight());
        TextView home = tv("🏠", 18, COL_MUTED, false);
        home.setGravity(Gravity.CENTER);
        home.setBackgroundResource(R.drawable.bg_button_ghost);
        home.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(42)));
        home.setClickable(true);
        home.setOnClickListener(v -> { GameState.clear(this); goHome(); });
        head.addView(home);
        s.addView(head);
        s.addView(space(14));

        List<Team> winners = winners();
        StringBuilder names = new StringBuilder();
        for (Team w : winners) {
            if (names.length() > 0) names.append(" و");
            names.append(w.name);
        }

        LinearLayout hero = gradientCard(0xFF5B3FE0, 0xFF161033, 28);
        hero.setPadding(dp(20), dp(24), dp(20), dp(24));
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.addView(tv("🏆", 54, 0xFFFFFFFF, false));
        hero.addView(space(6));
        hero.addView(tv(winners.size() > 1 ? "تعادل الأبطال!" : "الفريق الفائز", 14, 0xFFD8D3F7, true));
        hero.addView(space(4));
        TextView wn = tv(names.toString(), 26, 0xFFFFFFFF, true);
        wn.setGravity(Gravity.CENTER);
        hero.addView(wn);
        hero.addView(space(6));
        hero.addView(tv(modeLabel() + " • " + st.rounds + " جولات • " + st.timer + " ثانية", 11, 0xFFD8D3F7, false));
        hero.addView(space(10));
        hero.addView(tv("🎉  🎊  🥳  🎊  🎉", 16, 0xFFFFFFFF, false));
        s.addView(hero);
        s.addView(space(16));

        s.addView(sectionHeader("ترتيب الفرق", "الباقة: " + st.packName));
        s.addView(space(8));
        List<Team> sorted = new ArrayList<>(st.teams);
        sorted.sort((a, b) -> Integer.compare(b.score, a.score));
        LinearLayout box = card();
        for (int i = 0; i < sorted.size(); i++) {
            Team tm = sorted.get(i);
            LinearLayout r = row();
            r.setPadding(0, dp(8), 0, dp(8));
            TextView rank = tv(i == 0 ? "🥇" : i == 1 ? "🥈" : i == 2 ? "🥉" : "•", 16, COL_TEXT, false);
            rank.setLayoutParams(new LinearLayout.LayoutParams(dp(30), ViewGroup.LayoutParams.WRAP_CONTENT));
            r.addView(rank);
            r.addView(tv(tm.name, 15, COL_TEXT, true), weight());
            TextView pts = tv(tm.score + " نقطة", 15, i == 0 ? COL_ACCENT : COL_MUTED, true);
            r.addView(pts);
            box.addView(r);
            if (i < sorted.size() - 1) box.addView(divider());
        }
        s.addView(box);
        s.addView(space(18));

        TextView again = primaryButton("🔁  لعبة جديدة بنفس الباقة");
        again.setOnClickListener(v -> {
            GameState.clear(this);
            Intent i = new Intent(this, ModeActivity.class);
            i.putExtra("packId", st.packId);
            startActivity(i);
            finish();
        });
        s.addView(again, matchWrap());
        s.addView(space(8));

        LinearLayout row = row();
        TextView share = secondaryButton("📤  شارك النتيجة");
        share.setOnClickListener(v -> share());
        row.addView(share, weight());
        row.addView(hspace(8));
        TextView homeBtn = secondaryButton("🏠  الرئيسية");
        homeBtn.setOnClickListener(v -> { GameState.clear(this); goHome(); });
        row.addView(homeBtn, weight());
        s.addView(row, matchWrap());
        s.addView(space(8));

        TextView all = ghostButton("اختيار باقة أخرى");
        all.setOnClickListener(v -> { GameState.clear(this); go(HomeActivity.class); finish(); });
        s.addView(all, matchWrap());
        s.addView(space(10));

        TextView note = label("شكرًا لأنكم لعبتم «احكي بس لا تحكي» — بلا إعلانات، وكل الباقات مفتوحة.", 11, COL_MUTED);
        note.setGravity(Gravity.CENTER);
        s.addView(note, matchWrap());

        st.save(this);
        db.addHistory(st.packName, st.mode, Team.listToJson(st.teams));
    }

    private List<Team> winners() {
        int max = Integer.MIN_VALUE;
        for (Team t : st.teams) max = Math.max(max, t.score);
        List<Team> out = new ArrayList<>();
        for (Team t : st.teams) if (t.score == max) out.add(t);
        return out;
    }

    private String modeLabel() {
        switch (st.mode) {
            case "solo": return "فردي";
            case "sudden": return "موت مفاجئ";
            case "act": return "تمثيل";
            default: return "كلاسيكي";
        }
    }

    private void share() {
        StringBuilder sb = new StringBuilder();
        sb.append("🏆 احكي بس لا تحكي\n");
        sb.append("الباقة: ").append(st.packName).append(" • ").append(modeLabel()).append("\n\n");
        List<Team> sorted = new ArrayList<>(st.teams);
        sorted.sort((a, b) -> Integer.compare(b.score, a.score));
        int i = 1;
        for (Team t : sorted) sb.append(i++).append(". ").append(t.name).append(" — ").append(t.score).append(" نقطة\n");
        sb.append("\nالعبوا معنا: احكي بس لا تحكي 🤐");
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(send, "مشاركة النتيجة"));
    }

    private void goHome() {
        Intent i = new Intent(this, HomeActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
    }

    @Override public void onBackPressed() { GameState.clear(this); goHome(); }
}
