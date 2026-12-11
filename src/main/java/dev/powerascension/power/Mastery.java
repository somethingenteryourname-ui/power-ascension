package dev.powerascension.power;

/**
 * Mastery: every power earns Mastery XP when you use it, kill with it, or just keep it selected.
 * Each Mastery level makes that power much stronger (up to 3.5x damage at Mastery 50).
 */
public final class Mastery {

    public static final int MAX = 50;

    private Mastery() {
    }

    /** XP needed to go from {@code level} to {@code level + 1}. */
    public static int xpForNext(int level) {
        return 40 + 20 * level;
    }

    /** Total XP needed to reach {@code level}. */
    public static int totalFor(int level) {
        int sum = 0;
        for (int i = 0; i < Math.min(level, MAX); i++) sum += xpForNext(i);
        return sum;
    }

    public static int level(int totalXp) {
        int level = 0;
        int xp = totalXp;
        while (level < MAX && xp >= xpForNext(level)) {
            xp -= xpForNext(level);
            level++;
        }
        return level;
    }

    /** XP gathered toward the next level (0 when maxed). */
    public static int progress(int totalXp) {
        int level = 0;
        int xp = totalXp;
        while (level < MAX && xp >= xpForNext(level)) {
            xp -= xpForNext(level);
            level++;
        }
        return level >= MAX ? 0 : xp;
    }

    public static double damageMultiplier(int mastery) {
        return 1.0 + 0.05 * mastery;
    }

    public static double rangeMultiplier(int mastery) {
        return 1.0 + 0.01 * mastery;
    }

    public static double durationMultiplier(int mastery) {
        return 1.0 + 0.01 * mastery;
    }

    public static double cooldownMultiplier(int mastery) {
        return Math.max(0.6, 1.0 - 0.008 * mastery);
    }

    public static String title(int mastery) {
        if (mastery >= 50) return "Transcendent";
        if (mastery >= 40) return "Grandmaster";
        if (mastery >= 30) return "Master";
        if (mastery >= 20) return "Expert";
        if (mastery >= 10) return "Adept";
        if (mastery >= 5) return "Apprentice";
        return "Novice";
    }

    public static int titleColor(int mastery) {
        if (mastery >= 50) return 0xFF55FF;
        if (mastery >= 40) return 0xFF5555;
        if (mastery >= 30) return 0xFFAA00;
        if (mastery >= 20) return 0xC76BFF;
        if (mastery >= 10) return 0x55B8FF;
        if (mastery >= 5) return 0x55FF7F;
        return 0xAAAAAA;
    }
}
