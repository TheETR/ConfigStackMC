// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.fabric;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.configstackmc.common.CatalogItem;
import io.github.configstackmc.common.CategoryReport;
import io.github.configstackmc.common.ConfigLogger;
import io.github.configstackmc.common.ItemIds;
import io.github.configstackmc.common.StackConfig;
import io.github.configstackmc.common.StackConfigParser;
import io.github.configstackmc.common.StackRules;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
//#if MC >= 26.4
import net.minecraft.commands.arguments.StringArgument;
//#endif
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

//#if MC >= 1.19
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
//#endif

//#if MC >= 1.20.5
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
//#else
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
//#endif

//#if MC >= 1.19.3
import net.minecraft.core.registries.BuiltInRegistries;
//#else
import net.minecraft.core.Registry;
//#endif

//#if MC < 1.19
import net.minecraft.network.chat.TextComponent;
//#endif

//#if MC < 1.18.2
import net.minecraft.tags.ItemTags;
//#endif

//#if MC >= 1.18
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
//#else
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
//#endif

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Fabric side of ConfigStackMC, one source for every Minecraft version from 1.14.4 to 26.x.
 *
 * <p>The lines between //#if and //#endif are picked per Minecraft version before compiling; see
 * gradle/preprocess.gradle. Everything else is the same on every version. The code stays within
 * Java 8, because Minecraft 1.14 to 1.16 run on it.
 */
public final class ConfigStackMcMod implements ModInitializer {
    public static final String MOD_ID = "configstackmc";

    //#if MC >= 1.18
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    //#else
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);
    //#endif

    /**
     * The most one stack can hold with this mod: the game's own limits (99 per stack, 64 per slot before
     * 1.20.5, one byte for the count before 1.20.5) are lifted by the mixins in this mod.
     */
    public static final int MAX_STACK_SIZE = StackConfigParser.HARD_MAX_STACK_SIZE;
    /** The game's own per-slot limit for chests, the player's inventory and most other containers. */
    //#if MC >= 1.20.5
    public static final int VANILLA_SLOT_LIMIT = StackConfigParser.GAME_MAX_STACK_SIZE;
    //#else
    public static final int VANILLA_SLOT_LIMIT = StackConfigParser.LEGACY_MAX_STACK_SIZE;
    //#endif
    /** True in a player's game (singleplayer included), false on a dedicated server. */
    private static final boolean CLIENT = FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;

    private static volatile StackConfig config = StackConfig.empty();
    private static volatile StackRules rules = StackRules.empty();
    private static volatile List<CatalogItem> catalog = Collections.emptyList();
    /** Final stack size per item object, so the hot getMaxStackSize path is a single map lookup. */
    private static volatile Map<Item, Integer> sizes = Collections.emptyMap();
    /** The largest configured stack size, so containers know how far to raise their own limit. */
    private static volatile int largest = 0;
    /** Set once the game has bound item tags; before that, tag lines simply match nothing yet. */
    private static volatile boolean tagsLoaded = false;

    @Override
    public void onInitialize() {
        load();
        // Item tags only exist once the game has loaded its data packs, so match the config again then.
        //#if MC >= 1.20.5
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> {
            tagsLoaded = true;
            resolve();
        });
        //#else
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            tagsLoaded = true;
            resolve();
        });
        //#endif
        //#if MC >= 1.16.1 && MC < 1.20.5
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> resolve());
        //#endif
        // Fabric API's command callback has kept the same shape since 1.19; older versions use CommandsMixin.
        //#if MC >= 1.19
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerCommands(dispatcher));
        //#endif
    }

    // From 26.4 on, command arguments must be the game's own wrapped types; Fabric API refuses plain
    // Brigadier ones and the server stops while loading.
    private static ArgumentType<String> greedyText() {
        //#if MC >= 26.4
        return StringArgument.greedyString();
        //#else
        return StringArgumentType.greedyString();
        //#endif
    }

    private static ArgumentType<String> oneWord() {
        //#if MC >= 26.4
        return StringArgument.word();
        //#else
        return StringArgumentType.word();
        //#endif
    }

    /** Adds /configstack to the game's command list (Fabric API on 1.19+, CommandsMixin before). */
    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralCommandNode<CommandSourceStack> command = dispatcher.register(Commands.literal("configstack")
            .then(Commands.literal("reload").executes(context -> {
                load();
                send(context.getSource(), "ConfigStackMC reloaded: " + rules.size() + " items have a custom stack size.", true);
                return 1;
            }))
            .then(Commands.literal("info")
                .then(Commands.argument("item", greedyText()).executes(context -> {
                    sendInfo(context.getSource(), StringArgumentType.getString(context, "item"));
                    return 1;
                })))
            .then(Commands.literal("categories")
                .executes(context -> {
                    sendLines(context.getSource(), CategoryReport.overview(catalog));
                    return 1;
                })
                .then(Commands.argument("name", oneWord()).executes(context -> {
                    sendLines(context.getSource(),
                        CategoryReport.members(StringArgumentType.getString(context, "name"), catalog));
                    return 1;
                })))
        );
        // Short forms: /cs and /stacks work exactly like /configstack.
        dispatcher.register(Commands.literal("cs").redirect(command));
        dispatcher.register(Commands.literal("stacks").redirect(command));
    }

    /** True while any item has a stack size from the config. */
    public static boolean hasCustomSizes() {
        return !sizes.isEmpty();
    }

    /**
     * The per-slot limit a container should use instead of {@code vanilla}. On a server it rises to the
     * largest configured size. In a player's game it always allows the most, because the server there
     * decides the real sizes and the game only has to show them.
     */
    public static int containerLimit(int vanilla) {
        int wanted = CLIENT ? MAX_STACK_SIZE : largest;
        return Math.max(vanilla, wanted);
    }

    /** The configured stack size for this item, or null when the config leaves it alone. */
    public static Integer sizeFor(Item item) {
        return sizes.get(item);
    }

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".yml");
        try {
            if (Files.notExists(path)) {
                Files.createDirectories(path.getParent());
                Files.write(path, StackConfigParser.DEFAULT_CONFIG.getBytes(StandardCharsets.UTF_8));
            }
            config = StackConfigParser.parse(new String(Files.readAllBytes(path), StandardCharsets.UTF_8), logger());
        } catch (IOException exception) {
            LOGGER.error("Unable to load {}", path, exception);
            return;
        }
        resolve();
        LOGGER.info(
            "Loaded {} config lines covering {} items; skipped {} invalid lines.",
            config.rules().size(),
            rules.size(),
            config.invalidRuleCount()
        );
    }

    /** Matches the parsed config against every registered item and its current tags. */
    private static synchronized void resolve() {
        List<CatalogItem> items = new ArrayList<>();
        Map<String, Item> byId = new HashMap<>();
        for (Item item : itemRegistry()) {
            String id = idOf(item);
            if (id.equals("minecraft:air")) continue;
            Set<String> tags = tagsLoaded ? tagsOf(item) : Collections.<String>emptySet();
            items.add(new CatalogItem(id, item instanceof BlockItem, tags));
            byId.put(id, item);
        }

        StackRules resolved = StackRules.resolve(config, items, logger());
        Map<Item, Integer> newSizes = new IdentityHashMap<>();
        for (Map.Entry<String, StackRules.Match> entry : resolved.all().entrySet()) {
            Item item = byId.get(entry.getKey());
            if (item != null) newSizes.put(item, entry.getValue().maxStackSize());
        }
        int newLargest = 0;
        for (int size : newSizes.values()) newLargest = Math.max(newLargest, size);

        catalog = Collections.unmodifiableList(items);
        rules = resolved;
        sizes = newSizes;
        largest = newLargest;
    }

    private static Iterable<Item> itemRegistry() {
        //#if MC >= 1.19.3
        return BuiltInRegistries.ITEM;
        //#else
        return Registry.ITEM;
        //#endif
    }

    private static String idOf(Item item) {
        //#if MC >= 1.19.3
        return BuiltInRegistries.ITEM.getKey(item).toString();
        //#else
        return Registry.ITEM.getKey(item).toString();
        //#endif
    }

    private static Set<String> tagsOf(Item item) {
        Set<String> tags = new HashSet<>();
        try {
            //#if MC >= 1.20.5
            // Registry.wrapAsHolder + Holder.tags exist from 1.20.5 to 26.x; ItemStack.getTags was removed in 26.1.
            BuiltInRegistries.ITEM.wrapAsHolder(item).tags().forEach(tag -> tags.add(tag.location().toString()));
            //#elseif MC >= 1.18.2
            item.builtInRegistryHolder().tags().forEach(tag -> tags.add(tag.location().toString()));
            //#else
            // TagCollection.getMatchingTags is left out of the dedicated server jar, so walk the tags instead.
            for (Map.Entry<?, ?> entry : ItemTags.getAllTags().getAllTags().entrySet()) {
                if (((net.minecraft.tags.Tag<Item>) entry.getValue()).contains(item)) tags.add(entry.getKey().toString());
            }
            //#endif
        } catch (RuntimeException | LinkageError exception) {
            return Collections.emptySet();
        }
        return tags;
    }

    private static int defaultMaxStackSize(Item item) {
        //#if MC >= 1.20.5
        return item.getDefaultMaxStackSize();
        //#else
        return item.getMaxStackSize();
        //#endif
    }

    private static ConfigLogger logger() {
        return new ConfigLogger() {
            @Override
            public void warn(String message) {
                LOGGER.warn(message);
            }

            @Override
            public void info(String message) {
                LOGGER.info(message);
            }
        };
    }

    private static Component text(String message) {
        //#if MC >= 1.19
        return Component.literal(message);
        //#else
        return new TextComponent(message);
        //#endif
    }

    private static void send(CommandSourceStack source, String message, boolean tellOperators) {
        Component component = text(message);
        //#if MC >= 1.20
        source.sendSuccess(() -> component, tellOperators);
        //#else
        source.sendSuccess(component, tellOperators);
        //#endif
    }

    private static void sendLines(CommandSourceStack source, List<String> lines) {
        for (String line : lines) send(source, line, false);
    }

    private static void sendInfo(CommandSourceStack source, String raw) {
        try {
            String id = ItemIds.normalize(raw);
            Item item = findItem(id);
            if (item == null) {
                source.sendFailure(text("Unknown item: " + id));
                return;
            }
            int vanilla = defaultMaxStackSize(item);
            Integer configured = sizes.get(item);
            send(source, "Item: " + id, false);
            send(source, "Configured stack size: " + CategoryReport.source(rules, id), false);
            send(source, "Vanilla/default stack size: " + vanilla, false);
            send(source, "Modified by ConfigStackMC: " + (configured != null && configured != vanilla), false);
        } catch (Exception exception) {
            source.sendFailure(text(String.valueOf(exception.getMessage())));
        }
    }

    private static Item findItem(String id) {
        for (Item item : itemRegistry()) {
            if (idOf(item).equals(id)) return item;
        }
        return null;
    }
}
