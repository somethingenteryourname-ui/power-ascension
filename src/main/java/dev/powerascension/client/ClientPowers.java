package dev.powerascension.client;

import dev.powerascension.power.Mastery;
import dev.powerascension.power.Power;
import dev.powerascension.power.Powers;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The client's copy of the player's powers (sent by the server), with cooldowns ticking down locally. */
public final class ClientPowers {

    public static final class Entry {
        public int level;
        public int masteryXp;
        public final int[] rem = new int[Power.SLOTS];
        public final int[] total = new int[Power.SLOTS];
        /** Skill points spent: Might, Reach, Focus. */
        public final int[] skills = new int[3];

        public int skillPointsLeft() {
            return Math.max(0, mastery() - skills[0] - skills[1] - skills[2]);
        }

        public int mastery() {
            return Mastery.level(masteryXp);
        }
    }

    public static String selected = "";
    public static boolean starterChosen = true;
    public static boolean received = false;
    public static final Map<String, Entry> OWNED = new LinkedHashMap<>();

    private ClientPowers() {
    }

    public static void apply(String data) {
        String[] parts = data.split("\\|", -1);
        if (parts.length < 3) return;
        selected = parts[0];
        starterChosen = "1".equals(parts[1]);
        OWNED.clear();
        if (!parts[2].isEmpty()) {
            for (String chunk : parts[2].split(";")) {
                String[] f = chunk.split(":");
                if (f.length < 3 + Power.SLOTS * 2) continue;
                try {
                    Entry e = new Entry();
                    e.level = Integer.parseInt(f[1]);
                    e.masteryXp = Integer.parseInt(f[2]);
                    for (int s = 0; s < Power.SLOTS; s++) {
                        e.rem[s] = Integer.parseInt(f[3 + s * 2]);
                        e.total[s] = Math.max(Integer.parseInt(f[4 + s * 2]), e.rem[s]);
                    }
                    int base = 3 + Power.SLOTS * 2;
                    if (f.length >= base + 3) {
                        for (int b = 0; b < 3; b++) e.skills[b] = Integer.parseInt(f[base + b]);
                    }
                    OWNED.put(f[0], e);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        received = true;
    }

    public static void tick() {
        for (Entry e : OWNED.values()) {
            for (int s = 0; s < Power.SLOTS; s++) if (e.rem[s] > 0) e.rem[s]--;
        }
    }

    public static void reset() {
        selected = "";
        starterChosen = true;
        received = false;
        OWNED.clear();
    }

    public static Power selectedPower() {
        return OWNED.containsKey(selected) ? Powers.get(selected) : null;
    }

    /** Owned powers in the mod's order. */
    public static List<Power> ownedList() {
        List<Power> out = new ArrayList<>();
        for (Power p : Powers.all()) if (OWNED.containsKey(p.id)) out.add(p);
        return out;
    }

    public static String next(int dir) {
        List<Power> list = ownedList();
        if (list.isEmpty()) return null;
        int idx = 0;
        for (int i = 0; i < list.size(); i++) if (list.get(i).id.equals(selected)) idx = i;
        int n = Math.floorMod(idx + dir, list.size());
        return list.get(n).id;
    }
}
