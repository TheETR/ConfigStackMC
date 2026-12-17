// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.common;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

class StackToolsTest {
    /** A pretend server with a handful of items and a stack limit of 99. */
    static final class FakeHost implements StackTools.Host {
        String text = StackConfigParser.DEFAULT_CONFIG;
        StackConfig config;
        StackRules rules;
        final List<CatalogItem> catalog = Arrays.asList(
            new CatalogItem("minecraft:egg", false, Collections.<String>emptySet()),
            new CatalogItem("minecraft:ender_pearl", false, Collections.<String>emptySet()),
            new CatalogItem("minecraft:potion", false, Collections.<String>emptySet()),
            new CatalogItem("minecraft:white_wool", true, Collections.singleton("minecraft:wool")),
            new CatalogItem("minecraft:stone", true, Collections.<String>emptySet()));
        int writes;

        FakeHost() { reload(); }

        public String readConfig() { return text; }
        public void writeConfig(String t) { text = t; writes++; }
        public void reload() {
            config = StackConfigParser.parse(text, ConfigLogger.noop());
            rules = StackRules.resolve(config, catalog, ConfigLogger.noop()).capTo(99, "the test limit", ConfigLogger.noop());
        }
        public StackConfig config() { return config; }
        public StackRules rules() { return rules; }
        public List<CatalogItem> catalog() { return catalog; }
        public int serverLimit() { return 99; }
        public String serverLimitReason() { return "The test server allows 99."; }
        public int currentSize(String id) {
            for (CatalogItem item : catalog) {
                if (item.id().equals(id)) return rules.forItem(id).map(StackRules.Match::maxStackSize).orElse(id.equals("minecraft:egg") ? 16 : 64);
            }
            return -1;
        }
    }

    static final class FakeSender implements StackTools.Sender {
        final List<String> said = new ArrayList<>();
        String hand;
        boolean op = true;
        StackPanel panel;

        public void send(String message) { said.add(message.replaceAll("§.", "")); }
        public boolean has(String permission) { return op || permission.equals(StackTools.PERM_INFO); }
        public String heldItem() { return hand; }
        public boolean openPanel(StackPanel p) { panel = p; return hand != null; }
        String last() { return said.get(said.size() - 1); }
    }

    private final FakeHost host = new FakeHost();
    private final StackTools tools = new StackTools(host);
    private final FakeSender me = new FakeSender();

    private void run(String line) { tools.run(me, line.split(" ")); }

    @Test void setsTheItemInHandAndANamedItem() {
        me.hand = "minecraft:egg";
        run("set 32");
        assertEquals(32, host.currentSize("minecraft:egg"));
        run("set ender_pearl 8");
        assertEquals(8, host.currentSize("minecraft:ender_pearl"));
        run("set ender_pearl +4");
        assertEquals(12, host.currentSize("minecraft:ender_pearl"));
        assertTrue(host.text.contains("  egg: 32\n  ender_pearl: 12\n"), host.text);
    }

    @Test void refusesSizesAboveTheLimit() {
        run("set egg 500");
        assertTrue(me.last().contains("from 1 to 99"), me.last());
        assertEquals(0, host.writes);
        run("set egg +500");
        assertEquals(99, host.currentSize("minecraft:egg"));
    }

    @Test void setsCategoriesAndTagsAndResetsThem() {
        run("set category potions 8");
        assertEquals(8, host.currentSize("minecraft:potion"));
        run("set tag minecraft:wool 50");
        assertEquals(50, host.currentSize("minecraft:white_wool"));
        run("reset category potions");
        assertEquals(64, host.currentSize("minecraft:potion"));
        run("reset tag #minecraft:wool");
        assertEquals(64, host.currentSize("minecraft:white_wool"));
    }

    @Test void undoTakesBackChangesInOrder() {
        run("set egg 2");
        run("set egg 3");
        run("undo");
        assertEquals(2, host.currentSize("minecraft:egg"));
        run("undo");
        assertEquals(16, host.currentSize("minecraft:egg"));
        assertEquals(StackConfigParser.DEFAULT_CONFIG, host.text);
        run("undo");
        assertTrue(me.last().contains("nothing to undo"));
    }

    @Test void limitChangesTheConfigSetting() {
        run("limit 40");
        assertEquals(40, host.config().maxAllowedStackSize());
        run("set egg 41");
        assertTrue(me.last().contains("from 1 to 40"), me.last());
        run("limit 100");
        assertTrue(me.last().contains("from 1 to 99"), me.last());
    }

    @Test void playersWithoutPermissionCanOnlyLook() {
        me.op = false;
        run("set egg 2");
        assertEquals("You do not have permission.", me.last());
        run("info egg");
        assertTrue(me.said.contains("Item: minecraft:egg"));
        assertFalse(tools.complete(me, new String[] {""}).contains("set"));
    }

    @Test void infoListAndSearchAnswer() {
        run("set egg 5");
        run("info minecraft:egg");
        assertTrue(me.said.contains("Configured stack size: 5 (from item minecraft:egg, line 40)"), String.join("|", me.said));
        run("list");
        assertTrue(me.last().startsWith("item minecraft:egg: 5"), me.last());
        run("search pearl");
        assertTrue(me.last().startsWith("ender_pearl: 64"), me.last());
    }

    @Test void completesSubcommandsItemsAndAmounts() {
        assertEquals(Arrays.asList("set", "search"), tools.complete(me, new String[] {"se"}));
        assertTrue(tools.complete(me, new String[] {"set", "ender"}).contains("ender_pearl"));
        assertTrue(tools.complete(me, new String[] {"set", "category", "pot"}).contains("potions"));
        assertTrue(tools.complete(me, new String[] {"set", "egg", ""}).contains("99"));
    }

    @Test void panelChangesSizesWithClicks() {
        me.hand = "minecraft:egg";
        run("menu");
        StackPanel panel = me.panel;
        assertNotNull(panel);
        panel.clickOwn("minecraft:egg");
        StackPanel.Icon[] icons = panel.render();
        assertEquals("minecraft:egg", icons[0].itemId);
        assertEquals(16, icons[0].count);
        panel.click(0, StackPanel.Click.LEFT);
        panel.click(0, StackPanel.Click.SHIFT_LEFT);
        assertEquals(33, host.currentSize("minecraft:egg"));
        panel.click(0, StackPanel.Click.DROP);
        assertEquals(16, host.currentSize("minecraft:egg"));
        assertNull(panel.render()[0]);

        panel.click(StackPanel.SLOT_CATEGORIES, StackPanel.Click.LEFT);
        StackPanel.Icon[] categories = panel.render();
        int potions = -1;
        for (int i = 0; i < 45; i++) if (categories[i] != null && categories[i].name.contains("potions")) potions = i;
        assertTrue(potions >= 0);
        panel.click(potions, StackPanel.Click.LEFT);
        assertEquals(64, host.currentSize("minecraft:potion"));
        panel.click(potions, StackPanel.Click.SHIFT_RIGHT);
        assertEquals(48, host.currentSize("minecraft:potion"));
        panel.click(StackPanel.SLOT_UNDO, StackPanel.Click.LEFT);
        assertEquals(64, host.currentSize("minecraft:potion"));
    }

    @Test void customItemsAreSorted() {
        run("set stone 2");
        run("set egg 3");
        List<Map.Entry<String, StackRules.Match>> items = tools.customItems();
        assertEquals("minecraft:egg", items.get(0).getKey());
    }
}
