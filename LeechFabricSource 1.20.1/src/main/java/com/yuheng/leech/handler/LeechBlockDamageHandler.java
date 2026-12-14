package com.yuheng.leech.handler;

import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.player.PlayerEntity;

public final class LeechBlockDamageHandler {
    private static boolean reentryBypass = false;

    private LeechBlockDamageHandler() {
    }

    public static void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (reentryBypass || amount <= 0 || !(entity instanceof PlayerEntity player)
                    || !player.isUsingItem() || !LeechSwordItem.isLeechSwordActiveItem(player)) {
                return true;
            }

            try {
                reentryBypass = true;
                entity.damage(source, amount * LeechRules.DAMAGE_TAKEN);
            } finally {
                reentryBypass = false;
            }

            // Cancel the original hit; the call above reapplies 35% of its damage.
            return false;
        });
    }
}
