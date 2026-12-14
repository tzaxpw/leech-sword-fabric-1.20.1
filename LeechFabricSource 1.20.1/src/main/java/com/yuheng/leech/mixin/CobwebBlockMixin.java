package com.yuheng.leech.mixin;

import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.item.LeechSwordItem;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractBlock.AbstractBlockState.class)
public abstract class CobwebBlockMixin {
    @Inject(method = "calcBlockBreakingDelta", at = @At("HEAD"), cancellable = true)
    private void leech$breakCobwebInTwoTicks(PlayerEntity player, BlockView world, BlockPos pos,
                                            CallbackInfoReturnable<Float> cir) {
        BlockState state = (BlockState) (Object) this;
        if (state.isOf(Blocks.COBWEB) && LeechSwordItem.isLeechSwordMainHand(player)) {
            // Two progress updates = 0.1 seconds at 20 TPS, including while airborne.
            // Cobweb collisions and all other blocks retain their normal behavior.
            cir.setReturnValue(LeechRules.COBWEB_PROGRESS);
        }
    }
}
