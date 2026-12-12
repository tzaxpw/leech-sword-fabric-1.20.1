package com.yuheng.leech.mixin;

import com.yuheng.leech.handler.LeechReviveHandler;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerEntity.class)
abstract class ServerPlayerReviveProtectionMixin {
    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void leech$blockDamageDuringReviveProtection(DamageSource source, float amount,
                                                         CallbackInfoReturnable<Boolean> cir) {
        if (LeechReviveHandler.isProtected((ServerPlayerEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
