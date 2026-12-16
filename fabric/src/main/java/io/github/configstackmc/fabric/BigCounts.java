// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.fabric;

//#if MC < 1.20.5
import io.github.configstackmc.common.StackConfigParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
//#endif

/**
 * Before Minecraft 1.20.5 a stack's count is saved and sent as one byte (at most 127). These helpers
 * carry bigger counts: on disk the count is saved as a whole number instead, and over the network the
 * real count travels in the item's data next to a count of 127.
 */
public final class BigCounts {
    /** The key in an item's data that carries a count above 127 over the network. */
    public static final String NETWORK_KEY = "configstackmc:count";

    private BigCounts() {}

    //#if MC < 1.20.5
    /** The stack to send: the same object, or a copy with 127 and the real count in its data. */
    public static ItemStack forSending(ItemStack stack) {
        int count = stack.getCount();
        if (count <= StackConfigParser.LEGACY_BYTE_MAX_STACK_SIZE) return stack;
        ItemStack copy = stack.copy();
        copy.setCount(StackConfigParser.LEGACY_BYTE_MAX_STACK_SIZE);
        copy.getOrCreateTag().putInt(NETWORK_KEY, count);
        return copy;
    }

    /** Puts a count carried in an item's data back, and removes the key again. */
    public static void restore(ItemStack stack) {
        if (stack == null || !stack.hasTag()) return;
        CompoundTag tag = stack.getTag();
        // 99 means "any number" to CompoundTag.contains.
        if (!tag.contains(NETWORK_KEY, 99)) return;
        int count = tag.getInt(NETWORK_KEY);
        tag.remove(NETWORK_KEY);
        if (tag.isEmpty()) stack.setTag(null);
        if (count > 0 && count <= StackConfigParser.HARD_MAX_STACK_SIZE) stack.setCount(count);
    }
    //#endif
}
