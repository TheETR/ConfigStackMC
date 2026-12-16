// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.fabric.mixin;

// The whole class only exists from 1.20.5 on: older versions have no such check, and the oldest
// have no ExtraCodecs at all.
//#if MC >= 1.20.5
import com.mojang.serialization.Codec;
import io.github.configstackmc.common.StackConfigParser;
import net.minecraft.util.ExtraCodecs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * From Minecraft 1.20.5 a saved stack count, and the max_stack_size item component, must be 1 to 99,
 * and a world with a bigger stack fails to save. Every such check is built as {@code intRange(1, 99)},
 * so that one call is widened to the mod's limit. Only used from 1.20.5 on.
 */
@Mixin(ExtraCodecs.class)
public abstract class ExtraCodecsMixin {
    @Inject(method = "intRange", at = @At("HEAD"), cancellable = true)
    private static void configstackmc$widenStackRange(int min, int max, CallbackInfoReturnable<Codec<Integer>> cir) {
        if (min == 1 && max == StackConfigParser.GAME_MAX_STACK_SIZE) {
            cir.setReturnValue(ExtraCodecs.intRange(1, StackConfigParser.HARD_MAX_STACK_SIZE));
        }
    }
}
//#endif
