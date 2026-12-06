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

public class PackEditActivity extends BaseActivity {
    private int packId;
    private Pack pack;
    private LinearLayout cardsBox;
    private TextView countLabel;
    private TextView heroName, heroMeta, heroDesc, heroEmoji;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        packId = integer(getIntent(), "packId", 0);
        pack = db.pack(packId);
        if (pack == null) { toast("الباقة غير موجودة"); finish(); return; }
        build();
    }

    @Override protected void onResume() {
        super.onResume();
        if (pack != null) renderCards();
    }

    private void build() {
        LinearLayout s = screen(true);
        addTopBar(s, "تعديل الباقة");

        LinearLayout hero = gradientCard(pack.color1, pack.color2, 26);
        hero.setPadding(dp(18), dp(16), dp(18), dp(16));
        LinearLayout r = row();
        LinearLayout icon = gradientCard(0x33FFFFFF, 0x22FFFFFF, 18);
        icon.setGravity(Gravity.CENTER);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(62), dp(62)));
        heroEmoji = tv(pack.emoji, 30, 0xFFFFFFFF, false);
        icon.addView(heroEmoji);
        r.addView(icon);
        r.addView(hspace(12));
        LinearLayout mid = column();
        heroName = tv(pack.name, 19, 0xFFFFFFFF, true);
        heroMeta = tv("", 11, 0xFFE0DBFF, false);
        mid.addView(heroName);
        mid.addView(heroMeta);
        r.addView(mid, weight());
        hero.addView(r);
        if (pack.description != null && !pack.description.isEmpty()) {
            heroDesc = label(pack.description, 11, 0xFFE0DBFF);
            hero.addView(space(6));
            hero.addView(heroDesc);
        }
        s.addView(hero);
        s.addView(space(12));

        LinearLayout actions = row();
        TextView edit = chip("✏️ تعديل", false);
        edit.setGravity(Gravity.CENTER);
        edit.setOnClickListener(v -> { Ui.haptic(v); editPackDialog(); });
        actions.addView(edit, weight());
        actions.addView(hspace(6));
        TextView add = chip("＋ بطاقة", false);
        add.setGravity(Gravity.CENTER);
        add.setOnClickListener(v -> { Ui.haptic(v); cardDialog(null); });
        actions.addView(add, weight());
        actions.addView(hspace(6));
        TextView ai = chip("✨ بطاقات AI", true);
        ai.setGravity(Gravity.CENTER);
        ai.setOnClickListener(v -> {
            Ui.haptic(v);
            Intent i = new Intent(this, AiCardsActivity.class);
            i.putExtra("packId", pack.id);
            startActivity(i);
        });
        actions.addView(ai, weight());
        s.addView(actions, matchWrap());
        s.addView(space(16));

        LinearLayout sec = row();
        sec.addView(sectionHeader("البطاقات", "اضغط لتعديل البطاقة"), weight());
        countLabel = tv("", 12, COL_ACCENT, true);
        sec.addView(countLabel);
        s.addView(sec);
        s.addView(space(8));

        cardsBox = column();
        s.addView(cardsBox);
        s.addView(space(16));

        TextView del = ghostButton(pack.builtin ? "🗑️ حذف هذه الباقة (أساسية)" : "🗑️ حذف هذه الباقة نهائيًا");
        del.setTextColor(COL_DANGER);
        del.setOnClickListener(v -> confirmDeletePack());
        s.addView(del, matchWrap());
        renderCards();
    }

    private void renderCards() {
        if (cardsBox == null) return;
        List<Card> cards = db.cards(pack.id);
        pack.cardCount = cards.size();
        heroMeta.setText(cards.size() + " بطاقة • " + pack.difficultyLabel() + (pack.builtin ? " • باقة أساسية" : " • باقة مخصصة"));
        countLabel.setText(cards.size() + " بطاقة");

        cardsBox.removeAllViews();
        if (cards.isEmpty()) {
            LinearLayout empty = card();
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(26), dp(16), dp(26));
            empty.addView(tv("🃏", 32, COL_MUTED, false));
            empty.addView(space(6));
            empty.addView(tv("لا توجد بطاقات بعد", 14, COL_MUTED, true));
            empty.addView(space(4));
            TextView hint = label("أضف بطاقة يدويًا، أو استخدم برومبت الذكاء الاصطناعي لإضافة مجموعة دفعة واحدة.", 11, COL_MUTED);
            hint.setGravity(Gravity.CENTER);
            empty.addView(hint);
            cardsBox.addView(empty);
            return;
        }
        for (Card k : cards) {
            LinearLayout c = cardAlt();
            c.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout top = row();
            TextView main = tv(k.mainWord, 15, COL_TEXT, true);
            top.addView(main, weight());
            TextView edit = tv("✏️", 13, COL_MUTED, false);
            edit.setPadding(dp(8), 0, dp(6), 0);
            edit.setClickable(true);
            edit.setOnClickListener(v -> { Ui.haptic(v); cardDialog(k); });
            top.addView(edit);
            TextView del = tv("🗑️", 14, COL_DANGER, false);
            del.setPadding(dp(4), 0, dp(2), 0);
            del.setClickable(true);
            del.setOnClickListener(v -> confirmDeleteCard(k));
            top.addView(del);
            c.addView(top);
            StringBuilder sb = new StringBuilder();
            for (String w : k.forbidden) {
                if (sb.length() > 0) sb.append(" • ");
                sb.append(w);
            }
            c.addView(tv(sb.toString(), 11, 0xFFC9B8D8, false));
            c.setClickable(true);
            c.setOnClickListener(v -> { Ui.haptic(v); cardDialog(k); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(7);
            cardsBox.addView(c, lp);
        }
    }

    private void editPackDialog() {
        ScrollView sc = new ScrollView(this);
        LinearLayout box = column();
        box.setPadding(dp(20), dp(10), dp(20), dp(4));
        EditText name = input("اسم الباقة", false);
        name.setText(pack.name);
        box.addView(labeled("اسم الباقة", name));
        box.addView(space(10));
        EditText emoji = input("الإيموجي", false);
        emoji.setText(pack.emoji);
        box.addView(labeled("الإيموجي", emoji));
        box.addView(space(10));
        EditText desc = input("وصف قصير", false);
        desc.setText(pack.description == null ? "" : pack.description);
        box.addView(labeled("الوصف", desc));
        sc.addView(box);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle("تعديل الباقة")
                .setView(sc)
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null);
        AlertDialog d = b.create();
        d.setOnShowListener(di -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String n = name.getText().toString().trim();
            if (n.isEmpty()) { toast("اكتب اسم الباقة"); return; }
            pack.name = n;
            String em = emoji.getText().toString().trim();
            pack.emoji = em.isEmpty() ? "✨" : em;
            pack.description = desc.getText().toString().trim();
            db.updatePack(pack);
            heroName.setText(pack.name);
            heroEmoji.setText(pack.emoji);
            d.dismiss();
            toast("تم الحفظ");
        }));
        d.show();
    }

    private void cardDialog(Card existing) {
        ScrollView sc = new ScrollView(this);
        LinearLayout box = column();
        box.setPadding(dp(20), dp(10), dp(20), dp(4));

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
        box.addView(label("نصيحة: الكلمات المحظورة يجب أن تكون قريبة من الكلمة الرئيسية لكن لا تساويها.", 10, COL_MUTED));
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
                long id = db.addCard(pack.id, m, words);
                if (id <= 0) { toast("هذه البطاقة موجودة مسبقًا في الباقة"); return; }
            } else {
                existing.mainWord = m;
                existing.forbidden = words;
                db.updateCard(existing);
            }
            d.dismiss();
            renderCards();
            toast("تم الحفظ");
        }));
        d.show();
    }

    private void confirmDeleteCard(Card k) {
        new AlertDialog.Builder(this)
                .setTitle("حذف البطاقة")
                .setMessage(k.mainWord)
                .setPositiveButton("حذف", (d, w) -> { db.deleteCard(k.id); renderCards(); })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmDeletePack() {
        String extra = pack.builtin ? "\n\nهذه باقة أساسية. يمكنك استعادتها من الإعدادات ← استعادة الباقات الأساسية." : "";
        new AlertDialog.Builder(this)
                .setTitle("حذف الباقة")
                .setMessage("سيتم حذف «" + pack.name + "» وكل بطاقاتها نهائيًا." + extra)
                .setPositiveButton("حذف", (d, w) -> {
                    db.deletePack(pack.id);
                    finish();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
}
