package com.ahki.bas.la.tahki.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class Db extends SQLiteOpenHelper {
    private static final String NAME = "ahki.db";
    private static final int VERSION = 1;
    private static Db instance;

    public static synchronized Db get(Context c) {
        if (instance == null) instance = new Db(c.getApplicationContext());
        return instance;
    }

    private Db(Context c) { super(c, NAME, null, VERSION); }

    @Override public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE packs(id INTEGER PRIMARY KEY AUTOINCREMENT, slug TEXT UNIQUE NOT NULL, name TEXT NOT NULL, description TEXT, emoji TEXT, difficulty TEXT, color1 INTEGER, color2 INTEGER, builtin INTEGER DEFAULT 0, created_at INTEGER)");
        d.execSQL("CREATE TABLE cards(id INTEGER PRIMARY KEY AUTOINCREMENT, pack_id INTEGER NOT NULL, main_word TEXT NOT NULL, forbidden TEXT NOT NULL, UNIQUE(pack_id, main_word))");
        d.execSQL("CREATE INDEX idx_cards_pack ON cards(pack_id)");
        d.execSQL("CREATE TABLE verdicts(id INTEGER PRIMARY KEY AUTOINCREMENT, text TEXT NOT NULL, mood TEXT DEFAULT 'مضحكة', target TEXT DEFAULT 'loser', builtin INTEGER DEFAULT 0)");
        d.execSQL("CREATE TABLE settings(key TEXT PRIMARY KEY, value TEXT)");
        d.execSQL("CREATE TABLE history(id INTEGER PRIMARY KEY AUTOINCREMENT, date INTEGER, pack TEXT, mode TEXT, teams TEXT)");
    }

    @Override public void onUpgrade(SQLiteDatabase d, int oldV, int newV) { }

    // ---------------- packs ----------------
    public List<Pack> packs() {
        List<Pack> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT p.id,p.slug,p.name,p.description,p.emoji,p.difficulty,p.color1,p.color2,p.builtin," +
                "(SELECT COUNT(*) FROM cards x WHERE x.pack_id=p.id) FROM packs p ORDER BY p.builtin DESC, p.id ASC", null);
        while (c.moveToNext()) out.add(readPack(c));
        c.close();
        return out;
    }

    private Pack readPack(Cursor c) {
        Pack p = new Pack();
        p.id = c.getInt(0);
        p.slug = c.getString(1);
        p.name = c.getString(2);
        p.description = c.getString(3);
        p.emoji = c.getString(4);
        p.difficulty = c.getString(5);
        p.color1 = c.getInt(6);
        p.color2 = c.getInt(7);
        p.builtin = c.getInt(8) != 0;
        p.cardCount = c.getInt(9);
        return p;
    }

    public Pack pack(int id) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT p.id,p.slug,p.name,p.description,p.emoji,p.difficulty,p.color1,p.color2,p.builtin," +
                "(SELECT COUNT(*) FROM cards x WHERE x.pack_id=p.id) FROM packs p WHERE p.id=?", new String[]{String.valueOf(id)});
        Pack p = null;
        if (c.moveToFirst()) p = readPack(c);
        c.close();
        return p;
    }

    public Pack packBySlug(String slug) {
        Cursor c = getReadableDatabase().rawQuery("SELECT id FROM packs WHERE slug=?", new String[]{slug});
        int id = 0;
        if (c.moveToFirst()) id = c.getInt(0);
        c.close();
        return id == 0 ? null : pack(id);
    }

    public int packCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM packs", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public long addPack(Pack p) {
        ContentValues v = new ContentValues();
        v.put("slug", p.slug);
        v.put("name", p.name);
        v.put("description", p.description == null ? "" : p.description);
        v.put("emoji", p.emoji == null ? "✨" : p.emoji);
        v.put("difficulty", p.difficulty == null ? "normal" : p.difficulty);
        v.put("color1", p.color1);
        v.put("color2", p.color2);
        v.put("builtin", p.builtin ? 1 : 0);
        v.put("created_at", System.currentTimeMillis());
        long id = getWritableDatabase().insertWithOnConflict("packs", null, v, SQLiteDatabase.CONFLICT_IGNORE);
        p.id = (int) id;
        return id;
    }

    public void updatePack(Pack p) {
        ContentValues v = new ContentValues();
        v.put("name", p.name);
        v.put("description", p.description);
        v.put("emoji", p.emoji);
        v.put("difficulty", p.difficulty);
        v.put("color1", p.color1);
        v.put("color2", p.color2);
        getWritableDatabase().update("packs", v, "id=?", new String[]{String.valueOf(p.id)});
    }

    public void deletePack(int id) {
        getWritableDatabase().delete("cards", "pack_id=?", new String[]{String.valueOf(id)});
        getWritableDatabase().delete("packs", "id=?", new String[]{String.valueOf(id)});
    }

    // ---------------- cards ----------------
    public List<Card> cards(int packId) {
        List<Card> out = new ArrayList<>();
        Cursor c;
        if (packId <= 0) c = getReadableDatabase().rawQuery("SELECT id,pack_id,main_word,forbidden FROM cards ORDER BY id", null);
        else c = getReadableDatabase().rawQuery("SELECT id,pack_id,main_word,forbidden FROM cards WHERE pack_id=? ORDER BY id", new String[]{String.valueOf(packId)});
        while (c.moveToNext()) {
            Card k = new Card();
            k.id = c.getInt(0);
            k.packId = c.getInt(1);
            k.mainWord = c.getString(2);
            k.forbidden = Card.split(c.getString(3));
            out.add(k);
        }
        c.close();
        return out;
    }

    public Card card(int id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT id,pack_id,main_word,forbidden FROM cards WHERE id=?", new String[]{String.valueOf(id)});
        Card k = null;
        if (c.moveToFirst()) {
            k = new Card();
            k.id = c.getInt(0);
            k.packId = c.getInt(1);
            k.mainWord = c.getString(2);
            k.forbidden = Card.split(c.getString(3));
        }
        c.close();
        return k;
    }

    public int cardCount(int packId) {
        Cursor c;
        if (packId <= 0) c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM cards", null);
        else c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM cards WHERE pack_id=?", new String[]{String.valueOf(packId)});
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public long addCard(int packId, String main, String[] forbidden) {
        ContentValues v = new ContentValues();
        v.put("pack_id", packId);
        v.put("main_word", main.trim());
        v.put("forbidden", Card.join(forbidden));
        return getWritableDatabase().insertWithOnConflict("cards", null, v, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public void updateCard(Card k) {
        ContentValues v = new ContentValues();
        v.put("main_word", k.mainWord.trim());
        v.put("forbidden", Card.join(k.forbidden));
        getWritableDatabase().update("cards", v, "id=?", new String[]{String.valueOf(k.id)});
    }

    public void deleteCard(int id) {
        getWritableDatabase().delete("cards", "id=?", new String[]{String.valueOf(id)});
    }

    public List<Card> randomCards(int packId, Set<Integer> exclude, int limit) {
        List<Card> all = cards(packId);
        if (exclude != null && !exclude.isEmpty()) {
            List<Card> filtered = new ArrayList<>();
            for (Card k : all) if (!exclude.contains(k.id)) filtered.add(k);
            all = filtered;
        }
        Collections.shuffle(all);
        if (all.size() > limit) all = new ArrayList<>(all.subList(0, limit));
        return all;
    }

    // ---------------- verdicts ----------------
    public List<Verdict> verdicts(String mood, String target) {
        StringBuilder sql = new StringBuilder("SELECT id,text,mood,target,builtin FROM verdicts WHERE 1=1");
        List<String> args = new ArrayList<>();
        if (mood != null && !mood.isEmpty()) { sql.append(" AND mood=?"); args.add(mood); }
        if (target != null && !target.isEmpty() && !"random".equals(target)) {
            sql.append(" AND (target=? OR target='any')");
            args.add(target);
        }
        sql.append(" ORDER BY id");
        List<Verdict> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
        while (c.moveToNext()) out.add(readVerdict(c));
        c.close();
        return out;
    }

    public List<Verdict> allVerdicts() { return verdicts(null, null); }

    private Verdict readVerdict(Cursor c) {
        Verdict v = new Verdict();
        v.id = c.getInt(0);
        v.text = c.getString(1);
        v.mood = c.getString(2);
        v.target = c.getString(3);
        v.builtin = c.getInt(4) != 0;
        return v;
    }

    public long addVerdict(Verdict v) {
        ContentValues cv = new ContentValues();
        cv.put("text", v.text.trim());
        cv.put("mood", v.mood == null ? "مضحكة" : v.mood);
        cv.put("target", v.target == null ? "loser" : v.target);
        cv.put("builtin", v.builtin ? 1 : 0);
        return getWritableDatabase().insert("verdicts", null, cv);
    }

    public void updateVerdict(Verdict v) {
        ContentValues cv = new ContentValues();
        cv.put("text", v.text);
        cv.put("mood", v.mood);
        cv.put("target", v.target);
        getWritableDatabase().update("verdicts", cv, "id=?", new String[]{String.valueOf(v.id)});
    }

    public void deleteVerdict(int id) {
        getWritableDatabase().delete("verdicts", "id=?", new String[]{String.valueOf(id)});
    }

    public int verdictCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM verdicts", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    // ---------------- settings ----------------
    public String getSetting(String key, String def) {
        Cursor c = getReadableDatabase().rawQuery("SELECT value FROM settings WHERE key=?", new String[]{key});
        String v = def;
        if (c.moveToFirst()) v = c.getString(0);
        c.close();
        return v;
    }

    public void setSetting(String key, String value) {
        ContentValues v = new ContentValues();
        v.put("key", key);
        v.put("value", value);
        getWritableDatabase().insertWithOnConflict("settings", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void addHistory(String pack, String mode, String teamsJson) {
        ContentValues v = new ContentValues();
        v.put("date", System.currentTimeMillis());
        v.put("pack", pack);
        v.put("mode", mode);
        v.put("teams", teamsJson);
        getWritableDatabase().insert("history", null, v);
    }

    public void resetCustom() {
        getWritableDatabase().delete("cards", "pack_id IN (SELECT id FROM packs WHERE builtin=0)", null);
        getWritableDatabase().delete("packs", "builtin=0", null);
    }

    public void deleteAllPacks() {
        getWritableDatabase().delete("cards", null, null);
        getWritableDatabase().delete("packs", null, null);
    }

    public void deleteAllVerdicts() {
        getWritableDatabase().delete("verdicts", null, null);
    }
}
