package dev.powerascension;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.powerascension.power.Power;
import dev.powerascension.power.PowerData;
import dev.powerascension.power.PowerManager;
import dev.powerascension.power.Powers;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

/**
 * /powers list                       - see your powers
 * /powers grant &lt;power&gt; [level]   - (cheats) give yourself a power, for testing
 * /powers reset                      - (cheats) remove all your powers and pick a new starter
 * /powers nocooldown                 - (cheats) toggle no cooldowns, for testing
 * /powers mastery &lt;power&gt; &lt;level&gt;  - (cheats) set a power's Mastery level
 */
public final class PowerCommands {

    private PowerCommands() {
    }

    private static List<String> ids() {
        List<String> out = new ArrayList<>();
        for (Power p : Powers.all()) out.add(p.id);
        return out;
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("powers")
                .then(CommandManager.literal("list").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    PowerData d = PowerData.get(p);
                    if (d.levels().isEmpty()) {
                        p.sendMessage(Text.literal("You have no powers yet. Press K to choose a starter.").formatted(Formatting.GRAY), false);
                        return 0;
                    }
                    p.sendMessage(Text.literal("Your powers:").formatted(Formatting.GOLD), false);
                    for (Power power : Powers.all()) {
                        if (!d.has(power.id)) continue;
                        p.sendMessage(Text.literal(" - ").formatted(Formatting.DARK_GRAY)
                                .append(Text.literal(power.name).withColor(power.color))
                                .append(Text.literal(" Lv " + d.level(power.id) + " (" + power.tier.label + ")"
                                        + (power.id.equals(d.selected()) ? "  <- selected" : "")).formatted(Formatting.GRAY)), false);
                    }
                    return 1;
                }))
                .then(CommandManager.literal("grant")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .then(CommandManager.argument("power", StringArgumentType.word())
                                .suggests((ctx, builder) -> CommandSource.suggestMatching(ids(), builder))
                                .executes(ctx -> grant(ctx.getSource(), StringArgumentType.getString(ctx, "power"), 1))
                                .then(CommandManager.argument("level", IntegerArgumentType.integer(1, Powers.MAX_LEVEL))
                                        .executes(ctx -> grant(ctx.getSource(), StringArgumentType.getString(ctx, "power"),
                                                IntegerArgumentType.getInteger(ctx, "level"))))))
                .then(CommandManager.literal("mastery")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .then(CommandManager.argument("power", StringArgumentType.word())
                                .suggests((ctx, builder) -> CommandSource.suggestMatching(ids(), builder))
                                .then(CommandManager.argument("level", IntegerArgumentType.integer(0, dev.powerascension.power.Mastery.MAX))
                                        .executes(ctx -> {
                                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                            String id = StringArgumentType.getString(ctx, "power");
                                            int lvl = IntegerArgumentType.getInteger(ctx, "level");
                                            if (!PowerData.get(p).has(id)) {
                                                ctx.getSource().sendError(Text.literal("You don't have that power."));
                                                return 0;
                                            }
                                            PowerData.set(p, PowerData.get(p).withMasteryXp(id, dev.powerascension.power.Mastery.totalFor(lvl)));
                                            PowerManager.sync(p);
                                            p.sendMessage(Text.literal("Mastery of " + id + " set to " + lvl + ".").formatted(Formatting.YELLOW), false);
                                            return 1;
                                        }))))
                .then(CommandManager.literal("reset")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .executes(ctx -> {
                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                            PowerData.set(p, PowerData.EMPTY);
                            PowerManager.resetCooldowns(p);
                            PowerManager.sync(p);
                            p.sendMessage(Text.literal("All powers removed. Press K to choose a new starter.").formatted(Formatting.YELLOW), false);
                            return 1;
                        }))
                .then(CommandManager.literal("nocooldown")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .executes(ctx -> {
                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                            boolean on = PowerManager.toggleNoCooldown(p);
                            p.sendMessage(Text.literal("No-cooldown mode " + (on ? "ON" : "OFF")).formatted(Formatting.YELLOW), false);
                            return 1;
                        })));
    }

    private static int grant(ServerCommandSource source, String id, int level) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity p = source.getPlayerOrThrow();
        Power power = Powers.get(id);
        if (power == null) {
            source.sendError(Text.literal("Unknown power: " + id));
            return 0;
        }
        PowerData d = PowerData.get(p).withLevel(id, level).withSelected(id).withStarterChosen();
        PowerData.set(p, d);
        PowerManager.sync(p);
        p.sendMessage(Text.literal("Granted ").formatted(Formatting.GRAY)
                .append(Text.literal(power.name).withColor(power.color))
                .append(Text.literal(" at level " + level + ".").formatted(Formatting.GRAY)), false);
        return 1;
    }
}
