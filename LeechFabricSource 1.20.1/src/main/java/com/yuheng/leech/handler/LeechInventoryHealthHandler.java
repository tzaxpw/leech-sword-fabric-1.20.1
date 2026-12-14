package com.yuheng.leech.handler;

import com.yuheng.leech.core.LeechRules;
import java.util.UUID;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.network.ServerPlayerEntity;

public final class LeechInventoryHealthHandler {
    private static final UUID HEALTH_UUID = UUID.fromString("8f6c8c4a-0b7d-4e6b-9f11-9a6d2c4e1f77");

    // MULTIPLY_TOTAL composes with every native modifier, including temporary ones.
    private static final EntityAttributeModifier DOUBLE_HEALTH = new EntityAttributeModifier(
            HEALTH_UUID, "Leech inventory health", LeechRules.HEALTH_MULTIPLIER - 1,
            EntityAttributeModifier.Operation.MULTIPLY_TOTAL);

    private LeechInventoryHealthHandler() {
    }

    public static void updatePlayer(PlayerEntity player) {
        if (!(player instanceof ServerPlayerEntity)) {
            return;
        }
        EntityAttributeInstance maxHealth = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }

        sync(maxHealth, LeechPlayer.hasLeechSword(player));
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

    static void sync(EntityAttributeInstance health, boolean hasSword) {
        EntityAttributeModifier current = health.getModifier(HEALTH_UUID);
        if (hasSword && current == DOUBLE_HEALTH) return;
        // Old saves can have an ADDITION modifier with the same UUID.
        if (current != null) health.removeModifier(HEALTH_UUID);
        if (hasSword) health.addTemporaryModifier(DOUBLE_HEALTH);
    }

    // Called only when vanilla recomputes a dirty attribute. The client receives
    // the modifier via vanilla sync, so check its ID and operation, not identity.
    public static double applyFloor(EntityAttributeInstance attribute, double value) {
        if (value >= LeechRules.HEALTH_FLOOR || attribute.getAttribute() != EntityAttributes.GENERIC_MAX_HEALTH) {
            return value;
        }
        EntityAttributeModifier modifier = attribute.getModifier(HEALTH_UUID);
        return modifier != null && modifier.getOperation() == DOUBLE_HEALTH.getOperation()
                ? LeechRules.HEALTH_FLOOR : value;
    }
}
