package com.ahki.bas.la.tahki;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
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

import com.ahki.bas.la.tahki.data.Card;
import com.ahki.bas.la.tahki.data.Pack;
import com.ahki.bas.la.tahki.data.Prompts;
import com.ahki.bas.la.tahki.ui.BaseActivity;
import com.ahki.bas.la.tahki.util.Ui;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class AiCardsActivity extends BaseActivity {
    private static final String[] DIALECTS = {"شامي", "عربية فصحى مبسطة"};
    private static final String[] DIFFICULTIES = {"سهل", "متوسط", "صعب"};
    private static final String[] AUDIENCES = {"عائلي للجميع", "أطفال", "شباب", "محترفون"};

    private int packId;
    private Pack pack;
    private List<Pack> packs = new ArrayList<>();
    private Spinner packSpinner;
    private Spinner dialectSpinner, difficultySpinner, audienceSpinner;
    private EditText topicField, countField, notesField, pasteField;
    private TextView promptPreview, parseInfo, saveButton;
    private LinearLayout previewBox;
    private final List<Card> parsed = new ArrayList<>();
    private int skipped;
    private boolean initialPackSet;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        packId = integer(getIntent(), "packId", 0);
        packs = db.packs();
        if (packId > 0) pack = db.pack(packId);
        else if (!packs.isEmpty()) { pack = packs.get(0); packId = pack.id; }
        build();
    }

    private void build() {
        LinearLayout s = screen(true);
        addTopBar(s, "إضافة بطاقات بالذكاء الاصطناعي");

        LinearLayout hero = gradientCard(0xFF2E2466, 0xFF14102A, 26);
        hero.setPadding(dp(18), dp(16), dp(18), dp(16));
        hero.addView(tv("✨ ولّد مجموعة بطاقات دفعة واحدة", 18, 0xFFFFFFFF, true));
        hero.addView(space(5));
        hero.addView(label("انسخ البرومبت إلى أي تطبيق ذكاء اصطناعي، ثم الصق الرد هنا. التطبيق يتحقق من الصيغة ويعرض معاينة قبل الحفظ — بلا إنترنت وبلا مفاتيح.", 12, 0xFFD8D3F7));
        s.addView(hero);
        s.addView(space(14));

        if (pack == null) {
            LinearLayout empty = card();
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(28), dp(16), dp(28));
            empty.addView(tv("📦", 34, COL_MUTED, false));
            empty.addView(space(6));
            empty.addView(tv("لا توجد باقة بعد", 14, COL_MUTED, true));
            empty.addView(space(4));
            TextView go = primaryButton("＋  إنشاء باقة جديدة");
            go.setOnClickListener(v -> newPackDialog());
            empty.addView(go);
            empty.addView(space(6));
            TextView manage = secondaryButton("إدارة الباقات");
            manage.setOnClickListener(v -> { go(PacksActivity.class); finish(); });
            empty.addView(manage);
            s.addView(empty);
            return;
        }

        s.addView(sectionHeader("الباقة والموضوع", "البيانات الأساسية"));
        s.addView(space(8));
        LinearLayout settings = card();

        if (integer(getIntent(), "packId", 0) == 0) {
            settings.addView(label("اختر الباقة", 12, COL_MUTED));
            settings.addView(space(4));
            packSpinner = spinner(packNames());
            packSpinner.setSelection(Math.max(0, packs.indexOf(pack)));
            packSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                    if (pos >= 0 && pos < packs.size()) {
                        pack = packs.get(pos);
                        packId = pack.id;
                        if (topicField != null) topicField.setText(pack.name);
                        refreshPrompt();
                    }
                }
                @Override public void onNothingSelected(AdapterView<?> p) {}
            });
            settings.addView(packSpinner);
            settings.addView(space(10));
        } else {
            LinearLayout pr = row();
            pr.addView(tv(pack.emoji, 22, COL_TEXT, false));
            pr.addView(hspace(8));
            pr.addView(tv(pack.name, 15, COL_TEXT, true), weight());
            pr.addView(tv(pack.cardCount + " بطاقة", 11, COL_MUTED, false));
            settings.addView(pr);
            settings.addView(space(10));
            s.addView(settings);
            settings = card();
        }

        TextView newPack = ghostButton("＋  إنشاء باقة جديدة");
        newPack.setOnClickListener(v -> { Ui.haptic(v); newPackDialog(); });
        settings.addView(newPack, matchWrap());
        settings.addView(space(10));

        topicField = input("موضوع البطاقات… مثال: أكلات شامية", false);
        topicField.setText(pack.name);
        settings.addView(labeled("الموضوع", topicField));
        settings.addView(space(10));

        LinearLayout countRow = row();
        LinearLayout cl = column();
        cl.addView(label("عدد البطاقات", 12, COL_MUTED));
        cl.addView(space(4));
        countField = input("20", false);
        countField.setText("20");
        countField.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        cl.addView(countField);
        countRow.addView(cl, weight());
        countRow.addView(hspace(10));
        LinearLayout dl = column();
        dl.addView(label("اللهجة/الأسلوب", 12, COL_MUTED));
        dl.addView(space(4));
        dialectSpinner = spinner(DIALECTS);
        dl.addView(dialectSpinner);
        countRow.addView(dl, weight());
        settings.addView(countRow);
        settings.addView(space(10));

        LinearLayout diffRow = row();
        LinearLayout dif = column();
        dif.addView(label("الصعوبة", 12, COL_MUTED));
        dif.addView(space(4));
        difficultySpinner = spinner(DIFFICULTIES);
        dif.addView(difficultySpinner);
        diffRow.addView(dif, weight());
        diffRow.addView(hspace(10));
        LinearLayout aud = column();
        aud.addView(label("الجمهور", 12, COL_MUTED));
        aud.addView(space(4));
        audienceSpinner = spinner(AUDIENCES);
        aud.addView(audienceSpinner);
        diffRow.addView(aud, weight());
        settings.addView(diffRow);
        settings.addView(space(10));

        notesField = input("ملاحظات إضافية (اختياري)… مثال: ركّز على أكلات الشارع", false);
        settings.addView(labeled("ملاحظات", notesField));
        s.addView(settings);
        s.addView(space(16));

        s.addView(sectionHeader("البرومبت", "انسخه كما هو"));
        s.addView(space(8));
        LinearLayout promptCard = cardAlt();
        promptPreview = label("", 10, COL_MUTED);
        promptPreview.setTypeface(android.graphics.Typeface.MONOSPACE);
        promptPreview.setTextIsSelectable(true);
        promptPreview.setLineSpacing(dp(2), 1f);
        promptCard.addView(promptPreview);
        s.addView(promptCard);
        s.addView(space(8));

        LinearLayout copyRow = row();
        TextView copy = primaryButton("📋  انسخ البرومبت");
        copy.setOnClickListener(v -> {
            Ui.haptic(v);
            copyText(promptPreview.getText().toString());
            toast("تم النسخ. الصقه في تطبيق الذكاء الاصطناعي ثم ارجع هنا.");
        });
        copyRow.addView(copy, weight());
        copyRow.addView(hspace(8));
        TextView openHint = ghostButton("ثم الصق الرد بالأسفل");
        copyRow.addView(openHint, weight());
        s.addView(copyRow);
        s.addView(space(16));

        s.addView(sectionHeader("رد الذكاء الاصطناعي", "JSON أو نص عادي"));
        s.addView(space(8));
        pasteField = input("الصق هنا رد الذكاء الاصطناعي…", true);
        pasteField.setMinLines(6);
        pasteField.setGravity(Gravity.TOP | Gravity.START);
        pasteField.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { parsePasted(); }
        });
        s.addView(pasteField, matchWrap());
        s.addView(space(8));

        LinearLayout pasteRow = row();
        TextView paste = secondaryButton("📥  الصق من الحافظة");
        paste.setOnClickListener(v -> {
            Ui.haptic(v);
            String raw = pasteText();
            if (raw == null) { toast("الحافظة فارغة"); return; }
            pasteField.setText(raw);
        });
        pasteRow.addView(paste, weight());
        pasteRow.addView(hspace(8));
        TextView clear = ghostButton("مسح");
        clear.setOnClickListener(v -> { pasteField.setText(""); parsed.clear(); skipped = 0; renderPreview(); });
        pasteRow.addView(clear, weight());
        s.addView(pasteRow);
        s.addView(space(10));

        parseInfo = label("لم يتم لصق أي بطاقات بعد.", 12, COL_MUTED);
        s.addView(parseInfo);
        s.addView(space(8));
        previewBox = column();
        s.addView(previewBox);
        s.addView(space(16));

        saveButton = primaryButton("💾  حفظ البطاقات في الباقة");
        saveButton.setEnabled(false);
        saveButton.setAlpha(0.5f);
        saveButton.setOnClickListener(v -> saveCards());
        s.addView(saveButton, matchWrap());
        s.addView(space(8));
        TextView note = label("لن تُحفظ أي بطاقة قبل مراجعة المعاينة. يمكنك حذف أو تعديل أي بطاقة لاحقًا من شاشة الباقة.", 10, COL_MUTED);
        note.setGravity(Gravity.CENTER);
        s.addView(note, matchWrap());

        TextWatcher refresh = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { refreshPrompt(); }
        };
        topicField.addTextChangedListener(refresh);
        countField.addTextChangedListener(refresh);
        notesField.addTextChangedListener(refresh);
        AdapterView.OnItemSelectedListener spinRefresh = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { refreshPrompt(); }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        };
        dialectSpinner.setOnItemSelectedListener(spinRefresh);
        difficultySpinner.setOnItemSelectedListener(spinRefresh);
        audienceSpinner.setOnItemSelectedListener(spinRefresh);
        loadDefaults();
        refreshPrompt();
        parsePasted();
    }

    private void loadDefaults() {
        if (pack == null) return;
        if (pack.difficulty != null) {
            if ("easy".equals(pack.difficulty)) difficultySpinner.setSelection(0);
            else if ("hard".equals(pack.difficulty)) difficultySpinner.setSelection(2);
            else difficultySpinner.setSelection(1);
        }
    }

    private String[] packNames() {
        String[] out = new String[packs.size()];
        for (int i = 0; i < packs.size(); i++) out[i] = packs.get(i).emoji + "  " + packs.get(i).name;
        return out;
    }

    private Spinner spinner(String[] values) {
        Spinner sp = new Spinner(this);
        DarkAdapter ad = new DarkAdapter(this, values);
        sp.setAdapter(ad);
        sp.setBackgroundResource(R.drawable.bg_input);
        sp.setPadding(dp(8), dp(2), dp(8), dp(2));
        sp.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        sp.setPopupBackgroundResource(R.drawable.bg_dialog);
        return sp;
    }

    private int requestedCount() {
        try {
            int n = Integer.parseInt(countField.getText().toString().trim());
            return Math.max(5, Math.min(100, n));
        } catch (Exception e) { return 20; }
    }

    private void refreshPrompt() {
        if (promptPreview == null || pack == null) return;
        String topic = topicField == null ? pack.name : topicField.getText().toString().trim();
        if (topic.isEmpty()) topic = pack.name;
        String dialect = (String) dialectSpinner.getSelectedItem();
        String diff = (String) difficultySpinner.getSelectedItem();
        String audience = (String) audienceSpinner.getSelectedItem();
        String notes = notesField == null ? "" : notesField.getText().toString().trim();
        promptPreview.setText(Prompts.cardsPrompt(topic, requestedCount(), dialect, diff, audience, notes));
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
            int aa = raw.indexOf('[');
            int zz = raw.lastIndexOf(']');
            if (a >= 0 && z > a) {
                JSONObject root = new JSONObject(raw.substring(a, z + 1));
                arr = firstArray(root);
            }
            if (arr == null && aa >= 0 && zz > aa) {
                arr = new JSONArray(raw.substring(aa, zz + 1));
            }
        } catch (Exception ignored) {}

        Set<String> seen = new LinkedHashSet<>();
        if (pack != null) {
            for (Card existing : db.cards(pack.id)) seen.add(existing.mainWord);
        }

        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                Card k = readCard(arr.opt(i));
                if (k == null) { skipped++; continue; }
                if (!seen.add(k.mainWord)) { skipped++; continue; }
                k.packId = pack == null ? 0 : pack.id;
                parsed.add(k);
            }
        } else {
            for (String line : raw.split("\\r?\\n")) {
                if (line.trim().isEmpty()) continue;
                Card k = readLine(line);
                if (k == null) continue;
                if (!seen.add(k.mainWord)) { skipped++; continue; }
                k.packId = pack == null ? 0 : pack.id;
                parsed.add(k);
            }
        }
        renderPreview();
    }

    private JSONArray firstArray(JSONObject root) {
        String[] keys = {"cards", "بطاقات", "data", "items", "card"};
        for (String k : keys) {
            JSONArray a = root.optJSONArray(k);
            if (a != null) return a;
        }
        return null;
    }

    private Card readCard(Object o) {
        if (o == null) return null;
        if (o instanceof String) return readLine((String) o);
        if (!(o instanceof JSONObject)) return null;
        JSONObject jo = (JSONObject) o;
        String main = first(jo, "mainWord", "word", "main", "term", "الكلمة", "كلمة");
        if (main == null) return null;
        List<String> fw = new ArrayList<>();
        JSONArray fa = null;
        String[] fkeys = {"forbiddenWords", "forbidden", "words", "taboo", "المحظورة", "كلمات_محظورة"};
        for (String k : fkeys) {
            fa = jo.optJSONArray(k);
            if (fa != null) break;
        }
        if (fa != null) {
            for (int i = 0; i < fa.length(); i++) fw.add(fa.optString(i, ""));
        } else {
            String s = first(jo, fkeys);
            if (s != null) fw.addAll(splitWords(s));
        }
        return makeCard(main, fw);
    }

    private Card readLine(String line) {
        String t = clean(line);
        if (t.isEmpty()) return null;
        if (t.contains("|")) {
            String[] parts = t.split("\\|");
            if (parts.length >= 6) {
                List<String> fw = new ArrayList<>();
                for (int i = 1; i < parts.length; i++) fw.add(parts[i]);
                return makeCard(parts[0], fw);
            }
        }
        String[] sep = {":", "：", " - ", " – ", "—"};
        for (String s : sep) {
            int i = t.indexOf(s);
            if (i > 0) {
                String main = t.substring(0, i);
                String rest = t.substring(i + s.length());
                return makeCard(main, splitWords(rest));
            }
        }
        return null;
    }

    private Card makeCard(String mainRaw, List<String> forbiddenRaw) {
        String main = clean(mainRaw);
        if (main.isEmpty() || main.length() > 60) return null;
        Set<String> uniq = new LinkedHashSet<>();
        for (String w : forbiddenRaw) {
            String c = clean(w);
            if (c.isEmpty() || c.equals(main)) continue;
            uniq.add(c);
        }
        if (uniq.size() < 5) return null;
        List<String> five = new ArrayList<>(uniq).subList(0, 5);
        return new Card(pack == null ? 0 : pack.id, main, five.toArray(new String[0]));
    }

    private List<String> splitWords(String s) {
        List<String> out = new ArrayList<>();
        if (s == null) return out;
        for (String p : s.split("[,،;؛|/\\n]")) out.add(p);
        return out;
    }

    private String first(JSONObject o, String... keys) {
        for (String k : keys) {
            String v = o.optString(k, "").trim();
            if (!v.isEmpty() && !"null".equals(v)) return v;
        }
        return null;
    }

    private String clean(String s) {
        if (s == null) return "";
        String t = s.trim();
        t = t.replaceAll("^[\\s\\-\\*•#\\d\\.\\)\\]\\[\\\"'«»]+", "");
        t = t.replaceAll("^\\d+\\s*[-.)]\\s*", "");
        t = t.replaceAll("[\\s\\-\\*•\\\"'«»]+$", "");
        t = t.replaceAll("^[\\u0600-\\u06FF\\s]*(الكلمة الرئيسية|الكلمة|كلمة|mainWord|main word)[\\s:：]+", "");
        return t.trim();
    }

    private void renderPreview() {
        if (previewBox == null) return;
        previewBox.removeAllViews();
        if (parsed.isEmpty()) {
            parseInfo.setText(pasteField == null || pasteField.getText().toString().trim().isEmpty()
                    ? "لم يتم لصق أي بطاقات بعد."
                    : "لم أجد بطاقات صالحة. تأكد أن كل بطاقة تحتوي كلمة رئيسية و5 كلمات محظورة.");
            parseInfo.setTextColor(COL_MUTED);
            if (saveButton != null) { saveButton.setEnabled(false); saveButton.setAlpha(0.5f); }
            return;
        }
        parseInfo.setText("✔ " + parsed.size() + " بطاقة صالحة" + (skipped > 0 ? " • تم تجاهل " + skipped : "") + " — راجعها ثم احفظ.");
        parseInfo.setTextColor(COL_SUCCESS);
        if (saveButton != null) { saveButton.setEnabled(true); saveButton.setAlpha(1f); }

        LinearLayout box = cardAlt();
        int n = Math.min(10, parsed.size());
        for (int i = 0; i < n; i++) {
            Card k = parsed.get(i);
            LinearLayout r = row();
            r.setPadding(0, dp(4), 0, dp(4));
            TextView num = tv(String.valueOf(i + 1), 10, COL_ACCENT, true);
            num.setLayoutParams(new LinearLayout.LayoutParams(dp(22), ViewGroup.LayoutParams.WRAP_CONTENT));
            r.addView(num);
            LinearLayout col = column();
            col.addView(tv(k.mainWord, 13, COL_TEXT, true));
            StringBuilder sb = new StringBuilder();
            for (String w : k.forbidden) {
                if (sb.length() > 0) sb.append(" • ");
                sb.append(w);
            }
            col.addView(tv(sb.toString(), 10, COL_MUTED, false));
            r.addView(col, weight());
            box.addView(r);
        }
        if (parsed.size() > n) {
            box.addView(space(4));
            box.addView(label("… و" + (parsed.size() - n) + " بطاقة أخرى", 10, COL_MUTED));
        }
        previewBox.addView(box);
        if (skipped > 0) {
            TextView warn = label("تجاهلنا " + skipped + " عنصرًا لأنها مكررة أو لا تحتوي 5 كلمات محظورة.", 10, COL_WARNING);
            previewBox.addView(space(4));
            previewBox.addView(warn);
        }
    }

    private void saveCards() {
        if (pack == null) { toast("اختر باقة أولًا"); return; }
        if (parsed.isEmpty()) { toast("لا توجد بطاقات للحفظ"); return; }
        int added = 0;
        for (Card k : parsed) {
            long id = db.addCard(pack.id, k.mainWord, k.forbidden);
            if (id > 0) added++;
        }
        if (added == 0) { toast("لم تُضف بطاقات جديدة — كلها موجودة مسبقًا"); return; }
        toast("تمت إضافة " + added + " بطاقة إلى «" + pack.name + "»");
        finish();
    }

    private void newPackDialog() {
        ScrollView sc = new ScrollView(this);
        LinearLayout box = column();
        box.setPadding(dp(20), dp(10), dp(20), dp(4));

        EditText name = input("مثال: باقة الأصدقاء", false);
        box.addView(labeled("اسم الباقة", name));
        box.addView(space(10));
        EditText emoji = input("إيموجي واحد… مثال: 🎉", false);
        emoji.setText("✨");
        box.addView(labeled("الإيموجي", emoji));
        box.addView(space(10));
        EditText desc = input("وصف قصير (اختياري)", false);
        box.addView(labeled("الوصف", desc));
        box.addView(space(10));
        box.addView(label("ستنشأ الباقة وتنتقل مباشرة لإضافة بطاقات الذكاء الاصطناعي.", 11, COL_MUTED));
        sc.addView(box);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle("باقة جديدة")
                .setView(sc)
                .setPositiveButton("إنشاء", null)
                .setNegativeButton("إلغاء", null);
        AlertDialog d = b.create();
        d.setOnShowListener(di -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String n = name.getText().toString().trim();
            if (n.isEmpty()) { toast("اكتب اسم الباقة"); return; }
            if (n.length() > 40) { toast("الاسم طويل جدًا"); return; }
            Pack p = new Pack();
            p.slug = "custom_" + System.currentTimeMillis();
            p.name = n;
            String em = emoji.getText().toString().trim();
            p.emoji = em.isEmpty() ? "✨" : em;
            p.description = desc.getText().toString().trim();
            p.difficulty = "easy";
            int[][] palettes = {
                    {0xFF7C5CFF, 0xFF1A1040}, {0xFF22D3EE, 0xFF07202A},
                    {0xFFFF8A4C, 0xFF2E1206}, {0xFFE53E8A, 0xFF2E0A20},
                    {0xFF34D399, 0xFF082018}, {0xFFF6C453, 0xFF2A1E08}
            };
            int[] pal = palettes[(int) (Math.random() * palettes.length)];
            p.color1 = pal[0];
            p.color2 = pal[1];
            p.builtin = false;
            long id = db.addPack(p);
            if (id <= 0) { toast("تعذر إنشاء الباقة"); return; }
            d.dismiss();
            toast("تم إنشاء «" + n + "»");
            Intent i = new Intent(this, AiCardsActivity.class);
            i.putExtra("packId", (int) id);
            startActivity(i);
            finish();
        }));
        d.show();
    }

    private void showPackDialog() {
        new AlertDialog.Builder(this).setTitle("تنبيه").setMessage("أنشئ باقة أولًا من إدارة الباقات.")
                .setPositiveButton("حسنًا", null).show();
    }

    private static class DarkAdapter extends ArrayAdapter<String> {
        DarkAdapter(Context c, String[] values) {
            super(c, android.R.layout.simple_spinner_item, values);
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        }
        @Override public View getView(int position, View convertView, ViewGroup parent) {
            TextView t = (TextView) super.getView(position, convertView, parent);
            t.setTextColor(0xFFF5F7FF);
            t.setTextSize(13);
            t.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            t.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            return t;
        }
        @Override public View getDropDownView(int position, View convertView, ViewGroup parent) {
            TextView t = (TextView) super.getDropDownView(position, convertView, parent);
            t.setTextColor(0xFFF5F7FF);
            t.setTextSize(13);
            t.setBackgroundColor(0xFF171E36);
            t.setPadding(24, 22, 24, 22);
            t.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            return t;
        }
    }

    @Override public void onBackPressed() { super.onBackPressed(); }
}
