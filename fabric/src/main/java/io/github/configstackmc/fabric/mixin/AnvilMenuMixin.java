// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.fabric.mixin;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * In vanilla, tools, weapons, armor and enchanted books never stack, so the anvil handles one at a
 * time. Once the config lets them stack, the anvil would repair, combine or enchant a whole stack
 * for the price of one. The anvil therefore gives no result while such a stack sits in its first
 * slot; one item at a time works as usual.
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
    @Inject(method = "createResult", at = @At("RETURN"))
    private void configstackmc$oneAtATime(CallbackInfo ci) {
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        ItemStack left = menu.getSlot(0).getItem();
        if (left.getCount() > 1 && (left.isDamageableItem() || left.getItem() == Items.ENCHANTED_BOOK)) {
            menu.getSlot(2).set(ItemStack.EMPTY);
        }
    }
}
