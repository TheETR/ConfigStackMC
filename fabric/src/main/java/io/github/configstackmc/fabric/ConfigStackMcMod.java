// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.fabric;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.configstackmc.common.CatalogItem;
import io.github.configstackmc.common.ConfigLogger;
import io.github.configstackmc.common.StackPanel;
import io.github.configstackmc.common.StackConfig;
import io.github.configstackmc.common.StackConfigParser;
import io.github.configstackmc.common.StackRules;
import io.github.configstackmc.common.StackTools;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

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
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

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
    private static volatile Map<String, Item> itemsById = Collections.emptyMap();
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

    /** Every /configstack command; the same code runs on Paper. */
    private static final StackTools TOOLS = new StackTools(new FabricHost());

    /** Adds /configstack to the game's command list (Fabric API on 1.19+, CommandsMixin before). */
    public static void registerCommands(final CommandDispatcher<CommandSourceStack> dispatcher) {
        // Changing stack sizes needs the same rights as /gamerule; reading them is open to everyone.
        final Predicate<CommandSourceStack> canEdit = source -> {
            CommandNode<CommandSourceStack> gamerule = dispatcher.getRoot().getChild("gamerule");
            return gamerule == null ? source.getEntity() == null : gamerule.getRequirement().test(source);
        };
        Command<CommandSourceStack> help = context -> run(context.getSource(), "", canEdit);
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("configstack").executes(help);
        // One literal per first word, so Tab offers them on every version, and the rest as free text.
        for (final String word : StackTools.WORDS) {
            RequiredArgumentBuilder<CommandSourceStack, String> rest = Commands.argument("args", greedyText());
            // From 26.4 on, only the game's own suggestion types are allowed, so item names are not
            // offered there; the words above still are.
            //#if MC < 26.4
            rest = rest.suggests((context, builder) -> suggest(context.getSource(), word, builder, canEdit));
            //#endif
            root.then(Commands.literal(word)
                .executes(context -> run(context.getSource(), word, canEdit))
                .then(rest.executes(context -> run(context.getSource(), word + " " + StringArgumentType.getString(context, "args"), canEdit))));
        }
        LiteralCommandNode<CommandSourceStack> command = dispatcher.register(root);
        // Short forms: /cs and /stacks work exactly like /configstack.
        dispatcher.register(Commands.literal("cs").executes(help).redirect(command));
        dispatcher.register(Commands.literal("stacks").executes(help).redirect(command));
    }

    private static int run(CommandSourceStack source, String line, Predicate<CommandSourceStack> canEdit) {
        String trimmed = line.trim();
        TOOLS.run(new FabricSender(source, canEdit), trimmed.isEmpty() ? new String[0] : trimmed.split("\\s+"));
        return 1;
    }

    private static CompletableFuture<Suggestions> suggest(CommandSourceStack source, String word, SuggestionsBuilder builder,
                                                         Predicate<CommandSourceStack> canEdit) {
        String typed = builder.getRemaining();
        SuggestionsBuilder last = builder.createOffset(builder.getStart() + typed.lastIndexOf(' ') + 1);
        for (String option : TOOLS.complete(new FabricSender(source, canEdit), (word + " " + typed).split(" ", -1))) last.suggest(option);
        return last.buildFuture();
    }

    /** What /configstack needs from the game: the config file and the items. */
    private static final class FabricHost implements StackTools.Host {
        @Override public String readConfig() throws IOException {
            return new String(Files.readAllBytes(configPath()), StandardCharsets.UTF_8);
        }
        @Override public void writeConfig(String text) throws IOException {
            Files.write(configPath(), text.getBytes(StandardCharsets.UTF_8));
        }
        @Override public void reload() { load(); }
        @Override public StackConfig config() { return config; }
        @Override public StackRules rules() { return rules; }
        @Override public List<CatalogItem> catalog() { return catalog; }
        @Override public int serverLimit() { return MAX_STACK_SIZE; }
        @Override public String serverLimitReason() {
            return "ConfigStackMC on Fabric allows at most " + MAX_STACK_SIZE + " items per stack.";
        }
        @Override public int currentSize(String itemId) {
            Item item = item(itemId);
            if (item == null) return -1;
            Integer configured = sizes.get(item);
            return configured != null ? configured : defaultMaxStackSize(item);
        }
    }

    /** A player, the console or a command block typing /configstack. */
    private static final class FabricSender implements StackTools.Sender {
        private final CommandSourceStack source;
        private final Predicate<CommandSourceStack> canEdit;

        FabricSender(CommandSourceStack source, Predicate<CommandSourceStack> canEdit) {
            this.source = source;
            this.canEdit = canEdit;
        }

        @Override public void send(String message) { ConfigStackMcMod.send(source, message, false); }

        @Override public boolean has(String permission) {
            return permission.equals(StackTools.PERM_INFO) || canEdit.test(source);
        }

        @Override public String heldItem() {
            if (!(source.getEntity() instanceof ServerPlayer)) return null;
            ItemStack stack = ((ServerPlayer) source.getEntity()).getMainHandItem();
            return stack.isEmpty() ? null : idOf(stack.getItem());
        }

        @Override public boolean openPanel(StackPanel panel) {
            if (!(source.getEntity() instanceof ServerPlayer)) return false;
            PanelMenu.open(panel, (ServerPlayer) source.getEntity());
            return true;
        }
    }

    /** Sends the open container and the cursor to the player again, after a click the server refused. */
    static void resync(ServerPlayer player) {
        if (player.containerMenu == null) return;
        //#if MC >= 1.17
        player.containerMenu.sendAllDataToRemote();
        //#else
        player.refreshContainer(player.containerMenu, player.containerMenu.getItems());
        //#endif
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

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".yml");
    }

    public static void load() {
        Path path = configPath();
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
        itemsById = byId;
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

    static String idOf(Item item) {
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

    static Component text(String message) {
        //#if MC >= 1.19
        return Component.literal(message);
        //#else
        return new TextComponent(message);
        //#endif
    }

    static void send(CommandSourceStack source, String message, boolean tellOperators) {
        Component component = text(message);
        //#if MC >= 1.20
        source.sendSuccess(() -> component, tellOperators);
        //#else
        source.sendSuccess(component, tellOperators);
        //#endif
    }

    /** The item with this id, or null. */
    static Item item(String id) {
        return itemsById.get(id);
    }
}
