package dev.powerascension.power;

import dev.powerascension.power.list.AdeptPowers;
import dev.powerascension.power.list.ExtraAbilities;
import dev.powerascension.power.list.NewMythics;
import dev.powerascension.power.list.NewPowers;
import dev.powerascension.power.list.LegendaryPowers;
import dev.powerascension.power.list.MasterPowers;
import dev.powerascension.power.list.MythicPowers;
import dev.powerascension.power.list.StarterPowers;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Powers {

    public static final int MAX_LEVEL = 5;

    private static final Map<String, Power> ALL = new LinkedHashMap<>();
    private static boolean initialized;

    private Powers() {
    }

    public static void init() {
        if (initialized) return;
        initialized = true;
        StarterPowers.register();
        AdeptPowers.register();
        MasterPowers.register();
        LegendaryPowers.register();
        MythicPowers.register();
        NewPowers.register();
        NewMythics.register();
        ExtraAbilities.register();
        dev.powerascension.power.list.ExpansionPowers.register();
        aims();
    }

    private static void aim(String id, int slot, double radius) {
        Power p = ALL.get(id);
        if (p != null) p.aim(slot, radius);
    }

    /** Target previews (the ring you see while charging an ability that lands where you aim). */
    private static void aims() {
        aim("spark", 0, 2.5);
        aim("verdant", 2, 5);
        aim("gale", 3, 6);
        aim("tide", 3, 8);
        aim("venom", 1, 6);
        aim("tempest", 0, 3);
        aim("inferno", 3, 9);
        aim("excavator", 3, 5);
        aim("void", 0, 8);
        aim("void", 3, 10);
        aim("solar", 2, 6);
        aim("supernova", 3, 14);
        aim("cataclysm", 0, 16);
        aim("cataclysm", 2, 8);
        aim("blacksun", 3, 16);
        aim("leviathan", 1, 10);
        aim("nebula", 0, 10);
        aim("nebula", 1, 8);
        aim("genesis", 2, 6);
        aim("genesis", 3, 6);
        aim("ascendant", 4, 14);
    }

    public static Power add(Power power) {
        ALL.put(power.id, power);
        return power;
    }

    public static Power get(String id) {
        return ALL.get(id);
    }

    public static Collection<Power> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    public static List<Power> ofTier(Tier tier) {
        List<Power> out = new ArrayList<>();
        for (Power p : ALL.values()) if (p.tier == tier) out.add(p);
        return out;
    }
}
