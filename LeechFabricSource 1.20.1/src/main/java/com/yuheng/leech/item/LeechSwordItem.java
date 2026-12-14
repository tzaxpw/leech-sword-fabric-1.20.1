package com.yuheng.leech.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.yuheng.leech.LeechMod;
import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.handler.LeechCombat;
import com.yuheng.leech.handler.LeechInventoryHealthHandler;
import java.util.UUID;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class LeechSwordItem extends PickaxeItem {
    private static final UUID ATTACK_DAMAGE_UUID = UUID.fromString("000000b3-0000-000e-0000-0c8e000010e3");
    private static final UUID ATTACK_SPEED_UUID = UUID.fromString("00000034-0000-10f5-0000-0d2f00000805");
    private static final UUID MOVEMENT_SPEED_UUID = UUID.fromString("00001d0b-0000-0017-0000-00ea0000096c");
    private static final UUID KNOCKBACK_RESISTANCE_UUID = UUID.fromString("0000228a-0000-005b-0000-15bf00000bb9");

    private final Multimap<EntityAttribute, EntityAttributeModifier> mainHandAttributeModifiers;

    public LeechSwordItem(Settings settings) {
        // This item intentionally extends PickaxeItem, not SwordItem.
        // That preserves the old mod behavior: pickaxe-like tool logic and no vanilla sword sweep attack.
        super(LeechToolMaterial.INSTANCE, 0, 0.0F, settings);

        this.mainHandAttributeModifiers = ImmutableMultimap.of(
                EntityAttributes.GENERIC_ATTACK_DAMAGE, bonus(ATTACK_DAMAGE_UUID, "generic.attack_damage", LeechRules.DAMAGE),
                EntityAttributes.GENERIC_ATTACK_SPEED, bonus(ATTACK_SPEED_UUID, "generic.attack_speed", LeechRules.ATTACK_SPEED),
                EntityAttributes.GENERIC_MOVEMENT_SPEED, bonus(MOVEMENT_SPEED_UUID, "generic.movement_speed", LeechRules.SPEED),
                EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, bonus(KNOCKBACK_RESISTANCE_UUID,
                        "generic.knockback_resistance", LeechRules.KNOCKBACK_RESISTANCE));
    }

    private static EntityAttributeModifier bonus(UUID id, String name, double value) {
        return new EntityAttributeModifier(id, name, value, EntityAttributeModifier.Operation.ADDITION);
    }

    public static ItemStack createDefaultStack() {
        ItemStack stack = new ItemStack(LeechMod.LEECH_SWORD);
        ensureNativeNbt(stack);
        return stack;
    }

    public static void ensureNativeNbt(ItemStack stack) {
        NbtCompound nbt = stack.getOrCreateNbt();
        if (!nbt.getBoolean("Unbreakable")) nbt.putBoolean("Unbreakable", true);
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return false;
    }

    @Override
    public Multimap<EntityAttribute, EntityAttributeModifier> getAttributeModifiers(EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) {
            return this.mainHandAttributeModifiers;
        }
        return super.getAttributeModifiers(slot);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);

        // Keep right-click held so the custom blocking damage handler can detect it.
        user.setCurrentHand(hand);

        if (!world.isClient) {
            ensureNativeNbt(stack);

            // Refresh first so the final attribute includes this sword's bonus,
            // including on the first use after picking it up or changing base HP.
            LeechInventoryHealthHandler.updatePlayer(user);
            user.heal(LeechRules.healing(user.getAttributeValue(EntityAttributes.GENERIC_MAX_HEALTH)));
            user.fallDistance = 0.0F;

            // Right-click cleanse list, including Levitation.
            user.removeStatusEffect(StatusEffects.SLOWNESS);
            user.removeStatusEffect(StatusEffects.NAUSEA);
            user.removeStatusEffect(StatusEffects.DARKNESS);
            user.removeStatusEffect(StatusEffects.BLINDNESS);
            user.removeStatusEffect(StatusEffects.SLOW_FALLING);
            user.removeStatusEffect(StatusEffects.MINING_FATIGUE);
            user.removeStatusEffect(StatusEffects.UNLUCK);
            user.removeStatusEffect(StatusEffects.WEAKNESS);
            user.removeStatusEffect(StatusEffects.LEVITATION);
        }

        return TypedActionResult.consume(stack);
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        // Use vanilla BLOCK arm pose so the third-person right arm naturally
        // crosses the chest instead of rotating only the item model.
        return UseAction.BLOCK;
    }

    @Override
    public int getMaxUseTime(ItemStack stack) {
        return LeechRules.USE_TICKS;
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.getWorld().isClient && attacker instanceof PlayerEntity player) {
            ensureNativeNbt(stack);

            LeechCombat.onHit(player, target);
        }

        // Do not call super.postHit(), because the item is intended to behave like Unbreakable:1b.
        return true;
    }

    @Override
    public boolean postMine(ItemStack stack, World world, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!world.isClient) {
            ensureNativeNbt(stack);
        }
        // Do not call super.postMine(), because vanilla tools would consume durability on blocks.
        return true;
    }

    @Override
    public float getMiningSpeedMultiplier(ItemStack stack, BlockState state) {
        // Old mod behavior: fixed high mining speed on every block.
        // 8.0F matches diamond pickaxe / diamond shovel speed.
        return state.isAir() ? 1.0F : LeechToolMaterial.INSTANCE.getMiningSpeedMultiplier();
    }

    @Override
    public boolean isSuitableFor(BlockState state) {
        // Old mod behavior: can harvest every block. The material mining level is netherite-level.
        return true;
    }

    public static boolean isLeechSwordMainHand(PlayerEntity player) {
        return player.getMainHandStack().getItem() instanceof LeechSwordItem;
    }

    public static boolean isLeechSwordActiveItem(PlayerEntity player) {
        return player.getActiveItem().getItem() instanceof LeechSwordItem;
    }
}
