package dev.powerascension.power;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.powerascension.PowerAscension;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What a player has unlocked. Saved with the player (and kept through death).
 *
 * @param selected      the power the ability keys currently use
 * @param levels        power id -> level (1..5); a power is unlocked if it is in here
 * @param starterChosen whether the free starter power was already picked
 */
public record PowerData(String selected, Map<String, Integer> levels, boolean starterChosen) {

    public static final PowerData EMPTY = new PowerData("", Map.of(), false);

    public static final Codec<PowerData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("selected", "").forGetter(PowerData::selected),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("levels", Map.of()).forGetter(PowerData::levels),
            Codec.BOOL.optionalFieldOf("starter_chosen", false).forGetter(PowerData::starterChosen)
    ).apply(i, PowerData::new));

    public static AttachmentType<PowerData> TYPE;

    public static void init() {
        TYPE = AttachmentRegistry.<PowerData>create(PowerAscension.id("powers"),
                builder -> builder.persistent(CODEC).copyOnDeath().initializer(() -> EMPTY));
    }

    public static PowerData get(ServerPlayerEntity player) {
        PowerData data = player.getAttached(TYPE);
        return data == null ? EMPTY : data;
    }

    public static void set(ServerPlayerEntity player, PowerData data) {
        player.setAttached(TYPE, data);
    }

    public boolean has(String id) {
        return levels.containsKey(id);
    }

    public int level(String id) {
        Integer l = levels.get(id);
        return l == null ? 0 : l;
    }

    public PowerData withLevel(String id, int level) {
        Map<String, Integer> copy = new LinkedHashMap<>(levels);
        copy.put(id, level);
        return new PowerData(selected.isEmpty() ? id : selected, copy, starterChosen);
    }

    public PowerData withSelected(String id) {
        return new PowerData(id, levels, starterChosen);
    }

    public PowerData withStarterChosen() {
        return new PowerData(selected, levels, true);
    }
}
