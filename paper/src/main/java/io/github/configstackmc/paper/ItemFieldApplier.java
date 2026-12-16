// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.paper;

import io.github.configstackmc.common.StackConfigParser;
import org.bukkit.Bukkit;
import org.bukkit.Material;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Minecraft 1.13 to 1.20.4: there is no stack size component yet. Each item type has one max stack
 * size stored in the server's item object, so the plugin changes that number directly. Everything
 * on the server (inventories, hoppers, pickups, crafting) then follows the new size by itself.
 *
 * <p>The server's own field names are obfuscated and change between versions, so the field is
 * found by its values instead of its name: it is the only whole-number field of the item class that
 * reads 64 for stone, 16 for ender pearls and 1 for a diamond sword.
 *
 * <p>The game client of these versions does not know about the change. It still draws the stacks
 * correctly, but when a player moves items around, the client can briefly show the vanilla split
 * until the server corrects it.
 */
final class ItemFieldApplier implements StackApplier {
    private final Logger logger;
    private final Method getItem;
    private final Field itemMaxStack;
    private final Field materialMaxStack;
    /** Vanilla values of everything this applier has changed, to put back later. */
    private final Map<Material, int[]> originals = new HashMap<>();

    private ItemFieldApplier(Logger logger, Method getItem, Field itemMaxStack, Field materialMaxStack) {
        this.logger = logger;
        this.getItem = getItem;
        this.itemMaxStack = itemMaxStack;
        this.materialMaxStack = materialMaxStack;
    }

    static ItemFieldApplier create(Logger logger) throws ReflectiveOperationException {
        String craftPackage = Bukkit.getServer().getClass().getPackage().getName();
        Class<?> magicNumbers = Class.forName(craftPackage + ".util.CraftMagicNumbers");
        Method getItem = magicNumbers.getMethod("getItem", Material.class);

        Object stone = getItem.invoke(null, Material.STONE);
        Object pearl = getItem.invoke(null, Material.ENDER_PEARL);
        Object sword = getItem.invoke(null, Material.DIAMOND_SWORD);
        if (stone == null || pearl == null || sword == null) {
            throw new IllegalStateException("The server returned no item object for stone, ender pearls or diamond swords");
        }

        Class<?> itemClass = pearl.getClass();
        while (itemClass.getSuperclass() != null && itemClass.getSuperclass() != Object.class) {
            itemClass = itemClass.getSuperclass();
        }
        List<Field> matches = new ArrayList<>();
        for (Field field : itemClass.getDeclaredFields()) {
            if (field.getType() != int.class || Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            if (field.getInt(stone) == 64 && field.getInt(pearl) == 16 && field.getInt(sword) == 1) {
                matches.add(field);
            }
        }
        if (matches.size() != 1) {
            throw new IllegalStateException("Expected one stack size field in " + itemClass.getName() + ", found " + matches.size());
        }

        Field materialField = null;
        try {
            materialField = Material.class.getDeclaredField("maxStack");
            materialField.setAccessible(true);
            if (materialField.getType() != int.class || materialField.getInt(Material.ENDER_PEARL) != 16) {
                materialField = null;
            }
        } catch (NoSuchFieldException | RuntimeException ignored) {
            materialField = null;
        }
        return new ItemFieldApplier(logger, getItem, matches.get(0), materialField);
    }

    @Override
    public String describe() {
        return "the server's item stack limits (Minecraft before 1.20.5)";
    }

    @Override
    public int maxStackSize() {
        return StackConfigParser.LEGACY_BYTE_MAX_STACK_SIZE;
    }

    @Override
    public String limitReason() {
        return "Minecraft before 1.20.5 saves and sends a stack count as one byte, so a stack holds at most "
            + StackConfigParser.LEGACY_BYTE_MAX_STACK_SIZE + ".";
    }

    @Override
    public synchronized void apply(Map<Material, Integer> sizes) {
        // Undo what is no longer configured first, then set the new sizes.
        for (Material material : new ArrayList<>(originals.keySet())) {
            if (!sizes.containsKey(material)) restoreOne(material);
        }
        for (Map.Entry<Material, Integer> entry : sizes.entrySet()) {
            setOne(entry.getKey(), entry.getValue());
        }
    }

    @Override
    public synchronized void restore() {
        for (Material material : new ArrayList<>(originals.keySet())) restoreOne(material);
    }

    private void setOne(Material material, int size) {
        try {
            Object item = getItem.invoke(null, material);
            if (item == null) return;
            if (!originals.containsKey(material)) {
                int materialValue = materialMaxStack != null ? materialMaxStack.getInt(material) : -1;
                originals.put(material, new int[] {itemMaxStack.getInt(item), materialValue});
            }
            itemMaxStack.setInt(item, size);
            if (materialMaxStack != null) materialMaxStack.setInt(material, size);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            logger.warning("Could not change the stack size of " + material + ": " + exception);
        }
    }

    private void restoreOne(Material material) {
        int[] values = originals.remove(material);
        if (values == null) return;
        try {
            Object item = getItem.invoke(null, material);
            if (item != null) itemMaxStack.setInt(item, values[0]);
            if (materialMaxStack != null && values[1] >= 0) materialMaxStack.setInt(material, values[1]);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            logger.warning("Could not put back the stack size of " + material + ": " + exception);
        }
    }
}
