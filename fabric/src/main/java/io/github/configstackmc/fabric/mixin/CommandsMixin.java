// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.fabric.mixin;

import io.github.configstackmc.fabric.ConfigStackMcMod;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds /configstack whenever the game builds its command list on Minecraft 1.14.4 to 1.18.2. Fabric
 * API's command callback changed shape twice in that range, so the game is hooked directly there.
 * From 1.19 on the mod uses Fabric API's callback instead, and this mixin does nothing.
 */
@Mixin(Commands.class)
public abstract class CommandsMixin {
    //#if MC < 1.19
    @Inject(method = "<init>", at = @At("RETURN"))
    private void configstackmc$registerCommands(CallbackInfo ci) {
        ConfigStackMcMod.registerCommands(((Commands) (Object) this).getDispatcher());
    }
    //#endif
}
