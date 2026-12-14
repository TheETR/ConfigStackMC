// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.common;

import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * One item as the running game sees it. Paper and Fabric each build these from the live item
 * registry, so categories always match the items that actually exist in that Minecraft version.
 *
 * <p>Written as a plain class (not a record) so the shared code also runs on the Java 8 that
 * Minecraft 1.13 to 1.16 use.
 */
public final class CatalogItem {
    private final String id;
    private final boolean block;
    private final Set<String> tags;

    /**
     * @param id    full item id, for example {@code minecraft:oak_planks}
     * @param block true when the item places a block
     * @param tags  full ids of the item tags this item belongs to, for example {@code minecraft:planks}
     */
    public CatalogItem(String id, boolean block, Set<String> tags) {
        this.id = Objects.requireNonNull(id, "id");
        this.block = block;
        this.tags = Collections.unmodifiableSet(new HashSet<>(tags));
    }

    public String id() { return id; }
    public boolean block() { return block; }
    public Set<String> tags() { return tags; }

    public String namespace() {
        return id.substring(0, id.indexOf(':'));
    }

    public String path() {
        return ItemIds.path(id);
    }

    public boolean vanilla() {
        return namespace().equals("minecraft");
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof CatalogItem)) return false;
        CatalogItem that = (CatalogItem) other;
        return block == that.block && id.equals(that.id) && tags.equals(that.tags);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, block, tags);
    }

    @Override
    public String toString() {
        return id;
    }
}
