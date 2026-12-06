package com.ahki.bas.la.tahki;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.ahki.bas.la.tahki.data.GameState;
import com.ahki.bas.la.tahki.data.Pack;
import com.ahki.bas.la.tahki.data.Team;
import com.ahki.bas.la.tahki.ui.BaseActivity;
import com.ahki.bas.la.tahki.util.Prefs;
import com.ahki.bas.la.tahki.util.Ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ModeActivity extends BaseActivity {
    private static final String[] MODES = {"classic", "solo", "sudden", "act"};
    private static final String[] MODE_NAMES = {"كلاسيكي", "فردي", "موت مفاجئ", "تمثيل"};
    private static final String[] MODE_EMOJI = {"👥", "🎯", "💀", "🎭"};
    private static final String[] MODE_DESC = {
            "فريقان يتناوبان", "لعب حر بدون فرق",
            "خطأ واحد ينهي الجولة", "بدون كلام — حركات فقط"
    };

    private int packId;
    private Pack pack;
    private String mode;
    private int rounds;
    private int timer;
    private boolean penalty;
    private String verdictMode;
    private String verdictTarget;
    private int teamCount;
    private final List<String> names = new ArrayList<>();

    private LinearLayout content;
    private LinearLayout modeGrid;
    private LinearLayout teamBox;
    private LinearLayout verdictBox;
    private TextView roundsValue;
    private TextView timerValue;
    private TextView teamCountValue;
    private TextView penaltyChip;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        packId = integer(getIntent(), "packId", 0);
        pack = packId > 0 ? db.pack(packId) : null;
        mode = Prefs.mode(this);
        if (!Arrays.asList(MODES).contains(mode)) mode = "classic";
        rounds = Prefs.rounds(this);
        timer = Prefs.timer(this);
        penalty = Prefs.penalty(this);
        verdictMode = Prefs.verdictMode(this);
        verdictTarget = "loser";
        teamCount = "solo".equals(mode) ? 1 : 2;
        seedNames();
        build();
    }

    private void seedNames() {
        names.clear();
        if ("solo".equals(mode)) { names.add("أنت"); return; }
        String[] base = {"الصقور", "الفهود", "النسور", "الأسود"};
        for (int i = 0; i < teamCount; i++) names.add(i < base.length ? base[i] : "لاعب " + (i + 1));
    }

    private void build() {
        content = screen(true);
        addTopBar(content, pack == null ? "كل الباقات" : pack.name);

        if (pack != null) {
            LinearLayout hero = gradientCard(pack.color1, pack.color2, 24);
            hero.setPadding(dp(18), dp(16), dp(18), dp(16));
            LinearLayout r = row();
            TextView e = tv(pack.emoji, 34, 0xFFFFFFFF, false);
            r.addView(e);
            r.addView(hspace(12));
            LinearLayout t = column();
            t.addView(tv(pack.name, 17, 0xFFFFFFFF, true));
            t.addView(tv(pack.cardCount + " بطاقة • " + pack.difficultyLabel(), 11, 0xFFE0DBFF, false));
            r.addView(t, weight());
            hero.addView(r);
            content.addView(hero);
        } else {
            LinearLayout hero = gradientCard(0xFF4C3FA8, 0xFF120D2E, 24);
            hero.setPadding(dp(18), dp(16), dp(18), dp(16));
            hero.addView(tv("🌍 كل الباقات", 18, 0xFFFFFFFF, true));
            hero.addView(space(3));
            hero.addView(label("سنختار بطاقات من جميع الباقات المتاحة — " + db.cardCount(0) + " بطاقة.", 12, 0xFFE0DBFF));
            content.addView(hero);
        }
        content.addView(space(18));

        content.addView(sectionHeader("وضع اللعب", "اختر أسلوبكم"));
        content.addView(space(8));
        modeGrid = column();
        content.addView(modeGrid);
        renderModes();
        content.addView(space(18));

        content.addView(sectionHeader("إعدادات الجولة", "عدّلها كما تحب"));
        content.addView(space(8));
        LinearLayout settings = card();
        roundsValue = tv("", 16, COL_ACCENT, true);
        settings.addView(stepper("عدد الجولات", "كل جولة = دور لكل فريق", roundsValue,
                () -> { rounds = Math.max(1, rounds - 1); roundsValue.setText(String.valueOf(rounds)); },
                () -> { rounds = Math.min(20, rounds + 1); roundsValue.setText(String.valueOf(rounds)); }));
        settings.addView(divider());
        timerValue = tv("", 16, COL_ACCENT, true);
        settings.addView(stepper("مدة الجولة", "بالثواني", timerValue,
                () -> { timer = Math.max(20, timer - 10); timerValue.setText(timer + " ث"); },
                () -> { timer = Math.min(180, timer + 10); timerValue.setText(timer + " ث"); }));
        roundsValue.setText(String.valueOf(rounds));
        timerValue.setText(timer + " ث");
        content.addView(settings);
        content.addView(space(18));

        content.addView(sectionHeader("الفرق", "الأسماء قابلة للتعديل"));
        content.addView(space(8));
        LinearLayout teams = card();
        LinearLayout countRow = row();
        countRow.addView(tv("عدد الفرق", 14, COL_TEXT, true), weight());
        teamCountValue = tv(String.valueOf(teamCount), 16, COL_ACCENT, true);
        TextView minus = roundBtn("−");
        TextView plus = roundBtn("+");
        minus.setOnClickListener(v -> { Ui.haptic(v); changeTeamCount(-1); });
        plus.setOnClickListener(v -> { Ui.haptic(v); changeTeamCount(1); });
        countRow.addView(minus);
        countRow.addView(hspace(10));
        countRow.addView(teamCountValue);
        countRow.addView(hspace(10));
        countRow.addView(plus);
        teams.addView(countRow);
        teams.addView(space(10));
        teamBox = column();
        teams.addView(teamBox);
        renderTeams();
        content.addView(teams);
        content.addView(space(18));

        verdictBox = column();
        content.addView(verdictBox);
        renderOptions();

        content.addView(space(18));
        TextView start = primaryButton("🚀  ابدأ اللعبة");
        start.setTextSize(18);
        start.setOnClickListener(v -> startGame());
        content.addView(start, matchWrap());
        content.addView(space(10));
        TextView note = label("يمكنك تغيير كل شيء لاحقًا من الإعدادات. اللعبة تعمل بالكامل دون إنترنت.", 11, COL_MUTED);
        note.setGravity(Gravity.CENTER);
        content.addView(note, matchWrap());
    }

    private void renderModes() {
        modeGrid.removeAllViews();
        for (int i = 0; i < MODES.length; i += 2) {
            LinearLayout r = row();
            r.setGravity(Gravity.TOP);
            r.addView(modeCell(i), new LinearLayout.LayoutParams(0, dp(92), 1f));
            r.addView(hspace(10));
            if (i + 1 < MODES.length) {
                r.addView(modeCell(i + 1), new LinearLayout.LayoutParams(0, dp(92), 1f));
            } else {
                r.addView(new View(this), new LinearLayout.LayoutParams(0, dp(92), 1f));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(10);
            modeGrid.addView(r, lp);
        }
    }

    private View modeCell(int index) {
        String key = MODES[index];
        boolean selected = key.equals(mode);
        LinearLayout c = selected ? gradientCard(0xFF8B6BFF, 0xFF4A2FC0, 20) : cardAlt();
        c.setPadding(dp(12), dp(10), dp(12), dp(10));
        c.setClickable(true);
        c.setFocusable(true);
        c.setOnClickListener(v -> {
            Ui.haptic(v);
            if (mode.equals(key)) return;
            mode = key;
            if ("solo".equals(mode)) teamCount = 1;
            else if (teamCount < 2) teamCount = 2;
            renderModes();
            renderTeams();
            renderOptions();
        });
        LinearLayout top = row();
        top.addView(tv(MODE_EMOJI[index], 18, 0xFFFFFFFF, false));
        top.addView(hspace(6));
        top.addView(tv(MODE_NAMES[index], 14, 0xFFFFFFFF, true), weight());
        if (selected) top.addView(tv("✓", 14, COL_ACCENT, true));
        c.addView(top);
        c.addView(space(3));
        TextView d = tv(MODE_DESC[index], 10, selected ? 0xFFEDE9FF : COL_MUTED, false);
        d.setMaxLines(2);
        c.addView(d);
        return c;
    }

    private void renderTeams() {
        if (teamBox == null) return;
        teamBox.removeAllViews();
        int max = "solo".equals(mode) ? 1 : 4;
        int min = 1;
        if (teamCount > max) teamCount = max;
        if (teamCount < min) teamCount = 1;
        while (names.size() < teamCount) names.add(defaultName(names.size()));
        if (names.size() > teamCount) names.subList(teamCount, names.size()).clear();
        if (teamCountValue != null) teamCountValue.setText(String.valueOf(teamCount));

        for (int i = 0; i < teamCount; i++) {
            final int idx = i;
            LinearLayout r = row();
            r.setPadding(0, dp(4), 0, dp(4));
            TextView badge = tv(String.valueOf(i + 1), 12, 0xFFFFFFFF, true);
            badge.setGravity(Gravity.CENTER);
            badge.setBackgroundResource(R.drawable.bg_badge);
            badge.setLayoutParams(new LinearLayout.LayoutParams(dp(30), dp(30)));
            r.addView(badge);
            r.addView(hspace(10));
            EditText f = input("اسم الفريق…", false);
            f.setText(names.get(i));
            f.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void afterTextChanged(Editable e) { names.set(idx, e.toString().trim()); }
            });
            r.addView(f, weight());
            teamBox.addView(r);
        }
        if ("solo".equals(mode)) {
            teamBox.addView(space(4));
            teamBox.addView(label("وضع فردي: العب وحدك وحاول تكسر رقمك القياسي.", 11, COL_MUTED));
        }
    }

    private String defaultName(int i) {
        if (i == 0) return "الصقور";
        if (i == 1) return "الفهود";
        if (i == 2) return "النسور";
        return "الأسود";
    }

    private void changeTeamCount(int delta) {
        int max = "solo".equals(mode) ? 1 : 4;
        int next = Math.max(1, Math.min(max, teamCount + delta));
        if (next == teamCount) return;
        teamCount = next;
        renderTeams();
    }

    private void renderOptions() {
        if (verdictBox == null) return;
        verdictBox.removeAllViews();
        boolean solo = "solo".equals(mode);
        verdictBox.addView(sectionHeader("الخيارات", "قواعد إضافية"));
        verdictBox.addView(space(8));

        LinearLayout box = card();
        LinearLayout penRow = row();
        penRow.addView(tv("خصم نقطة عند المخالفة فقط", 13, COL_TEXT, false), weight());
        penaltyChip = chip(penalty ? "مفعّل" : "متوقف", penalty);
        penaltyChip.setOnClickListener(v -> {
            Ui.haptic(v);
            penalty = !penalty;
            penaltyChip.setText(penalty ? "مفعّل" : "متوقف");
            penaltyChip.setBackgroundResource(penalty ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
            penaltyChip.setTextColor(penalty ? 0xFFFFFFFF : COL_TEXT);
        });
        penRow.addView(penaltyChip);
        box.addView(penRow);

        if (!solo) {
            box.addView(divider());
            box.addView(tv("الحكم في نهاية اللعبة", 14, COL_TEXT, true));
            box.addView(space(3));
            box.addView(label("يُختار حكم واحد بعد انتهاء كل الجولات", 11, COL_MUTED));
            box.addView(space(8));

            LinearLayout m = row();
            m.addView(optionChip("🎡 عجلة", "wheel".equals(verdictMode), () -> { verdictMode = "wheel"; renderOptions(); }), weight());
            m.addView(hspace(6));
            m.addView(optionChip("👆 يدوي", "manual".equals(verdictMode), () -> { verdictMode = "manual"; renderOptions(); }), weight());
            m.addView(hspace(6));
            m.addView(optionChip("إيقاف", "off".equals(verdictMode), () -> { verdictMode = "off"; renderOptions(); }), weight());
            box.addView(m);
            box.addView(space(10));

            box.addView(divider());
            box.addView(label("الحكم دائمًا على الفريق الخاسر — لا يمكن تغييره.", 11, COL_MUTED));
        } else {
            box.addView(divider());
            box.addView(label("وضع فردي: لا توجد فرق أو أحكام. حاول تجمع أكبر عدد من النقاط قبل نهاية الجولات.", 11, COL_MUTED));
        }
        verdictBox.addView(box);
    }

    private TextView optionChip(String label, boolean selected, Runnable action) {
        TextView c = chip(label, selected);
        c.setGravity(Gravity.CENTER);
        c.setOnClickListener(v -> { Ui.haptic(v); action.run(); });
        return c;
    }

    private TextView roundBtn(String text) {
        TextView b = tv(text, 18, COL_TEXT, true);
        b.setGravity(Gravity.CENTER);
        b.setBackgroundResource(R.drawable.bg_button_ghost);
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(36), dp(36)));
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    private View stepper(String title, String sub, TextView value, Runnable minus, Runnable plus) {
        LinearLayout r = row();
        r.setPadding(0, dp(6), 0, dp(6));
        LinearLayout t = column();
        t.addView(tv(title, 14, COL_TEXT, true));
        t.addView(tv(sub, 11, COL_MUTED, false));
        r.addView(t, weight());
        TextView m = roundBtn("−");
        m.setOnClickListener(v -> { Ui.haptic(v); minus.run(); });
        TextView p = roundBtn("+");
        p.setOnClickListener(v -> { Ui.haptic(v); plus.run(); });
        r.addView(m);
        r.addView(hspace(8));
        LinearLayout v = column();
        v.setGravity(Gravity.CENTER);
        value.setGravity(Gravity.CENTER);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(62), ViewGroup.LayoutParams.WRAP_CONTENT));
        v.addView(value);
        r.addView(v);
        r.addView(hspace(8));
        r.addView(p);
        return r;
    }

    private void startGame() {
        if ("solo".equals(mode)) {
            if (names.isEmpty()) names.add("أنت");
        }
        for (int i = 0; i < Math.min(teamCount, names.size()); i++) {
            if (names.get(i) == null || names.get(i).trim().isEmpty()) {
                toast("اكتب اسم الفريق رقم " + (i + 1));
                return;
            }
        }
        GameState st = new GameState();
        st.packId = packId;
        st.packName = pack == null ? "كل الباقات" : pack.name;
        st.mode = mode;
        st.rounds = rounds;
        st.round = 1;
        st.timer = timer;
        st.penalty = penalty;
        st.verdictMode = "solo".equals(mode) ? "off" : verdictMode;
        st.verdictTarget = "loser";
        st.turn = 0;
        st.resetRoundCounters();
        st.teams.clear();
        for (int i = 0; i < teamCount; i++) st.teams.add(new Team(names.get(i)));
        st.save(this);

        Prefs.setMode(this, mode);
        Prefs.setRounds(this, rounds);
        Prefs.setTimer(this, timer);
        Prefs.setPenalty(this, penalty);
        Prefs.setVerdictMode(this, verdictMode);
        Prefs.setVerdictTarget(this, "loser");

        startActivity(new Intent(this, GameActivity.class));
        finish();
    }
}
