package com.yuheng.leech.handler;

import com.yuheng.leech.mixin.EntityAttributeInstanceAccessor;
import com.yuheng.leech.util.LeechUtil;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Collection;
import java.util.Set;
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
        if (!(player instanceof ServerPlayerEntity)) {
            return;
        }
        EntityAttributeInstance maxHealth = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }

        updateHealthModifier(maxHealth, LeechUtil.hasLeechSword(player), player.getStatusEffects());
        // Base-value changes can lower the cap even while a sword is present.
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    public static void onPlayerDataLoaded(ServerPlayerEntity player, NbtCompound nbt) {
        // Vanilla loads Health before the inventory and may clamp it before the
        // temporary sword modifier can be applied. Recover only that saved HP.
        float capBefore = player.getMaxHealth();
        float savedHealth = nbt.getFloat("Health");
        boolean wasClamped = nbt.contains("Health", NbtElement.NUMBER_TYPE)
                && savedHealth > capBefore && player.getHealth() == capBefore;
        updatePlayer(player);
        if (wasClamped && player.getMaxHealth() > capBefore) {
            player.setHealth(savedHealth);
        }
    }

    static void updateHealthModifier(EntityAttributeInstance maxHealth, boolean hasSword,
                                     Collection<StatusEffectInstance> effects) {
        EntityAttributeModifier current = maxHealth.getModifier(HEALTH_UUID);
        if (!hasSword) {
            if (current != null) {
                maxHealth.removeModifier(HEALTH_UUID);
            }
            return;
        }

        Set<EntityAttributeModifier> persistent =
                ((EntityAttributeInstanceAccessor) maxHealth).leech$getPersistentModifiers();
        double bonus = Math.max(20.0D, intrinsicHealth(maxHealth, persistent, effects));
        if (current != null && Double.compare(current.getValue(), bonus) == 0
                && current.getOperation() == EntityAttributeModifier.Operation.ADDITION
                && !persistent.contains(current)) {
            return;
        }

        // Also migrate saved bonuses from older revisions, even at the same value.
        if (current != null) {
            maxHealth.removeModifier(HEALTH_UUID);
        }
        maxHealth.addTemporaryModifier(new EntityAttributeModifier(
                HEALTH_UUID,
                "Leech inventory health",
                bonus,
                EntityAttributeModifier.Operation.ADDITION
        ));
    }

    private static double intrinsicHealth(EntityAttributeInstance maxHealth, Set<EntityAttributeModifier> persistent,
                                          Collection<StatusEffectInstance> effects) {
        double base = maxHealth.getBaseValue();
        EntityAttributeInstance filtered = null;
        for (EntityAttributeModifier modifier : persistent) {
            if (modifier.getId().equals(HEALTH_UUID) || isStatusEffectModifier(maxHealth, modifier, effects)) {
                continue;
            }
            if (filtered == null) {
                filtered = new EntityAttributeInstance(maxHealth.getAttribute(), ignored -> {});
                filtered.setBaseValue(base);
            }
            filtered.addTemporaryModifier(modifier);
        }
        return filtered == null ? maxHealth.getAttribute().clamp(base) : filtered.getValue();
    }

    private static boolean isStatusEffectModifier(EntityAttributeInstance maxHealth, EntityAttributeModifier modifier,
                                                   Collection<StatusEffectInstance> effects) {
        for (StatusEffectInstance effect : effects) {
            EntityAttributeModifier declared = effect.getEffectType().getAttributeModifiers().get(maxHealth.getAttribute());
            if (declared != null && declared.getId().equals(modifier.getId())) {
                return true;
            }
        }
        return false;
    }
}
