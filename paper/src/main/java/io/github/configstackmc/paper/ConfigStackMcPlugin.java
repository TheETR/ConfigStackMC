// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.paper;

import io.github.configstackmc.common.CatalogItem;
import io.github.configstackmc.common.Categories;
import io.github.configstackmc.common.CategoryReport;
import io.github.configstackmc.common.ConfigLogger;
import io.github.configstackmc.common.ItemIds;
import io.github.configstackmc.common.StackConfig;
import io.github.configstackmc.common.StackConfigParser;
import io.github.configstackmc.common.StackRules;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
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

    @Override
    public void onEnable() {
        applier = ComponentApplier.createIfSupported(this);
        if (applier == null) {
            try {
                applier = ItemFieldApplier.create(getLogger());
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
        if (applier.maxStackSize() < StackConfigParser.GAME_MAX_STACK_SIZE) {
            resolved = resolved.capTo(applier.maxStackSize(),
                "Minecraft before 1.20.5 cannot hold more than " + applier.maxStackSize() + " items in one slot.", logger());
        }
        rules = resolved;

        Map<Material, Integer> sizes = new HashMap<>();
        for (Map.Entry<String, StackRules.Match> entry : rules.all().entrySet()) {
            Material material = materialsById.get(entry.getKey());
            if (material != null) sizes.put(material, entry.getValue().maxStackSize());
        }
        applier.apply(sizes);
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
            if (!isRealItem(material)) continue;
            String id = material.getKey().toString();
            Set<String> tags = tagsByMaterial.get(material);
            items.add(new CatalogItem(id, material.isBlock(), tags == null ? Collections.<String>emptySet() : tags));
            byId.put(id, material);
        }
        materialsById = byId;
        return items;
    }

    private static boolean isRealItem(Material material) {
        if (material.isLegacy() || !material.isItem()) return false;
        String name = material.name();
        return !name.equals("AIR") && !name.endsWith("_AIR");
    }

    private ConfigLogger logger() {
        return new ConfigLogger() {
            public void warn(String m) { getLogger().warning(m); }
            public void info(String m) { getLogger().info(m); }
        };
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) return false;
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload":
                if (!sender.hasPermission("configstack.reload")) return noPerm(sender);
                reloadRules();
                sender.sendMessage(ChatColor.GREEN + "ConfigStackMC reloaded: " + rules.size() + " items have a custom stack size.");
                return true;
            case "info":
                if (args.length < 2) return false;
                if (!sender.hasPermission("configstack.info")) return noPerm(sender);
                info(sender, args[1]);
                return true;
            case "categories": {
                if (!sender.hasPermission("configstack.info")) return noPerm(sender);
                List<String> lines = args.length > 1
                    ? CategoryReport.members(args[1], catalog)
                    : CategoryReport.overview(catalog);
                for (String line : lines) sender.sendMessage(line);
                return true;
            }
            default:
                return false;
        }
    }

    private boolean noPerm(CommandSender s) {
        s.sendMessage(ChatColor.RED + "You do not have permission.");
        return true;
    }

    private void info(CommandSender s, String raw) {
        try {
            String id = ItemIds.normalize(raw);
            Material mat = materialsById.get(id);
            if (mat == null) {
                s.sendMessage(ChatColor.RED + "Unknown item: " + id);
                return;
            }
            Optional<StackRules.Match> match = rules.forItem(id);
            int now = mat.getMaxStackSize();
            s.sendMessage(ChatColor.YELLOW + "Item: " + id);
            s.sendMessage("Configured stack size: " + CategoryReport.source(rules, id));
            s.sendMessage("Stack size on this server now: " + now);
            s.sendMessage("Modified by ConfigStackMC: " + match.isPresent());
        } catch (Exception e) {
            s.sendMessage(ChatColor.RED + String.valueOf(e.getMessage()));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String a, String[] args) {
        if (args.length == 1) return filter(Arrays.asList("reload", "info", "categories"), args[0]);
        if (args.length == 2 && args[0].equalsIgnoreCase("categories")) return filter(Categories.names(), args[1]);
        return Collections.emptyList();
    }

    private static List<String> filter(Collection<String> options, String typed) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String option : options) if (option.startsWith(prefix)) out.add(option);
        return out;
    }
}
