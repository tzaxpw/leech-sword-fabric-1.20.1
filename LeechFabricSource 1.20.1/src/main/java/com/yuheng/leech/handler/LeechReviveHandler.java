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

import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

public final class LeechReviveHandler {
    private static final int TICKS_PER_SECOND = 20;
    public static final int REVIVE_COOLDOWN_TICKS = 180 * TICKS_PER_SECOND;
    private static final int REVIVE_PROTECTION_TICKS = 5 * TICKS_PER_SECOND;
    private static final Map<ServerPlayerEntity, Integer> PROTECTION_END_TICKS = new WeakHashMap<>();
    // Negative seconds denote protection; positive seconds denote cooldown.
    private static final Map<ServerPlayerEntity, Integer> DISPLAY_SECONDS = new WeakHashMap<>();

    private LeechReviveHandler() {
    }

    public static boolean tryRevive(ServerPlayerEntity player) {
        if (!LeechUtil.hasLeechSword(player)) {
            return false;
        }

        MinecraftServer server = player.getServer();
        LeechStorageState state = LeechStorageState.get(server);
        if (state.getReviveCooldownTicks(player.getUuid()) > 0) {
            return false;
        }

        // Ensure the inventory health modifier exists before setHealth clamps the value.
        LeechInventoryHealthHandler.updatePlayer(player);
        // Restore full health, including the sword, equipment, and effect modifiers.
        player.setHealth(player.getMaxHealth());
        state.setReviveCooldownTicks(player.getUuid(), REVIVE_COOLDOWN_TICKS);
        PROTECTION_END_TICKS.put(player, server.getTicks() + REVIVE_PROTECTION_TICKS);
        showRevivalNotice(player);
        updateActionBar(player, -secondsCeil(REVIVE_PROTECTION_TICKS));
        return true;
    }

    public static boolean isProtected(ServerPlayerEntity player) {
        return protectionTicks(player) > 0;
    }

    private static int protectionTicks(ServerPlayerEntity player) {
        Integer endTick = PROTECTION_END_TICKS.get(player);
        if (endTick == null) {
            return 0;
        }
        int remainingTicks = endTick - player.getServer().getTicks();
        if (remainingTicks <= 0) {
            PROTECTION_END_TICKS.remove(player);
            return 0;
        }
        return remainingTicks;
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
            int cooldown = state.tickReviveCooldown(player.getUuid());
            int protection = protectionTicks(player);
            int display = protection > 0 ? -secondsCeil(protection)
                    : (cooldown > 0 && LeechSwordItem.isLeechSwordMainHand(player) ? secondsCeil(cooldown) : 0);
            updateActionBar(player, display);
        }
    }

    private static int secondsCeil(int ticks) {
        return (ticks + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
    }

    private static void updateActionBar(ServerPlayerEntity player, int seconds) {
        if (DISPLAY_SECONDS.getOrDefault(player, 0) == seconds) {
            return;
        }
        if (seconds == 0) {
            DISPLAY_SECONDS.remove(player);
            player.sendMessage(Text.empty(), true);
            return;
        }
        DISPLAY_SECONDS.put(player, seconds);
        Text message = seconds < 0
                ? Text.literal("Invulnerable: " + -seconds + "s").formatted(Formatting.AQUA, Formatting.BOLD)
                : Text.literal(String.format(Locale.ROOT, "Revive Cooldown: %02d:%02d", seconds / 60, seconds % 60));
        player.sendMessage(message, true);
    }
}
