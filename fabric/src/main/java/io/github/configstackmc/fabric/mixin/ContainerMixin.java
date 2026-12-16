// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.fabric.mixin;

import io.github.configstackmc.fabric.ConfigStackMcMod;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Chests, barrels, hoppers, furnaces, shulker boxes, the ender chest, the player's inventory and
 * other containers cap a slot at 64 (99 from 1.20.5), whatever the item allows, and cut a bigger stack
 * down to that when it is put in. These classes use the game's default for that cap, so the mixin
 * gives each its own version that allows the largest configured stack size, and the item's own size
 * decides again. Containers with a smaller limit of their own (a jukebox, a bookshelf) keep it,
 * because they define the method themselves.
 */
@Mixin({SimpleContainer.class, Inventory.class, BaseContainerBlockEntity.class})
// "implements Container" tells the build that this method is the game's Container.getMaxStackSize, so it
// gets the game's real method name on versions where names are mapped.
public abstract class ContainerMixin implements Container {
    @Override
    public int getMaxStackSize() {
        return ConfigStackMcMod.containerLimit(ConfigStackMcMod.VANILLA_SLOT_LIMIT);
    }
}
