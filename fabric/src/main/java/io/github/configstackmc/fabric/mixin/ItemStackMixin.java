// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.fabric.mixin;

import io.github.configstackmc.fabric.ConfigStackMcMod;
//#if MC >= 26.1
import net.minecraft.core.component.DataComponents;
//#endif
//#if MC < 1.20.5
import io.github.configstackmc.common.StackConfigParser;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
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

    //#if MC < 1.20.5
    // Before 1.20.5 the game saves a stack's count as one byte, so 128 and up would come back wrong.
    // A bigger count is saved as a whole number instead, and read back as one.
    @Shadow private int count;

    @Inject(method = "save", at = @At("RETURN"))
    private void configstackmc$saveBigCount(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        if (count > StackConfigParser.LEGACY_BYTE_MAX_STACK_SIZE) tag.putInt("Count", count);
    }

    @Inject(method = "<init>(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("RETURN"))
    private void configstackmc$loadBigCount(CompoundTag tag, CallbackInfo ci) {
        // 3 is the type of a whole-number tag; a normal save holds a byte (type 1) instead.
        if (tag.contains("Count", 3)) {
            int saved = tag.getInt("Count");
            if (saved > 0 && saved <= StackConfigParser.HARD_MAX_STACK_SIZE) {
                ((ItemStack) (Object) this).setCount(saved);
            }
        }
    }
    //#endif
}
