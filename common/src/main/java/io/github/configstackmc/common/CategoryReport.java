// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.common;

import java.util.*;

/** Text for {@code /configstack categories}, shared by Paper and Fabric so both read the same. */
public final class CategoryReport {
    private CategoryReport() {}

    /** One line per category: its name, how many items it has in this game, and what it is. */
    public static List<String> overview(Collection<CatalogItem> catalog) {
        List<String> lines = new ArrayList<>();
        lines.add("Categories (use them under categories: in the config):");
        for (Category category : Categories.all()) {
            int count = 0;
            for (CatalogItem item : catalog) if (category.contains(item)) count++;
            lines.add(category.name() + " (" + count + ") - " + category.description());
        }
        lines.add("Type /configstack categories <name> to list the items in one.");
        return lines;
    }

    /** The items in one category, or a short error when the name is unknown. */
    public static List<String> members(String rawName, Collection<CatalogItem> catalog) {
        String name = rawName.toLowerCase(Locale.ROOT).replace('-', '_');
        Optional<Category> found = Categories.find(name);
        if (!found.isPresent()) {
            return Collections.singletonList("There is no category called " + rawName + ". Type /configstack categories to see them all.");
        }
        Category category = found.get();
        List<String> ids = new ArrayList<>();
        for (CatalogItem item : catalog) {
            if (category.contains(item)) ids.add(item.vanilla() ? item.path() : item.id());
        }
        Collections.sort(ids);
        if (ids.isEmpty()) return Collections.singletonList(name + " has no items in this Minecraft version.");
        return Collections.singletonList(name + " (" + ids.size() + "): " + String.join(", ", ids));
    }

    /** Explains where an item's stack size comes from, for {@code /configstack info}. */
    public static String source(StackRules rules, String itemId) {
        return rules.forItem(itemId)
            .map(match -> match.maxStackSize() + " (from " + match.rule().describe() + ", line " + match.rule().line() + ")")
            .orElse("not configured");
    }
}
