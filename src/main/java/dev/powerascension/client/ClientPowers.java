package dev.powerascension.client;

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
        public int remPrimary, totalPrimary, remSecondary, totalSecondary;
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
                if (f.length < 6) continue;
                try {
                    Entry e = new Entry();
                    e.level = Integer.parseInt(f[1]);
                    e.remPrimary = Integer.parseInt(f[2]);
                    e.totalPrimary = Integer.parseInt(f[3]);
                    e.remSecondary = Integer.parseInt(f[4]);
                    e.totalSecondary = Integer.parseInt(f[5]);
                    e.totalPrimary = Math.max(e.totalPrimary, e.remPrimary);
                    e.totalSecondary = Math.max(e.totalSecondary, e.remSecondary);
                    OWNED.put(f[0], e);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        received = true;
    }

    public static void tick() {
        for (Entry e : OWNED.values()) {
            if (e.remPrimary > 0) e.remPrimary--;
            if (e.remSecondary > 0) e.remSecondary--;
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
