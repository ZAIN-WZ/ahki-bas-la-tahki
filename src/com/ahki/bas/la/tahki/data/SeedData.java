package com.ahki.bas.la.tahki.data;

import android.content.Context;
import android.content.res.AssetManager;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;
import android.graphics.Color;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Seeds the 18 built-in packs and the verdict library on first launch. */
public class SeedData {
    private static final Map<String, int[]> COLORS = new HashMap<>();
    static {
        COLORS.put("sudanese",   new int[]{0xFF1F6F5C, 0xFF071F1B});
        COLORS.put("general",    new int[]{0xFF4C3FA8, 0xFF120D2E});
        COLORS.put("kids",       new int[]{0xFFFF8A4C, 0xFF6B2350});
        COLORS.put("egyptian",   new int[]{0xFFC49A3A, 0xFF2E2008});
        COLORS.put("iraqi",      new int[]{0xFF2E8B7A, 0xFF08201E});
        COLORS.put("yemeni",     new int[]{0xFFB44A3A, 0xFF2E0F0F});
        COLORS.put("gulf",       new int[]{0xFFC9A227, 0xFF211705});
        COLORS.put("levantine",  new int[]{0xFF6B8E23, 0xFF17210A});
        COLORS.put("maghreb",    new int[]{0xFFC05621, 0xFF2E1307});
        COLORS.put("funny",      new int[]{0xFFE53E8A, 0xFF2E0A20});
        COLORS.put("sports",     new int[]{0xFF2B6CB0, 0xFF09182E});
        COLORS.put("food",       new int[]{0xFFDD6B20, 0xFF2E1206});
        COLORS.put("movies",     new int[]{0xFF805AD5, 0xFF1A0C2E});
        COLORS.put("party",      new int[]{0xFFED3B5B, 0xFF2E0A14});
        COLORS.put("tech",       new int[]{0xFF00A3C4, 0xFF071E28});
        COLORS.put("expert",     new int[]{0xFF5A67D8, 0xFF0F1230});
        COLORS.put("history",    new int[]{0xFFA16207, 0xFF211705});
        COLORS.put("eid",        new int[]{0xFF2F855A, 0xFF082018});
    }

    public static synchronized void seedIfNeeded(Context ctx) {
        Db db = Db.get(ctx);
        seedCards(ctx, db, false);
        seedVerdicts(ctx, db);
    }

    /** Re-adds any missing built-in packs and their cards (used by "استعادة الباقات الأساسية"). */
    public static synchronized void restoreBuiltins(Context ctx) {
        seedCards(ctx, Db.get(ctx), true);
    }

    private static final String SEED_KEY = "seed_cards_v3";
    private static final String[] REMOVED_PACKS = {
            "sudanese", "egyptian", "iraqi", "yemeni", "gulf", "maghreb", "places", "proverbs"};

    private static boolean has(String[] arr, String v) {
        for (String s : arr) if (s.equals(v)) return true;
        return false;
    }

    private static void seedCards(Context ctx, Db db, boolean force) {
        if (!force && "1".equals(db.getSetting(SEED_KEY, "0"))) return;
        try {
            JSONObject root = new JSONObject(readAsset(ctx, "cards.json"));
            JSONArray packs = root.optJSONArray("packs");
            if (packs == null) return;
            boolean migrating = !force && db.packCount() > 0;
            SQLiteDatabase d = db.getWritableDatabase();
            d.beginTransaction();
            try {
                // ترقية نسخة سابقة: حذف باقات البلدان الأخرى والباقات الملغاة.
                if (migrating) {
                    for (String slug : REMOVED_PACKS) {
                        Pack old = db.packBySlug(slug);
                        if (old != null) db.deletePack(old.id);
                    }
                }
                SQLiteStatement st = d.compileStatement(
                        "INSERT OR IGNORE INTO cards(pack_id,main_word,forbidden) VALUES(?,?,?)");
                for (int i = 0; i < packs.length(); i++) {
                    JSONObject p = packs.getJSONObject(i);
                    String slug = p.optString("id", "pack" + i);
                    Pack existing = db.packBySlug(slug);
                    long packId;
                    if (existing != null) {
                        existing.name = p.optString("name", existing.name);
                        existing.description = p.optString("description", "");
                        existing.emoji = p.optString("emoji", existing.emoji);
                        existing.difficulty = p.optString("difficulty", existing.difficulty);
                        int[] colors = COLORS.get(slug);
                        if (colors != null) {
                            existing.color1 = colors[0];
                            existing.color2 = colors[1];
                        }
                        existing.builtin = true;
                        db.updatePack(existing);
                        packId = existing.id;
                    } else {
                        Pack pack = new Pack();
                        pack.slug = slug;
                        pack.name = p.optString("name", "باقة");
                        pack.description = p.optString("description", "");
                        pack.emoji = p.optString("emoji", "✨");
                        pack.difficulty = p.optString("difficulty", "normal");
                        int[] colors = COLORS.get(slug);
                        pack.color1 = colors == null ? 0xFF7C5CFF : colors[0];
                        pack.color2 = colors == null ? 0xFF0A0E1A : colors[1];
                        pack.builtin = true;
                        packId = db.addPack(pack);
                        if (packId <= 0) {
                            Pack again = db.packBySlug(slug);
                            if (again == null) continue;
                            packId = again.id;
                        }
                    }
                    boolean replace = migrating;
                    if (replace) {
                        d.delete("cards", "pack_id=?", new String[]{String.valueOf(packId)});
                    }
                    if (existing == null || replace || db.cardCount((int) packId) == 0) {
                        JSONArray cards = p.optJSONArray("cards");
                        if (cards == null) continue;
                        for (int j = 0; j < cards.length(); j++) {
                            JSONObject c = cards.getJSONObject(j);
                            String main = c.optString("mainWord", "").trim();
                            if (main.isEmpty()) continue;
                            JSONArray fw = c.optJSONArray("forbiddenWords");
                            if (fw == null) continue;
                            Set<String> uniq = new LinkedHashSet<>();
                            for (int k = 0; k < fw.length(); k++) {
                                String w = fw.optString(k, "").trim();
                                if (w.isEmpty() || w.equals(main)) continue;
                                uniq.add(w);
                            }
                            if (uniq.size() < 5) continue;
                            List<String> five = new ArrayList<>(uniq).subList(0, 5);
                            st.bindLong(1, packId);
                            st.bindString(2, main);
                            st.bindString(3, Card.join(five.toArray(new String[0])));
                            st.executeInsert();
                        }
                    }
                }
                d.setTransactionSuccessful();
                db.setSetting(SEED_KEY, "1");
                db.setSetting("seed_cards_v1", "1");
            } finally {
                d.endTransaction();
            }
        } catch (Exception ignored) {
        }
    }

    private static void seedVerdicts(Context ctx, Db db) {
        if ("1".equals(db.getSetting("seed_verdicts_v1", "0"))) return;
        if (db.verdictCount() > 0) { db.setSetting("seed_verdicts_v1", "1"); return; }
        try {
            JSONArray arr = new JSONArray(readAsset(ctx, "verdicts.json"));
            SQLiteDatabase d = db.getWritableDatabase();
            d.beginTransaction();
            try {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    Verdict v = new Verdict(
                            o.optString("text", ""),
                            o.optString("mood", "مضحكة"),
                            o.optString("target", "any"),
                            true);
                    if (!v.text.trim().isEmpty()) db.addVerdict(v);
                }
                d.setTransactionSuccessful();
                db.setSetting("seed_verdicts_v1", "1");
            } finally {
                d.endTransaction();
            }
        } catch (Exception ignored) {
        }
    }

    private static String readAsset(Context ctx, String name) throws Exception {
        AssetManager am = ctx.getAssets();
        InputStream in = am.open(name);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        return out.toString("UTF-8");
    }

    public static int color(String hex, int fallback) {
        try { return Color.parseColor(hex); } catch (Exception e) { return fallback; }
    }
}
