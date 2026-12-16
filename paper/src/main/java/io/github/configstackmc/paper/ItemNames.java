// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.paper;

import org.bukkit.Material;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Item ids for the config. From Minecraft 1.13 on they come from the server itself. Before 1.13 the
 * server only has the old Bukkit names (SNOW_BALL, WOOD_SWORD), so the id is the old name in lower
 * case, with the common items that were renamed in 1.13 given their new id, so a config line like
 * {@code snowball: 64} works on both.
 */
final class ItemNames {
    private static final Map<String, String> RENAMED = new HashMap<>();

    static {
        String[] pairs = {
            "SNOW_BALL", "snowball", "EXP_BOTTLE", "experience_bottle", "BOOK_AND_QUILL", "writable_book",
            "TOTEM", "totem_of_undying", "EYE_OF_ENDER", "ender_eye", "FIREWORK", "firework_rocket",
            "FIREWORK_CHARGE", "firework_star", "WATCH", "clock", "SULPHUR", "gunpowder", "SEEDS", "wheat_seeds",
            "INK_SACK", "ink_sac", "WOOD_SWORD", "wooden_sword", "WOOD_AXE", "wooden_axe",
            "WOOD_PICKAXE", "wooden_pickaxe", "WOOD_SPADE", "wooden_shovel", "WOOD_HOE", "wooden_hoe",
            "STONE_SPADE", "stone_shovel", "IRON_SPADE", "iron_shovel", "DIAMOND_SPADE", "diamond_shovel",
            "GOLD_SWORD", "golden_sword", "GOLD_AXE", "golden_axe", "GOLD_PICKAXE", "golden_pickaxe",
            "GOLD_SPADE", "golden_shovel", "GOLD_HOE", "golden_hoe", "GOLD_HELMET", "golden_helmet",
            "GOLD_CHESTPLATE", "golden_chestplate", "GOLD_LEGGINGS", "golden_leggings", "GOLD_BOOTS", "golden_boots",
            "GOLDEN_APPLE", "golden_apple", "MUSHROOM_SOUP", "mushroom_stew", "RAW_FISH", "cod",
            "COOKED_FISH", "cooked_cod", "RAW_BEEF", "beef", "RAW_CHICKEN", "chicken", "PORK", "porkchop",
            "GRILLED_PORK", "cooked_porkchop", "SPECKLED_MELON", "glistering_melon_slice", "MELON", "melon_slice",
            "CARROT_ITEM", "carrot", "POTATO_ITEM", "potato", "NETHER_STALK", "nether_wart", "CLAY_BRICK", "brick",
            "NETHER_BRICK_ITEM", "nether_brick", "WORKBENCH", "crafting_table", "LEASH", "lead", "EMPTY_MAP", "map",
            "CARROT_STICK", "carrot_on_a_stick", "REDSTONE_COMPARATOR", "comparator", "DIODE", "repeater",
            "CAULDRON_ITEM", "cauldron", "BREWING_STAND_ITEM", "brewing_stand", "FLOWER_POT_ITEM", "flower_pot",
            "FIREBALL", "fire_charge", "DRAGONS_BREATH", "dragon_breath", "SKULL_ITEM", "skeleton_skull",
            "SIGN", "oak_sign", "BOAT", "oak_boat", "WOOD_DOOR", "oak_door", "BED", "red_bed",
            "ENDER_PORTAL_FRAME", "end_portal_frame", "MONSTER_EGG", "spawn_egg",
        };
        for (int i = 0; i < pairs.length; i += 2) RENAMED.put(pairs[i], pairs[i + 1]);
    }

    private ItemNames() {}

    /** The config id of this item, like {@code minecraft:snowball}. */
    static String id(Material material) {
        try {
            return material.getKey().toString();
        } catch (LinkageError olderThan113) {
            String renamed = RENAMED.get(material.name());
            return "minecraft:" + (renamed != null ? renamed : material.name().toLowerCase(Locale.ROOT));
        }
    }

    /** Whether this is an item a player can hold, not air, a legacy alias or a block with no item. */
    static boolean isRealItem(Material material) {
        String name = material.name();
        if (name.equals("AIR") || name.endsWith("_AIR")) return false;
        try {
            return !material.isLegacy() && material.isItem();
        } catch (LinkageError olderThan113) {
            // Before 1.13 every material is either an item or a block that the stack size code skips.
            return true;
        }
    }
}
