// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.common;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The settings panel behind {@code /configstack menu}: a 6-row chest where every icon is an item or a
 * category and clicks change its stack size. Paper and Fabric only draw the icons and pass on clicks,
 * so the panel works the same on both and needs nothing in the player's own game.
 */
public final class StackPanel {
    public static final int ROWS = 6;
    public static final int SIZE = ROWS * 9;
    private static final int PER_PAGE = 45;

    public static final int SLOT_PREVIOUS = 45;
    public static final int SLOT_ITEMS = 46;
    public static final int SLOT_CATEGORIES = 47;
    public static final int SLOT_HELP = 48;
    public static final int SLOT_ADD = 49;
    public static final int SLOT_LIMIT = 50;
    public static final int SLOT_UNDO = 51;
    public static final int SLOT_RELOAD = 52;
    public static final int SLOT_NEXT = 53;

    public enum View { ITEMS, CATEGORIES }

    public enum Click { LEFT, RIGHT, SHIFT_LEFT, SHIFT_RIGHT, DROP, OTHER }

    /** One slot of the panel. An empty slot is null. */
    public static final class Icon {
        public final String itemId;
        public final String name;
        public final int count;

        Icon(String itemId, String name, int count) {
            this.itemId = itemId;
            this.name = name;
            this.count = Math.max(1, Math.min(64, count));
        }
    }

    private final StackTools tools;
    private final StackTools.Sender sender;
    private View view = View.ITEMS;
    private int page;
    /** What each content slot on this page stands for: an item id or a category name. */
    private final String[] keys = new String[PER_PAGE];

    public StackPanel(StackTools tools, StackTools.Sender sender) {
        this.tools = tools;
        this.sender = sender;
    }

    public String title() {
        return view == View.ITEMS ? "Stack sizes: items" : "Stack sizes: categories";
    }

    public View view() {
        return view;
    }

    /** The icons for every slot, top-left first. */
    public Icon[] render() {
        Icon[] icons = new Icon[SIZE];
        for (int i = 0; i < PER_PAGE; i++) keys[i] = null;
        int total;
        if (view == View.ITEMS) {
            List<Map.Entry<String, StackRules.Match>> items = tools.customItems();
            total = items.size();
            page = clampPage(total);
            for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < total; i++) {
                Map.Entry<String, StackRules.Match> entry = items.get(page * PER_PAGE + i);
                StackRule rule = entry.getValue().rule();
                int size = entry.getValue().maxStackSize();
                String from = rule.kind() == StackRule.Kind.ITEM ? "" : " §8(" + rule.describe() + ")";
                icons[i] = new Icon(entry.getKey(), "§e" + StackTools.shortId(entry.getKey()) + "§7: §f" + size + from, size);
                keys[i] = entry.getKey();
            }
            if (total == 0) {
                icons[22] = new Icon("minecraft:paper", "§7No item has a custom size yet. Click an item in your inventory to add it.", 1);
            }
        } else {
            List<Category> categories = new ArrayList<>(Categories.all());
            total = categories.size();
            page = clampPage(total);
            for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < total; i++) {
                Category category = categories.get(page * PER_PAGE + i);
                Integer size = categorySize(category.name());
                int members = 0;
                String iconId = null;
                for (CatalogItem item : tools.host().catalog()) {
                    if (!category.contains(item)) continue;
                    members++;
                    if (iconId == null) iconId = item.id();
                }
                String state = size == null ? "§7not set" : "§f" + size;
                icons[i] = new Icon(iconId == null ? "minecraft:barrier" : iconId,
                    "§b" + category.name() + "§7: " + state + " §8(" + members + " items)", size == null ? 1 : size);
                keys[i] = category.name();
            }
        }
        int pages = Math.max(1, (total + PER_PAGE - 1) / PER_PAGE);
        if (page > 0) icons[SLOT_PREVIOUS] = new Icon("minecraft:arrow", "§fPrevious page (" + page + " of " + pages + ")", 1);
        if (page + 1 < pages) icons[SLOT_NEXT] = new Icon("minecraft:arrow", "§fNext page (" + (page + 2) + " of " + pages + ")", 1);
        icons[SLOT_ITEMS] = new Icon("minecraft:chest", (view == View.ITEMS ? "§a» " : "§f") + "Items with a custom size", 1);
        icons[SLOT_CATEGORIES] = new Icon("minecraft:bookshelf", (view == View.CATEGORIES ? "§a» " : "§f") + "Categories", 1);
        icons[SLOT_HELP] = new Icon("minecraft:book", "§eLeft +1, right -1, shift-click ±16, Q takes the line out", 1);
        icons[SLOT_ADD] = new Icon("minecraft:hopper", "§eClick an item in your own inventory to add it", 1);
        icons[SLOT_LIMIT] = new Icon("minecraft:paper", "§fTop limit: " + tools.limit() + " §7(/cs limit)", 1);
        if (tools.canUndo()) icons[SLOT_UNDO] = new Icon("minecraft:feather", "§6Undo the last change", 1);
        icons[SLOT_RELOAD] = new Icon("minecraft:emerald", "§aReload the config file", 1);
        return icons;
    }

    /** A click on the panel itself. */
    public void click(int slot, Click click) {
        try {
            if (slot >= 0 && slot < PER_PAGE) {
                String key = keys[slot];
                if (key == null) return;
                if (view == View.ITEMS) clickItem(key, click);
                else clickCategory(key, click);
                return;
            }
            switch (slot) {
                case SLOT_PREVIOUS: page = Math.max(0, page - 1); return;
                case SLOT_NEXT: page++; return;
                case SLOT_ITEMS: view = View.ITEMS; page = 0; return;
                case SLOT_CATEGORIES: view = View.CATEGORIES; page = 0; return;
                case SLOT_UNDO: tools.undo(sender, true); return;
                case SLOT_RELOAD: tools.run(sender, new String[] {"reload"}); return;
                default:
            }
        } catch (IllegalArgumentException e) {
            sender.send("§c" + e.getMessage());
        } catch (IOException e) {
            sender.send("§cCould not change the config file: " + e.getMessage());
        }
    }

    /** A click on an item in the player's own inventory: adds that item to the panel. */
    public void clickOwn(String itemId) {
        if (itemId == null) return;
        try {
            String id = ItemIds.normalize(itemId);
            if (!tools.host().rules().forItem(id).isPresent()) {
                int now = tools.host().currentSize(id);
                if (now < 0) return;
                tools.setItem(sender, id, Math.min(tools.limit(), now));
            }
            view = View.ITEMS;
            List<Map.Entry<String, StackRules.Match>> items = tools.customItems();
            for (int i = 0; i < items.size(); i++) if (items.get(i).getKey().equals(id)) page = i / PER_PAGE;
        } catch (IllegalArgumentException e) {
            sender.send("§c" + e.getMessage());
        } catch (IOException e) {
            sender.send("§cCould not change the config file: " + e.getMessage());
        }
    }

    private void clickItem(String id, Click click) throws IOException {
        if (click == Click.DROP) {
            tools.remove(sender, StackRule.Kind.ITEM, id);
            return;
        }
        int delta = delta(click);
        if (delta == 0) return;
        Optional<StackRules.Match> match = tools.host().rules().forItem(id);
        int now = match.isPresent() ? match.get().maxStackSize() : tools.host().currentSize(id);
        int next = Math.max(1, Math.min(tools.limit(), now + delta));
        if (next != now) tools.setItem(sender, id, next);
    }

    private void clickCategory(String name, Click click) throws IOException {
        if (click == Click.DROP) {
            tools.remove(sender, StackRule.Kind.CATEGORY, name);
            return;
        }
        int delta = delta(click);
        if (delta == 0) return;
        Integer now = categorySize(name);
        int next = now == null ? Math.min(64, tools.limit()) : Math.max(1, Math.min(tools.limit(), now + delta));
        if (now == null || next != now) tools.setCategory(sender, name, next);
    }

    private static int delta(Click click) {
        switch (click) {
            case LEFT: return 1;
            case RIGHT: return -1;
            case SHIFT_LEFT: return 16;
            case SHIFT_RIGHT: return -16;
            default: return 0;
        }
    }

    private Integer categorySize(String name) {
        for (StackRule rule : tools.host().config().rules(StackRule.Kind.CATEGORY)) {
            if (rule.key().equals(name)) return rule.maxStackSize();
        }
        return null;
    }

    private int clampPage(int total) {
        int pages = Math.max(1, (total + PER_PAGE - 1) / PER_PAGE);
        return Math.max(0, Math.min(page, pages - 1));
    }
}
