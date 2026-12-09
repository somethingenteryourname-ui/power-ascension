package dev.powerascension.power;

/** One ability of a power. Return true if it was used (so the cooldown starts). */
@FunctionalInterface
public interface Ability {
    boolean use(Ctx c);
}
