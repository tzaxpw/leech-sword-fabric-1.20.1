package com.yuheng.leech.item;

import com.yuheng.leech.core.LeechRules;
import net.minecraft.item.Items;
import net.minecraft.item.ToolMaterial;
import net.minecraft.recipe.Ingredient;

public class LeechToolMaterial implements ToolMaterial {
    public static final LeechToolMaterial INSTANCE = new LeechToolMaterial();

    @Override
    public int getDurability() {
        return LeechRules.DURABILITY;
    }

    @Override
    public float getMiningSpeedMultiplier() {
        return LeechRules.MINING_SPEED;
    }

    @Override
    public float getAttackDamage() {
        return 0.0F;
    }

    @Override
    public int getMiningLevel() {
        return LeechRules.MINING_LEVEL;
    }

    @Override
    public int getEnchantability() {
        return LeechRules.ENCHANTABILITY;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.ofItems(Items.NETHERITE_INGOT);
    }
}
