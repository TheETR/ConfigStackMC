// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.common;

import java.util.*;
import java.util.function.Predicate;

/**
 * Built-in item categories.
 *
 * <p>Categories are matched against the live item registry by item name, so a category picks up new
 * colours, woods or variants automatically when Mojang adds them. Except for {@code all_items} and
 * {@code all_blocks}, categories only cover vanilla ({@code minecraft:}) items; mod items can be
 * grouped with item tags instead.
 */
public final class Categories {
    private static final Map<String, Category> BY_NAME = new LinkedHashMap<>();

    // Shapes and materials used by building_blocks as well as on their own.
    private static final Predicate<CatalogItem> PLANKS = vanilla(suffix("_planks"));
    private static final Predicate<CatalogItem> LOGS = vanilla(
        suffix("_log", "_wood", "_hyphae").or(exact("crimson_stem", "warped_stem", "stripped_crimson_stem",
            "stripped_warped_stem", "bamboo_block", "stripped_bamboo_block")));
    private static final Predicate<CatalogItem> STAIRS = vanilla(suffix("_stairs"));
    private static final Predicate<CatalogItem> SLABS = vanilla(suffix("_slab"));
    private static final Predicate<CatalogItem> WALLS = vanilla(suffix("_wall"));
    private static final Predicate<CatalogItem> GLASS = vanilla(exact("glass", "glass_pane").or(suffix("_glass", "_glass_pane")));
    private static final Predicate<CatalogItem> CONCRETE = vanilla(suffix("_concrete", "_concrete_powder"));
    private static final Predicate<CatalogItem> TERRACOTTA = vanilla(exact("terracotta").or(suffix("_terracotta")));
    private static final Predicate<CatalogItem> WOOL = vanilla(suffix("_wool"));

    static {
        // Everything
        add("all_items", "Every item in the game, mod items included. Anything more specific wins over this.",
            item -> true);
        add("all_blocks", "Every item that places a block, mod blocks included.",
            CatalogItem::block);

        // Things people usually want to stack more of
        add("potions", "Potions, splash potions and lingering potions.",
            vanilla(exact("potion", "splash_potion", "lingering_potion")));
        add("soups", "Mushroom stew, rabbit stew, beetroot soup and suspicious stew.",
            vanilla(exact("mushroom_stew", "rabbit_stew", "beetroot_soup", "suspicious_stew")));
        add("throwables", "Ender pearls, snowballs and every kind of egg you can throw.",
            vanilla(exact("ender_pearl", "snowball", "egg", "blue_egg", "brown_egg")));
        add("arrows", "Arrows, spectral arrows and tipped arrows.",
            vanilla(exact("arrow", "spectral_arrow", "tipped_arrow")));
        add("buckets", "The empty bucket and every filled bucket (water, lava, milk, fish, axolotl...).",
            vanilla(exact("bucket").or(suffix("_bucket"))));
        add("shulker_boxes", "The plain shulker box and all coloured ones.",
            vanilla(exact("shulker_box").or(suffix("_shulker_box"))));
        add("bundles", "The plain bundle and all coloured ones.",
            vanilla(exact("bundle").or(suffix("_bundle"))));
        add("beds", "Beds in every colour.", vanilla(suffix("_bed")));
        add("banners", "Banners in every colour.", vanilla(suffix("_banner")));
        add("banner_patterns", "Banner pattern items.", vanilla(suffix("_banner_pattern")));
        add("signs", "Standing and hanging signs of every wood type.", vanilla(suffix("_sign")));
        add("boats", "Boats, chest boats and bamboo rafts.", vanilla(suffix("_boat", "_raft")));
        add("minecarts", "The minecart and every minecart with something in it.",
            vanilla(exact("minecart").or(suffix("_minecart"))));
        add("music_discs", "Every music disc.", vanilla(prefix("music_disc_")));
        add("spawn_eggs", "Every spawn egg.", vanilla(suffix("_spawn_egg")));
        add("dyes", "Every dye colour.", vanilla(suffix("_dye")));
        add("candles", "The plain candle and all coloured ones.", vanilla(exact("candle").or(suffix("_candle"))));
        add("smithing_templates", "Armor trims and the netherite upgrade template.", vanilla(suffix("_smithing_template")));
        add("pottery_sherds", "Every pottery sherd.", vanilla(suffix("_pottery_sherd")));
        add("horse_armor", "Horse armor of every material.", vanilla(suffix("_horse_armor")));
        add("harnesses", "Happy ghast harnesses in every colour.", vanilla(suffix("_harness")));

        // Building
        add("building_blocks", "Full building blocks: planks, logs, stone and its bricks, stairs, slabs, walls, "
                + "glass, concrete, terracotta, wool, copper blocks and similar.",
            PLANKS.or(LOGS).or(STAIRS).or(SLABS).or(WALLS).or(GLASS).or(CONCRETE).or(TERRACOTTA).or(WOOL)
                .or(vanilla(blocksOnly(suffix("_bricks", "_tiles", "sandstone", "_copper", "_pillar")
                    .or(prefix("polished_", "smooth_", "cut_"))
                    .or(exact("stone", "cobblestone", "mossy_cobblestone", "bricks", "granite", "diorite", "andesite",
                        "deepslate", "cobbled_deepslate", "tuff", "calcite", "blackstone", "basalt", "end_stone",
                        "mud", "packed_mud", "quartz_block", "purpur_block", "prismarine", "dark_prismarine",
                        "copper_block", "chiseled_quartz_block", "chiseled_tuff", "chiseled_deepslate",
                        "chiseled_polished_blackstone"))
                    .and(suffix("_button", "_pressure_plate", "_fence", "_fence_gate", "_door", "_trapdoor",
                        "_sign").negate())))));
        add("planks", "Planks of every wood type.", PLANKS);
        add("logs", "Logs, wood, stems and hyphae, stripped or not, plus bamboo blocks.", LOGS);
        add("stairs", "Every kind of stairs.", STAIRS);
        add("slabs", "Every kind of slab.", SLABS);
        add("walls", "Every kind of wall.", WALLS);
        add("fences", "Every kind of fence.", vanilla(suffix("_fence")));
        add("fence_gates", "Every kind of fence gate.", vanilla(suffix("_fence_gate")));
        add("doors", "Every kind of door.", vanilla(suffix("_door")));
        add("trapdoors", "Every kind of trapdoor.", vanilla(suffix("_trapdoor")));
        add("buttons", "Every kind of button.", vanilla(suffix("_button")));
        add("pressure_plates", "Every kind of pressure plate.", vanilla(suffix("_pressure_plate")));
        add("glass", "Glass blocks and glass panes, plain, tinted and coloured.", GLASS);
        add("wool", "Wool in every colour.", WOOL);
        add("carpets", "Carpets in every colour, plus moss carpets.", vanilla(suffix("_carpet")));
        add("concrete", "Concrete and concrete powder in every colour.", CONCRETE);
        add("terracotta", "Plain, coloured and glazed terracotta.", TERRACOTTA);
        add("ores", "Every ore block, including deepslate and nether ores.", vanilla(suffix("_ore")));
    }

    private Categories() {}

    public static Optional<Category> find(String name) {
        return Optional.ofNullable(BY_NAME.get(name));
    }

    public static Collection<Category> all() {
        return Collections.unmodifiableCollection(BY_NAME.values());
    }

    public static Set<String> names() {
        return Collections.unmodifiableSet(BY_NAME.keySet());
    }

    private static void add(String name, String description, Predicate<CatalogItem> matcher) {
        if (BY_NAME.put(name, new Category(name, description, matcher)) != null) {
            throw new IllegalStateException("Duplicate category " + name);
        }
    }

    private static Predicate<CatalogItem> vanilla(Predicate<CatalogItem> inner) {
        return item -> item.vanilla() && inner.test(item);
    }

    private static Predicate<CatalogItem> blocksOnly(Predicate<CatalogItem> inner) {
        return item -> item.block() && inner.test(item);
    }

    private static Predicate<CatalogItem> exact(String... paths) {
        Set<String> set = new HashSet<>(Arrays.asList(paths));
        return item -> set.contains(item.path());
    }

    private static Predicate<CatalogItem> suffix(String... suffixes) {
        return item -> {
            String path = item.path();
            for (String suffix : suffixes) {
                if (path.endsWith(suffix)) return true;
            }
            return false;
        };
    }

    private static Predicate<CatalogItem> prefix(String... prefixes) {
        return item -> {
            String path = item.path();
            for (String prefix : prefixes) {
                if (path.startsWith(prefix)) return true;
            }
            return false;
        };
    }
}
