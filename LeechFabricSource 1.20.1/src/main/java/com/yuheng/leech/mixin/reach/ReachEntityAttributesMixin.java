package com.yuheng.leech.mixin.reach;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.yuheng.leech.reach.LeechReach;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.jamieswhiteshirt.reachentityattributes.ReachEntityAttributes", remap = false)
abstract class ReachEntityAttributesMixin {
    // The squared API calls these linear methods, so it inherits the bonus once.
    @ModifyReturnValue(method = {"getReachDistance", "getAttackRange"}, at = @At("RETURN"), remap = false)
    private static double leech$extendComputedDistance(double distance, LivingEntity entity) {
        if (entity instanceof PlayerEntity player) {
            return LeechReach.extend(player, distance);
        }
        return distance;
    }
}
