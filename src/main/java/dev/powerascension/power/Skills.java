package dev.powerascension.power;

/**
 * Mastery skill tree. Every Mastery level gives one skill point for that power, spent on three branches:
 * Might (damage), Reach (range + how long effects last) and Focus (shorter cooldowns). Each branch has
 * two big perks at 10 and 25 points.
 */
public final class Skills {

    public static final int MIGHT = 0, REACH = 1, FOCUS = 2;
    public static final int BRANCH_MAX = 25;
    public static final String[] NAMES = {"Might", "Reach", "Focus"};
    public static final int[] COLORS = {0xFF5A5A, 0x5AC8FF, 0x7CFF7C};
    public static final String[] PER_POINT = {"+4% damage", "+3% range and effect time", "-1.5% cooldowns"};
    public static final String[][] PERKS = {
            {"Critical Cast: 15% chance an ability does double damage",
                    "Executioner: power hits finish off normal monsters under 15% health"},
            {"Lingering: effects last 25% longer",
                    "Vast: +20% more range on everything"},
            {"Second Wind: 12% chance an ability has no cooldown",
                    "Flow: every ability you use takes 2 seconds off your other cooldowns"}};
    public static final int[] PERK_AT = {10, 25};

    private Skills() {
    }

    public static int available(PowerData d, String id) {
        int[] s = d.skillPoints(id);
        return Math.max(0, d.masteryLevel(id) - s[0] - s[1] - s[2]);
    }

    public static boolean perk(int[] pts, int branch, int which) {
        return pts[branch] >= PERK_AT[which];
    }

    public static double damageMul(int[] pts) {
        return 1 + 0.04 * pts[MIGHT];
    }

    public static double rangeMul(int[] pts) {
        return (1 + 0.03 * pts[REACH]) * (perk(pts, REACH, 1) ? 1.2 : 1.0);
    }

    public static double durationMul(int[] pts) {
        return (1 + 0.03 * pts[REACH]) * (perk(pts, REACH, 0) ? 1.25 : 1.0);
    }

    public static double cooldownMul(int[] pts) {
        return Math.max(0.55, 1 - 0.015 * pts[FOCUS]);
    }
}
