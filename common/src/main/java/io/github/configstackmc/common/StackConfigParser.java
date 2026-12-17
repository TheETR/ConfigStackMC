// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.common;

import java.util.*;

/**
 * Reads the small YAML subset ConfigStackMC uses. It never throws on bad input: every line it cannot
 * use is skipped with a warning, so a typo never stops a server or a world from starting.
 */
public final class StackConfigParser {
    /** The most the config accepts. The Fabric mod reaches it; every other platform has a lower limit. */
    public static final int HARD_MAX_STACK_SIZE = 1_000_000;
    /** Since Minecraft 1.20.5 the game itself allows at most 99 per stack. */
    public static final int GAME_MAX_STACK_SIZE = 99;
    /** Before Minecraft 1.20.5 a stack count is saved and sent as one byte, so 127 is the most it can hold. */
    public static final int LEGACY_BYTE_MAX_STACK_SIZE = 127;
    /** Before Minecraft 1.20.5 a vanilla slot never holds more than 64, whatever an item asks for. */
    public static final int LEGACY_MAX_STACK_SIZE = 64;

    public static final String DEFAULT_CONFIG = String.join("\n",
        "# ConfigStackMC",
        "#",
        "# Nothing in this file changes the game until you remove a # in front of a line or add your own.",
        "# Stack sizes go from 1 up to max-allowed-stack-size. Each server type has its own top limit, and",
        "# larger numbers are lowered to it with a warning in the log:",
        "#   Paper and Spigot: 99 from Minecraft 1.20.5, 127 before that.",
        "#   Fabric: 1000000. Above 99 (above 127 before 1.20.5) players need ConfigStackMC in their own game too.",
        "# After editing, run /configstack reload. In game, /cs set and /cs menu change sizes without opening this file.",
        "",
        "max-allowed-stack-size: 1000000",
        "",
        "# Logs a warning when you raise items that keep their own data (shulker boxes, bundles, tools, armor...).",
        "warn-dangerous-items: true",
        "",
        "# Change a whole group of items with one line.",
        "# Run /configstack categories in game to see every category and how many items it has.",
        "categories:",
        "#  potions: 16",
        "#  soups: 16",
        "#  throwables: 64",
        "#  buckets: 16",
        "#  shulker_boxes: 16",
        "#  beds: 16",
        "#  signs: 64",
        "#  boats: 16",
        "#  music_discs: 16",
        "#  building_blocks: 99",
        "#  all_blocks: 99",
        "",
        "# Any item tag from the game, a mod or a datapack, written without the #.",
        "tags:",
        "#  minecraft:wool: 99",
        "#  minecraft:logs: 99",
        "",
        "# Single items. A line here always wins over categories and tags.",
        "items:",
        "#  ender_pearl: 64",
        "#  totem_of_undying: 4",
        "#  minecraft:cake: 16",
        "");

    private static final List<String> DANGEROUS = Arrays.asList("shulker_box", "bundle", "written_book", "filled_map");

    private enum Section { NONE, ITEMS, TAGS, CATEGORIES, UNKNOWN }

    private StackConfigParser() {}

    public static StackConfig parse(String text, ConfigLogger logger) {
        int maxAllowed = HARD_MAX_STACK_SIZE;
        boolean warnDangerous = true;
        int invalid = 0;
        Section section = Section.NONE;
        List<PendingRule> pending = new ArrayList<>();

        if (text.startsWith("﻿")) text = text.substring(1);
        String[] lines = text.split("\\R", -1);
        for (int index = 0; index < lines.length; index++) {
            int lineNumber = index + 1;
            String rawLine = lines[index];
            String line = stripComment(rawLine);
            if (line.trim().isEmpty()) continue;

            boolean indented = Character.isWhitespace(line.charAt(0));
            String trimmed = line.trim();
            int sep = keySeparator(trimmed);
            if (sep < 0) {
                logger.warn("Line " + lineNumber + ": skipping \"" + rawLine.trim() + "\" because it has no ':'");
                invalid++;
                continue;
            }
            String key = trimmed.substring(0, sep).trim();
            String value = trimmed.substring(sep + 1).trim();

            if (!indented) {
                if (value.isEmpty()) {
                    if (key.equals("items")) {
                        section = Section.ITEMS;
                    } else if (key.equals("tags")) {
                        section = Section.TAGS;
                    } else if (key.equals("categories")) {
                        section = Section.CATEGORIES;
                    } else {
                        logger.warn("Line " + lineNumber + ": unknown section \"" + key
                            + "\". Use categories:, tags: or items:");
                        section = Section.UNKNOWN;
                    }
                    continue;
                }
                section = Section.NONE;
                if (key.equals("max-allowed-stack-size")) {
                    maxAllowed = parseLimit(value, lineNumber, logger);
                } else if (key.equals("warn-dangerous-items")) {
                    warnDangerous = Boolean.parseBoolean(unquote(value));
                } else {
                    logger.warn("Line " + lineNumber + ": unknown setting \"" + key + "\" was ignored");
                }
                continue;
            }

            if (section == Section.NONE || section == Section.UNKNOWN) {
                if (section == Section.NONE) {
                    logger.warn("Line " + lineNumber + ": \"" + trimmed + "\" is indented but not under categories:, tags: or items:");
                }
                invalid++;
                continue;
            }

            try {
                pending.add(new PendingRule(selector(section, key), value, lineNumber));
            } catch (IllegalArgumentException ex) {
                logger.warn("Line " + lineNumber + ": skipping \"" + trimmed + "\": " + ex.getMessage());
                invalid++;
            }
        }

        int effectiveMax = Math.min(maxAllowed, HARD_MAX_STACK_SIZE);
        List<StackRule> rules = new ArrayList<>();
        for (PendingRule rule : pending) {
            int size;
            try {
                size = Integer.parseInt(unquote(rule.value()));
            } catch (NumberFormatException ex) {
                logger.warn("Line " + rule.line() + ": skipping " + rule.selector().describe()
                    + " because \"" + rule.value() + "\" is not a whole number");
                invalid++;
                continue;
            }
            if (size < 1 || size > effectiveMax) {
                logger.warn("Line " + rule.line() + ": skipping " + rule.selector().describe() + " because stack size "
                    + size + " is outside 1-" + effectiveMax);
                invalid++;
                continue;
            }
            StackRule stackRule = new StackRule(rule.selector().kind(), rule.selector().key(), size, rule.line());
            if (warnDangerous && stackRule.kind() == StackRule.Kind.ITEM && size > 1 && isDangerous(stackRule.key())) {
                logger.warn(stackRule.key() + " can carry its own data or durability, so stacking it may have side effects.");
            }
            rules.add(stackRule);
        }
        return new StackConfig(effectiveMax, warnDangerous, rules, invalid);
    }

    /** True for items that store contents, text or durability, where stacking can surprise players. */
    public static boolean isDangerous(String id) {
        String path = ItemIds.path(id);
        for (String dangerous : DANGEROUS) {
            if (path.contains(dangerous)) return true;
        }
        return path.endsWith("_sword") || path.endsWith("_pickaxe") || path.endsWith("_axe")
            || path.endsWith("_shovel") || path.endsWith("_hoe") || path.endsWith("_helmet")
            || path.endsWith("_chestplate") || path.endsWith("_leggings") || path.endsWith("_boots");
    }

    private static final class Selector {
        private final StackRule.Kind kind;
        private final String key;

        Selector(StackRule.Kind kind, String key) {
            this.kind = kind;
            this.key = key;
        }

        StackRule.Kind kind() { return kind; }
        String key() { return key; }

        String describe() {
            return new StackRule(kind, key, 1, 0).describe();
        }
    }

    private static final class PendingRule {
        private final Selector selector;
        private final String value;
        private final int line;

        PendingRule(Selector selector, String value, int line) {
            this.selector = selector;
            this.value = value;
            this.line = line;
        }

        Selector selector() { return selector; }
        String value() { return value; }
        int line() { return line; }
    }

    private static Selector selector(Section section, String rawKey) {
        String key = unquote(rawKey.trim());
        switch (section) {
            case ITEMS:
                return key.startsWith("#")
                    ? new Selector(StackRule.Kind.TAG, ItemIds.normalize(key.substring(1)))
                    : new Selector(StackRule.Kind.ITEM, ItemIds.normalize(key));
            case TAGS:
                return new Selector(StackRule.Kind.TAG, ItemIds.normalize(key.startsWith("#") ? key.substring(1) : key));
            case CATEGORIES: {
                String name = key.toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
                if (!Categories.find(name).isPresent()) {
                    throw new IllegalArgumentException("there is no category called \"" + key
                        + "\". Known categories: " + String.join(", ", Categories.names()));
                }
                return new Selector(StackRule.Kind.CATEGORY, name);
            }
            default:
                throw new IllegalStateException("No selector for section " + section);
        }
    }

    /**
     * Finds the ':' between key and value. Keys can contain ':' themselves ({@code minecraft:stone: 64}),
     * so this is the last ':' that is followed by whitespace or ends the line, outside quotes.
     */
    static int keySeparator(String line) {
        int found = -1;
        boolean quote = false;
        char quoteChar = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"' || c == '\'') {
                if (!quote) { quote = true; quoteChar = c; }
                else if (quoteChar == c) quote = false;
            } else if (c == ':' && !quote && (i + 1 == line.length() || Character.isWhitespace(line.charAt(i + 1)))) {
                found = i;
            }
        }
        if (found < 0) {
            // Be forgiving about a missing space before a number, like "bell:64".
            int last = line.lastIndexOf(':');
            if (last > 0 && line.substring(last + 1).trim().matches("\\d+")) return last;
        }
        return found;
    }

    private static int parseLimit(String value, int line, ConfigLogger logger) {
        try {
            int parsed = Integer.parseInt(unquote(value));
            if (parsed < 1) {
                logger.warn("Line " + line + ": max-allowed-stack-size must be at least 1, using " + HARD_MAX_STACK_SIZE);
                return HARD_MAX_STACK_SIZE;
            }
            return Math.min(parsed, HARD_MAX_STACK_SIZE);
        } catch (NumberFormatException ex) {
            logger.warn("Line " + line + ": max-allowed-stack-size is not a number, using " + HARD_MAX_STACK_SIZE);
            return HARD_MAX_STACK_SIZE;
        }
    }

    private static String unquote(String value) {
        if (value.length() >= 2
            && ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'")))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    static String stripComment(String line) {
        boolean quote = false;
        char quoteChar = 0;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if ((c == '"' || c == '\'') && (i == 0 || line.charAt(i - 1) != '\\')) {
                if (!quote) { quote = true; quoteChar = c; }
                else if (quoteChar == c) quote = false;
            }
            if (c == '#' && !quote && (i == 0 || Character.isWhitespace(line.charAt(i - 1)))) break;
            out.append(c);
        }
        return out.toString();
    }
}
