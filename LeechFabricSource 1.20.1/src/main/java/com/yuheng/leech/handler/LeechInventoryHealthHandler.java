package com.yuheng.leech.handler;

import com.yuheng.leech.util.LeechUtil;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.UUID;

public final class LeechInventoryHealthHandler {
    private static final UUID HEALTH_UUID = UUID.fromString("8f6c8c4a-0b7d-4e6b-9f11-9a6d2c4e1f77");

    private LeechInventoryHealthHandler() {
    }

    public static void tick(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            updatePlayer(player);
        }
    }

    public static void updatePlayer(PlayerEntity player) {
        EntityAttributeInstance maxHealth = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }

        updateHealthModifier(maxHealth, LeechUtil.hasLeechSword(player));
        // Base-value changes can lower the cap even while a sword is present.
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    static void updateHealthModifier(EntityAttributeInstance maxHealth, boolean hasSword) {
        EntityAttributeModifier current = maxHealth.getModifier(HEALTH_UUID);
        if (!hasSword) {
            if (current != null) {
                maxHealth.removeModifier(HEALTH_UUID);
            }
            return;
        }

        // Read the raw base, never the value including equipment/effects or
        // this modifier. One shared UUID prevents multiple swords stacking.
        double bonus = Math.max(20.0D, maxHealth.getBaseValue());
        if (current != null && Double.compare(current.getValue(), bonus) == 0
                && current.getOperation() == EntityAttributeModifier.Operation.ADDITION) {
            return;
        }

        // Replace the old fixed bonus and refresh it when the base changes.
        if (current != null) {
            maxHealth.removeModifier(HEALTH_UUID);
        }
        maxHealth.addPersistentModifier(new EntityAttributeModifier(
                HEALTH_UUID,
                "Leech inventory health",
                bonus,
                EntityAttributeModifier.Operation.ADDITION
        ));
    }
}
