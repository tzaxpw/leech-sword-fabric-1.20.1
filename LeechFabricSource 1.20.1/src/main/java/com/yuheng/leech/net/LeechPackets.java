package com.yuheng.leech.net;

import com.yuheng.leech.LeechMod;
import com.yuheng.leech.item.LeechSwordItem;
import com.yuheng.leech.storage.LeechPersistentInventory;
import com.yuheng.leech.storage.LeechStorageState;
import com.yuheng.leech.util.LeechUtil;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public final class LeechPackets {
    public static final Identifier AIR_JUMP = LeechMod.id("air_jump");
    public static final Identifier AIR_JUMP_APPLIED = LeechMod.id("air_jump_applied");
    public static final Identifier SUMMON_SWORD = LeechMod.id("summon_sword");
    public static final Identifier OPEN_STORAGE = LeechMod.id("open_storage");

    // Match the old three-tick cycle's average Y speed: 0.42, 0.3332, 0.248136.
    // Apply every tick without a cooldown, so cobwebs cannot pull the player
    // down between boosts. Client and server share this value.
    public static final double AIR_JUMP_UPWARD_SPEED = 0.3337786666666667D;

    private LeechPackets() {
    }

    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(AIR_JUMP, (server, player, handler, buf, responseSender) ->
                server.execute(() -> handleAirJump(player))
        );

        ServerPlayNetworking.registerGlobalReceiver(SUMMON_SWORD, (server, player, handler, buf, responseSender) ->
                server.execute(() -> handleSummonSword(player))
        );

        ServerPlayNetworking.registerGlobalReceiver(OPEN_STORAGE, (server, player, handler, buf, responseSender) ->
                server.execute(() -> handleOpenStorage(player))
        );
    }

    private static void handleAirJump(ServerPlayerEntity player) {
        if (!LeechSwordItem.isLeechSwordMainHand(player)) {
            return;
        }
        if (player.isOnGround()) {
            return;
        }
        Vec3d velocity = player.getVelocity();
        player.setVelocity(velocity.x, AIR_JUMP_UPWARD_SPEED, velocity.z);
        player.fallDistance = 0.0F;
        // Confirm only the vertical jump. A full velocity packet would replace
        // the client's horizontal movement with the server's stale X/Z values.
        ServerPlayNetworking.send(player, AIR_JUMP_APPLIED, PacketByteBufs.empty());
    }

    private static void handleSummonSword(ServerPlayerEntity player) {
        if (LeechUtil.hasLeechSword(player)) {
            return;
        }

        ItemStack stack = LeechSwordItem.createDefaultStack();
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }

    private static void handleOpenStorage(ServerPlayerEntity player) {
        if (!LeechSwordItem.isLeechSwordMainHand(player)) {
            return;
        }

        LeechStorageState state = LeechStorageState.get(player.getServer());
        LeechPersistentInventory inventory = new LeechPersistentInventory(state.getInventory(player.getUuid()), state);

        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, playerInventory, playerEntity) -> GenericContainerScreenHandler.createGeneric9x6(syncId, playerInventory, inventory),
                Text.translatable("container.leech.storage")
        ));
    }
}
