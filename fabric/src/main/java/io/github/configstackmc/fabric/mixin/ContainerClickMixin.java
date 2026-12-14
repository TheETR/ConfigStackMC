// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.fabric.mixin;

import io.github.configstackmc.fabric.ConfigStackMcMod;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A player whose game does not have this mod still uses the vanilla stack sizes when it predicts
 * what a click does. The server always decides the real result, so no items can appear from a wrong
 * guess, but the player could see a wrong count, mostly on the item under the mouse, until the next
 * update. After every inventory click the server sends the whole open container and the cursor
 * again, so what the player sees matches the server right away.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ContainerClickMixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "handleContainerClick", at = @At("RETURN"))
    private void configstackmc$resync(ServerboundContainerClickPacket packet, CallbackInfo ci) {
        if (!ConfigStackMcMod.hasCustomSizes() || player.containerMenu == null) return;
        //#if MC >= 1.17
        player.containerMenu.sendAllDataToRemote();
        //#else
        player.refreshContainer(player.containerMenu, player.containerMenu.getItems());
        //#endif
    }

    /** Closing a window puts its leftovers and the cursor back into the inventory; show the result. */
    @Inject(method = "handleContainerClose", at = @At("RETURN"))
    private void configstackmc$resyncAfterClose(ServerboundContainerClosePacket packet, CallbackInfo ci) {
        if (!ConfigStackMcMod.hasCustomSizes()) return;
        //#if MC >= 1.17
        player.inventoryMenu.sendAllDataToRemote();
        //#else
        player.refreshContainer(player.inventoryMenu, player.inventoryMenu.getItems());
        //#endif
    }
}
