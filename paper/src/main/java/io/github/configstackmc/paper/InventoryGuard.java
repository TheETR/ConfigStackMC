// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.paper;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Keeps what players see in sync with the server, and closes one shortcut that only exists because
 * items stack that never stack in vanilla. Works the same on every server version from 1.13.
 *
 * <p>The server always decides what a click really does, so a client that guesses wrong cannot make
 * items appear. But a client that does not know the new sizes (any client before 1.20.5, and older
 * clients joining through ViaVersion) can show wrong counts, mostly on the item under the mouse,
 * until the server's next update. After a click or drag that involves a changed item, the server
 * sends the player's whole open inventory and cursor again on the next tick.
 */
final class InventoryGuard implements Listener {
    private final Plugin plugin;
    private final Set<UUID> pending = new HashSet<>();
    private volatile Set<Material> changed = Collections.emptySet();

    InventoryGuard(Plugin plugin) {
        this.plugin = plugin;
    }

    void setChanged(Set<Material> materials) {
        changed = Collections.unmodifiableSet(new HashSet<>(materials));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void click(InventoryClickEvent event) {
        boolean involved = involves(event.getCurrentItem()) || involves(event.getCursor());
        if (!involved && event.getClick() == ClickType.NUMBER_KEY && event.getHotbarButton() >= 0) {
            involved = involves(event.getWhoClicked().getInventory().getItem(event.getHotbarButton()));
        }
        if (involved) resyncLater(event.getWhoClicked());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void drag(InventoryDragEvent event) {
        if (involves(event.getOldCursor()) || involves(event.getCursor())) resyncLater(event.getWhoClicked());
    }

    /** Closing a window puts its leftovers and the cursor back into the inventory; show the result. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void close(InventoryCloseEvent event) {
        if (!changed.isEmpty()) resyncLater(event.getPlayer());
    }

    /**
     * Tools, weapons, armor and enchanted books never stack in vanilla, so the anvil handles one at
     * a time. With a stack in the first slot it would repair, combine or enchant all of them for the
     * price of one, so it gives no result until the stack is split.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void anvil(PrepareAnvilEvent event) {
        ItemStack left = event.getInventory().getItem(0);
        if (left == null || left.getAmount() <= 1) return;
        Material type = left.getType();
        if (type.getMaxDurability() > 0 || type == Material.ENCHANTED_BOOK) event.setResult(null);
    }

    private boolean involves(ItemStack stack) {
        return stack != null && changed.contains(stack.getType());
    }

    private void resyncLater(HumanEntity who) {
        if (!(who instanceof Player)) return;
        final Player player = (Player) who;
        if (!pending.add(player.getUniqueId())) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            pending.remove(player.getUniqueId());
            if (player.isOnline()) player.updateInventory();
        });
    }
}
