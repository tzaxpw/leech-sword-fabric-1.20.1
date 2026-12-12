package com.yuheng.leech.mixin.reach;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.yuheng.leech.reach.LeechReach;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
abstract class GameRendererReachMixin {
    @Shadow @Final private MinecraftClient client;

    @Unique
    private PlayerEntity leech$getReachPlayer() {
        return client.getCameraEntity() == client.player ? client.player : null;
    }

    @ModifyExpressionValue(method = "updateTargetedEntity",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/network/ClientPlayerInteractionManager;getReachDistance()F"),
            require = 0)
    private float leech$extendBlockRay(float distance) {
        return (float) LeechReach.extend(leech$getReachPlayer(), distance);
    }

    // Consume the existing survival entity cutoff, in square blocks.
    @ModifyExpressionValue(method = "updateTargetedEntity",
            at = @At(value = "CONSTANT", args = "doubleValue=9.0"), require = 0)
    private double leech$extendSurvivalEntityLimit(double squaredDistance) {
        return LeechReach.extendSquared(leech$getReachPlayer(), squaredDistance);
    }

    @ModifyExpressionValue(method = "updateTargetedEntity",
            at = @At(value = "CONSTANT", args = "doubleValue=6.0"), require = 0)
    private double leech$extendCreativeEntityRay(double distance) {
        return LeechReach.extend(leech$getReachPlayer(), distance);
    }
}
