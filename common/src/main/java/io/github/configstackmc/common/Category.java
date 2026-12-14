// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.common;

import java.util.function.Predicate;

/** A named group of items that can be configured with one line, for example {@code potions: 16}. */
public final class Category {
    private final String name;
    private final String description;
    private final Predicate<CatalogItem> matcher;

    /**
     * @param name        the key users write under {@code categories:}
     * @param description one short sentence shown by {@code /stackconfig categories}
     * @param matcher     decides, item by item, whether the item belongs to this category
     */
    public Category(String name, String description, Predicate<CatalogItem> matcher) {
        this.name = name;
        this.description = description;
        this.matcher = matcher;
    }

    public String name() { return name; }
    public String description() { return description; }

    public boolean contains(CatalogItem item) {
        return matcher.test(item);
    }
}
