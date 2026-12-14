package com.yuheng.leech.mixin.reach;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.yuheng.leech.reach.LeechReach;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlayNetworkHandler.class)
abstract class ServerInteractionReachMixin {
    @Shadow public ServerPlayerEntity player;

    @ModifyExpressionValue(method = {"onPlayerInteractBlock", "onPlayerInteractEntity"}, at = @At(value = "FIELD",
            target = "Lnet/minecraft/server/network/ServerPlayNetworkHandler;MAX_BREAK_SQUARED_DISTANCE:D",
            opcode = Opcodes.GETSTATIC), require = 0)
    private double leech$extendLimit(double squaredDistance) {
        return LeechReach.extendSquared(player, squaredDistance);
    }

    @ModifyExpressionValue(method = "onPlayerInteractBlock",
            at = @At(value = "CONSTANT", args = "doubleValue=64.0"), require = 0)
    private double leech$extendBlockUseLimit(double squaredDistance) {
        return LeechReach.extendSquared(player, squaredDistance);
    }
}
