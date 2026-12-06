package com.ahki.bas.la.tahki;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import com.ahki.bas.la.tahki.data.Prompts;
import com.ahki.bas.la.tahki.data.Verdict;
import com.ahki.bas.la.tahki.ui.BaseActivity;
import com.ahki.bas.la.tahki.util.Ui;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class VerdictsActivity extends BaseActivity {
    private static final String[] MOODS = {"مضحكة", "تحدي", "محرجة", "جماعية", "عادية"};
    private static final String[] TARGETS = {"loser", "winner", "random", "any"};
    private static final String[] TARGET_LABELS = {"الخاسر", "الفائز", "عشوائي", "أي فريق"};

    private String filter = "";
    private String aiMood = "مضحكة";
    private String aiTarget = "loser";
    private EditText countField, notesField, pasteField;
    private TextView promptPreview, parseInfo, countLabel;
    private LinearLayout listBox, moodChips, targetChips, previewBox;
    private final List<Verdict> parsed = new ArrayList<>();
    private int skipped;
    private TextView saveButton;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        build();
    }

    private void build() {
        LinearLayout s = screen(true);
        addTopBar(s, "مكتبة الأحكام");

        LinearLayout intro = row();
        countLabel = label("", 12, COL_MUTED);
        intro.addView(countLabel, weight());
        TextView add = primaryButton("+ حكم");
        add.setOnClickListener(v -> { Ui.haptic(v); editDialog(null); });
        intro.addView(add);
        s.addView(intro);
        s.addView(space(12));

        // ---------- AI ----------
        LinearLayout ai = gradientCard(0xFF32235C, 0xFF131029, 26);
        ai.setPadding(dp(16), dp(16), dp(16), dp(16));
        ai.addView(tv("✨ أحكام بالذكاء الاصطناعي", 17, 0xFFFFFFFF, true));
        ai.addView(space(4));
        ai.addView(label("اختر النوع والهدف، انسخ البرومبت إلى أي تطبيق AI، ثم الصق الرد هنا. البرومبت يطلب مجموعة أحكام دفعة واحدة وكل حكم مخصص لفريق عبر {team}.", 11, 0xFFD8D3F7));

        ai.addView(space(10));
        ai.addView(tv("نوع الحكم", 11, COL_MUTED, false));
        ai.addView(space(5));
        moodChips = row();
        ai.addView(moodChips);
        renderAiChips();

        ai.addView(space(8));
        ai.addView(tv("الهدف", 11, COL_MUTED, false));
        ai.addView(space(5));
        targetChips = row();
        ai.addView(targetChips);
        renderTargetChips();

        ai.addView(space(10));
        LinearLayout nums = row();
        LinearLayout cl = column();
        cl.addView(tv("عدد الأحكام", 11, COL_MUTED, false));
        cl.addView(space(4));
        countField = input("10", false);
        countField.setText("10");
        countField.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        cl.addView(countField);
        nums.addView(cl, weight());
        nums.addView(hspace(8));
        LinearLayout nl = column();
        nl.addView(tv("ملاحظات (اختياري)", 11, COL_MUTED, false));
        nl.addView(space(4));
        notesField = input("مثال: أضف تحديات حركية", false);
        nl.addView(notesField);
        nums.addView(nl, weight());
        ai.addView(nums);
        ai.addView(space(8));

        LinearLayout promptCard = cardAlt();
        promptPreview = label("", 9, COL_MUTED);
        promptPreview.setTypeface(android.graphics.Typeface.MONOSPACE);
        promptPreview.setTextIsSelectable(true);
        promptPreview.setLineSpacing(dp(2), 1f);
        promptCard.addView(promptPreview);
        ai.addView(promptCard);
        ai.addView(space(8));

        LinearLayout copyRow = row();
        TextView copy = primaryButton("📋  انسخ البرومبت");
        copy.setOnClickListener(v -> {
            Ui.haptic(v);
            copyText(promptPreview.getText().toString());
            toast("تم النسخ. الصقه في تطبيق الذكاء الاصطناعي.");
        });
        copyRow.addView(copy, weight());
        copyRow.addView(hspace(8));
        TextView paste = secondaryButton("📥  الصق الرد");
        paste.setOnClickListener(v -> {
            Ui.haptic(v);
            String raw = pasteText();
            if (raw == null) { toast("الحافظة فارغة"); return; }
            pasteField.setText(raw);
        });
        copyRow.addView(paste, weight());
        ai.addView(copyRow);
        ai.addView(space(8));

        pasteField = input("الصق رد الذكاء الاصطناعي هنا…", true);
        pasteField.setMinLines(5);
        pasteField.setGravity(Gravity.TOP | Gravity.START);
        pasteField.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { parsePasted(); }
        });
        ai.addView(pasteField, matchWrap());
        ai.addView(space(6));

        parseInfo = label("لم يتم لصق أي أحكام بعد.", 11, COL_MUTED);
        ai.addView(parseInfo);
        ai.addView(space(6));
        previewBox = column();
        ai.addView(previewBox);
        ai.addView(space(8));

        saveButton = primaryButton("💾  حفظ الأحكام");
        saveButton.setEnabled(false);
        saveButton.setAlpha(0.5f);
        saveButton.setOnClickListener(v -> saveParsed());
        ai.addView(saveButton, matchWrap());

        s.addView(ai);
        s.addView(space(16));

        // ---------- list ----------
        s.addView(sectionHeader("كل الأحكام", "اضغط للتعديل"));
        s.addView(space(8));
        LinearLayout allChips = row();
        String[] fs = {"", "مضحكة", "تحدي", "محرجة", "جماعية", "عادية"};
        for (String f : fs) {
            TextView c = chip(f.isEmpty() ? "الكل" : f, filter.equals(f));
            c.setOnClickListener(v -> {
                Ui.haptic(v);
                filter = f;
                build();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = dp(3); lp.rightMargin = dp(3);
            c.setLayoutParams(lp);
            allChips.addView(c);
        }
        s.addView(allChips);
        s.addView(space(10));
        listBox = column();
        s.addView(listBox);
        renderList();

        TextWatcher refresh = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { refreshPrompt(); }
        };
        countField.addTextChangedListener(refresh);
        notesField.addTextChangedListener(refresh);
        refreshPrompt();
        parsePasted();
    }

    private void renderAiChips() {
        moodChips.removeAllViews();
        for (String m : MOODS) {
            TextView c = chip(m, aiMood.equals(m));
            c.setGravity(Gravity.CENTER);
            c.setOnClickListener(v -> { Ui.haptic(v); aiMood = m; renderAiChips(); refreshPrompt(); });
            moodChips.addView(c, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            moodChips.addView(hspace(4));
        }
    }

    private void renderTargetChips() {
        targetChips.removeAllViews();
        for (int i = 0; i < TARGETS.length; i++) {
            final String key = TARGETS[i];
            TextView c = chip(TARGET_LABELS[i], aiTarget.equals(key));
            c.setGravity(Gravity.CENTER);
            c.setOnClickListener(v -> { Ui.haptic(v); aiTarget = key; renderTargetChips(); refreshPrompt(); });
            targetChips.addView(c, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (i < TARGETS.length - 1) targetChips.addView(hspace(4));
        }
    }

    private int requestedCount() {
        try {
            int n = Integer.parseInt(countField.getText().toString().trim());
            return Math.max(3, Math.min(40, n));
        } catch (Exception e) { return 10; }
    }

    private void refreshPrompt() {
        if (promptPreview == null) return;
        StringBuilder teams = new StringBuilder();
        com.ahki.bas.la.tahki.data.GameState st = com.ahki.bas.la.tahki.data.GameState.load(this);
        if (st != null) {
            for (com.ahki.bas.la.tahki.data.Team t : st.teams) {
                if (teams.length() > 0) teams.append("، ");
                teams.append(t.name);
            }
        }
        promptPreview.setText(Prompts.verdictsPrompt(aiMood, aiTarget, requestedCount(),
                teams.toString(), notesField.getText().toString().trim()));
    }

    private void renderList() {
        if (listBox == null) return;
        listBox.removeAllViews();
        List<Verdict> all = db.verdicts(filter.isEmpty() ? null : filter, null);
        countLabel.setText(all.size() + " حكمًا" + (filter.isEmpty() ? " في المكتبة" : " في «" + filter + "»"));
        if (all.isEmpty()) {
            LinearLayout empty = card();
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(26), dp(16), dp(26));
            empty.addView(tv("⚖️", 32, COL_MUTED, false));
            empty.addView(space(4));
            empty.addView(tv("لا توجد أحكام في هذه الفئة", 13, COL_MUTED, true));
            listBox.addView(empty);
            return;
        }
        for (Verdict v : all) {
            LinearLayout c = cardAlt();
            LinearLayout top = row();
            TextView mood = tv(v.mood, 10, 0xFFFFFFFF, true);
            mood.setBackgroundResource(R.drawable.bg_badge);
            mood.setPadding(dp(9), dp(3), dp(9), dp(3));
            top.addView(mood);
            top.addView(hspace(6));
            TextView tg = tv(v.targetLabel(), 10, COL_ACCENT, false);
            top.addView(tg);
            top.addView(new View(this), weight());
            TextView edit = tv("✏️", 15, COL_MUTED, false);
            edit.setPadding(dp(8), 0, dp(6), 0);
            edit.setClickable(true);
            edit.setOnClickListener(x -> { Ui.haptic(x); editDialog(v); });
            top.addView(edit);
            TextView del = tv("🗑️", 14, COL_DANGER, false);
            del.setPadding(dp(4), 0, 0, 0);
            del.setClickable(true);
            del.setOnClickListener(x -> confirmDelete(v));
            top.addView(del);
            c.addView(top);
            c.addView(space(5));
            c.addView(tv(v.text, 13, COL_TEXT, false));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(7);
            listBox.addView(c, lp);
        }
    }

    private void parsePasted() {
        parsed.clear();
        skipped = 0;
        String raw = pasteField == null ? "" : pasteField.getText().toString().trim();
        if (raw.isEmpty()) { renderPreview(); return; }

        JSONArray arr = null;
        try {
            int a = raw.indexOf('{');
            int z = raw.lastIndexOf('}');
            if (a >= 0 && z > a) {
                JSONObject root = new JSONObject(raw.substring(a, z + 1));
                for (String k : new String[]{"verdicts", "ahkam", "hokm", "items", "أحكام"}) {
                    arr = root.optJSONArray(k);
                    if (arr != null) break;
                }
            }
            if (arr == null) {
                int aa = raw.indexOf('[');
                int zz = raw.lastIndexOf(']');
                if (aa >= 0 && zz > aa) arr = new JSONArray(raw.substring(aa, zz + 1));
            }
        } catch (Exception ignored) {}

        Set<String> seen = new LinkedHashSet<>();
        for (Verdict v : db.allVerdicts()) seen.add(v.text);

        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                Object o = arr.opt(i);
                String text = null, mood = aiMood, target = aiTarget;
                if (o instanceof JSONObject) {
                    JSONObject jo = (JSONObject) o;
                    text = jo.optString("text", jo.optString("verdict", jo.optString("حكم", "")));
                    mood = jo.optString("mood", jo.optString("نوع", aiMood));
                    target = jo.optString("target", jo.optString("هدف", aiTarget));
                } else if (o != null) text = String.valueOf(o);
                Verdict v = make(text, mood, target);
                if (v == null || !seen.add(v.text)) { if (v != null || text != null) skipped++; continue; }
                parsed.add(v);
            }
        } else {
            for (String line : raw.split("\\r?\\n")) {
                String t = clean(line);
                if (t.length() < 8) continue;
                Verdict v = make(t, aiMood, aiTarget);
                if (v == null || !seen.add(v.text)) { skipped++; continue; }
                parsed.add(v);
            }
        }
        renderPreview();
    }

    private Verdict make(String text, String mood, String target) {
        if (text == null) return null;
        String t = clean(text);
        if (t.length() < 8) return null;
        if (!t.contains("{team}")) t = "فريق {team}، " + t;
        String m = mood == null || mood.trim().isEmpty() ? aiMood : mood.trim();
        boolean okMood = false;
        for (String x : MOODS) if (x.equals(m)) okMood = true;
        if (!okMood) m = aiMood;
        String tg = target == null ? aiTarget : target.trim();
        if (!"winner".equals(tg) && !"loser".equals(tg) && !"random".equals(tg) && !"any".equals(tg)) tg = aiTarget;
        return new Verdict(t, m, tg, false);
    }

    private String clean(String s) {
        String t = s == null ? "" : s.trim();
        t = t.replaceAll("^[\\s\\-\\*•#\\d\\.\\)\\]\\[\\\"'«»]+", "");
        t = t.replaceAll("[\\s\\-\\*•\\\"'«»]+$", "");
        return t.trim();
    }

    private void renderPreview() {
        if (previewBox == null) return;
        previewBox.removeAllViews();
        if (parsed.isEmpty()) {
            parseInfo.setText(pasteField == null || pasteField.getText().toString().trim().isEmpty()
                    ? "لم يتم لصق أي أحكام بعد."
                    : "لم أجد أحكامًا صالحة في النص.");
            parseInfo.setTextColor(COL_MUTED);
            if (saveButton != null) { saveButton.setEnabled(false); saveButton.setAlpha(0.5f); }
            return;
        }
        parseInfo.setText("✔ " + parsed.size() + " حكمًا صالحًا" + (skipped > 0 ? " • تجاهلنا " + skipped : "") + " — راجعها ثم احفظ.");
        parseInfo.setTextColor(COL_SUCCESS);
        if (saveButton != null) { saveButton.setEnabled(true); saveButton.setAlpha(1f); }
        LinearLayout box = cardAlt();
        int n = Math.min(8, parsed.size());
        for (int i = 0; i < n; i++) {
            Verdict v = parsed.get(i);
            box.addView(tv((i + 1) + ". " + v.text.replace("{team}", "الفريق"), 11, COL_TEXT, false));
            box.addView(space(3));
        }
        if (parsed.size() > n) box.addView(label("… و" + (parsed.size() - n) + " حكمًا آخر", 10, COL_MUTED));
        previewBox.addView(box);
    }

    private void saveParsed() {
        if (parsed.isEmpty()) { toast("لا توجد أحكام للحفظ"); return; }
        int added = 0;
        for (Verdict v : parsed) {
            long id = db.addVerdict(v);
            if (id > 0) added++;
        }
        toast("تمت إضافة " + added + " حكمًا");
        if (added > 0) { build(); }
    }

    private void editDialog(Verdict existing) {
        ScrollView sc = new ScrollView(this);
        LinearLayout box = column();
        box.setPadding(dp(20), dp(10), dp(20), dp(4));

        EditText text = input("نص الحكم… استخدم {team} لاسم الفريق", true);
        text.setMinLines(3);
        text.setGravity(Gravity.TOP | Gravity.START);
        if (existing != null) text.setText(existing.text);
        box.addView(text);
        box.addView(space(10));

        box.addView(label("النوع", 12, COL_MUTED));
        box.addView(space(4));
        Spinner mood = darkSpinner(MOODS);
        if (existing != null) for (int i = 0; i < MOODS.length; i++) if (MOODS[i].equals(existing.mood)) mood.setSelection(i);
        box.addView(mood);
        box.addView(space(10));

        box.addView(label("الهدف", 12, COL_MUTED));
        box.addView(space(4));
        Spinner target = darkSpinner(TARGET_LABELS);
        if (existing != null) {
            for (int i = 0; i < TARGETS.length; i++) if (TARGETS[i].equals(existing.target)) target.setSelection(i);
        }
        box.addView(target);
        box.addView(space(8));
        box.addView(label("سيتم استبدال {team} باسم الفريق عند العرض.", 10, COL_MUTED));
        sc.addView(box);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(existing == null ? "إضافة حكم" : "تعديل الحكم")
                .setView(sc)
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null);
        AlertDialog d = b.create();
        d.setOnShowListener(di -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String t = text.getText().toString().trim();
            if (t.length() < 5) { toast("اكتب نص الحكم"); return; }
            if (!t.contains("{team}")) t = "فريق {team}، " + t;
            String m = MOODS[mood.getSelectedItemPosition()];
            String tg = TARGETS[target.getSelectedItemPosition()];
            if (existing == null) {
                db.addVerdict(new Verdict(t, m, tg, true));
            } else {
                existing.text = t; existing.mood = m; existing.target = tg;
                db.updateVerdict(existing);
            }
            d.dismiss();
            build();
            toast("تم الحفظ");
        }));
        d.show();
    }

    private Spinner darkSpinner(String[] values) {
        Spinner sp = new Spinner(this);
        sp.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, values) {
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                TextView t = (TextView) super.getView(position, convertView, parent);
                t.setTextColor(0xFFF5F7FF);
                t.setTextSize(13);
                t.setBackgroundResource(R.drawable.bg_input);
                t.setPadding(20, 18, 20, 18);
                return t;
            }
            @Override public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView t = (TextView) super.getDropDownView(position, convertView, parent);
                t.setTextColor(0xFFF5F7FF);
                t.setTextSize(13);
                t.setBackgroundColor(0xFF171E36);
                t.setPadding(24, 22, 24, 22);
                return t;
            }
        });
        return sp;
    }

    private void confirmDelete(Verdict v) {
        new AlertDialog.Builder(this)
                .setTitle("حذف الحكم")
                .setMessage(v.text)
                .setPositiveButton("حذف", (d, w) -> { db.deleteVerdict(v.id); build(); })
                .setNegativeButton("إلغاء", null)
                .show();
    }
}
