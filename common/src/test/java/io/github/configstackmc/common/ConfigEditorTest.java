// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.common;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ConfigEditorTest {
    private static StackConfig parse(String text) {
        return StackConfigParser.parse(text, ConfigLogger.noop());
    }

    @Test void addsAnItemUnderTheCommentedExamplesOfTheDefaultConfig() {
        String text = ConfigEditor.set(StackConfigParser.DEFAULT_CONFIG, StackRule.Kind.ITEM, "ender_pearl", 32);
        assertEquals(32, parse(text).rule("minecraft:ender_pearl").orElseThrow().maxStackSize());
        assertTrue(text.contains("#  minecraft:cake: 16\n  ender_pearl: 32\n"), text);
        assertTrue(text.startsWith("# ConfigStackMC\n"));
    }

    @Test void changesAnExistingLineAndKeepsItsKeyAndComment() {
        String text = "items:\n  minecraft:egg: 16 # eggs\n  stone: 64\n";
        String after = ConfigEditor.set(text, StackRule.Kind.ITEM, "egg", 32);
        assertEquals("items:\n  minecraft:egg: 32 # eggs\n  stone: 64\n", after);
    }

    @Test void dropsDuplicateLinesForTheSameItem() {
        String after = ConfigEditor.set("items:\n  egg: 1\n  minecraft:egg: 2\n", StackRule.Kind.ITEM, "minecraft:egg", 5);
        assertEquals("items:\n  egg: 5\n", after);
    }

    @Test void addsTheSectionWhenMissing() {
        String after = ConfigEditor.set("max-allowed-stack-size: 99\n", StackRule.Kind.CATEGORY, "potions", 16);
        assertEquals("max-allowed-stack-size: 99\n\ncategories:\n  potions: 16\n", after);
        assertEquals(16, parse(after).rules(StackRule.Kind.CATEGORY).get(0).maxStackSize());
    }

    @Test void tagsGoUnderTags() {
        String after = ConfigEditor.set("tags:\nitems:\n  egg: 2\n", StackRule.Kind.TAG, "#minecraft:wool", 99);
        assertEquals("tags:\n  minecraft:wool: 99\nitems:\n  egg: 2\n", after);
    }

    @Test void removesLinesAndLeavesOthers() {
        String text = "items:\n  egg: 2\n  stone: 3\n";
        assertEquals("items:\n  stone: 3\n", ConfigEditor.remove(text, StackRule.Kind.ITEM, "minecraft:egg"));
        assertSame(text, ConfigEditor.remove(text, StackRule.Kind.ITEM, "dirt"));
    }

    @Test void keepsWindowsLineEndings() {
        String after = ConfigEditor.set("items:\r\n  egg: 2\r\n", StackRule.Kind.ITEM, "stone", 8);
        assertEquals("items:\r\n  egg: 2\r\n  stone: 8\r\n", after);
    }

    @Test void changesOrAddsATopLevelSetting() {
        assertEquals("max-allowed-stack-size: 64\nitems:\n",
            ConfigEditor.setting("max-allowed-stack-size: 99\nitems:\n", "max-allowed-stack-size", "64"));
        assertEquals("max-allowed-stack-size: 64\n\nitems:\n  egg: 2\n",
            ConfigEditor.setting("items:\n  egg: 2\n", "max-allowed-stack-size", "64"));
        String defaults = ConfigEditor.setting(StackConfigParser.DEFAULT_CONFIG, "max-allowed-stack-size", "500");
        assertEquals(500, parse(defaults).maxAllowedStackSize());
    }

    @Test void refusesUnknownCategories() {
        assertThrows(IllegalArgumentException.class, () -> ConfigEditor.set("", StackRule.Kind.CATEGORY, "nope", 2));
    }
}
