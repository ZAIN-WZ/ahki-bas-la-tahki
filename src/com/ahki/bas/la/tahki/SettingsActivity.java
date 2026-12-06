package com.ahki.bas.la.tahki;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.ahki.bas.la.tahki.data.Backup;
import com.ahki.bas.la.tahki.ui.BaseActivity;
import com.ahki.bas.la.tahki.util.Prefs;
import com.ahki.bas.la.tahki.util.Ui;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class SettingsActivity extends BaseActivity {
    private static final int REQ_EXPORT = 501;
    private static final int REQ_IMPORT = 502;
    private int rounds, timer;
    private boolean penalty;
    private String verdictMode, verdictTarget;
    private TextView roundsValue, timerValue, penaltyChip;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        rounds = Prefs.rounds(this);
        timer = Prefs.timer(this);
        penalty = Prefs.penalty(this);
        verdictMode = Prefs.verdictMode(this);
        verdictTarget = "loser";
        Prefs.setVerdictTarget(this, "loser");
        build();
    }

    private void build() {
        LinearLayout s = screen(true);
        addTopBar(s, "الإعدادات");

        s.addView(sectionHeader("الصوت والاهتزاز", "تحكّم بالراحة"));
        s.addView(space(8));
        LinearLayout av = card();
        av.addView(toggleRow("🔊 أصوات الواجهة", "نقرات، إجابات صحيحة، مؤقت", Prefs.sound(this), v -> Prefs.setSound(this, v)));
        av.addView(divider());
        av.addView(toggleRow("📳 الاهتزاز", "اهتزاز خفيف عند اللمس", Prefs.haptics(this), v -> Prefs.setHaptics(this, v)));
        s.addView(av);
        s.addView(space(18));

        s.addView(sectionHeader("إعدادات اللعبة الافتراضية", "تُستخدم عند بدء لعبة جديدة"));
        s.addView(space(8));
        LinearLayout game = card();

        roundsValue = tv(String.valueOf(rounds), 16, COL_ACCENT, true);
        game.addView(stepper("عدد الجولات", "افتراضي: 5", roundsValue,
                () -> { rounds = Math.max(1, rounds - 1); roundsValue.setText(String.valueOf(rounds)); Prefs.setRounds(this, rounds); },
                () -> { rounds = Math.min(20, rounds + 1); roundsValue.setText(String.valueOf(rounds)); Prefs.setRounds(this, rounds); }));
        game.addView(divider());

        timerValue = tv(timer + " ث", 16, COL_ACCENT, true);
        game.addView(stepper("مدة الجولة", "افتراضي: 60 ثانية", timerValue,
                () -> { timer = Math.max(20, timer - 10); timerValue.setText(timer + " ث"); Prefs.setTimer(this, timer); },
                () -> { timer = Math.min(180, timer + 10); timerValue.setText(timer + " ث"); Prefs.setTimer(this, timer); }));
        game.addView(divider());

        LinearLayout pr = row();
        pr.addView(tv("خصم نقطة عند المخالفة فقط", 13, COL_TEXT, false), weight());
        penaltyChip = chip(penalty ? "مفعّل" : "متوقف", penalty);
        penaltyChip.setOnClickListener(v -> {
            Ui.haptic(v);
            penalty = !penalty;
            Prefs.setPenalty(this, penalty);
            penaltyChip.setText(penalty ? "مفعّل" : "متوقف");
            penaltyChip.setBackgroundResource(penalty ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
            penaltyChip.setTextColor(penalty ? 0xFFFFFFFF : COL_TEXT);
        });
        pr.addView(penaltyChip);
        game.addView(pr);
        game.addView(divider());

        game.addView(tv("الحكم بعد نهاية الجولات", 14, COL_TEXT, true));
        game.addView(space(6));
        LinearLayout vm = row();
        vm.addView(chipOption("🎡 عجلة", "wheel".equals(verdictMode), () -> { verdictMode = "wheel"; Prefs.setVerdictMode(this, verdictMode); build(); }), weight());
        vm.addView(hspace(6));
        vm.addView(chipOption("👆 يدوي", "manual".equals(verdictMode), () -> { verdictMode = "manual"; Prefs.setVerdictMode(this, verdictMode); build(); }), weight());
        vm.addView(hspace(6));
        vm.addView(chipOption("إيقاف", "off".equals(verdictMode), () -> { verdictMode = "off"; Prefs.setVerdictMode(this, verdictMode); build(); }), weight());
        game.addView(vm);
        game.addView(space(10));

        game.addView(tv("الفريق المستهدف بالحكم", 14, COL_TEXT, true));
        game.addView(space(4));
        game.addView(label("الحكم دائمًا على الفريق الخاسر.", 11, COL_MUTED));

        s.addView(game);
        s.addView(space(18));

        s.addView(sectionHeader("الإدارة", "روابط سريعة"));
        s.addView(space(8));
        LinearLayout links = row();
        links.addView(linkCell("📦", "الباقات", () -> go(PacksActivity.class)), weight());
        links.addView(hspace(8));
        links.addView(linkCell("⚖️", "الأحكام", () -> go(VerdictsActivity.class)), weight());
        links.addView(hspace(8));
        links.addView(linkCell("📖", "كيف تلعب", () -> go(HowToActivity.class)), weight());
        s.addView(links);
        s.addView(space(18));

        s.addView(sectionHeader("البيانات", "محلية بالكامل"));
        s.addView(space(8));
        LinearLayout data = card();
        data.addView(tv("الباقات: " + db.packCount() + " • البطاقات: " + db.cardCount(0) + " • الأحكام: " + db.verdictCount(), 12, COL_TEXT, false));
        data.addView(space(8));
        TextView restore = secondaryButton("♻️ استعادة الباقات الأساسية المحذوفة");
        restore.setOnClickListener(v -> confirmRestoreBuiltins());
        data.addView(restore, matchWrap());
        data.addView(space(6));
        TextView reset = secondaryButton("🗑️ حذف الباقات المخصصة");
        reset.setTextColor(COL_DANGER);
        reset.setOnClickListener(v -> confirmResetCustom());
        data.addView(reset, matchWrap());
        data.addView(space(6));
        data.addView(label("لا تُحذف الباقات الأساسية أبدًا. تُحذف فقط الباقات التي أنشأتها أنت.", 10, COL_MUTED));
        s.addView(data);
        s.addView(space(18));

        s.addView(sectionHeader("النسخ الاحتياطي", "تصدير واستيراد المحتوى"));
        s.addView(space(8));
        LinearLayout backup = card();
        TextView export = secondaryButton("⬆️ تصدير الباقات والبطاقات والأحكام");
        export.setOnClickListener(v -> exportBackup());
        backup.addView(export, matchWrap());
        backup.addView(space(6));
        TextView importBtn = secondaryButton("⬇️ استيراد من ملف");
        importBtn.setOnClickListener(v -> importBackup());
        backup.addView(importBtn, matchWrap());
        backup.addView(space(6));
        backup.addView(label("ملف JSON محلي. عند الاستيراد تختار: استبدال كامل أو دمج فقط.", 10, COL_MUTED));
        s.addView(backup);
        s.addView(space(18));

        LinearLayout about = gradientCard(0xFF241C4A, 0xFF101426, 24);
        about.setPadding(dp(18), dp(16), dp(18), dp(16));
        about.addView(tv("🤐  احكي بس لا تحكي", 17, 0xFFFFFFFF, true));
        about.addView(space(4));
        about.addView(label("الإصدار 1.0 • يعمل دون إنترنت • بلا إعلانات • كل الباقات مفتوحة", 11, 0xFFD8D3F7));
        about.addView(space(6));
        about.addView(label("لعبة كلمات عربية بأسلوب Taboo: كلمة رئيسية + 5 كلمات محظورة + فرق + مؤقت + أحكام. المحتوى والأحكام تُحفظ محليًا على جهازك فقط.", 11, 0xFFD8D3F7));
        s.addView(about);
        s.addView(space(16));

        TextView foot = label("صُنع بحب للتجمعات العربية 🤍", 11, COL_MUTED);
        foot.setGravity(Gravity.CENTER);
        s.addView(foot, matchWrap());
    }

    private View toggleRow(String title, String sub, boolean value, Toggle cb) {
        LinearLayout r = row();
        r.setPadding(0, dp(4), 0, dp(4));
        LinearLayout t = column();
        t.addView(tv(title, 14, COL_TEXT, true));
        t.addView(tv(sub, 10, COL_MUTED, false));
        r.addView(t, weight());
        TextView chip = chip(value ? "مفعّل" : "متوقف", value);
        chip.setOnClickListener(v -> {
            Ui.haptic(v);
            boolean nv = !"مفعّل".equals(chip.getText().toString());
            cb.on(nv);
            chip.setText(nv ? "مفعّل" : "متوقف");
            chip.setBackgroundResource(nv ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
            chip.setTextColor(nv ? 0xFFFFFFFF : COL_TEXT);
        });
        r.addView(chip);
        return r;
    }

    private TextView chipOption(String label, boolean selected, Runnable action) {
        TextView c = chip(label, selected);
        c.setGravity(Gravity.CENTER);
        c.setOnClickListener(v -> { Ui.haptic(v); action.run(); });
        return c;
    }

    private View linkCell(String emoji, String title, Runnable action) {
        LinearLayout c = cardAlt();
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(8), dp(12), dp(8), dp(12));
        c.setClickable(true);
        c.setOnClickListener(v -> { Ui.haptic(v); action.run(); });
        TextView e = tv(emoji, 20, COL_TEXT, false);
        e.setGravity(Gravity.CENTER);
        TextView t = tv(title, 12, COL_TEXT, true);
        t.setGravity(Gravity.CENTER);
        c.addView(e);
        c.addView(t);
        return c;
    }

    private TextView roundBtn(String text) {
        TextView b = tv(text, 18, COL_TEXT, true);
        b.setGravity(Gravity.CENTER);
        b.setBackgroundResource(R.drawable.bg_button_ghost);
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(36), dp(36)));
        b.setClickable(true);
        return b;
    }

    private View stepper(String title, String sub, TextView value, Runnable minus, Runnable plus) {
        LinearLayout r = row();
        r.setPadding(0, dp(5), 0, dp(5));
        LinearLayout t = column();
        t.addView(tv(title, 14, COL_TEXT, true));
        t.addView(tv(sub, 10, COL_MUTED, false));
        r.addView(t, weight());
        TextView m = roundBtn("−");
        m.setOnClickListener(v -> { Ui.haptic(v); minus.run(); });
        TextView p = roundBtn("+");
        p.setOnClickListener(v -> { Ui.haptic(v); plus.run(); });
        r.addView(m);
        r.addView(hspace(8));
        value.setGravity(Gravity.CENTER);
        value.setLayoutParams(new LinearLayout.LayoutParams(dp(58), ViewGroup.LayoutParams.WRAP_CONTENT));
        r.addView(value);
        r.addView(hspace(8));
        r.addView(p);
        return r;
    }

    private void exportBackup() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/json");
        String date = new java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US).format(new java.util.Date());
        i.putExtra(Intent.EXTRA_TITLE, "ahki-backup-" + date + ".json");
        startActivityForResult(i, REQ_EXPORT);
    }

    private void importBackup() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/json");
        startActivityForResult(i, REQ_IMPORT);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();

        if (requestCode == REQ_EXPORT) {
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os == null) throw new java.io.IOException("no stream");
                os.write(Backup.export(db).toString(2).getBytes(StandardCharsets.UTF_8));
                toast("تم تصدير الملف بنجاح");
            } catch (Exception e) {
                toast("تعذر التصدير");
            }
        } else if (requestCode == REQ_IMPORT) {
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) throw new java.io.IOException("no stream");
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
                String raw = new String(bos.toByteArray(), StandardCharsets.UTF_8);
                JSONObject root = new JSONObject(raw);
                if (!"ahki".equals(root.optString("app"))) {
                    toast("ملف غير صالح — ليس نسخة احتياطية للتطبيق");
                    return;
                }
                new AlertDialog.Builder(this)
                        .setTitle("طريقة الاستيراد")
                        .setMessage("هل تريد حذف المحتوى الحالي واستبداله بمحتوى الملف، أم إضافة محتوى الملف إلى الموجود؟")
                        .setPositiveButton("استبدال كامل", (d, w) -> doImport(root, true))
                        .setNegativeButton("دمج فقط", (d, w) -> doImport(root, false))
                        .setNeutralButton("إلغاء", null)
                        .show();
            } catch (Exception e) {
                toast("تعذر قراءة الملف");
            }
        }
    }

    private void doImport(JSONObject root, boolean replace) {
        try {
            Backup.Result r = Backup.importData(db, root, replace);
            String msg = (replace ? "تم الاستبدال الكامل" : "تم الدمج") + ": "
                    + r.packs + " باقة، " + r.cards + " بطاقة، " + r.verdicts + " حكم.";
            toast(msg);
            build();
        } catch (Exception e) {
            toast("تعذر الاستيراد — تأكد من صحة الملف");
        }
    }

    private void confirmRestoreBuiltins() {
        new AlertDialog.Builder(this)
                .setTitle("استعادة الباقات الأساسية")
                .setMessage("سيتم إرجاع أي باقة أساسية حذفتها مع بطاقاتها. الباقات الموجودة لن تتأثر.")
                .setPositiveButton("استعادة", (d, w) -> {
                    com.ahki.bas.la.tahki.data.SeedData.restoreBuiltins(this);
                    toast("تمت استعادة الباقات الأساسية");
                    build();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmResetCustom() {
        new AlertDialog.Builder(this)
                .setTitle("حذف الباقات المخصصة")
                .setMessage("سيتم حذف كل الباقات التي أنشأتها وكل بطاقاتها. الباقات الأساسية تبقى كما هي.")
                .setPositiveButton("حذف", (d, w) -> {
                    db.resetCustom();
                    toast("تم حذف الباقات المخصصة");
                    build();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    interface Toggle { void on(boolean value); }
}
