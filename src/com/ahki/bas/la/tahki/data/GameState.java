package com.ahki.bas.la.tahki.data;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** The whole match lives here and is persisted, so rotation/process death never loses a game. */
public class GameState {
    private static final String PREFS = "ahki_session";
    private static final String KEY = "state";

    public int packId;
    public String packName = "";
    public String mode = "classic";
    public int rounds = 5;
    public int round = 1;
    public int timer = 60;
    public boolean penalty = true;
    public String verdictMode = "wheel";   // wheel | manual | off
    public String verdictTarget = "loser"; // loser | winner | random
    public List<Team> teams = new ArrayList<>();
    public int turn = 0;
    public List<Integer> usedCards = new ArrayList<>();
    public List<Integer> seenVerdicts = new ArrayList<>();
    public int correct;
    public int skipped;
    public int fouls;
    public int roundPoints;
    public String roundEnd = "";
    public boolean roundStarted = false;

    public Team currentTeam() {
        if (teams.isEmpty()) return new Team("الفريق");
        if (turn < 0 || turn >= teams.size()) turn = 0;
        return teams.get(turn);
    }

    public void resetRoundCounters() {
        correct = 0;
        skipped = 0;
        fouls = 0;
        roundPoints = 0;
        roundEnd = "";
        roundStarted = false;
    }

    public String toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("packId", packId);
            o.put("packName", packName);
            o.put("mode", mode);
            o.put("rounds", rounds);
            o.put("round", round);
            o.put("timer", timer);
            o.put("penalty", penalty);
            o.put("verdictMode", verdictMode);
            o.put("verdictTarget", verdictTarget);
            o.put("turn", turn);
            o.put("correct", correct);
            o.put("skipped", skipped);
            o.put("fouls", fouls);
            o.put("roundPoints", roundPoints);
            o.put("roundEnd", roundEnd);
            o.put("roundStarted", roundStarted);
            JSONArray ts = new JSONArray();
            for (Team t : teams) ts.put(t.toJson());
            o.put("teams", ts);
            JSONArray uc = new JSONArray();
            for (Integer id : usedCards) uc.put(id);
            o.put("usedCards", uc);
            JSONArray sv = new JSONArray();
            for (Integer id : seenVerdicts) sv.put(id);
            o.put("seenVerdicts", sv);
        } catch (Exception ignored) {}
        return o.toString();
    }

    public static GameState fromJson(String raw) {
        try {
            JSONObject o = new JSONObject(raw);
            GameState s = new GameState();
            s.packId = o.optInt("packId", 0);
            s.packName = o.optString("packName", "");
            s.mode = o.optString("mode", "classic");
            s.rounds = Math.max(1, o.optInt("rounds", 5));
            s.round = Math.max(1, o.optInt("round", 1));
            s.timer = Math.max(10, o.optInt("timer", 60));
            s.penalty = o.optBoolean("penalty", true);
            s.verdictMode = o.optString("verdictMode", "wheel");
            s.verdictTarget = o.optString("verdictTarget", "loser");
            s.turn = o.optInt("turn", 0);
            s.correct = o.optInt("correct", 0);
            s.skipped = o.optInt("skipped", 0);
            s.fouls = o.optInt("fouls", 0);
            s.roundPoints = o.optInt("roundPoints", 0);
            s.roundEnd = o.optString("roundEnd", "");
            s.roundStarted = o.optBoolean("roundStarted", false);
            JSONArray ts = o.optJSONArray("teams");
            if (ts != null) for (int i = 0; i < ts.length(); i++) s.teams.add(Team.fromJson(ts.getJSONObject(i)));
            JSONArray uc = o.optJSONArray("usedCards");
            if (uc != null) for (int i = 0; i < uc.length(); i++) s.usedCards.add(uc.getInt(i));
            JSONArray sv = o.optJSONArray("seenVerdicts");
            if (sv != null) for (int i = 0; i < sv.length(); i++) s.seenVerdicts.add(sv.getInt(i));
            if (s.teams.isEmpty()) s.teams.add(new Team("الفريق الأول"));
            return s;
        } catch (Exception e) {
            return null;
        }
    }

    public void save(Context c) {
        prefs(c).edit().putString(KEY, toJson()).apply();
    }

    public static GameState load(Context c) {
        String raw = prefs(c).getString(KEY, null);
        return raw == null ? null : fromJson(raw);
    }

    public static void clear(Context c) {
        prefs(c).edit().remove(KEY).apply();
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
