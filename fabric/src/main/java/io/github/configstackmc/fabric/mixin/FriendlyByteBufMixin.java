// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.fabric.mixin;

import io.github.configstackmc.fabric.BigCounts;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Before Minecraft 1.20.5 the game sends a stack's count as one byte, so anything above 127 arrives
 * broken. A bigger stack is sent as 127 with the real count tucked into the item's data; a game with
 * this mod puts the real count back, and a game without it simply shows 127.
 * Only used on Minecraft 1.14.4 to 1.20.4 (see the mixin list in fabric-legacy/build.gradle).
 */
@Mixin(FriendlyByteBuf.class)
public abstract class FriendlyByteBufMixin {
    //#if MC < 1.20.5
    @Inject(method = "writeItem", at = @At("HEAD"), cancellable = true)
    private void configstackmc$writeBigCount(ItemStack stack, CallbackInfoReturnable<FriendlyByteBuf> cir) {
        ItemStack small = BigCounts.forSending(stack);
        if (small != stack) cir.setReturnValue(((FriendlyByteBuf) (Object) this).writeItem(small));
    }

    @Inject(method = "readItem", at = @At("RETURN"))
    private void configstackmc$readBigCount(CallbackInfoReturnable<ItemStack> cir) {
        BigCounts.restore(cir.getReturnValue());
    }
    //#endif
}
