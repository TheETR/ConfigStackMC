// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.fabric;

import io.github.configstackmc.common.StackPanel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

//#if MC >= 1.20.5
import net.minecraft.core.component.DataComponents;
//#endif

// The kind of click was renamed from ClickType to ContainerInput in 26.1; the constants stayed the same.
//#if MC >= 26.1
import net.minecraft.world.inventory.ContainerInput;
//#else
import net.minecraft.world.inventory.ClickType;
//#endif

/**
 * The settings panel as a plain 6-row chest, made only on the server: players do not need the mod.
 * Every click is handed to the {@link StackPanel} instead of moving items, and the game sends the
 * real slots back to the player afterwards.
 */
public final class PanelMenu extends ChestMenu {
    private final StackPanel panel;
    private final ServerPlayer owner;
    private final SimpleContainer icons;

    private PanelMenu(int id, Inventory inventory, SimpleContainer icons, StackPanel panel, ServerPlayer owner) {
        super(MenuType.GENERIC_9x6, id, inventory, icons, StackPanel.ROWS);
        this.panel = panel;
        this.owner = owner;
        this.icons = icons;
    }

    static void open(final StackPanel panel, final ServerPlayer player) {
        final SimpleContainer icons = new SimpleContainer(StackPanel.SIZE);
        fill(icons, panel.render());
        player.openMenu(new SimpleMenuProvider(
            (id, inventory, who) -> new PanelMenu(id, inventory, icons, panel, player),
            ConfigStackMcMod.text("ConfigStackMC")));
    }

    private static void fill(SimpleContainer icons, StackPanel.Icon[] render) {
        for (int slot = 0; slot < render.length; slot++) icons.setItem(slot, render[slot] == null ? ItemStack.EMPTY : stack(render[slot]));
    }

    private static ItemStack stack(StackPanel.Icon icon) {
        Item item = ConfigStackMcMod.item(icon.itemId);
        ItemStack stack = new ItemStack(item == null ? Items.PAPER : item, icon.count);
        //#if MC >= 1.20.5
        stack.set(DataComponents.CUSTOM_NAME, ConfigStackMcMod.text(icon.name));
        //#else
        stack.setHoverName(ConfigStackMcMod.text(icon.name));
        //#endif
        return stack;
    }

    private void handle(int slot, int button, Enum<?> type) {
        String kind = type.name();
        if (slot >= 0 && slot < StackPanel.SIZE) {
            StackPanel.Click click = StackPanel.Click.OTHER;
            if (kind.equals("PICKUP")) click = button == 1 ? StackPanel.Click.RIGHT : StackPanel.Click.LEFT;
            else if (kind.equals("QUICK_MOVE")) click = button == 1 ? StackPanel.Click.SHIFT_RIGHT : StackPanel.Click.SHIFT_LEFT;
            else if (kind.equals("THROW")) click = StackPanel.Click.DROP;
            panel.click(slot, click);
        } else if (slot >= StackPanel.SIZE && slot < slots.size()
            && (kind.equals("PICKUP") || kind.equals("QUICK_MOVE"))) {
            ItemStack own = slots.get(slot).getItem();
            if (!own.isEmpty()) panel.clickOwn(ConfigStackMcMod.idOf(own.getItem()));
        }
        fill(icons, panel.render());
        ConfigStackMcMod.resync(owner);
    }

    //#if MC >= 26.1
    @Override
    public void clicked(int slot, int button, ContainerInput type, Player player) {
        handle(slot, button, type);
    }
    //#elseif MC >= 1.17
    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        handle(slot, button, type);
    }
    //#else
    @Override
    public ItemStack clicked(int slot, int button, ClickType type, Player player) {
        handle(slot, button, type);
        return ItemStack.EMPTY;
    }
    //#endif

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
