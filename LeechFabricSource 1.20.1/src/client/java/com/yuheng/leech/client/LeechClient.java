package com.yuheng.leech.client;

import com.yuheng.leech.LeechMod;
import com.yuheng.leech.item.LeechSwordItem;
import com.yuheng.leech.net.LeechPackets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class LeechClient implements ClientModInitializer {
    private static KeyBinding summonSwordKey;
    private static KeyBinding openStorageKey;

    @Override
    public void onInitializeClient() {
        summonSwordKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.leech.summon_sword",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_N,
                "category.leech"
        ));

        openStorageKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.leech.open_storage",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "category.leech"
        ));

        // Resolve the blocking model per rendered entity/stack.
        // This also lets other players see the correct blocking model.
        FabricModelPredicateProviderRegistry.register(
                LeechMod.LEECH_SWORD,
                LeechMod.id("blocking"),
                (stack, world, entity, seed) ->
                        entity != null
                                && entity.isUsingItem()
                                && entity.getActiveItem() == stack
                                && stack.getItem() instanceof LeechSwordItem
                                ? 1.0F
                                : 0.0F
        );

        ClientPlayNetworking.registerGlobalReceiver(LeechPackets.AIR_JUMP_APPLIED,
                (client, handler, buf, responseSender) -> client.execute(() -> {
                    // Ignore confirmations that arrive after jump was released,
                    // the sword was put away, or the player landed.
                    if (!canAirJump(client)) {
                        return;
                    }

                    applyAirJump(client);
                })
        );

        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
    }

    private void onClientTick(MinecraftClient client) {
        if (client.player == null || client.world == null || client.currentScreen != null) {
            return;
        }

        while (summonSwordKey.wasPressed()) {
            ClientPlayNetworking.send(LeechPackets.SUMMON_SWORD, PacketByteBufs.empty());
        }

        while (openStorageKey.wasPressed()) {
            ClientPlayNetworking.send(LeechPackets.OPEN_STORAGE, PacketByteBufs.empty());
        }

        // Reuse vanilla jump key for the air-jump mechanism.
        // Apply locally every tick instead of waiting for the round trip, so
        // upward motion remains continuous even while slowed by cobwebs.
        if (canAirJump(client)) {
            applyAirJump(client);
            ClientPlayNetworking.send(LeechPackets.AIR_JUMP, PacketByteBufs.empty());
        }
    }

    private static boolean canAirJump(MinecraftClient client) {
        return client.player != null && client.world != null && client.currentScreen == null
                && client.options.jumpKey.isPressed()
                && !client.player.isOnGround()
                && LeechSwordItem.isLeechSwordMainHand(client.player);
    }

    private static void applyAirJump(MinecraftClient client) {
        Vec3d velocity = client.player.getVelocity();
        client.player.setVelocity(velocity.x, LeechPackets.AIR_JUMP_UPWARD_SPEED, velocity.z);
        client.player.fallDistance = 0.0F;
    }
}
