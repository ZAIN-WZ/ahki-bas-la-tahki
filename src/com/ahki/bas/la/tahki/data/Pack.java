package com.ahki.bas.la.tahki.data;

import org.json.JSONObject;

public class Pack {
    public int id;
    public String slug;
    public String name;
    public String description;
    public String emoji;
    public String difficulty;
    public int color1;
    public int color2;
    public boolean builtin;
    public int cardCount;

    public Pack() {}

    public Pack(String slug, String name, String description, String emoji, String difficulty, int c1, int c2) {
        this.slug = slug;
        this.name = name;
        this.description = description;
        this.emoji = emoji;
        this.difficulty = difficulty;
        this.color1 = c1;
        this.color2 = c2;
    }

    public String difficultyLabel() {
        if ("easy".equals(difficulty)) return "سهل";
        if ("hard".equals(difficulty)) return "صعب";
        return "متوسط";
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("slug", slug);
            o.put("name", name);
            o.put("description", description);
            o.put("emoji", emoji);
            o.put("difficulty", difficulty);
            o.put("color1", color1);
            o.put("color2", color2);
            o.put("builtin", builtin);
            o.put("cardCount", cardCount);
        } catch (Exception ignored) {}
        return o;
    }
}
