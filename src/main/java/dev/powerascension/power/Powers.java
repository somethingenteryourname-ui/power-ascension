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
