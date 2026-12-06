package com.ahki.bas.la.tahki.data;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Local JSON backup: packs, cards and verdicts. No network involved. */
public class Backup {

    public static class Result {
        public int packs;
        public int cards;
        public int verdicts;
    }

    public static JSONObject export(Db db) throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "ahki");
        root.put("version", 1);
        root.put("exportedAt", System.currentTimeMillis());

        JSONArray packsArr = new JSONArray();
        for (Pack p : db.packs()) {
            JSONObject po = new JSONObject();
            po.put("slug", p.slug);
            po.put("name", p.name);
            po.put("description", p.description == null ? "" : p.description);
            po.put("emoji", p.emoji == null ? "✨" : p.emoji);
            po.put("difficulty", p.difficulty == null ? "easy" : p.difficulty);
            po.put("color1", p.color1);
            po.put("color2", p.color2);
            po.put("builtin", p.builtin);

            JSONArray cardsArr = new JSONArray();
            for (Card c : db.cards(p.id)) {
                JSONObject co = new JSONObject();
                co.put("mainWord", c.mainWord);
                JSONArray fw = new JSONArray();
                if (c.forbidden != null) {
                    for (String w : c.forbidden) if (w != null && !w.trim().isEmpty()) fw.put(w.trim());
                }
                co.put("forbiddenWords", fw);
                cardsArr.put(co);
            }
            po.put("cards", cardsArr);
            packsArr.put(po);
        }
        root.put("packs", packsArr);

        JSONArray verdictsArr = new JSONArray();
        for (Verdict v : db.verdicts(null, null)) {
            JSONObject vo = new JSONObject();
            vo.put("text", v.text);
            vo.put("mood", v.mood == null ? "مضحكة" : v.mood);
            vo.put("target", v.target == null ? "loser" : v.target);
            vo.put("builtin", v.builtin);
            verdictsArr.put(vo);
        }
        root.put("verdicts", verdictsArr);
        return root;
    }

    /** replace=true wipes all current packs/cards/verdicts first; false merges only new items. */
    public static Result importData(Db db, JSONObject root, boolean replace) throws Exception {
        Result r = new Result();
        if (replace) {
            db.deleteAllPacks();
            db.deleteAllVerdicts();
        }

        Map<String, Pack> existing = new HashMap<>();
        for (Pack p : db.packs()) existing.put(p.slug, p);

        JSONArray packsArr = root.optJSONArray("packs");
        if (packsArr != null) {
            for (int i = 0; i < packsArr.length(); i++) {
                JSONObject po = packsArr.optJSONObject(i);
                if (po == null) continue;
                String slug = po.optString("slug", "").trim();
                String name = po.optString("name", "").trim();
                if (slug.isEmpty() || name.isEmpty()) continue;

                Pack target = existing.get(slug);
                int packId;
                if (target != null) {
                    packId = target.id;
                } else {
                    Pack p = new Pack();
                    p.slug = slug;
                    p.name = name;
                    p.description = po.optString("description", "");
                    p.emoji = po.optString("emoji", "✨");
                    p.difficulty = po.optString("difficulty", "easy");
                    p.color1 = po.optInt("color1", 0xFF7C5CFF);
                    p.color2 = po.optInt("color2", 0xFF1A1040);
                    p.builtin = po.optBoolean("builtin", false);
                    long id = db.addPack(p);
                    if (id <= 0) continue;
                    packId = (int) id;
                    existing.put(slug, p);
                    r.packs++;
                }

                JSONArray cardsArr = po.optJSONArray("cards");
                if (cardsArr == null) continue;
                for (int j = 0; j < cardsArr.length(); j++) {
                    JSONObject co = cardsArr.optJSONObject(j);
                    if (co == null) continue;
                    String main = co.optString("mainWord", "").trim();
                    if (main.isEmpty()) continue;
                    JSONArray fw = co.optJSONArray("forbiddenWords");
                    if (fw == null) fw = co.optJSONArray("forbidden");
                    List<String> words = new ArrayList<>();
                    if (fw != null) {
                        for (int k = 0; k < fw.length(); k++) {
                            String w = fw.optString(k, "").trim();
                            if (!w.isEmpty() && !w.equals(main) && !words.contains(w)) words.add(w);
                        }
                    }
                    if (words.size() < 5) continue;
                    String[] five = words.subList(0, 5).toArray(new String[0]);
                    if (db.addCard(packId, main, five) > 0) r.cards++;
                }
            }
        }

        Set<String> seenVerdicts = new HashSet<>();
        for (Verdict v : db.verdicts(null, null)) {
            seenVerdicts.add(v.text + "\u0001" + v.mood + "\u0001" + v.target);
        }
        JSONArray verdictsArr = root.optJSONArray("verdicts");
        if (verdictsArr != null) {
            for (int i = 0; i < verdictsArr.length(); i++) {
                JSONObject vo = verdictsArr.optJSONObject(i);
                if (vo == null) continue;
                String text = vo.optString("text", "").trim();
                if (text.isEmpty()) continue;
                String mood = vo.optString("mood", "مضحكة");
                String target = vo.optString("target", "loser");
                String key = text + "\u0001" + mood + "\u0001" + target;
                if (!seenVerdicts.add(key)) continue;
                Verdict v = new Verdict(text, mood, target, vo.optBoolean("builtin", false));
                db.addVerdict(v);
                r.verdicts++;
            }
        }
        return r;
    }
}
