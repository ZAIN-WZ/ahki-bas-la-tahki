package com.ahki.bas.la.tahki;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.ahki.bas.la.tahki.data.GameState;
import com.ahki.bas.la.tahki.data.Team;
import com.ahki.bas.la.tahki.data.Verdict;
import com.ahki.bas.la.tahki.ui.BaseActivity;
import com.ahki.bas.la.tahki.ui.WheelView;
import com.ahki.bas.la.tahki.util.SoundFx;
import com.ahki.bas.la.tahki.util.Ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

public class ResultActivity extends BaseActivity {
    private final Random rnd = new Random();
    private GameState st;
    private Team targetTeam;
    private String targetKey;
    private List<Verdict> pool = new ArrayList<>();
    private Verdict chosen;
    private WheelView wheel;
    private TextView verdictText, verdictMood, spinLabel;
    private boolean revealed;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        st = GameState.load(this);
        if (st == null) { go(HomeActivity.class); finish(); return; }
        build();
    }

    private void build() {
        LinearLayout s = screen(true);

        LinearLayout head = row();
        LinearLayout t = column();
        t.addView(tv("انتهت جولة " + st.currentTeam().name, 12, COL_MUTED, false));
        t.addView(tv(isMatchEnd() ? "النتيجة النهائية" : isLastTurn() ? "نهاية الجولة " + st.round : "النتيجة المؤقتة", 24, COL_TEXT, true));
        head.addView(t, weight());
        TextView home = tv("🏠", 18, COL_MUTED, false);
        home.setGravity(Gravity.CENTER);
        home.setBackgroundResource(R.drawable.bg_button_ghost);
        home.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(42)));
        home.setClickable(true);
        home.setOnClickListener(v -> confirmExit());
        head.addView(home);
        s.addView(head);
        s.addView(space(14));

        LinearLayout hero = gradientCard(0xFF2E2466, 0xFF101A36, 26);
        hero.setPadding(dp(20), dp(18), dp(20), dp(18));
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.addView(tv(reasonEmoji(), 36, 0xFFFFFFFF, false));
        hero.addView(space(4));
        hero.addView(tv(reasonTitle(), 19, 0xFFFFFFFF, true));
        hero.addView(space(3));
        hero.addView(label(reasonSub(), 12, 0xFFD8D3F7));
        hero.addView(space(12));

        LinearLayout stats = row();
        stats.addView(statPill(String.valueOf(st.correct), "صح"), weight());
        stats.addView(hspace(6));
        stats.addView(statPill(String.valueOf(st.skipped), "تخطي"), weight());
        stats.addView(hspace(6));
        stats.addView(statPill(String.valueOf(st.fouls), "مخالفة"), weight());
        stats.addView(hspace(6));
        stats.addView(statPill((st.roundPoints >= 0 ? "+" : "") + st.roundPoints, "نقاط الجولة"), weight());
        hero.addView(stats);
        s.addView(hero);
        s.addView(space(16));

        s.addView(sectionHeader("لوحة النقاط", "بعد جولة " + st.currentTeam().name));
        s.addView(space(8));
        s.addView(scoreBoard());
        s.addView(space(16));

        boolean showVerdict = isMatchEnd() && !"off".equals(st.verdictMode) && !"solo".equals(st.mode);
        if (showVerdict) {
            buildVerdict(s);
        }

        s.addView(space(16));
        TextView next = primaryButton(nextLabel());
        next.setTextSize(17);
        next.setOnClickListener(v -> nextStep());
        s.addView(next, matchWrap());
        s.addView(space(8));
        TextView end = ghostButton("إنهاء اللعبة الآن");
        end.setOnClickListener(v -> confirmExit());
        s.addView(end, matchWrap());
        if (showVerdict) {
            s.addView(space(8));
            TextView note = label("الحكم اختياري، ويمكنك تغييره أو تخطيه بحرية.", 11, COL_MUTED);
            note.setGravity(Gravity.CENTER);
            s.addView(note, matchWrap());
        }
    }

    private boolean isLastTurn() {
        return st.turn >= st.teams.size() - 1;
    }

    private boolean isMatchEnd() {
        return isLastTurn() && st.round >= st.rounds;
    }

    private String nextLabel() {
        if (!isLastTurn()) {
            int next = Math.min(st.turn + 1, st.teams.size() - 1);
            return "▶️  دور " + st.teams.get(next).name;
        }
        if (st.round < st.rounds) return "▶️  الجولة التالية";
        return "🏆  النتيجة النهائية";
    }

    private String reasonEmoji() {
        if ("sudden".equals(st.roundEnd)) return "💀";
        if ("empty".equals(st.roundEnd)) return "🃏";
        return "⏰";
    }

    private String reasonTitle() {
        if ("sudden".equals(st.roundEnd)) return "مخالفة! انتهت الجولة";
        if ("empty".equals(st.roundEnd)) return "نفدت بطاقات الباقة";
        return "انتهى الوقت!";
    }

    private String reasonSub() {
        Team t = st.currentTeam();
        String base = t.name + " جمع " + (st.roundPoints >= 0 ? "+" : "") + st.roundPoints + " نقطة هذه الجولة";
        if ("sudden".equals(st.roundEnd)) return base + " — قواعد الموت المفاجئ";
        return base;
    }

    private View scoreBoard() {
        LinearLayout box = card();
        int max = 1;
        for (Team t : st.teams) max = Math.max(max, Math.abs(t.score));
        for (int i = 0; i < st.teams.size(); i++) {
            Team t = st.teams.get(i);
            boolean current = i == st.turn;
            LinearLayout r = row();
            r.setPadding(0, dp(6), 0, dp(6));
            TextView emo = tv(current ? "🎯" : "•", 13, current ? COL_ACCENT : COL_MUTED, false);
            emo.setLayoutParams(new LinearLayout.LayoutParams(dp(20), ViewGroup.LayoutParams.WRAP_CONTENT));
            r.addView(emo);
            LinearLayout mid = column();
            TextView nm = tv(t.name, 14, current ? COL_TEXT : 0xFFD8D3F7, current);
            mid.addView(nm);
            mid.addView(space(4));
            LinearLayout bar = row();
            bar.setBackgroundColor(0x22FFFFFF);
            View fill = new View(this);
            fill.setBackgroundColor(current ? COL_ACCENT : COL_PRIMARY);
            float scoreW = t.score <= 0 ? 0.02f : (float) t.score / max;
            bar.addView(fill, new LinearLayout.LayoutParams(0, dp(6), scoreW));
            bar.addView(new View(this), new LinearLayout.LayoutParams(0, dp(6), Math.max(0.001f, 1f - scoreW)));
            mid.addView(bar, matchWrap());
            r.addView(mid, weight());
            TextView pts = tv(String.valueOf(t.score), 19, current ? COL_ACCENT : COL_TEXT, true);
            pts.setGravity(Gravity.END);
            pts.setLayoutParams(new LinearLayout.LayoutParams(dp(48), ViewGroup.LayoutParams.WRAP_CONTENT));
            r.addView(pts);
            box.addView(r);
            if (i < st.teams.size() - 1) box.addView(divider());
        }
        return box;
    }

    // ---------------- verdict ----------------
    private void buildVerdict(LinearLayout s) {
        s.addView(sectionHeader("الحكم", verdictModeLabel()));
        s.addView(space(8));

        targetTeam = pickTargetTeam();
        targetKey = "loser";
        LinearLayout hero = gradientCard(0xFF3A2450, 0xFF161028, 24);
        hero.setPadding(dp(18), dp(16), dp(18), dp(16));

        LinearLayout who = row();
        who.addView(tv("⚖️", 24, COL_ACCENT, false));
        who.addView(hspace(10));
        LinearLayout wt = column();
        wt.addView(tv("الحكم على", 11, COL_MUTED, false));
        wt.addView(tv(targetTeam.name, 18, 0xFFFFFFFF, true));
        who.addView(wt, weight());
        TextView tgt = tv(targetLabel(), 10, 0xFFFFFFFF, true);
        tgt.setBackgroundResource(R.drawable.bg_badge);
        tgt.setPadding(dp(10), dp(4), dp(10), dp(4));
        who.addView(tgt);
        hero.addView(who);
        hero.addView(space(12));

        if ("wheel".equals(st.verdictMode)) {
            wheel = new WheelView(this);
            LinearLayout wheelWrap = column();
            wheelWrap.setGravity(Gravity.CENTER);
            wheelWrap.addView(wheel, new LinearLayout.LayoutParams(dp(230), dp(230)));
            hero.addView(wheelWrap, matchWrap());

            spinLabel = tv("اضغط الزر لاختيار حكم عشوائي", 12, COL_MUTED, true);
            spinLabel.setGravity(Gravity.CENTER);
            hero.addView(spinLabel, matchWrap());
            hero.addView(space(8));

            verdictMood = tv("", 10, COL_ACCENT, true);
            verdictMood.setGravity(Gravity.CENTER);
            hero.addView(verdictMood);
            verdictText = tv("", 15, 0xFFFFFFFF, true);
            verdictText.setGravity(Gravity.CENTER);
            verdictText.setPadding(dp(4), dp(10), dp(4), dp(10));
            verdictText.setVisibility(View.GONE);
            hero.addView(verdictText, matchWrap());

            LinearLayout btns = row();
            TextView spin = primaryButton("🎡  لف العجلة");
            spin.setOnClickListener(v -> spinWheel(spin));
            btns.addView(spin, weight());
            btns.addView(hspace(8));
            TextView again = secondaryButton("🔁 حكم آخر");
            again.setEnabled(false);
            again.setAlpha(0.5f);
            again.setOnClickListener(v -> { Ui.haptic(v); prepareWheel(); revealed = false; verdictText.setVisibility(View.GONE); spinWheel(spin); again.setEnabled(false); again.setAlpha(0.5f); });
            btns.addView(again, weight());
            hero.addView(btns, matchWrap());
            spin.setTag(again);
            prepareWheel();
        } else {
            // manual
            verdictMood = tv("", 10, COL_ACCENT, true);
            verdictMood.setGravity(Gravity.CENTER);
            hero.addView(verdictMood);
            verdictText = tv("اختر حكمًا من المكتبة", 15, COL_MUTED, true);
            verdictText.setGravity(Gravity.CENTER);
            verdictText.setPadding(dp(4), dp(14), dp(4), dp(14));
            verdictText.setMinHeight(dp(90));
            hero.addView(verdictText, matchWrap());
            TextView choose = primaryButton("👆  اختر حكمًا");
            choose.setOnClickListener(v -> manualPick());
            hero.addView(choose, matchWrap());
        }

        s.addView(hero);
        s.addView(space(8));
        TextView count = label("مكتبة الأحكام: " + db.verdictCount() + " حكمًا — يمكنك إضافة المزيد من شاشة الأحكام.", 10, COL_MUTED);
        count.setGravity(Gravity.CENTER);
        s.addView(count, matchWrap());
    }

    private String verdictModeLabel() {
        if ("manual".equals(st.verdictMode)) return "اختيار يدوي";
        return "عجلة عشوائية";
    }

    private String targetLabel() {
        return "الخاسر";
    }

    private Team pickTargetTeam() {
        int best = Integer.MAX_VALUE;
        for (Team t : st.teams) best = Math.min(best, t.score);
        List<Team> tied = new ArrayList<>();
        for (Team t : st.teams) if (t.score == best) tied.add(t);
        return tied.get(rnd.nextInt(tied.size()));
    }

    private void prepareWheel() {
        HashSet<Integer> seen = new HashSet<>(st.seenVerdicts);
        pool = db.verdicts(null, "loser");
        List<Verdict> filtered = new ArrayList<>();
        for (Verdict v : pool) if (!seen.contains(v.id)) filtered.add(v);
        if (filtered.isEmpty()) {
            st.seenVerdicts.clear();
            filtered = new ArrayList<>(pool);
        }
        Collections.shuffle(filtered);
        if (filtered.size() > 14) filtered = new ArrayList<>(filtered.subList(0, 14));
        pool = filtered;
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < pool.size(); i++) labels.add(String.valueOf(i + 1));
        if (wheel != null) wheel.setItems(labels);
        chosen = null;
    }

    private void spinWheel(TextView spin) {
        if (pool == null || pool.isEmpty()) {
            toast("لا توجد أحكام. أضف أحكامًا من شاشة الأحكام.");
            return;
        }
        if (wheel == null || wheel.isSpinning()) return;
        spin.setEnabled(false);
        spin.setAlpha(0.6f);
        spinLabel.setText("جاري اختيار الحكم…");
        verdictText.setVisibility(View.GONE);
        int index = rnd.nextInt(pool.size());
        wheel.spinTo(index, 2400, () -> {
            chosen = pool.get(index);
            st.seenVerdicts.add(chosen.id);
            st.save(this);
            SoundFx.reveal(this);
            revealed = true;
            verdictMood.setText(chosen.mood);
            verdictText.setText(chosen.forTeam(targetTeam.name));
            verdictText.setTextColor(0xFFFFFFFF);
            verdictText.setVisibility(View.VISIBLE);
            verdictText.setAlpha(0f);
            verdictText.animate().alpha(1f).setDuration(350).start();
            spinLabel.setText("حكم الجولة");
            spin.setEnabled(true);
            spin.setAlpha(1f);
            Object tag = spin.getTag();
            if (tag instanceof TextView) {
                TextView again = (TextView) tag;
                again.setEnabled(true);
                again.setAlpha(1f);
            }
        });
    }

    private void manualPick() {
        HashSet<Integer> seen = new HashSet<>(st.seenVerdicts);
        List<Verdict> all = db.verdicts(null, "loser");
        List<Verdict> filtered = new ArrayList<>();
        for (Verdict v : all) if (!seen.contains(v.id)) filtered.add(v);
        if (filtered.isEmpty()) { st.seenVerdicts.clear(); filtered = all; }
        if (filtered.isEmpty()) { toast("لا توجد أحكام. أضف أحكامًا من شاشة الأحكام."); return; }
        Collections.shuffle(filtered);
        int n = Math.min(12, filtered.size());
        final List<Verdict> picks = new ArrayList<>(filtered.subList(0, n));
        CharSequence[] items = new CharSequence[n];
        for (int i = 0; i < n; i++) items[i] = picks.get(i).forTeam(targetTeam.name);
        new AlertDialog.Builder(this)
                .setTitle("اختر حكمًا لفريق " + targetTeam.name)
                .setItems(items, (d, which) -> {
                    chosen = picks.get(which);
                    st.seenVerdicts.add(chosen.id);
                    st.save(this);
                    revealed = true;
                    verdictMood.setText(chosen.mood);
                    verdictText.setText(chosen.forTeam(targetTeam.name));
                    verdictText.setTextColor(0xFFFFFFFF);
                    SoundFx.reveal(this);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // ---------------- navigation ----------------
    private void nextStep() {
        if (isMatchEnd()) {
            startActivity(new Intent(this, GameOverActivity.class));
            finish();
            return;
        }
        if (!isLastTurn()) {
            st.turn = Math.min(st.turn + 1, st.teams.size() - 1);
        } else {
            st.round++;
            st.turn = 0;
        }
        st.resetRoundCounters();
        st.save(this);
        startActivity(new Intent(this, GameActivity.class));
        finish();
    }

    private void confirmExit() {
        new AlertDialog.Builder(this)
                .setTitle("إنهاء اللعبة؟")
                .setMessage("سيتم حذف تقدم هذه اللعبة والعودة للرئيسية.")
                .setPositiveButton("إنهاء", (d, w) -> {
                    GameState.clear(this);
                    Intent i = new Intent(this, HomeActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                    finish();
                })
                .setNegativeButton("متابعة", null)
                .show();
    }

    @Override public void onBackPressed() { confirmExit(); }
}
