// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.common;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class StackRulesTest {
    private static CatalogItem item(String id, boolean block, String... tags) {
        return new CatalogItem(id, block, Set.of(tags));
    }

    private static final List<CatalogItem> CATALOG = List.of(
        item("minecraft:potion", false),
        item("minecraft:splash_potion", false),
        item("minecraft:lingering_potion", false),
        item("minecraft:shulker_box", true),
        item("minecraft:red_shulker_box", true),
        item("minecraft:blue_shulker_box", true),
        item("minecraft:white_wool", true, "minecraft:wool"),
        item("minecraft:black_wool", true, "minecraft:wool"),
        item("minecraft:oak_planks", true, "minecraft:planks"),
        item("minecraft:oak_stairs", true),
        item("minecraft:stone", true),
        item("minecraft:stone_bricks", true),
        item("minecraft:polished_blackstone_button", true),
        item("minecraft:oak_door", true),
        item("minecraft:ender_pearl", false),
        item("minecraft:diamond", false),
        item("minecraft:raw_copper", false),
        item("minecraft:cut_copper", true),
        item("create:brass_planks", true),
        item("create:brass_ingot", false, "c:ingots")
    );

    private static StackRules resolve(String config) {
        return StackRules.resolve(StackConfigParser.parse(config, ConfigLogger.noop()), CATALOG, ConfigLogger.noop());
    }

    private static int size(StackRules rules, String id) {
        return rules.forItem(id).map(StackRules.Match::maxStackSize).orElse(-1);
    }

    @Test void categoryCoversEveryVariant() {
        StackRules rules = resolve("categories:\n  potions: 16\n  shulker_boxes: 8\n");
        assertEquals(16, size(rules, "minecraft:potion"));
        assertEquals(16, size(rules, "minecraft:splash_potion"));
        assertEquals(16, size(rules, "minecraft:lingering_potion"));
        assertEquals(8, size(rules, "minecraft:shulker_box"));
        assertEquals(8, size(rules, "minecraft:red_shulker_box"));
        assertEquals(-1, size(rules, "minecraft:diamond"));
    }

    @Test void singleItemAlwaysWins() {
        StackRules rules = resolve("items:\n  splash_potion: 4\ncategories:\n  potions: 16\n");
        assertEquals(4, size(rules, "minecraft:splash_potion"));
        assertEquals(16, size(rules, "minecraft:potion"));
    }

    @Test void smallerGroupWinsOverBiggerGroup() {
        StackRules rules = resolve("categories:\n  wool: 32\n  building_blocks: 99\n  all_items: 64\n");
        assertEquals(32, size(rules, "minecraft:white_wool"));
        assertEquals(99, size(rules, "minecraft:oak_planks"));
        assertEquals(99, size(rules, "minecraft:stone"));
        assertEquals(64, size(rules, "minecraft:diamond"));
    }

    @Test void tagsWorkAndCompeteWithCategoriesBySize() {
        StackRules rules = resolve("tags:\n  minecraft:wool: 50\n  c:ingots: 90\ncategories:\n  building_blocks: 99\n");
        assertEquals(50, size(rules, "minecraft:black_wool"));
        assertEquals(90, size(rules, "create:brass_ingot"));
        assertEquals(99, size(rules, "minecraft:oak_planks"));
    }

    @Test void sameSizeGroupsLaterLineWins() {
        StackRules rules = resolve("tags:\n  minecraft:planks: 10\ncategories:\n  planks: 20\n");
        assertEquals(20, size(rules, "minecraft:oak_planks"));
        rules = resolve("categories:\n  planks: 20\ntags:\n  minecraft:planks: 10\n");
        assertEquals(10, size(rules, "minecraft:oak_planks"));
    }

    @Test void quotedHashTagUnderItemsIsATag() {
        StackRules rules = resolve("items:\n  \"#minecraft:wool\": 12\n");
        assertEquals(12, size(rules, "minecraft:white_wool"));
    }

    @Test void patternCategoriesSkipModItemsButAllItemsDoesNot() {
        StackRules rules = resolve("categories:\n  planks: 20\n");
        assertEquals(-1, size(rules, "create:brass_planks"));
        rules = resolve("categories:\n  all_blocks: 70\n");
        assertEquals(70, size(rules, "create:brass_planks"));
        assertEquals(-1, size(rules, "create:brass_ingot"));
    }

    @Test void buildingBlocksLeavesOutButtonsDoorsAndLooseItems() {
        StackRules rules = resolve("categories:\n  building_blocks: 99\n");
        assertEquals(99, size(rules, "minecraft:stone_bricks"));
        assertEquals(99, size(rules, "minecraft:oak_stairs"));
        assertEquals(99, size(rules, "minecraft:cut_copper"));
        assertEquals(-1, size(rules, "minecraft:polished_blackstone_button"));
        assertEquals(-1, size(rules, "minecraft:oak_door"));
        assertEquals(-1, size(rules, "minecraft:raw_copper"));
    }

    @Test void unknownCategoryIsRejectedWithAHelpfulMessage() {
        List<String> warnings = new ArrayList<>();
        StackConfig config = StackConfigParser.parse("categories:\n  potion: 16\n", new ConfigLogger() {
            public void warn(String m) { warnings.add(m); }
            public void info(String m) {}
        });
        assertTrue(config.rules().isEmpty());
        assertEquals(1, config.invalidRuleCount());
        assertTrue(warnings.get(0).contains("potions"), warnings.get(0));
    }

    @Test void categoryNamesAcceptDashes() {
        StackRules rules = resolve("categories:\n  shulker-boxes: 4\n");
        assertEquals(4, size(rules, "minecraft:blue_shulker_box"));
    }

    @Test void itemRulesStillApplyBeforeTheCatalogIsKnown() {
        StackConfig config = StackConfigParser.parse("items:\n  ender_pearl: 64\n", ConfigLogger.noop());
        StackRules rules = StackRules.resolve(config, List.of(), ConfigLogger.noop());
        assertEquals(64, size(rules, "minecraft:ender_pearl"));
    }

    @Test void defaultConfigChangesNothing() {
        StackConfig config = StackConfigParser.parse(StackConfigParser.DEFAULT_CONFIG, ConfigLogger.noop());
        assertTrue(config.rules().isEmpty());
        assertEquals(0, config.invalidRuleCount());
    }

    @Test void everyCategoryHasADescription() {
        for (Category category : Categories.all()) {
            assertFalse(category.description().isBlank(), category.name());
            assertTrue(category.name().matches("[a-z_]+"), category.name());
        }
    }
}
