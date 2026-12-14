// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.common;

import java.util.*;

/** The parsed config file, before it is matched against the items of a running game. */
public final class StackConfig {
    private final int maxAllowedStackSize;
    private final boolean warnDangerousItems;
    private final List<StackRule> rules;
    private final int invalidRuleCount;

    public StackConfig(int maxAllowedStackSize, boolean warnDangerousItems, List<StackRule> rules, int invalidRuleCount) {
        this.maxAllowedStackSize = maxAllowedStackSize;
        this.warnDangerousItems = warnDangerousItems;
        this.rules = Collections.unmodifiableList(new ArrayList<>(rules));
        this.invalidRuleCount = invalidRuleCount;
    }

    public static StackConfig empty() {
        return new StackConfig(StackConfigParser.GAME_MAX_STACK_SIZE, true, Collections.<StackRule>emptyList(), 0);
    }

    public int maxAllowedStackSize() { return maxAllowedStackSize; }
    public boolean warnDangerousItems() { return warnDangerousItems; }
    public List<StackRule> rules() { return rules; }
    public int invalidRuleCount() { return invalidRuleCount; }

    public List<StackRule> rules(StackRule.Kind kind) {
        List<StackRule> out = new ArrayList<>();
        for (StackRule rule : rules) if (rule.kind() == kind) out.add(rule);
        return out;
    }

    /** The rule written for exactly this item under {@code items:}, if any. */
    public Optional<StackRule> rule(String normalizedItemId) {
        StackRule found = null;
        for (StackRule rule : rules) {
            if (rule.kind() == StackRule.Kind.ITEM && rule.key().equals(normalizedItemId)) found = rule;
        }
        return Optional.ofNullable(found);
    }
}
