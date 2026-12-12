package com.yuheng.leech.mixin;

import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Set;

@Mixin(EntityAttributeInstance.class)
public interface EntityAttributeInstanceAccessor {
    @Accessor("persistentModifiers")
    Set<EntityAttributeModifier> leech$getPersistentModifiers();
}
