package com.ahki.bas.la.tahki.data;

public class Card {
    public int id;
    public int packId;
    public String mainWord;
    public String[] forbidden = new String[0];

    public Card() {}

    public Card(int packId, String mainWord, String[] forbidden) {
        this.packId = packId;
        this.mainWord = mainWord;
        this.forbidden = forbidden;
    }

    public static String join(String[] words) {
        if (words == null) return "";
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (w == null) continue;
            String t = w.trim();
            if (t.isEmpty()) continue;
            if (sb.length() > 0) sb.append('\u0001');
            sb.append(t);
        }
        return sb.toString();
    }

    public static String[] split(String raw) {
        if (raw == null || raw.isEmpty()) return new String[0];
        return raw.split("\u0001");
    }
}
