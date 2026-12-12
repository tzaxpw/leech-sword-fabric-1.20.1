package com.yuheng.leech.mixin;

import com.yuheng.leech.handler.LeechInventoryHealthHandler;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayerEntity.class)
abstract class ServerPlayerHealthLoadMixin {
    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void leech$restoreSavedHealth(NbtCompound nbt, CallbackInfo ci) {
        LeechInventoryHealthHandler.onPlayerDataLoaded((ServerPlayerEntity) (Object) this, nbt);
    }
}
