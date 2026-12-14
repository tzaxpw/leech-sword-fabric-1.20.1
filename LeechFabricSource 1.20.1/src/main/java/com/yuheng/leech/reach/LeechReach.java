package com.yuheng.leech.reach;

import com.yuheng.leech.item.LeechSwordItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import static com.yuheng.leech.core.LeechRules.EXTRA_RANGE;

/** Minecraft 1.20.1 reach compatibility. Replace this and the reach mixins with
 * native interaction range attributes when porting to 1.20.5 or newer. */
public final class LeechReach {


    private LeechReach() {
    }

    public static double extend(PlayerEntity player, double existingDistance) {
        return isEnabled(player) ? existingDistance + EXTRA_RANGE : existingDistance;
    }

    public static double extendSquared(PlayerEntity player, double existingSquared) {
        return isEnabled(player) ? MathHelper.square(Math.sqrt(existingSquared) + EXTRA_RANGE) : existingSquared;
    }

    private static boolean isEnabled(PlayerEntity player) {
        return player != null && !player.isSpectator() && LeechSwordItem.isLeechSwordMainHand(player);
    }
}
