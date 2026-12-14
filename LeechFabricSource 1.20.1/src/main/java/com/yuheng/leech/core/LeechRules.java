package com.yuheng.leech.core;

/** Gameplay values only. No loader, Minecraft types or mutable state. */
public final class LeechRules {
    private LeechRules() {}

    public static final int TPS = 20;
    public static final int COOLDOWN = 180 * TPS, PROTECTION = 5 * TPS;
    public static final int SLOW_TICKS = 6 * TPS, SLOW_AMPLIFIER = 1, HIT_WINDOW = 20;
    public static final int USE_TICKS = 72000, STORAGE_SIZE = 54;
    public static final int DURABILITY = 2500, MINING_LEVEL = 4, ENCHANTABILITY = 15;
    public static final float MINING_SPEED = 8.0F, COBWEB_PROGRESS = 0.5F;
    public static final float DAMAGE_TAKEN = 0.35F;
    public static final double DAMAGE = 10, ATTACK_SPEED = 99, SPEED = 0.06, KNOCKBACK_RESISTANCE = 1;
    public static final double EXTRA_RANGE = 1, HEALTH_MULTIPLIER = 2, HEALTH_FLOOR = 40;
    public static final double UPWARD_SPEED = 0.3337786666666667;
    private static final float AIR_DRAG = 0.91F, GROUND_DRAG = 0.6F * AIR_DRAG;

    public static float healing(double maxHp) {
        return (float) Math.max(1, maxHp * 0.025);
    }

    public static float trueDamage(double attackerMaxHp, double targetMaxHp) {
        return (float) Math.max(Math.max(6, attackerMaxHp * 0.15), targetMaxHp / 40);
    }

    public static float airAcceleration(float speed) {
        return speed * (1 - AIR_DRAG) / (1 - GROUND_DRAG);
    }

    public static int secondsCeil(int ticks) {
        return (ticks + TPS - 1) / TPS;
    }
}
