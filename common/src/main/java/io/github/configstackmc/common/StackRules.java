// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.common;

import java.util.*;

/**
 * The config matched against the items of a running game: one final stack size per item.
 *
 * <p>When several lines could apply to the same item, this is the order that decides:
 * <ol>
 *   <li>A line under {@code items:} always wins.</li>
 *   <li>Otherwise the smallest matching group wins, whether it is a category or a tag. So
 *       {@code building_blocks: 99} together with {@code wool: 32} gives wool 32 and every other
 *       building block 99.</li>
 *   <li>If two groups are the same size, the line further down the file wins.</li>
 * </ol>
 */
public final class StackRules {
    /** Why an item got its stack size: the size to use and the config line that decided it. */
    public static final class Match {
        private final int maxStackSize;
        private final StackRule rule;

        public Match(int maxStackSize, StackRule rule) {
            this.maxStackSize = maxStackSize;
            this.rule = rule;
        }

        public int maxStackSize() { return maxStackSize; }
        public StackRule rule() { return rule; }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Match)) return false;
            Match that = (Match) other;
            return maxStackSize == that.maxStackSize && rule.equals(that.rule);
        }

        @Override
        public int hashCode() {
            return 31 * maxStackSize + rule.hashCode();
        }
    }

    private final Map<String, Match> byItem;
    private final Map<StackRule, Integer> groupSizes;

    private StackRules(Map<String, Match> byItem, Map<StackRule, Integer> groupSizes) {
        this.byItem = Collections.unmodifiableMap(byItem);
        this.groupSizes = Collections.unmodifiableMap(groupSizes);
    }

    public static StackRules empty() {
        return new StackRules(new HashMap<String, Match>(), new HashMap<StackRule, Integer>());
    }

    /**
     * @param config  the parsed config
     * @param catalog every item the game knows about; tags may still be empty while a game is starting
     * @param logger  receives a line for every rule that matches nothing or touches risky items
     */
    public static StackRules resolve(StackConfig config, Collection<CatalogItem> catalog, ConfigLogger logger) {
        boolean tagsKnown = false;
        for (CatalogItem item : catalog) {
            if (!item.tags().isEmpty()) {
                tagsKnown = true;
                break;
            }
        }
        Map<String, CatalogItem> itemsById = new HashMap<>();
        for (CatalogItem item : catalog) itemsById.put(item.id(), item);

        // Groups first: find every item each category or tag covers.
        Map<StackRule, Integer> groupSizes = new LinkedHashMap<>();
        Map<String, StackRule> bestGroup = new HashMap<>();
        for (StackRule rule : config.rules()) {
            if (rule.kind() == StackRule.Kind.ITEM) continue;
            List<CatalogItem> members = members(rule, catalog);
            groupSizes.put(rule, members.size());

            if (members.isEmpty()) {
                if (rule.kind() == StackRule.Kind.CATEGORY) {
                    logger.info(rule.describe() + " has no items in this Minecraft version, so line " + rule.line() + " does nothing here.");
                } else if (tagsKnown) {
                    logger.warn("Line " + rule.line() + ": " + rule.describe() + " matched no items. Check the tag name.");
                }
                continue;
            }
            if (config.warnDangerousItems() && rule.maxStackSize() > 1) {
                int risky = 0;
                for (CatalogItem member : members) if (StackConfigParser.isDangerous(member.id())) risky++;
                if (risky > 0) {
                    logger.warn(rule.describe() + " includes " + risky + " item(s) that carry their own data or durability; "
                        + "stacking them may have side effects.");
                }
            }
            for (CatalogItem member : members) {
                bestGroup.merge(member.id(), rule, (current, candidate) -> moreSpecific(current, candidate, groupSizes));
            }
        }

        Map<String, Match> byItem = new LinkedHashMap<>();
        for (Map.Entry<String, StackRule> entry : bestGroup.entrySet()) {
            byItem.put(entry.getKey(), new Match(entry.getValue().maxStackSize(), entry.getValue()));
        }

        // Single items last, so they always win.
        for (StackRule rule : config.rules(StackRule.Kind.ITEM)) {
            if (!itemsById.isEmpty() && !itemsById.containsKey(rule.key())) {
                logger.warn("Line " + rule.line() + ": " + rule.key() + " is not an item in this game, so it does nothing.");
            }
            byItem.put(rule.key(), new Match(rule.maxStackSize(), rule));
        }
        return new StackRules(byItem, groupSizes);
    }

    /**
     * The same rules with every stack size lowered to {@code limit}. Minecraft before 1.20.5 keeps
     * at most 64 items in a slot, so the platforms call this with 64 there. Logs one line when
     * anything had to be lowered, so the server owner knows why 99 became 64.
     */
    public StackRules capTo(int limit, String reason, ConfigLogger logger) {
        Map<String, Match> capped = new LinkedHashMap<>();
        int lowered = 0;
        for (Map.Entry<String, Match> entry : byItem.entrySet()) {
            Match match = entry.getValue();
            if (match.maxStackSize() > limit) {
                capped.put(entry.getKey(), new Match(limit, match.rule()));
                lowered++;
            } else {
                capped.put(entry.getKey(), match);
            }
        }
        if (lowered == 0) return this;
        logger.warn(lowered + " item(s) asked for more than " + limit + " per stack. " + reason
            + " They use " + limit + " instead.");
        return new StackRules(capped, new LinkedHashMap<>(groupSizes));
    }

    public Optional<Match> forItem(String normalizedItemId) {
        return Optional.ofNullable(byItem.get(normalizedItemId));
    }

    /** Number of items that get a configured stack size. */
    public int size() {
        return byItem.size();
    }

    /** How many items a category or tag line covers, before more specific lines take some of them. */
    public int groupSize(StackRule rule) {
        return groupSizes.getOrDefault(rule, 0);
    }

    /** Every item id that has a configured stack size, with the line that decided it. */
    public Map<String, Match> all() {
        return byItem;
    }

    private static List<CatalogItem> members(StackRule rule, Collection<CatalogItem> catalog) {
        List<CatalogItem> out = new ArrayList<>();
        if (rule.kind() == StackRule.Kind.TAG) {
            for (CatalogItem item : catalog) if (item.tags().contains(rule.key())) out.add(item);
        } else if (rule.kind() == StackRule.Kind.CATEGORY) {
            Category category = Categories.find(rule.key())
                .orElseThrow(() -> new IllegalArgumentException("Unknown category " + rule.key()));
            for (CatalogItem item : catalog) if (category.contains(item)) out.add(item);
        } else {
            throw new IllegalArgumentException("Items are not groups");
        }
        return out;
    }

    private static StackRule moreSpecific(StackRule a, StackRule b, Map<StackRule, Integer> sizes) {
        int sizeA = sizes.get(a);
        int sizeB = sizes.get(b);
        if (sizeA != sizeB) return sizeA < sizeB ? a : b;
        return a.line() >= b.line() ? a : b;
    }
}
