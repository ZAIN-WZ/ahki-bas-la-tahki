package com.ahki.bas.la.tahki.util;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("ahki_prefs", Context.MODE_PRIVATE);
    }
    public static boolean haptics(Context c) { return p(c).getBoolean("haptics", true); }
    public static void setHaptics(Context c, boolean v) { p(c).edit().putBoolean("haptics", v).apply(); }
    public static boolean sound(Context c) { return p(c).getBoolean("sound", true); }
    public static void setSound(Context c, boolean v) { p(c).edit().putBoolean("sound", v).apply(); }
    public static boolean tutorialSeen(Context c) { return p(c).getBoolean("tutorial", false); }
    public static void setTutorialSeen(Context c, boolean v) { p(c).edit().putBoolean("tutorial", v).apply(); }
    public static boolean penalty(Context c) { return p(c).getBoolean("penalty", true); }
    public static void setPenalty(Context c, boolean v) { p(c).edit().putBoolean("penalty", v).apply(); }
    public static int rounds(Context c) { return p(c).getInt("rounds", 5); }
    public static void setRounds(Context c, int v) { p(c).edit().putInt("rounds", v).apply(); }
    public static int timer(Context c) { return p(c).getInt("timer", 60); }
    public static void setTimer(Context c, int v) { p(c).edit().putInt("timer", v).apply(); }
    public static String mode(Context c) { return p(c).getString("mode", "classic"); }
    public static void setMode(Context c, String v) { p(c).edit().putString("mode", v).apply(); }
    public static String verdictMode(Context c) { return p(c).getString("verdict_mode", "wheel"); }
    public static void setVerdictMode(Context c, String v) { p(c).edit().putString("verdict_mode", v).apply(); }
    public static String verdictTarget(Context c) { return p(c).getString("verdict_target", "loser"); }
    public static void setVerdictTarget(Context c, String v) { p(c).edit().putString("verdict_target", v).apply(); }
}
