// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.common;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Every {@code /configstack} command, shared by Paper and Fabric so both behave the same. The game
 * side only says how to read and write the config, which items exist, and who is asking.
 */
public final class StackTools {
    /** What the server side gives the commands. */
    public interface Host {
        String readConfig() throws IOException;
        void writeConfig(String text) throws IOException;
        /** Reads the config again and applies it to the game. */
        void reload();
        StackConfig config();
        StackRules rules();
        List<CatalogItem> catalog();
        /** The most one stack can hold on this server, whatever the config says. */
        int serverLimit();
        /** Why {@link #serverLimit()} is what it is, for messages. */
        String serverLimitReason();
        /** The stack size the game uses for this item now, or -1 when there is no such item. */
        int currentSize(String itemId);
    }

    /** Whoever typed the command: a player, the console or a command block. */
    public interface Sender {
        void send(String message);
        boolean has(String permission);
        /** The id of the item in the main hand, or null for the console or an empty hand. */
        String heldItem();
        /** Opens the settings panel; false when the sender cannot see one, like the console. */
        boolean openPanel(StackPanel panel);
    }

    public static final String PERM_INFO = "configstack.info";
    public static final String PERM_EDIT = "configstack.edit";
    public static final String PERM_RELOAD = "configstack.reload";

    private static final int UNDO_STEPS = 20;
    private static final int PAGE = 12;

    private final Host host;
    private final Deque<String> undo = new ArrayDeque<>();

    public StackTools(Host host) {
        this.host = host;
    }

    public Host host() {
        return host;
    }

    // ---------------------------------------------------------------- running a command

    public void run(Sender sender, String[] args) {
        String sub = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
        String[] rest = Arrays.copyOfRange(args, Math.min(1, args.length), args.length);
        try {
            switch (sub) {
                case "help": help(sender); return;
                case "reload":
                    if (!allowed(sender, PERM_RELOAD)) return;
                    host.reload();
                    sender.send("§aConfigStackMC reloaded: " + host.rules().size() + " items have a custom stack size.");
                    return;
                case "info": case "get":
                    if (!allowed(sender, PERM_INFO)) return;
                    info(sender, rest.length == 0 ? null : rest[0]);
                    return;
                case "categories":
                    if (!allowed(sender, PERM_INFO)) return;
                    sendAll(sender, rest.length == 0 ? CategoryReport.overview(host.catalog()) : CategoryReport.members(rest[0], host.catalog()));
                    return;
                case "list":
                    if (!allowed(sender, PERM_INFO)) return;
                    list(sender, rest.length == 0 ? 1 : number(rest[0]));
                    return;
                case "search": case "find":
                    if (!allowed(sender, PERM_INFO)) return;
                    if (rest.length == 0) { usage(sender, "search <part of a name>"); return; }
                    search(sender, rest[0]);
                    return;
                case "set":
                    if (!allowed(sender, PERM_EDIT)) return;
                    set(sender, rest);
                    return;
                case "reset": case "unset":
                    if (!allowed(sender, PERM_EDIT)) return;
                    reset(sender, rest);
                    return;
                case "limit":
                    if (rest.length == 0) {
                        if (!allowed(sender, PERM_INFO)) return;
                        sender.send("§eStack sizes go up to " + limit() + " here. " + limitWhy());
                        return;
                    }
                    if (!allowed(sender, PERM_EDIT)) return;
                    setLimit(sender, rest[0]);
                    return;
                case "undo":
                    if (!allowed(sender, PERM_EDIT)) return;
                    undo(sender);
                    return;
                case "menu": case "gui": case "panel":
                    if (!allowed(sender, PERM_EDIT)) return;
                    if (!sender.openPanel(new StackPanel(this, sender))) sender.send("§cOnly a player in the game can open the settings panel.");
                    return;
                default:
                    sender.send("§cUnknown command " + args[0] + ".");
                    help(sender);
            }
        } catch (IllegalArgumentException e) {
            sender.send("§c" + e.getMessage());
        } catch (IOException e) {
            sender.send("§cCould not change the config file: " + e.getMessage());
        }
    }

    private void help(Sender sender) {
        sender.send("§eConfigStackMC commands (/cs works too):");
        sender.send("§f/cs set <amount> §7- the item in your hand");
        sender.send("§f/cs set <item> <amount> §7- one item; +8 or -8 changes it by that much");
        sender.send("§f/cs set category <name> <amount> §7| §f/cs set tag <tag> <amount>");
        sender.send("§f/cs reset [item] §7| §f/cs reset category <name> §7| §f/cs reset tag <tag>");
        sender.send("§f/cs info [item] §7| §f/cs list [page] §7| §f/cs search <text>");
        sender.send("§f/cs menu §7- settings panel  §f/cs undo §7- take back the last change");
        sender.send("§f/cs limit [amount] §7| §f/cs categories [name] §7| §f/cs reload");
    }

    private boolean allowed(Sender sender, String permission) {
        if (sender.has(permission)) return true;
        sender.send("§cYou do not have permission.");
        return false;
    }

    private static void usage(Sender sender, String text) {
        sender.send("§cUsage: /cs " + text);
    }

    private static void sendAll(Sender sender, List<String> lines) {
        for (String line : lines) sender.send(line);
    }

    private static int number(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("\"" + raw + "\" is not a whole number.");
        }
    }

    // ---------------------------------------------------------------- reading

    private void info(Sender sender, String raw) {
        String id = raw == null ? held(sender) : ItemIds.normalize(raw);
        int now = host.currentSize(id);
        if (now < 0) throw new IllegalArgumentException("Unknown item: " + id);
        sender.send("§eItem: " + id);
        sender.send("Configured stack size: " + CategoryReport.source(host.rules(), id));
        sender.send("Stack size on this server now: " + now);
        sender.send("Modified by ConfigStackMC: " + host.rules().forItem(id).isPresent());
    }

    private void list(Sender sender, int page) {
        List<StackRule> lines = new ArrayList<>(host.config().rules());
        if (lines.isEmpty()) {
            sender.send("§eThe config changes no stack sizes yet. Try /cs set <amount> with an item in your hand, or /cs menu.");
            return;
        }
        int pages = (lines.size() + PAGE - 1) / PAGE;
        page = Math.max(1, Math.min(page, pages));
        sender.send("§eConfig lines, page " + page + " of " + pages + " (" + lines.size() + " lines, " + host.rules().size() + " items):");
        for (StackRule rule : lines.subList((page - 1) * PAGE, Math.min(lines.size(), page * PAGE))) {
            int count = rule.kind() == StackRule.Kind.ITEM ? 1 : host.rules().groupSize(rule);
            sender.send("§f" + rule.describe() + "§7: §f" + rule.maxStackSize()
                + (rule.kind() == StackRule.Kind.ITEM ? "" : " §7(" + count + " items)"));
        }
        if (page < pages) sender.send("§7/cs list " + (page + 1) + " for more.");
    }

    private void search(Sender sender, String text) {
        String needle = text.toLowerCase(Locale.ROOT);
        List<String> hits = new ArrayList<>();
        for (CatalogItem item : host.catalog()) if (item.id().contains(needle)) hits.add(item.id());
        Collections.sort(hits);
        if (hits.isEmpty()) {
            sender.send("§eNo item has \"" + text + "\" in its name.");
            return;
        }
        sender.send("§e" + hits.size() + " items match \"" + text + "\":");
        for (String id : hits.subList(0, Math.min(PAGE, hits.size()))) {
            boolean custom = host.rules().forItem(id).isPresent();
            sender.send((custom ? "§a" : "§f") + shortId(id) + "§7: " + host.currentSize(id) + (custom ? " (set by the config)" : ""));
        }
        if (hits.size() > PAGE) sender.send("§7and " + (hits.size() - PAGE) + " more. Type more of the name to narrow it down.");
    }

    // ---------------------------------------------------------------- changing

    /** The largest stack size a command may set right now. */
    public int limit() {
        return Math.max(1, Math.min(host.config().maxAllowedStackSize(), host.serverLimit()));
    }

    private String limitWhy() {
        if (host.serverLimit() <= host.config().maxAllowedStackSize()) return host.serverLimitReason();
        return "That is max-allowed-stack-size in the config; /cs limit <amount> raises it up to " + host.serverLimit() + ".";
    }

    private void set(Sender sender, String[] args) throws IOException {
        if (args.length == 0) { usage(sender, "set <amount>, /cs set <item> <amount> or /cs set category <name> <amount>"); return; }
        String first = args[0].toLowerCase(Locale.ROOT);
        if ((first.equals("category") || first.equals("tag")) && args.length >= 2) {
            if (args.length < 3) { usage(sender, "set " + first + " <name> <amount>"); return; }
            StackRule.Kind kind = first.equals("category") ? StackRule.Kind.CATEGORY : StackRule.Kind.TAG;
            String key = ConfigEditor.normalize(kind, args[1]);
            int size = amount(args[2], groupSize(kind, key));
            change(sender, ConfigEditor.set(read(), kind, key, size),
                "§a" + describe(kind, key) + " is now " + size + ".");
            return;
        }
        String id;
        String amount;
        if (args.length == 1) {
            id = held(sender);
            amount = args[0];
        } else {
            id = ItemIds.normalize(args[0]);
            amount = args[1];
        }
        setItem(sender, id, amount(amount, currentOrThrow(id)));
    }

    /** Sets one item line; also used by the settings panel. */
    public void setItem(Sender sender, String id, int size) throws IOException {
        currentOrThrow(id);
        change(sender, ConfigEditor.set(read(), StackRule.Kind.ITEM, id, size), "§a" + shortId(id) + " now stacks to " + size + ".");
    }

    /** Sets one category line; also used by the settings panel. */
    public void setCategory(Sender sender, String name, int size) throws IOException {
        change(sender, ConfigEditor.set(read(), StackRule.Kind.CATEGORY, name, checked(size)), "§aCategory " + name + " is now " + size + ".");
    }

    private void reset(Sender sender, String[] args) throws IOException {
        String first = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if ((first.equals("category") || first.equals("tag")) && args.length >= 2) {
            StackRule.Kind kind = first.equals("category") ? StackRule.Kind.CATEGORY : StackRule.Kind.TAG;
            remove(sender, kind, args[1]);
            return;
        }
        remove(sender, StackRule.Kind.ITEM, args.length == 0 ? held(sender) : args[0]);
    }

    /** Takes one line out of the config; also used by the settings panel. */
    public void remove(Sender sender, StackRule.Kind kind, String raw) throws IOException {
        String key = ConfigEditor.normalize(kind, raw);
        String before = read();
        String after = ConfigEditor.remove(before, kind, key);
        if (after.equals(before)) {
            String extra = "";
            if (kind == StackRule.Kind.ITEM && host.rules().forItem(key).isPresent()) {
                extra = " Its size comes from " + host.rules().forItem(key).get().rule().describe() + ".";
            }
            sender.send("§e" + describe(kind, key) + " has no line of its own in the config." + extra);
            return;
        }
        change(sender, after, "§a" + describe(kind, key) + " is back to normal.");
    }

    private void setLimit(Sender sender, String raw) throws IOException {
        int value = number(raw);
        if (value < 1 || value > host.serverLimit()) {
            throw new IllegalArgumentException("The limit can go from 1 to " + host.serverLimit() + " here. " + host.serverLimitReason());
        }
        change(sender, ConfigEditor.setting(read(), "max-allowed-stack-size", String.valueOf(value)),
            "§aStack sizes can now go up to " + value + ".");
    }

    private void undo(Sender sender) throws IOException {
        String previous = undo.pollFirst();
        if (previous == null) {
            sender.send("§eThere is nothing to undo since the server started.");
            return;
        }
        host.writeConfig(previous);
        host.reload();
        sender.send("§aThe last change was taken back. " + undo.size() + " more can be undone.");
    }

    public boolean canUndo() {
        return !undo.isEmpty();
    }

    /** Undo for the settings panel. */
    public void undo(Sender sender, boolean quiet) throws IOException {
        if (quiet && undo.isEmpty()) return;
        undo(sender);
    }

    private String read() throws IOException {
        return host.readConfig();
    }

    private void change(Sender sender, String text, String done) throws IOException {
        String before = read();
        if (text.equals(before)) {
            sender.send("§eNothing changed.");
            return;
        }
        host.writeConfig(text);
        undo.addFirst(before);
        while (undo.size() > UNDO_STEPS) undo.removeLast();
        host.reload();
        sender.send(done);
    }

    private String held(Sender sender) {
        String id = sender.heldItem();
        if (id == null) throw new IllegalArgumentException("Hold an item in your main hand, or name the item.");
        return id;
    }

    private int currentOrThrow(String id) {
        int now = host.currentSize(id);
        if (now < 0) throw new IllegalArgumentException("Unknown item: " + id);
        return now;
    }

    private int groupSize(StackRule.Kind kind, String key) {
        for (StackRule rule : host.config().rules()) {
            if (rule.kind() == kind && rule.key().equals(key)) return rule.maxStackSize();
        }
        return 64;
    }

    /** Reads an amount: a plain number, or +n / -n from the current size. */
    private int amount(String raw, int current) {
        String text = raw.trim();
        int value = text.startsWith("+") || text.startsWith("-") ? current + number(text) : number(text);
        if (text.startsWith("+") || text.startsWith("-")) value = Math.max(1, Math.min(limit(), value));
        return checked(value);
    }

    int checked(int value) {
        if (value < 1 || value > limit()) {
            throw new IllegalArgumentException("Stack sizes go from 1 to " + limit() + " here. " + limitWhy());
        }
        return value;
    }

    private static String describe(StackRule.Kind kind, String key) {
        switch (kind) {
            case ITEM: return shortId(key);
            case TAG: return "Tag #" + key;
            default: return "Category " + key;
        }
    }

    static String shortId(String id) {
        return id.startsWith("minecraft:") ? ItemIds.path(id) : id;
    }

    // ---------------------------------------------------------------- tab completion

    private static final List<String> SUBCOMMANDS = Arrays.asList(
        "set", "reset", "info", "list", "search", "menu", "undo", "limit", "categories", "reload", "help");

    /** Every first word /configstack takes, short forms included. */
    public static final List<String> WORDS = Collections.unmodifiableList(Arrays.asList(
        "set", "reset", "unset", "info", "get", "list", "search", "find", "menu", "gui", "panel", "undo", "limit",
        "categories", "reload", "help"));

    /** The suggestions for the last word in args. */
    public List<String> complete(Sender sender, String[] args) {
        if (args.length <= 1) {
            List<String> allowed = new ArrayList<>();
            for (String sub : SUBCOMMANDS) {
                String permission = sub.equals("reload") ? PERM_RELOAD
                    : Arrays.asList("set", "reset", "menu", "undo").contains(sub) ? PERM_EDIT : PERM_INFO;
                if (sender.has(permission)) allowed.add(sub);
            }
            return filter(allowed, args.length == 0 ? "" : args[0]);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        String last = args[args.length - 1];
        int position = args.length - 1;
        switch (sub) {
            case "set": {
                if (position == 1) {
                    Set<String> options = new LinkedHashSet<>(amounts(sender.heldItem() == null ? 64 : host.currentSize(sender.heldItem())));
                    options.add("category");
                    options.add("tag");
                    options.addAll(items(last));
                    return filter(options, last);
                }
                String kind = args[1].toLowerCase(Locale.ROOT);
                if (kind.equals("category") || kind.equals("tag")) {
                    if (position == 2) return filter(kind.equals("category") ? Categories.names() : tags(), last);
                    if (position == 3) return filter(amounts(64), last);
                    return Collections.emptyList();
                }
                if (position == 2) {
                    int now = 64;
                    try { now = Math.max(1, host.currentSize(ItemIds.normalize(args[1]))); } catch (IllegalArgumentException ignored) { }
                    return filter(amounts(now), last);
                }
                return Collections.emptyList();
            }
            case "reset": case "unset": {
                if (position == 1) {
                    Set<String> options = new LinkedHashSet<>(Arrays.asList("category", "tag"));
                    for (StackRule rule : host.config().rules(StackRule.Kind.ITEM)) options.add(shortId(rule.key()));
                    return filter(options, last);
                }
                if (position == 2) {
                    StackRule.Kind kind = args[1].equalsIgnoreCase("tag") ? StackRule.Kind.TAG
                        : args[1].equalsIgnoreCase("category") ? StackRule.Kind.CATEGORY : null;
                    if (kind == null) return Collections.emptyList();
                    List<String> keys = new ArrayList<>();
                    for (StackRule rule : host.config().rules(kind)) keys.add(rule.key());
                    return filter(keys, last);
                }
                return Collections.emptyList();
            }
            case "info": case "get":
                return position == 1 ? filter(items(last), last) : Collections.<String>emptyList();
            case "categories":
                return position == 1 ? filter(Categories.names(), last) : Collections.<String>emptyList();
            case "limit":
                return position == 1 ? filter(Arrays.asList(String.valueOf(host.serverLimit()), "64", "99"), last) : Collections.<String>emptyList();
            default:
                return Collections.emptyList();
        }
    }

    private List<String> amounts(int current) {
        Set<String> out = new LinkedHashSet<>();
        for (int value : new int[] {1, 16, 32, 64, 99, 127, 256, 1000}) if (value <= limit()) out.add(String.valueOf(value));
        out.add(String.valueOf(limit()));
        if (current > 0) {
            out.add("+" + Math.min(16, Math.max(1, limit() - current)));
            out.add("-" + Math.min(16, Math.max(1, current - 1)));
        }
        return new ArrayList<>(out);
    }

    /** Item ids to suggest: the short name for vanilla items, the full id once a ':' is typed or for mods. */
    private List<String> items(String typed) {
        boolean full = typed.contains(":");
        Set<String> out = new TreeSet<>();
        for (CatalogItem item : host.catalog()) out.add(full || !item.vanilla() ? item.id() : item.path());
        return new ArrayList<>(out);
    }

    private Collection<String> tags() {
        Set<String> out = new TreeSet<>();
        for (CatalogItem item : host.catalog()) out.addAll(item.tags());
        return out;
    }

    private static List<String> filter(Collection<String> options, String typed) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String option : options) {
            if (option.startsWith(prefix) || (option.indexOf(':') >= 0 && option.substring(option.indexOf(':') + 1).startsWith(prefix))) {
                out.add(option);
            }
        }
        return out;
    }

    /** The items with a custom size, sorted by id, with their sizes; for the settings panel. */
    public List<Map.Entry<String, StackRules.Match>> customItems() {
        List<Map.Entry<String, StackRules.Match>> entries = new ArrayList<>(host.rules().all().entrySet());
        entries.sort(Map.Entry.comparingByKey());
        return entries;
    }
}
