// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.common;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class StackConfigParserTest {
    @Test void parsesBareNamespacedAndQuotedIds() {
        StackConfig cfg = StackConfigParser.parse("""
max-allowed-stack-size: 99
items:
  dried_ghast: 64
  minecraft:totem_of_undying: 1
  "minecraft:ender_pearl": 16
""", ConfigLogger.noop());
        assertEquals(64, cfg.rule("minecraft:dried_ghast").orElseThrow().maxStackSize());
        assertEquals(1, cfg.rule("minecraft:totem_of_undying").orElseThrow().maxStackSize());
        assertEquals(16, cfg.rule("minecraft:ender_pearl").orElseThrow().maxStackSize());
    }
    @Test void rejectsInvalidIdAndSizes() {
        StackConfig cfg = StackConfigParser.parse("""
items:
  Bad Id: 64
  egg: 0
  snowball: -1
  ender_pearl: 1000001
""", ConfigLogger.noop());
        assertTrue(cfg.rules().isEmpty()); assertEquals(4, cfg.invalidRuleCount());
    }
    @Test void acceptsSizesUpToAMillion() {
        StackConfig cfg = StackConfigParser.parse("items:\n  snowball: 1000000\n  egg: 500\n", ConfigLogger.noop());
        assertEquals(1_000_000, cfg.rule("minecraft:snowball").orElseThrow().maxStackSize());
        assertEquals(500, cfg.rule("minecraft:egg").orElseThrow().maxStackSize());
        assertEquals(StackConfigParser.HARD_MAX_STACK_SIZE, cfg.maxAllowedStackSize());
    }
    @Test void oldDefaultLimitStillLimits() {
        StackConfig cfg = StackConfigParser.parse("max-allowed-stack-size: 99\nitems:\n  egg: 500\n", ConfigLogger.noop());
        assertTrue(cfg.rules().isEmpty());
        assertEquals(1, cfg.invalidRuleCount());
    }
    @Test void ignoresCommentsAndBlankLines() {
        StackConfig cfg = StackConfigParser.parse("""
# top
items:

  bell: 64 # comment
""", ConfigLogger.noop());
        assertEquals(1, cfg.rules().size());
    }
    @Test void unconfiguredItemsRemainAbsent() {
        StackConfig cfg = StackConfigParser.parse("items:\n  bell: 64\n", ConfigLogger.noop());
        assertTrue(cfg.rule("minecraft:oak_planks").isEmpty());
    }
    @Test void settingsAfterASectionAreStillSettings() {
        StackConfig cfg = StackConfigParser.parse("""
items:
  bell: 64
max-allowed-stack-size: 32
""", ConfigLogger.noop());
        assertEquals(32, cfg.maxAllowedStackSize());
        assertTrue(cfg.rules().isEmpty(), "64 is above the limit set later in the file");
        assertEquals(1, cfg.invalidRuleCount());
    }
    @Test void forgivesMissingSpaceBeforeNumber() {
        StackConfig cfg = StackConfigParser.parse("items:\n  bell:64\n  minecraft:egg:16\n", ConfigLogger.noop());
        assertEquals(64, cfg.rule("minecraft:bell").orElseThrow().maxStackSize());
        assertEquals(16, cfg.rule("minecraft:egg").orElseThrow().maxStackSize());
    }
    @Test void readsAllThreeSections() {
        StackConfig cfg = StackConfigParser.parse("""
categories:
  potions: 16
tags:
  "#minecraft:wool": 32
items:
  egg: 16
""", ConfigLogger.noop());
        assertEquals(3, cfg.rules().size());
        assertEquals(StackRule.Kind.CATEGORY, cfg.rules().get(0).kind());
        assertEquals("minecraft:wool", cfg.rules().get(1).key());
        assertEquals(StackRule.Kind.ITEM, cfg.rules().get(2).kind());
    }
}
