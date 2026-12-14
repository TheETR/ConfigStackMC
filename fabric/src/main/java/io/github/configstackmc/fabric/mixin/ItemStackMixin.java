// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.fabric.mixin;

import io.github.configstackmc.fabric.ConfigStackMcMod;
//#if MC >= 26.1
import net.minecraft.core.component.DataComponents;
//#endif
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    //#if MC >= 26.1
    // From 26.1 on, ItemStack no longer has getMaxStackSize itself: it inherits the method from the
    // ItemInstance interface, which reads the max_stack_size component. The mixin gives ItemStack its
    // own version that returns the configured size and otherwise does what the interface does.
    public int getMaxStackSize() {
        ItemStack stack = (ItemStack) (Object) this;
        Integer size = ConfigStackMcMod.sizeFor(stack.getItem());
        return size != null ? size : stack.getOrDefault(DataComponents.MAX_STACK_SIZE, 1);
    }
    //#else
    @Inject(method = "getMaxStackSize", at = @At("HEAD"), cancellable = true)
    private void configstackmc$getMaxStackSize(CallbackInfoReturnable<Integer> cir) {
        Integer size = ConfigStackMcMod.sizeFor(((ItemStack) (Object) this).getItem());
        if (size != null) cir.setReturnValue(size);
    }
    //#endif
}
