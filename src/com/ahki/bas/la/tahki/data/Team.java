package com.ahki.bas.la.tahki.data;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class Team {
    public String name;
    public int score;

    public Team() {}

    public Team(String name) { this.name = name; }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try { o.put("name", name); o.put("score", score); } catch (Exception ignored) {}
        return o;
    }

    public static Team fromJson(JSONObject o) {
        Team t = new Team();
        t.name = o.optString("name", "فريق");
        t.score = o.optInt("score", 0);
        return t;
    }

    public static String listToJson(List<Team> teams) {
        JSONArray a = new JSONArray();
        for (Team t : teams) a.put(t.toJson());
        return a.toString();
    }

    public static List<Team> listFromJson(String raw) {
        List<Team> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < a.length(); i++) out.add(fromJson(a.getJSONObject(i)));
        } catch (Exception ignored) {}
        return out;
    }
}
