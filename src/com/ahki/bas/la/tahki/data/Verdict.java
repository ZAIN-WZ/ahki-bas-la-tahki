package com.ahki.bas.la.tahki.data;

public class Verdict {
    public int id;
    public String text;
    public String mood = "مضحكة";
    public String target = "loser";
    public boolean builtin;

    public Verdict() {}

    public Verdict(String text, String mood, String target, boolean builtin) {
        this.text = text;
        this.mood = mood;
        this.target = target;
        this.builtin = builtin;
    }

    public String forTeam(String team) {
        String t = text == null ? "" : text;
        if (team == null || team.trim().isEmpty()) return t;
        return t.replace("{team}", team).replace("{الفريق}", team);
    }

    public String targetLabel() {
        if ("winner".equals(target)) return "الفائز";
        if ("random".equals(target)) return "عشوائي";
        if ("any".equals(target)) return "أي فريق";
        return "الخاسر";
    }
}
