// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.common;

import java.util.Objects;

/** One line from the config. */
public final class StackRule {
    public enum Kind { ITEM, TAG, CATEGORY }

    private final Kind kind;
    private final String key;
    private final int maxStackSize;
    private final int line;

    /**
     * @param kind         whether the line names a single item, an item tag or a built-in category
     * @param key          normalized item id, normalized tag id, or category name
     * @param maxStackSize the stack size the line asks for
     * @param line         line number in the config file, used to break ties and in log messages
     */
    public StackRule(Kind kind, String key, int maxStackSize, int line) {
        this.kind = Objects.requireNonNull(kind, "kind");
        this.key = Objects.requireNonNull(key, "key");
        this.maxStackSize = maxStackSize;
        this.line = line;
    }

    public Kind kind() { return kind; }
    public String key() { return key; }
    public int maxStackSize() { return maxStackSize; }
    public int line() { return line; }

    /** How the rule is written in the config and in messages, for example {@code category potions}. */
    public String describe() {
        switch (kind) {
            case ITEM: return "item " + key;
            case TAG: return "tag #" + key;
            default: return "category " + key;
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof StackRule)) return false;
        StackRule that = (StackRule) other;
        return maxStackSize == that.maxStackSize && line == that.line && kind == that.kind && key.equals(that.key);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, key, maxStackSize, line);
    }

    @Override
    public String toString() {
        return describe() + ": " + maxStackSize + " (line " + line + ")";
    }
}
