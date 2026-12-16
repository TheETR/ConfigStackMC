// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.paper;

import io.github.configstackmc.common.StackConfigParser;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDropItemEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.player.PlayerAttemptPickupItemEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Minecraft 1.20.5 and newer: every item stack carries a max_stack_size component that the client
 * also understands, so the plugin writes the configured size onto stacks as they appear.
 *
 * <p>This class is only loaded on those versions. It names events and methods that older servers
 * do not have, which is why it is kept apart from the plugin class.
 */
final class ComponentApplier implements StackApplier, Listener {
    private final Plugin plugin;
    private volatile Map<Material, Integer> sizes = Collections.emptyMap();

    private ComponentApplier(Plugin plugin) {
        this.plugin = plugin;
    }

    /** Null when this server is older than 1.20.5 and has no max_stack_size component. */
    static ComponentApplier createIfSupported(Plugin plugin) {
        try {
            ItemMeta.class.getMethod("setMaxStackSize", Integer.class);
        } catch (NoSuchMethodException exception) {
            return null;
        }
        ComponentApplier applier = new ComponentApplier(plugin);
        Bukkit.getPluginManager().registerEvents(applier, plugin);
        return applier;
    }

    @Override
    public String describe() {
        return "the max_stack_size item component (Minecraft 1.20.5+)";
    }

    @Override
    public int maxStackSize() {
        return StackConfigParser.GAME_MAX_STACK_SIZE;
    }

    @Override
    public String limitReason() {
        return "Paper and Spigot allow at most " + StackConfigParser.GAME_MAX_STACK_SIZE + " items per stack.";
    }

    @Override
    public void apply(Map<Material, Integer> newSizes) {
        sizes = new HashMap<>(newSizes);
        for (Player player : Bukkit.getOnlinePlayers()) {
            normalizeInventory(player.getInventory());
            if (player.getOpenInventory() != null) normalizeInventory(player.getOpenInventory().getTopInventory());
        }
    }

    @Override
    public void restore() {
        HandlerList.unregisterAll(this);
        sizes = Collections.emptyMap();
    }

    ItemStack applyRule(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) return stack;
        Integer size = sizes.get(stack.getType());
        if (size == null) return stack;
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;
        if (meta.hasMaxStackSize() && meta.getMaxStackSize() == size) return stack;
        ItemStack copy = stack.clone();
        ItemMeta copyMeta = copy.getItemMeta();
        try {
            copyMeta.setMaxStackSize(size);
            copy.setItemMeta(copyMeta);
            return copy;
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("Paper rejected max_stack_size " + size + " for "
                + stack.getType().getKey() + ": " + ex.getMessage());
            return stack;
        }
    }

    void normalizeInventory(Inventory inv) {
        if (inv == null) return;
        ItemStack[] contents = inv.getContents();
        boolean changed = false;
        for (int i = 0; i < contents.length; i++) {
            ItemStack after = applyRule(contents[i]);
            if (after != contents[i]) {
                contents[i] = after;
                changed = true;
            }
        }
        if (changed) inv.setContents(contents);
    }

    private void normalizeLater(Inventory inv) {
        Bukkit.getScheduler().runTask(plugin, () -> normalizeInventory(inv));
    }

    @EventHandler public void join(PlayerJoinEvent e) { normalizeLater(e.getPlayer().getInventory()); }
    @EventHandler public void open(InventoryOpenEvent e) { normalizeLater(e.getInventory()); normalizeLater(e.getPlayer().getInventory()); }
    @EventHandler public void click(InventoryClickEvent e) { normalizeLater(e.getInventory()); normalizeLater(e.getWhoClicked().getInventory()); }
    @EventHandler public void drag(InventoryDragEvent e) { normalizeLater(e.getInventory()); }
    @EventHandler public void creative(InventoryCreativeEvent e) { e.setCursor(applyRule(e.getCursor())); normalizeLater(e.getWhoClicked().getInventory()); }
    @EventHandler public void craftPrepare(PrepareItemCraftEvent e) { e.getInventory().setResult(applyRule(e.getInventory().getResult())); }
    @EventHandler public void craft(CraftItemEvent e) { e.setCurrentItem(applyRule(e.getCurrentItem())); }
    @EventHandler public void anvil(PrepareAnvilEvent e) { e.setResult(applyRule(e.getResult())); }
    @EventHandler public void smith(PrepareSmithingEvent e) { e.setResult(applyRule(e.getResult())); }
    @EventHandler public void furnace(FurnaceExtractEvent e) { normalizeLater(e.getPlayer().getInventory()); }
    @EventHandler public void pickup(EntityPickupItemEvent e) { e.getItem().setItemStack(applyRule(e.getItem().getItemStack())); }
    @EventHandler public void attempt(PlayerAttemptPickupItemEvent e) { e.getItem().setItemStack(applyRule(e.getItem().getItemStack())); }
    @EventHandler public void drop(PlayerDropItemEvent e) { e.getItemDrop().setItemStack(applyRule(e.getItemDrop().getItemStack())); }
    @EventHandler public void entityDrop(EntityDropItemEvent e) { e.getItemDrop().setItemStack(applyRule(e.getItemDrop().getItemStack())); }
    @EventHandler public void blockDrop(BlockDropItemEvent e) { e.getItems().forEach(i -> i.setItemStack(applyRule(i.getItemStack()))); }
    @EventHandler public void move(InventoryMoveItemEvent e) { e.setItem(applyRule(e.getItem())); }
    @EventHandler public void loot(LootGenerateEvent e) { e.getLoot().replaceAll(this::applyRule); }
    @EventHandler public void death(EntityDeathEvent e) { e.getDrops().replaceAll(this::applyRule); }
}
