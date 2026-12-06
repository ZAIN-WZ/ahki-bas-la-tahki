package com.ahki.bas.la.tahki;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import com.ahki.bas.la.tahki.data.Card;
import com.ahki.bas.la.tahki.data.GameState;
import com.ahki.bas.la.tahki.data.Team;
import com.ahki.bas.la.tahki.ui.BaseActivity;
import com.ahki.bas.la.tahki.util.SoundFx;
import com.ahki.bas.la.tahki.util.Ui;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class GameActivity extends BaseActivity {
    private GameState st;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (!running || ended) return;
            long left = endAt - SystemClock.elapsedRealtime();
            if (left <= 0) {
                remaining = 0;
                updateTimer();
                endRound("time");
                return;
            }
            remaining = left;
            updateTimer();
            handler.postDelayed(this, 90);
        }
    };

    private boolean running;
    private boolean ended;
    private boolean resultShown;
    private boolean active;
    private boolean pausedMidRound;
    private long remaining;
    private long endAt;
    private int lastSecond = -1;

    private Card card;
    private FrameLayout root;
    private TextView roundText, teamText, scoreText, timerText, mainWord, deltaText, timerHint;
    private ProgressBar timeBar;
    private LinearLayout forbiddenBox;
    private View actions;
    private View overlay;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        st = GameState.load(this);
        if (st == null || st.teams.isEmpty()) {
            go(HomeActivity.class);
            finish();
            return;
        }
        if (st.round > st.rounds) {
            go(GameOverActivity.class);
            finish();
            return;
        }
        build();
        showOverlay(st.roundStarted);
    }

    private void build() {
        LinearLayout content = screen(false);
        root = (FrameLayout) content.getParent();

        LinearLayout top = row();
        TextView exit = tv("✕", 20, COL_MUTED, true);
        exit.setGravity(Gravity.CENTER);
        exit.setBackgroundResource(R.drawable.bg_button_ghost);
        exit.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        exit.setClickable(true);
        exit.setOnClickListener(v -> { Ui.haptic(v); confirmExit(); });
        top.addView(exit);
        top.addView(hspace(10));
        LinearLayout mid = column();
        roundText = tv("", 13, COL_MUTED, true);
        teamText = tv("", 16, COL_TEXT, true);
        mid.addView(roundText);
        mid.addView(teamText);
        top.addView(mid, weight());
        LinearLayout sc = column();
        sc.setGravity(Gravity.END);
        scoreText = tv("0", 24, COL_ACCENT, true);
        scoreText.setGravity(Gravity.END);
        sc.addView(scoreText);
        TextView sl = tv("نقطة", 10, COL_MUTED, false);
        sl.setGravity(Gravity.END);
        sc.addView(sl);
        top.addView(sc);
        content.addView(top);
        content.addView(space(10));

        LinearLayout timerRow = row();
        LinearLayout tl = column();
        timerText = tv("--", 40, COL_TEXT, true);
        timerText.setGravity(Gravity.START);
        timerHint = tv("ثانية متبقية", 10, COL_MUTED, false);
        tl.addView(timerText);
        tl.addView(timerHint);
        timerRow.addView(tl);
        View timerGap = new View(this);
        timerRow.addView(timerGap, new LinearLayout.LayoutParams(0, dp(1), 1f));
        deltaText = tv("", 13, COL_SUCCESS, true);
        deltaText.setGravity(Gravity.CENTER);
        deltaText.setBackgroundResource(R.drawable.bg_badge);
        deltaText.setPadding(dp(12), dp(5), dp(12), dp(5));
        timerRow.addView(deltaText);
        content.addView(timerRow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(space(6));

        timeBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        timeBar.setMax(1000);
        timeBar.setProgress(1000);
        timeBar.setProgressTintList(ColorStateList.valueOf(COL_ORANGE));
        timeBar.setProgressBackgroundTintList(ColorStateList.valueOf(0x22FFFFFF));
        content.addView(timeBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8)));
        content.addView(space(12));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout cardBox = heroCard();
        cardBox.setGravity(Gravity.CENTER_HORIZONTAL);
        cardBox.setPadding(dp(18), dp(16), dp(18), dp(16));

        LinearLayout packLine = row();
        packLine.setGravity(Gravity.CENTER);
        packLine.addView(tv(packEmoji(), 15, 0xFFFFFFFF, false));
        packLine.addView(hspace(5));
        packLine.addView(label(st.packName, 10, 0xFFD8D3F7));
        cardBox.addView(packLine, matchWrap());
        cardBox.addView(space(10));

        mainWord = tv("", 38, 0xFFFFFFFF, true);
        mainWord.setGravity(Gravity.CENTER);
        mainWord.setLineSpacing(dp(4), 1f);
        cardBox.addView(mainWord, matchWrap());
        cardBox.addView(space(10));

        LinearLayout rule = row();
        rule.setGravity(Gravity.CENTER);
        rule.addView(tv("🚫", 14, COL_DANGER, false));
        rule.addView(hspace(6));
        rule.addView(tv("ممنوع تقول:", 13, COL_DANGER, true));
        cardBox.addView(rule, matchWrap());
        cardBox.addView(space(8));

        forbiddenBox = column();
        cardBox.addView(forbiddenBox, matchWrap());
        cardBox.addView(space(10));

        TextView modeHint = label(modeHint(), 10, 0xFFD8D3F7);
        modeHint.setGravity(Gravity.CENTER);
        cardBox.addView(modeHint, matchWrap());

        scroll.addView(cardBox, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        content.addView(space(10));

        LinearLayout actionsRow = row();
        actionsRow.addView(actionButton("✅\nصح", 0xFF1E9E6A, 0xFF137A50, () -> {
            st.correct++;
            st.roundPoints++;
            st.currentTeam().score++;
            SoundFx.correct(this);
            flash(true);
            nextCard();
        }), new LinearLayout.LayoutParams(0, dp(68), 1.2f));
        actionsRow.addView(hspace(8));
        actionsRow.addView(actionButton("⏭\nتخطي", 0xFFB8741A, 0xFF8A4F08, () -> {
            st.skipped++;
            SoundFx.wrong(this);
            flash(false);
            nextCard();
        }), new LinearLayout.LayoutParams(0, dp(68), 1f));
        actionsRow.addView(hspace(8));
        actionsRow.addView(actionButton("🚫\nمخالفة", 0xFFB03A4E, 0xFF7E2334, () -> {
            st.fouls++;
            if (st.penalty) { st.roundPoints--; st.currentTeam().score--; }
            SoundFx.wrong(this);
            flash(false);
            if ("sudden".equals(st.mode)) {
                toast("مخالفة! انتهت الجولة فورًا");
                active = false;
                running = false;
                handler.removeCallbacks(ticker);
                handler.postDelayed(() -> endRound("sudden"), 650);
            } else {
                nextCard();
            }
        }), new LinearLayout.LayoutParams(0, dp(68), 1f));
        actions = actionsRow;
        content.addView(actionsRow, matchWrap());

        refreshHeader();
        updateDelta();
    }

    private String packEmoji() {
        if (st.packId > 0) {
            com.ahki.bas.la.tahki.data.Pack p = db.pack(st.packId);
            if (p != null) return p.emoji;
        }
        return "🌍";
    }

    private String modeHint() {
        switch (st.mode) {
            case "act": return "🎭 وضع التمثيل: مثّل الكلمة بالحركات والأصوات — ممنوع الكلام!";
            case "sudden": return "💀 موت مفاجئ: أي مخالفة تنهي الجولة فورًا";
            case "solo": return "🎯 وضع فردي: اجمع أكبر عدد من النقاط";
            default: return "👥 كلاسيكي: اوصف الكلمة لفريقك بدون الكلمات المحظورة";
        }
    }

    private TextView actionButton(String text, int c1, int c2, Runnable action) {
        TextView b = tv(text, 14, Color.WHITE, true);
        b.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        g.setCornerRadius(dp(18));
        g.setStroke(dp(1), 0x44FFFFFF);
        b.setBackground(g);
        b.setClickable(true);
        b.setFocusable(true);
        b.setOnClickListener(v -> {
            if (ended || !active) return;
            Ui.haptic(v);
            action.run();
        });
        return b;
    }

    private void refreshHeader() {
        roundText.setText("الجولة " + st.round + " / " + st.rounds);
        Team t = st.currentTeam();
        teamText.setText("دور: " + t.name);
        scoreText.setText(String.valueOf(t.score));
        if (timerText.getText().toString().equals("--")) timerText.setText(String.valueOf(st.timer));
    }

    private void updateDelta() {
        if (st.roundPoints > 0) {
            deltaText.setText("+" + st.roundPoints + " هذه الجولة");
            deltaText.setTextColor(COL_SUCCESS);
        } else if (st.roundPoints < 0) {
            deltaText.setText(st.roundPoints + " هذه الجولة");
            deltaText.setTextColor(COL_DANGER);
        } else {
            deltaText.setText("0 هذه الجولة");
            deltaText.setTextColor(COL_MUTED);
        }
        scoreText.setText(String.valueOf(st.currentTeam().score));
    }

    private void showCard() {
        if (card == null) {
            card = drawCard();
            if (card == null) { toast("لا توجد بطاقات في هذه الباقة"); endRound("empty"); return; }
        }
        mainWord.setText(card.mainWord);
        forbiddenBox.removeAllViews();
        boolean act = "act".equals(st.mode);
        if (act) {
            LinearLayout actBox = gradientCard(0xFF2A1F5A, 0xFF151A33, 18);
            actBox.setGravity(Gravity.CENTER);
            actBox.setPadding(dp(16), dp(22), dp(16), dp(22));
            actBox.addView(tv("🎭", 40, COL_TEXT, false));
            actBox.addView(space(6));
            TextView a = tv("ممنوع الكلام! مثّل الكلمة بالحركات والأصوات فقط", 14, COL_ACCENT, true);
            a.setGravity(Gravity.CENTER);
            actBox.addView(a);
            forbiddenBox.addView(actBox, matchWrap());
        } else {
            for (int i = 0; i < card.forbidden.length; i++) {
                LinearLayout row = row();
                row.setPadding(dp(10), dp(7), dp(10), dp(7));
                GradientDrawable g = new GradientDrawable();
                g.setColor(0x2EFB7185);
                g.setCornerRadius(dp(12));
                g.setStroke(dp(1), 0x55FB7185);
                row.setBackground(g);
                TextView num = tv(String.valueOf(i + 1), 10, 0xFFFFC2CC, true);
                num.setLayoutParams(new LinearLayout.LayoutParams(dp(20), ViewGroup.LayoutParams.WRAP_CONTENT));
                row.addView(num);
                row.addView(tv(card.forbidden[i], 15, 0xFFFFE3E8, true), weight());
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = dp(5);
                forbiddenBox.addView(row, lp);
            }
        }
        refreshHeader();
        updateDelta();
    }

    private Card drawCard() {
        HashSet<Integer> used = new HashSet<>(st.usedCards);
        List<Card> list = db.randomCards(st.packId, used, 1);
        if (list.isEmpty()) {
            st.usedCards.clear();
            list = db.randomCards(st.packId, null, 1);
            if (!list.isEmpty()) toast("انتهت البطاقات — أعدنا خلط الباقة");
        }
        if (list.isEmpty()) return null;
        Card k = list.get(0);
        st.usedCards.add(k.id);
        return k;
    }

    private void nextCard() {
        card = null;
        showCard();
        st.save(this);
        updateDelta();
    }

    private void flash(boolean good) {
        if (root == null) return;
        int color = good ? COL_SUCCESS : COL_DANGER;
        View v = new View(this);
        v.setBackgroundColor(color);
        v.setAlpha(0.16f);
        root.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        v.animate().alpha(0f).setDuration(260).withEndAction(() -> root.removeView(v)).start();
    }

    // ---------------- timer ----------------
    private void startTimer(long millis) {
        running = true;
        active = true;
        ended = false;
        remaining = Math.max(1000, millis);
        endAt = SystemClock.elapsedRealtime() + remaining;
        lastSecond = -1;
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    private void updateTimer() {
        long left = Math.max(0, remaining);
        int sec = (int) Math.ceil(left / 1000.0);
        timerText.setText(String.valueOf(sec));
        timeBar.setProgress((int) (1000 * left / Math.max(1, st.timer * 1000L)));
        boolean low = sec <= 10;
        timerText.setTextColor(low ? COL_DANGER : COL_TEXT);
        timeBar.setProgressTintList(ColorStateList.valueOf(low ? COL_DANGER : COL_ORANGE));
        if (sec != lastSecond) {
            lastSecond = sec;
            if (sec <= 5 && sec > 0) SoundFx.tick(this);
        }
    }

    private void endRound(String reason) {
        if (resultShown) return;
        resultShown = true;
        ended = true;
        running = false;
        active = false;
        handler.removeCallbacks(ticker);
        st.roundEnd = reason;
        st.roundStarted = false;
        st.save(this);
        startActivity(new Intent(this, ResultActivity.class));
        finish();
    }

    // ---------------- overlay ----------------
    private void showOverlay(boolean resume) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        LinearLayout scrim = column();
        scrim.setBackgroundColor(0xF20A0E1A);
        scrim.setGravity(Gravity.CENTER);
        scrim.setPadding(dp(22), dp(22), dp(22), dp(22));
        scrim.setClickable(true);

        LinearLayout box = gradientCard(0xFF2A1F5A, 0xFF111A36, 28);
        box.setPadding(dp(22), dp(24), dp(22), dp(24));
        box.setGravity(Gravity.CENTER_HORIZONTAL);

        box.addView(tv("الجولة " + st.round + " من " + st.rounds, 14, COL_ACCENT, true));
        box.addView(space(10));
        box.addView(tv("دور", 13, COL_MUTED, false));
        box.addView(space(2));
        TextView team = tv(st.currentTeam().name, 28, 0xFFFFFFFF, true);
        team.setGravity(Gravity.CENTER);
        box.addView(team);
        box.addView(space(8));
        TextView hint = label(modeHint(), 12, 0xFFD8D3F7);
        hint.setGravity(Gravity.CENTER);
        box.addView(hint, matchWrap());
        box.addView(space(8));
        box.addView(tv("المؤقت " + st.timer + " ثانية • " + (st.penalty ? "خصم عند المخالفة فقط" : "بلا خصم"), 11, COL_MUTED, false));
        box.addView(space(18));

        TextView start = primaryButton(resume ? "▶️  متابعة الجولة" : "▶️  ابدأ الجولة");
        start.setTextSize(17);
        start.setOnClickListener(v -> {
            Ui.haptic(v);
            overlay.animate().alpha(0f).setDuration(180).withEndAction(() -> {
                root.removeView(overlay);
                overlay = null;
            }).start();
            SoundFx.start(this);
            st.roundStarted = true;
            st.save(this);
            showCard();
            startTimer(remaining > 1000 ? remaining : st.timer * 1000L);
        });
        box.addView(start, matchWrap());
        box.addView(space(6));
        TextView exit = ghostButton("إنهاء اللعبة والخروج");
        exit.setOnClickListener(v -> { Ui.haptic(v); confirmExit(); });
        box.addView(exit, matchWrap());

        scrim.addView(box, matchWrap());
        overlay = scrim;
        root.addView(scrim, lp);
    }

    private void confirmExit() {
        running = false;
        handler.removeCallbacks(ticker);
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
                .setNegativeButton("متابعة اللعب", (d, w) -> {
                    if (overlay == null && active && remaining > 0) startTimer(remaining);
                })
                .show();
    }

    @Override protected void onPause() {
        super.onPause();
        if (running) {
            remaining = Math.max(0, endAt - SystemClock.elapsedRealtime());
            running = false;
            handler.removeCallbacks(ticker);
            pausedMidRound = true;
            st.save(this);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (pausedMidRound && !ended && overlay == null) {
            pausedMidRound = false;
            showOverlay(true);
        }
    }

    @Override public void onBackPressed() { confirmExit(); }

    @Override protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(ticker);
    }
}
