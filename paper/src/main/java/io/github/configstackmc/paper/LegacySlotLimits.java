// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.paper;

import io.github.configstackmc.common.StackConfigParser;
import org.bukkit.Bukkit;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;

/**
 * Lets slots hold more than 64 on servers before Minecraft 1.20.5.
 *
 * <p>Those servers stop every inventory at 64 per slot, whatever the item allows. The Bukkit API can
 * raise that per inventory, up to 127, because the game saves and sends a stack count in one byte.
 * This raises an inventory to the largest configured size as soon as it is used: when a player joins,
 * opens it, or a hopper moves items into or out of it. Inventories with their own smaller limit (a
 * beacon, a brewing stand's fuel slot) are left alone, and the items themselves still decide how many
 * of them fit, so this changes nothing for items that keep their vanilla size.
 */
final class LegacySlotLimits implements Listener {
    private volatile int limit = StackConfigParser.LEGACY_MAX_STACK_SIZE;

    static LegacySlotLimits register(Plugin plugin) {
        LegacySlotLimits limits = new LegacySlotLimits();
        Bukkit.getPluginManager().registerEvents(limits, plugin);
        return limits;
    }

    /** Sets the largest configured stack size; slots are raised to it, never above 127. */
    void setLargest(int largest) {
        limit = Math.max(StackConfigParser.LEGACY_MAX_STACK_SIZE, Math.min(largest, StackConfigParser.LEGACY_BYTE_MAX_STACK_SIZE));
        for (Player player : Bukkit.getOnlinePlayers()) {
            raise(player.getInventory());
            raise(player.getEnderChest());
            raise(player.getOpenInventory().getTopInventory());
        }
    }

    private void raise(Inventory inventory) {
        if (inventory == null) return;
        int current = inventory.getMaxStackSize();
        // 64 is the game's normal limit. Anything else is an inventory's own rule, which stays.
        if (current >= StackConfigParser.LEGACY_MAX_STACK_SIZE && current < limit) {
            try {
                inventory.setMaxStackSize(limit);
            } catch (RuntimeException | LinkageError ignored) {
                // Some plugin-made inventories refuse the change; they keep 64.
            }
        }
    }

    private void raisePlayer(HumanEntity player) {
        raise(player.getInventory());
        raise(player.getEnderChest());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void join(PlayerJoinEvent event) { raisePlayer(event.getPlayer()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void respawn(PlayerRespawnEvent event) { raisePlayer(event.getPlayer()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void world(PlayerChangedWorldEvent event) { raisePlayer(event.getPlayer()); }

    @EventHandler(priority = EventPriority.LOWEST)
    public void open(InventoryOpenEvent event) {
        raise(event.getInventory());
        raisePlayer(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void move(InventoryMoveItemEvent event) {
        raise(event.getSource());
        raise(event.getDestination());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void pickup(InventoryPickupItemEvent event) { raise(event.getInventory()); }
}
