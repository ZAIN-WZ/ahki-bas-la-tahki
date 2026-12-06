package com.ahki.bas.la.tahki;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.ahki.bas.la.tahki.data.Card;
import com.ahki.bas.la.tahki.data.Pack;
import com.ahki.bas.la.tahki.ui.BaseActivity;
import com.ahki.bas.la.tahki.util.Ui;

import java.util.List;
import java.util.Random;

public class PacksActivity extends BaseActivity {
    private final Random rnd = new Random();
    private LinearLayout listBox;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        build();
    }

    @Override protected void onResume() {
        super.onResume();
        if (listBox != null) renderList();
    }

    private void build() {
        LinearLayout s = screen(true);
        addTopBar(s, "إدارة الباقات");

        LinearLayout intro = row();
        TextView count = label("", 12, COL_MUTED);
        count.setId(View.generateViewId());
        count.setTag("count");
        intro.addView(count, weight());
        TextView add = primaryButton("+ باقة جديدة");
        add.setOnClickListener(v -> { Ui.haptic(v); newPackDialog(); });
        intro.addView(add);
        s.addView(intro);
        s.addView(space(6));
        TextView hint = label("كل الباقات المجانية مفتوحة. أنشئ باقاتك الخاصة وأضف بطاقاتها يدويًا أو بالذكاء الاصطناعي.", 11, COL_MUTED);
        s.addView(hint);
        s.addView(space(12));

        listBox = column();
        s.addView(listBox);
        renderList();
    }

    private void renderList() {
        listBox.removeAllViews();
        List<Pack> packs = db.packs();
        TextView count = null;
        View parent = (View) listBox.getParent();
        // count label lives in the intro row; find it by tag
        if (parent instanceof ViewGroup) count = findTagged((ViewGroup) parent, "count");
        if (count != null) count.setText(packs.size() + " باقة • " + db.cardCount(0) + " بطاقة");

        if (packs.isEmpty()) {
            LinearLayout empty = card();
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(30), dp(16), dp(30));
            empty.addView(tv("📦", 34, COL_MUTED, false));
            empty.addView(space(6));
            empty.addView(tv("لا توجد باقات بعد", 14, COL_MUTED, true));
            listBox.addView(empty);
            return;
        }
        for (Pack p : packs) {
            LinearLayout c = cardAlt();
            c.setPadding(dp(12), dp(12), dp(12), dp(12));
            LinearLayout r = row();
            LinearLayout icon = gradientCard(p.color1, p.color2, 14);
            icon.setGravity(Gravity.CENTER);
            icon.setLayoutParams(new LinearLayout.LayoutParams(dp(52), dp(52)));
            icon.addView(tv(p.emoji, 24, 0xFFFFFFFF, false));
            r.addView(icon);
            r.addView(hspace(12));
            LinearLayout mid = column();
            mid.addView(tv(p.name, 15, COL_TEXT, true));
            mid.addView(tv(p.cardCount + " بطاقة • " + p.difficultyLabel() + (p.builtin ? " • أساسية" : " • مخصصة"), 10, COL_MUTED, false));
            r.addView(mid, weight());
            TextView arrow = tv("‹", 24, COL_MUTED, false);
            r.addView(arrow);
            c.addView(r);
            c.setClickable(true);
            c.setFocusable(true);
            c.setOnClickListener(v -> { Ui.haptic(v); open(p.id); });
            c.addView(space(10));

            LinearLayout quick = row();
            quick.addView(quickAction("✏️", "تعديل", () -> editPackDialog(p)), weight());
            quick.addView(hspace(5));
            quick.addView(quickAction("＋", "بطاقة", () -> cardDialog(p, null)), weight());
            quick.addView(hspace(5));
            quick.addView(quickAction("✨", "AI", () -> openAi(p)), weight());
            quick.addView(hspace(5));
            quick.addView(quickAction("🗑️", "حذف", () -> confirmDeletePack(p)), weight());
            c.addView(quick);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            listBox.addView(c, lp);
        }
    }

    private View quickAction(String emoji, String label, Runnable action) {
        LinearLayout b = column();
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(4), dp(8), dp(4), dp(8));
        b.setBackgroundResource(R.drawable.bg_button_ghost);
        b.setClickable(true);
        b.setFocusable(true);
        b.setOnClickListener(v -> { Ui.haptic(v); action.run(); });
        TextView e = tv(emoji, 14, COL_TEXT, false);
        e.setGravity(Gravity.CENTER);
        b.addView(e);
        TextView t = tv(label, 10, COL_MUTED, false);
        t.setGravity(Gravity.CENTER);
        b.addView(t);
        return b;
    }

    private void openAi(Pack p) {
        Intent i = new Intent(this, AiCardsActivity.class);
        i.putExtra("packId", p.id);
        startActivity(i);
    }

    private void editPackDialog(Pack p) {
        ScrollView sc = new ScrollView(this);
        LinearLayout box = column();
        box.setPadding(dp(20), dp(10), dp(20), dp(4));
        EditText name = input("اسم الباقة", false);
        name.setText(p.name);
        box.addView(labeled("اسم الباقة", name));
        box.addView(space(10));
        EditText emoji = input("الإيموجي", false);
        emoji.setText(p.emoji);
        box.addView(labeled("الإيموجي", emoji));
        box.addView(space(10));
        EditText desc = input("وصف قصير", false);
        desc.setText(p.description == null ? "" : p.description);
        box.addView(labeled("الوصف", desc));
        sc.addView(box);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle("تعديل «" + p.name + "»")
                .setView(sc)
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null);
        AlertDialog d = b.create();
        d.setOnShowListener(di -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String n = name.getText().toString().trim();
            if (n.isEmpty()) { toast("اكتب اسم الباقة"); return; }
            p.name = n;
            String em = emoji.getText().toString().trim();
            p.emoji = em.isEmpty() ? "✨" : em;
            p.description = desc.getText().toString().trim();
            db.updatePack(p);
            d.dismiss();
            renderList();
            toast("تم حفظ الباقة");
        }));
        d.show();
    }

    private void cardDialog(Pack p, Card existing) {
        ScrollView sc = new ScrollView(this);
        LinearLayout box = column();
        box.setPadding(dp(20), dp(10), dp(20), dp(4));
        box.addView(label("الباقة: " + p.name, 11, COL_MUTED));
        box.addView(space(8));
        EditText main = input("الكلمة الرئيسية… مثال: شاورما", false);
        if (existing != null) main.setText(existing.mainWord);
        box.addView(labeled("الكلمة الرئيسية", main));
        box.addView(space(10));
        box.addView(label("الكلمات الخمس المحظورة", 12, COL_MUTED));
        box.addView(space(4));
        EditText[] fs = new EditText[5];
        for (int i = 0; i < 5; i++) {
            fs[i] = input("الكلمة المحظورة " + (i + 1), false);
            if (existing != null && i < existing.forbidden.length) fs[i].setText(existing.forbidden[i]);
            box.addView(fs[i], matchWrap());
            box.addView(space(6));
        }
        box.addView(space(4));
        box.addView(label("نصيحة: الكلمات المحظورة قريبة من الكلمة لكن لا تساويها.", 10, COL_MUTED));
        sc.addView(box);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(existing == null ? "إضافة بطاقة" : "تعديل البطاقة")
                .setView(sc)
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null);
        AlertDialog d = b.create();
        d.setOnShowListener(di -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String m = main.getText().toString().trim();
            if (m.isEmpty()) { toast("اكتب الكلمة الرئيسية"); return; }
            String[] words = new String[5];
            for (int i = 0; i < 5; i++) {
                String w = fs[i].getText().toString().trim();
                if (w.isEmpty()) { toast("أكمل الكلمات المحظورة الخمس"); return; }
                if (w.equals(m)) { toast("الكلمة المحظورة لا تساوي الكلمة الرئيسية"); return; }
                words[i] = w;
            }
            if (existing == null) {
                long id = db.addCard(p.id, m, words);
                if (id <= 0) { toast("هذه البطاقة موجودة مسبقًا في الباقة"); return; }
            } else {
                existing.mainWord = m;
                existing.forbidden = words;
                db.updateCard(existing);
            }
            d.dismiss();
            renderList();
            toast("تم حفظ البطاقة");
        }));
        d.show();
    }

    private void confirmDeletePack(Pack p) {
        String extra = p.builtin ? "\n\nهذه باقة أساسية. يمكنك استعادتها لاحقًا من الإعدادات ← استعادة الباقات الأساسية." : "";
        new AlertDialog.Builder(this)
                .setTitle("حذف الباقة")
                .setMessage("سيتم حذف «" + p.name + "» وكل بطاقاتها (" + p.cardCount + " بطاقة) نهائيًا." + extra)
                .setPositiveButton("حذف", (d, w) -> {
                    db.deletePack(p.id);
                    renderList();
                    toast("تم حذف الباقة");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private TextView findTagged(ViewGroup g, String tag) {
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (tag.equals(c.getTag())) return (TextView) c;
            if (c instanceof ViewGroup) {
                TextView t = findTagged((ViewGroup) c, tag);
                if (t != null) return t;
            }
        }
        return null;
    }

    private void open(int packId) {
        Intent i = new Intent(this, PackEditActivity.class);
        i.putExtra("packId", packId);
        startActivity(i);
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
        EditText desc = input("وصف قصير للباقة (اختياري)", false);
        box.addView(labeled("الوصف", desc));
        box.addView(space(10));
        TextView hint = label("ستُضاف الباقة فارغة، ثم تضيف بطاقاتها يدويًا أو عبر برومبت الذكاء الاصطناعي.", 11, COL_MUTED);
        box.addView(hint);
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
            int[] palette = palette();
            p.color1 = palette[0];
            p.color2 = palette[1];
            p.builtin = false;
            long id = db.addPack(p);
            d.dismiss();
            if (id > 0) {
                toast("تم إنشاء الباقة");
                open((int) id);
            } else {
                toast("تعذر إنشاء الباقة");
            }
        }));
        d.show();
    }

    private int[] palette() {
        int[][] palettes = {
                {0xFF7C5CFF, 0xFF1A1040}, {0xFF22D3EE, 0xFF07202A},
                {0xFFFF8A4C, 0xFF2E1206}, {0xFFE53E8A, 0xFF2E0A20},
                {0xFF34D399, 0xFF082018}, {0xFFF6C453, 0xFF2A1E08}
        };
        return palettes[rnd.nextInt(palettes.length)];
    }
}
