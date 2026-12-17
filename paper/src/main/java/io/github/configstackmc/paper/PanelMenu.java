// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.paper;

import io.github.configstackmc.common.StackPanel;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

import java.util.Map;

/**
 * Shows a {@link StackPanel} as a chest. Every click is cancelled and handed to the panel, so the
 * icons never leave the chest, and the chest is drawn again from the config afterwards.
 */
final class PanelMenu implements InventoryHolder {
    private final StackPanel panel;
    private final Player player;
    private final Map<String, Material> materials;
    private Inventory inventory;
    private String title;
    private boolean open;

    private PanelMenu(StackPanel panel, Player player, Map<String, Material> materials) {
        this.panel = panel;
        this.player = player;
        this.materials = materials;
    }

    static void open(StackPanel panel, Player player, Map<String, Material> materials) {
        new PanelMenu(panel, player, materials).show();
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    private void show() {
        StackPanel.Icon[] icons = panel.render();
        if (inventory == null || !panel.title().equals(title)) {
            title = panel.title();
            inventory = Bukkit.createInventory(this, StackPanel.SIZE, title);
            fill(icons);
            player.openInventory(inventory);
            open = true;
        } else {
            fill(icons);
        }
    }

    private void fill(StackPanel.Icon[] icons) {
        for (int slot = 0; slot < icons.length; slot++) inventory.setItem(slot, icons[slot] == null ? null : stack(icons[slot]));
    }

    private ItemStack stack(StackPanel.Icon icon) {
        Material material = materials.get(icon.itemId);
        if (material == null) material = Material.PAPER;
        ItemStack stack = new ItemStack(material, icon.count);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(icon.name);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    /** One listener for every open panel. */
    static final class Events implements Listener {
        private final Plugin plugin;

        Events(Plugin plugin) {
            this.plugin = plugin;
        }

        @EventHandler(priority = EventPriority.LOWEST)
        public void click(InventoryClickEvent event) {
            // getInventory() is the chest on top; InventoryView changed from a class to an interface in 1.21, so it is avoided.
            InventoryHolder holder = event.getInventory().getHolder();
            if (!(holder instanceof PanelMenu)) return;
            event.setCancelled(true);
            final PanelMenu menu = (PanelMenu) holder;
            int raw = event.getRawSlot();
            if (raw < 0) return;
            if (raw < StackPanel.SIZE) {
                menu.panel.click(raw, kind(event.getClick()));
            } else {
                ItemStack item = event.getCurrentItem();
                if (item == null || item.getType() == Material.AIR) return;
                menu.panel.clickOwn(ItemNames.id(item.getType()));
            }
            // Draw again on the next tick, after the server has undone the cancelled click on the client.
            Bukkit.getScheduler().runTask(plugin, new Runnable() {
                @Override
                public void run() {
                    if (menu.open) menu.show();
                }
            });
        }

        @EventHandler(priority = EventPriority.LOWEST)
        public void drag(InventoryDragEvent event) {
            if (event.getInventory().getHolder() instanceof PanelMenu) event.setCancelled(true);
        }

        @EventHandler
        public void close(InventoryCloseEvent event) {
            InventoryHolder holder = event.getInventory().getHolder();
            if (holder instanceof PanelMenu && ((PanelMenu) holder).inventory == event.getInventory()) ((PanelMenu) holder).open = false;
        }

        private static StackPanel.Click kind(ClickType click) {
            switch (click) {
                case LEFT: return StackPanel.Click.LEFT;
                case RIGHT: return StackPanel.Click.RIGHT;
                case SHIFT_LEFT: return StackPanel.Click.SHIFT_LEFT;
                case SHIFT_RIGHT: return StackPanel.Click.SHIFT_RIGHT;
                case DROP: case CONTROL_DROP: return StackPanel.Click.DROP;
                default: return StackPanel.Click.OTHER;
            }
        }
    }
}
