package com.yuheng.leech.handler;

import com.yuheng.leech.item.LeechSwordItem;
import com.yuheng.leech.storage.LeechStorageState;
import com.yuheng.leech.util.LeechUtil;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class LeechReviveHandler {
    public static final int REVIVE_COOLDOWN_TICKS = 5 * 60 * 20;
    private static final Set<UUID> VISIBLE_ACTION_BARS = new HashSet<>();

    private LeechReviveHandler() {
    }

    public static boolean tryRevive(ServerPlayerEntity player) {
        if (!LeechUtil.hasLeechSword(player)) {
            return false;
        }

        LeechStorageState state = LeechStorageState.get(player.getServer());
        if (state.getReviveCooldownTicks(player.getUuid()) > 0) {
            return false;
        }

        // Ensure the inventory health modifier exists before setHealth clamps the value.
        LeechInventoryHealthHandler.updatePlayer(player);
        // Restore full health, including the sword, equipment, and effect modifiers.
        player.setHealth(player.getMaxHealth());
        state.setReviveCooldownTicks(player.getUuid(), REVIVE_COOLDOWN_TICKS);
        showRevivalNotice(player);

        if (LeechSwordItem.isLeechSwordMainHand(player)) {
            showCooldown(player, REVIVE_COOLDOWN_TICKS);
        }
        return true;
    }

    private static void showRevivalNotice(ServerPlayerEntity player) {
        // Use the smaller vanilla subtitle below the crosshair, with no large title.
        // 2 ticks in + 30 ticks visible + 8 ticks out = 2 seconds at 20 TPS.
        player.networkHandler.sendPacket(new TitleFadeS2CPacket(2, 30, 8));
        player.networkHandler.sendPacket(new SubtitleS2CPacket(
                Text.literal("REVIVED!").formatted(Formatting.GOLD, Formatting.BOLD)));
        player.networkHandler.sendPacket(new TitleS2CPacket(Text.empty()));
        player.playSound(SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 1.0F, 1.0F);
    }

    public static void tick(MinecraftServer server) {
        LeechStorageState state = LeechStorageState.get(server);

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            UUID playerUuid = player.getUuid();
            int remainingTicks = state.tickReviveCooldown(playerUuid);
            boolean shouldShow = remainingTicks > 0 && LeechSwordItem.isLeechSwordMainHand(player);

            if (shouldShow) {
                if (!VISIBLE_ACTION_BARS.contains(playerUuid) || remainingTicks % 20 == 0) {
                    showCooldown(player, remainingTicks);
                }
            } else if (VISIBLE_ACTION_BARS.remove(playerUuid)) {
                player.sendMessage(Text.empty(), true);
            }
        }
    }

    private static void showCooldown(ServerPlayerEntity player, int remainingTicks) {
        int totalSeconds = (remainingTicks + 19) / 20;
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        String message = String.format(Locale.ROOT, "Revive Cooldown: %02d:%02d", minutes, seconds);

        player.sendMessage(Text.literal(message), true);
        VISIBLE_ACTION_BARS.add(player.getUuid());
    }
}
