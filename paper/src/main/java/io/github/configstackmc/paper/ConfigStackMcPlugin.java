// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.paper;

import io.github.configstackmc.common.CatalogItem;
import io.github.configstackmc.common.ConfigLogger;
import io.github.configstackmc.common.StackConfig;
import io.github.configstackmc.common.StackConfigParser;
import io.github.configstackmc.common.StackPanel;
import io.github.configstackmc.common.StackRules;
import io.github.configstackmc.common.StackTools;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * One plugin jar for every Paper server from Minecraft 1.13 up.
 *
 * <p>This class only uses Bukkit API that exists since 1.13 and is compiled for Java 8. How the stack
 * sizes reach the game depends on the server: {@link ComponentApplier} on 1.20.5 and newer,
 * {@link ItemFieldApplier} before that.
 */
public final class ConfigStackMcPlugin extends JavaPlugin implements CommandExecutor, TabCompleter {
    private StackConfig config = StackConfig.empty();
    private StackRules rules = StackRules.empty();
    private List<CatalogItem> catalog = Collections.emptyList();
    private Map<String, Material> materialsById = Collections.emptyMap();
    private StackApplier applier;
    private InventoryGuard guard;
    /** Raises slots above 64 before Minecraft 1.20.5; null on newer servers. */
    private LegacySlotLimits slotLimits;
    private final StackTools tools = new StackTools(new PaperHost());

    @Override
    public void onEnable() {
        applier = ComponentApplier.createIfSupported(this);
        if (applier == null) {
            try {
                applier = ItemFieldApplier.create(getLogger());
                slotLimits = LegacySlotLimits.register(this);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
                getLogger().severe("This server version is not supported: ConfigStackMC could not find where it keeps "
                    + "item stack sizes (" + exception + "). Nothing was changed.");
                getServer().getPluginManager().disablePlugin(this);
                return;
            }
        }
        getLogger().info("Changing stack sizes through " + applier.describe() + ".");
        guard = new InventoryGuard(this);
        getServer().getPluginManager().registerEvents(guard, this);
        getServer().getPluginManager().registerEvents(new PanelMenu.Events(this), this);

        saveDefaultConfigFile();
        reloadRules();
        PluginCommand command = getCommand("configstack");
        if (command != null) {
            command.setExecutor(this);
            command.setTabCompleter(this);
        }
    }

    @Override
    public void onDisable() {
        if (applier != null) applier.restore();
    }

    private Path configPath() {
        return getDataFolder().toPath().resolve("config.yml");
    }

    private void saveDefaultConfigFile() {
        try {
            Files.createDirectories(getDataFolder().toPath());
            if (Files.notExists(configPath())) {
                Files.write(configPath(), StackConfigParser.DEFAULT_CONFIG.getBytes(StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            getLogger().severe("Unable to write default config.yml: " + e.getMessage());
        }
    }

    private void reloadRules() {
        try {
            String text = new String(Files.readAllBytes(configPath()), StandardCharsets.UTF_8);
            config = StackConfigParser.parse(text, logger());
        } catch (IOException e) {
            getLogger().severe("Unable to read config.yml: " + e.getMessage());
            return;
        }
        catalog = buildCatalog();
        StackRules resolved = StackRules.resolve(config, catalog, logger());
        resolved = resolved.capTo(applier.maxStackSize(), applier.limitReason(), logger());
        rules = resolved;

        Map<Material, Integer> sizes = new HashMap<>();
        for (Map.Entry<String, StackRules.Match> entry : rules.all().entrySet()) {
            Material material = materialsById.get(entry.getKey());
            if (material != null) sizes.put(material, entry.getValue().maxStackSize());
        }
        applier.apply(sizes);
        if (slotLimits != null) {
            int largest = 0;
            for (int size : sizes.values()) largest = Math.max(largest, size);
            slotLimits.setLargest(largest);
        }
        if (guard != null) guard.setChanged(sizes.keySet());
        getLogger().info("Loaded " + config.rules().size() + " config lines covering " + rules.size()
            + " items; skipped " + config.invalidRuleCount() + " invalid lines.");
    }

    /** Every real item on this server, with the item tags it belongs to. */
    private List<CatalogItem> buildCatalog() {
        Map<Material, Set<String>> tagsByMaterial = new HashMap<>();
        try {
            for (Tag<Material> tag : Bukkit.getTags(Tag.REGISTRY_ITEMS, Material.class)) {
                String tagId = tag.getKey().toString();
                for (Material material : tag.getValues()) {
                    Set<String> tags = tagsByMaterial.get(material);
                    if (tags == null) tagsByMaterial.put(material, tags = new HashSet<>());
                    tags.add(tagId);
                }
            }
        } catch (RuntimeException | LinkageError e) {
            getLogger().warning("Could not read item tags, so tag lines will not match anything: " + e);
        }

        List<CatalogItem> items = new ArrayList<>();
        Map<String, Material> byId = new HashMap<>();
        for (Material material : Material.values()) {
            if (!ItemNames.isRealItem(material)) continue;
            String id = ItemNames.id(material);
            Set<String> tags = tagsByMaterial.get(material);
            items.add(new CatalogItem(id, material.isBlock(), tags == null ? Collections.<String>emptySet() : tags));
            byId.put(id, material);
        }
        materialsById = byId;
        return items;
    }

    private ConfigLogger logger() {
        return new ConfigLogger() {
            public void warn(String m) { getLogger().warning(m); }
            public void info(String m) { getLogger().info(m); }
        };
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        tools.run(new BukkitSender(sender), args);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String a, String[] args) {
        return tools.complete(new BukkitSender(s), args);
    }

    /** What /configstack needs from the server: the config file and the items. */
    private final class PaperHost implements StackTools.Host {
        @Override public String readConfig() throws IOException {
            return new String(Files.readAllBytes(configPath()), StandardCharsets.UTF_8);
        }
        @Override public void writeConfig(String text) throws IOException {
            Files.write(configPath(), text.getBytes(StandardCharsets.UTF_8));
        }
        @Override public void reload() { reloadRules(); }
        @Override public StackConfig config() { return config; }
        @Override public StackRules rules() { return rules; }
        @Override public List<CatalogItem> catalog() { return catalog; }
        @Override public int serverLimit() { return applier.maxStackSize(); }
        @Override public String serverLimitReason() { return applier.limitReason(); }
        @Override public int currentSize(String itemId) {
            Material material = materialsById.get(itemId);
            if (material == null) return -1;
            Optional<StackRules.Match> match = rules.forItem(itemId);
            return match.isPresent() ? match.get().maxStackSize() : material.getMaxStackSize();
        }
    }

    /** A player, the console or a command block typing /configstack. */
    private final class BukkitSender implements StackTools.Sender {
        private final CommandSender sender;

        BukkitSender(CommandSender sender) {
            this.sender = sender;
        }

        @Override public void send(String message) { sender.sendMessage(message); }
        @Override public boolean has(String permission) { return sender.hasPermission(permission); }

        @Override
        @SuppressWarnings("deprecation")
        public String heldItem() {
            if (!(sender instanceof Player)) return null;
            Player player = (Player) sender;
            ItemStack item;
            try {
                item = player.getInventory().getItemInMainHand();
            } catch (LinkageError e) {
                // Minecraft 1.8 has one hand.
                item = player.getItemInHand();
            }
            if (item == null || item.getType() == Material.AIR) return null;
            return ItemNames.id(item.getType());
        }

        @Override
        public boolean openPanel(StackPanel panel) {
            if (!(sender instanceof Player)) return false;
            PanelMenu.open(panel, (Player) sender, materialsById);
            return true;
        }
    }
}
