package com.yuheng.leech.storage;

import com.yuheng.leech.core.LeechRules;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;

public class LeechStorageState extends PersistentState {
    private static final String SAVE_ID = "leech_storage";

    private final Map<UUID, DefaultedList<ItemStack>> inventories = new HashMap<>();
    private final Map<UUID, Integer> reviveCooldownTicks = new HashMap<>();

    public static LeechStorageState get(MinecraftServer server) {
        PersistentStateManager manager = server.getOverworld().getPersistentStateManager();
        return manager.getOrCreate(LeechStorageState::fromNbt, LeechStorageState::new, SAVE_ID);
    }

    public static LeechStorageState fromNbt(NbtCompound nbt) {
        LeechStorageState state = new LeechStorageState();
        NbtCompound players = nbt.getCompound("Players");

        for (String uuidString : players.getKeys()) {
            try {
                UUID uuid = UUID.fromString(uuidString);
                DefaultedList<ItemStack> inventory = DefaultedList.ofSize(LeechRules.STORAGE_SIZE, ItemStack.EMPTY);
                Inventories.readNbt(players.getCompound(uuidString), inventory);
                state.inventories.put(uuid, inventory);
            } catch (IllegalArgumentException ignored) {
                // Ignore corrupted or old entries instead of preventing the world from loading.
            }
        }

        NbtCompound cooldowns = nbt.getCompound("ReviveCooldowns");
        for (String uuidString : cooldowns.getKeys()) {
            try {
                UUID uuid = UUID.fromString(uuidString);
                int remainingTicks = Math.min(cooldowns.getInt(uuidString),
                        LeechRules.COOLDOWN);
                if (remainingTicks > 0) {
                    state.reviveCooldownTicks.put(uuid, remainingTicks);
                }
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed UUID keys instead of preventing the world from loading.
            }
        }

        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtCompound players = new NbtCompound();

        inventories.forEach((uuid, stacks) ->
                players.put(uuid.toString(), Inventories.writeNbt(new NbtCompound(), stacks)));
        nbt.put("Players", players);

        NbtCompound cooldowns = new NbtCompound();
        reviveCooldownTicks.forEach((uuid, ticks) -> cooldowns.putInt(uuid.toString(), ticks));
        nbt.put("ReviveCooldowns", cooldowns);

        return nbt;
    }

    public DefaultedList<ItemStack> getInventory(UUID playerUuid) {
        return this.inventories.computeIfAbsent(playerUuid, uuid -> DefaultedList.ofSize(LeechRules.STORAGE_SIZE, ItemStack.EMPTY));
    }

    public int getReviveCooldownTicks(UUID playerUuid) {
        return this.reviveCooldownTicks.getOrDefault(playerUuid, 0);
    }

    public void setReviveCooldownTicks(UUID playerUuid, int ticks) {
        if (ticks > 0) {
            this.reviveCooldownTicks.put(playerUuid, ticks);
        } else {
            this.reviveCooldownTicks.remove(playerUuid);
        }
        this.markDirty();
    }

    public int tickReviveCooldown(UUID playerUuid) {
        int remainingTicks = this.getReviveCooldownTicks(playerUuid);
        if (remainingTicks <= 0) {
            return 0;
        }

        int updatedTicks = remainingTicks - 1;
        setReviveCooldownTicks(playerUuid, updatedTicks);
        return updatedTicks;
    }
}
