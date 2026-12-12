package dev.powerascension.power;

import dev.powerascension.PowerAscension;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.advancement.AdvancementProgress;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

import java.util.ArrayList;
import java.util.List;

/** Grants the mod's advancements (data/powerascension/advancement/*.json) from code. */
public final class ModAdvancements {

    private ModAdvancements() {
    }

    public static void grant(ServerPlayerEntity p, String name) {
        try {
            var server = ((ServerWorld) p.getEntityWorld()).getServer();
            if (server == null) return;
            AdvancementEntry adv = server.getAdvancementLoader().get(PowerAscension.id(name));
            if (adv == null) return;
            AdvancementProgress progress = p.getAdvancementTracker().getProgress(adv);
            if (progress.isDone()) return;
            List<String> todo = new ArrayList<>();
            for (String crit : progress.getUnobtainedCriteria()) todo.add(crit);
            for (String crit : todo) p.getAdvancementTracker().grantCriterion(adv, crit);
        } catch (Throwable t) {
            PowerAscension.LOG.warn("Could not grant advancement {}", name, t);
        }
    }
}
