package com.yuheng.leech.handler;

import com.yuheng.leech.LeechMod;
import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.mixin.LivingEntityAccessor;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;

public final class LeechCombat {
    public static final RegistryKey<DamageType> LEECH_TRUE = RegistryKey.of(
            RegistryKeys.DAMAGE_TYPE,
            LeechMod.id("leech_true")
    );

    private LeechCombat() {
    }

    private static DamageSource trueDamage(PlayerEntity player) {
        return new DamageSource(
                player.getWorld().getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).entryOf(LEECH_TRUE),
                player,
                player
        );
    }

    public static void onHit(PlayerEntity player, LivingEntity target) {
        // Slowness II, 120 ticks. Amplifier 1 means level II.
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, LeechRules.SLOW_TICKS, LeechRules.SLOW_AMPLIFIER));

        if (target.isAlive()
                && !(target instanceof ServerPlayerEntity defender && LeechReviveHandler.isProtected(defender))) {
            LeechInventoryHealthHandler.updatePlayer(player);
            float extraTrueDamage = LeechRules.trueDamage(
                    player.getAttributeValue(EntityAttributes.GENERIC_MAX_HEALTH), target.getMaxHealth());
            LivingEntityAccessor accessor = (LivingEntityAccessor) target;
            int normalHitIFrames = target.timeUntilRegen;
            float normalHitLastDamage = accessor.leech$getLastDamageTaken();

            // Temporarily clear the just-applied normal hit i-frames so the extra true damage is not eaten.
            target.timeUntilRegen = 0;
            target.hurtTime = 0;

            target.damage(trueDamage(player), extraTrueDamage);

            // Restore an invulnerability window after the extra hit.
            // Without restoring lastDamageTaken, fast clicks can leak damage through vanilla's
            // "larger damage during i-frames" rule, making click speed equal DPS.
            target.timeUntilRegen = Math.max(target.timeUntilRegen, Math.max(normalHitIFrames, LeechRules.HIT_WINDOW));
            accessor.leech$setLastDamageTaken(
                    Math.max(accessor.leech$getLastDamageTaken(), normalHitLastDamage + extraTrueDamage)
            );
        }
    }
}
