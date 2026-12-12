package dev.powerascension;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Settings, saved in config/powerascension.json. Changed in-game from the power menu (Settings button)
 * or from Mod Menu. Single player: client and server share this one object.
 */
public final class Config {

    public static Config INSTANCE = new Config();

    // ---- world
    /** Powers may break / change blocks (Rapture, craters, magma floors...). */
    public boolean blockDamage = true;
    /** Fire melts snow and lights campfires, frost freezes water, lightning charges creepers, water puts out fire. */
    public boolean worldReactions = true;
    /** Chance (in %) that a zombie/skeleton/etc. spawns as an Awakened mob. */
    public double awakenedChance = 3.0;
    /** Ruined Ascension temples generate in new chunks. */
    public boolean temples = true;

    // ---- balance
    /** Multiplies every cooldown (0.5 = half as long). */
    public double cooldownMultiplier = 1.0;
    /** Multiplies all power damage. */
    public double damageMultiplier = 1.0;

    // ---- visuals (client)
    /** 0.25 .. 1.0: how many particles effects spawn. */
    public double particleDensity = 1.0;
    public boolean cameraShake = true;
    public boolean bodyAuras = true;
    public boolean targetPreview = true;
    public boolean holdToCharge = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("powerascension.json");
    }

    public static void load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                try (Reader r = Files.newBufferedReader(f)) {
                    Config c = GSON.fromJson(r, Config.class);
                    if (c != null) INSTANCE = c;
                }
            }
        } catch (Throwable t) {
            PowerAscension.LOG.warn("Could not read Power Ascension settings, using defaults", t);
        }
        INSTANCE.clamp();
        save();
    }

    public static void save() {
        try {
            INSTANCE.clamp();
            Files.createDirectories(file().getParent());
            try (Writer w = Files.newBufferedWriter(file())) {
                GSON.toJson(INSTANCE, w);
            }
        } catch (Throwable t) {
            PowerAscension.LOG.warn("Could not save Power Ascension settings", t);
        }
    }

    private void clamp() {
        awakenedChance = Math.max(0, Math.min(25, awakenedChance));
        cooldownMultiplier = Math.max(0.25, Math.min(3, cooldownMultiplier));
        damageMultiplier = Math.max(0.25, Math.min(5, damageMultiplier));
        particleDensity = Math.max(0.2, Math.min(1, particleDensity));
    }

    public static Config get() {
        return INSTANCE;
    }
}
