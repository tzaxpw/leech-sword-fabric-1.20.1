package com.yuheng.leech.mixin.reach;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.yuheng.leech.reach.LeechReach;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.objectweb.asm.Opcodes;

@Mixin(ServerPlayerInteractionManager.class)
abstract class ServerBlockBreakingReachMixin {
    @Shadow @Final protected ServerPlayerEntity player;

    @ModifyExpressionValue(method = "processBlockBreakingAction", at = @At(value = "FIELD",
            target = "Lnet/minecraft/server/network/ServerPlayNetworkHandler;MAX_BREAK_SQUARED_DISTANCE:D",
            opcode = Opcodes.GETSTATIC), require = 0)
    private double leech$extendLimit(double squaredDistance) {
        return LeechReach.extendSquared(player, squaredDistance);
    }
}
