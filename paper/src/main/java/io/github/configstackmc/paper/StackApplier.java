// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.paper;

import org.bukkit.Material;

import java.util.Map;

/** Puts the resolved stack sizes into the running server. There is one way per era of Minecraft. */
interface StackApplier {
    /** Short name for the log, for example "item components". */
    String describe();

    /** The largest stack size this server can hold in one slot. */
    int maxStackSize();

    /** Makes exactly these materials use these stack sizes; every other material goes back to vanilla. */
    void apply(Map<Material, Integer> sizes);

    /** Puts everything back to vanilla, for when the plugin is disabled. */
    void restore();
}
