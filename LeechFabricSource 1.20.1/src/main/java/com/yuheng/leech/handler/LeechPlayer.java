package com.yuheng.leech.handler;

import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

public final class LeechPlayer {
    private LeechPlayer() {
    }

    public static boolean hasLeechSword(PlayerEntity player) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.size(); i++) {
            if (inventory.getStack(i).getItem() instanceof LeechSwordItem) {
                return true;
            }
        }
        return false;
    }

    public static void applyAirJump(PlayerEntity player) {
        Vec3d velocity = player.getVelocity();
        player.setVelocity(velocity.x, LeechRules.UPWARD_SPEED, velocity.z);
        player.fallDistance = 0;
    }
}
