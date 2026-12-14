package com.yuheng.leech.mixin;

import com.yuheng.leech.handler.LeechInventoryHealthHandler;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(EntityAttributeInstance.class)
abstract class HealthFloorMixin {
    // After all multipliers (even a zero factor), before the attribute's own cap.
    @ModifyArg(method = "computeValue", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/attribute/EntityAttribute;clamp(D)D"), index = 0)
    private double leech$floorMaxHealth(double value) {
        return LeechInventoryHealthHandler.applyFloor((EntityAttributeInstance) (Object) this, value);
    }
}
