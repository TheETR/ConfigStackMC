// ConfigStackMC by TheETR. MIT License, see LICENSE.

package io.github.configstackmc.common;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Changes single lines of the config text and keeps everything else as it was, comments and order
 * included. The in-game commands and the settings panel use it, so admins never have to open the file.
 */
public final class ConfigEditor {
    private ConfigEditor() {}

    /** Sets one item, tag or category line, adding it to its section (and the section) when missing. */
    public static String set(String text, StackRule.Kind kind, String rawKey, int size) {
        String key = normalize(kind, rawKey);
        Doc doc = new Doc(text);
        String entry = "  " + written(kind, key) + ": " + size;
        int header = doc.header(section(kind));
        if (header < 0) {
            if (!doc.lines.isEmpty() && !doc.lines.get(doc.lines.size() - 1).trim().isEmpty()) doc.lines.add("");
            doc.lines.add(section(kind) + ":");
            doc.lines.add(entry);
            return doc.text();
        }
        List<Integer> found = doc.entries(header, kind, key);
        if (found.isEmpty()) {
            doc.lines.add(doc.insertAt(header), entry);
            return doc.text();
        }
        int index = found.get(0);
        doc.lines.set(index, replaceValue(doc.lines.get(index), String.valueOf(size)));
        for (int i = found.size() - 1; i >= 1; i--) doc.lines.remove((int) found.get(i));
        return doc.text();
    }

    /** Removes every line for one item, tag or category. Returns the text unchanged when it has none. */
    public static String remove(String text, StackRule.Kind kind, String rawKey) {
        String key = normalize(kind, rawKey);
        Doc doc = new Doc(text);
        int header = doc.header(section(kind));
        if (header < 0) return text;
        List<Integer> found = doc.entries(header, kind, key);
        if (found.isEmpty()) return text;
        for (int i = found.size() - 1; i >= 0; i--) doc.lines.remove((int) found.get(i));
        return doc.text();
    }

    /** Sets a top-level setting such as {@code max-allowed-stack-size}, adding it before the sections when missing. */
    public static String setting(String text, String name, String value) {
        Doc doc = new Doc(text);
        int firstSection = -1;
        for (int i = 0; i < doc.lines.size(); i++) {
            String line = StackConfigParser.stripComment(doc.lines.get(i));
            if (line.trim().isEmpty() || Character.isWhitespace(line.charAt(0))) continue;
            String trimmed = line.trim();
            int sep = StackConfigParser.keySeparator(trimmed);
            if (sep < 0) continue;
            String key = trimmed.substring(0, sep).trim();
            if (key.equals(name)) {
                doc.lines.set(i, replaceValue(doc.lines.get(i), value));
                return doc.text();
            }
            if (firstSection < 0 && trimmed.substring(sep + 1).trim().isEmpty()) firstSection = i;
        }
        String entry = name + ": " + value;
        if (firstSection < 0) {
            doc.lines.add(entry);
        } else {
            int at = firstSection;
            while (at > 0 && doc.lines.get(at - 1).trim().startsWith("#")) at--;
            doc.lines.add(at, "");
            doc.lines.add(at, entry);
        }
        return doc.text();
    }

    /** The key as the parser sees it: a full item or tag id, or a lower-case category name. */
    public static String normalize(StackRule.Kind kind, String raw) {
        String key = raw == null ? "" : raw.trim();
        switch (kind) {
            case ITEM:
                return ItemIds.normalize(key);
            case TAG:
                return ItemIds.normalize(key.startsWith("#") ? key.substring(1) : key);
            default: {
                String name = key.toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
                if (!Categories.find(name).isPresent()) {
                    throw new IllegalArgumentException("There is no category called \"" + key + "\".");
                }
                return name;
            }
        }
    }

    private static String section(StackRule.Kind kind) {
        switch (kind) {
            case ITEM: return "items";
            case TAG: return "tags";
            default: return "categories";
        }
    }

    private static String written(StackRule.Kind kind, String key) {
        return kind == StackRule.Kind.ITEM && key.startsWith("minecraft:") ? ItemIds.path(key) : key;
    }

    /** Swaps the value after the key and keeps the indent, the key as written and any comment after it. */
    private static String replaceValue(String line, String value) {
        int indent = 0;
        while (indent < line.length() && Character.isWhitespace(line.charAt(indent))) indent++;
        String body = StackConfigParser.stripComment(line).trim();
        String rest = line.substring(indent + body.length()).trim();
        int sep = StackConfigParser.keySeparator(body);
        String key = body.substring(0, sep).trim();
        return line.substring(0, indent) + key + ": " + value + (rest.isEmpty() ? "" : " " + rest);
    }

    private static final class Doc {
        final List<String> lines;
        final String newline;
        final boolean bom;
        final boolean endsWithNewline;

        Doc(String text) {
            bom = text.startsWith("﻿");
            if (bom) text = text.substring(1);
            newline = text.contains("\r\n") ? "\r\n" : "\n";
            endsWithNewline = text.isEmpty() || text.endsWith("\n");
            String body = text;
            if (text.endsWith("\r\n")) body = text.substring(0, text.length() - 2);
            else if (text.endsWith("\n")) body = text.substring(0, text.length() - 1);
            lines = text.isEmpty() ? new ArrayList<String>() : new ArrayList<>(Arrays.asList(body.split("\\r?\\n", -1)));
        }

        String text() {
            return (bom ? "﻿" : "") + String.join(newline, lines) + (endsWithNewline ? newline : "");
        }

        /** The line of the last top-level header with this name, or -1. */
        int header(String name) {
            int header = -1;
            for (int i = 0; i < lines.size(); i++) {
                String line = StackConfigParser.stripComment(lines.get(i));
                if (line.isEmpty() || Character.isWhitespace(line.charAt(0))) continue;
                if (line.trim().equals(name + ":")) header = i;
            }
            return header;
        }

        /** Index just past the last indented line of the section. */
        int sectionEnd(int header) {
            int end = header + 1;
            for (int i = header + 1; i < lines.size(); i++) {
                String line = StackConfigParser.stripComment(lines.get(i));
                if (line.trim().isEmpty()) continue;
                if (!Character.isWhitespace(line.charAt(0))) break;
                end = i + 1;
            }
            return end;
        }

        /** After the section's last line, or after the comments right under an empty section's header. */
        int insertAt(int header) {
            int end = sectionEnd(header);
            if (end > header + 1) return end;
            int at = header + 1;
            while (at < lines.size() && lines.get(at).trim().startsWith("#")) at++;
            return at;
        }

        List<Integer> entries(int header, StackRule.Kind kind, String key) {
            List<Integer> found = new ArrayList<>();
            int end = sectionEnd(header);
            for (int i = header + 1; i < end; i++) {
                String line = StackConfigParser.stripComment(lines.get(i)).trim();
                if (line.isEmpty()) continue;
                int sep = StackConfigParser.keySeparator(line);
                if (sep < 0) continue;
                String raw = line.substring(0, sep).trim();
                if (raw.length() >= 2 && (raw.charAt(0) == '"' || raw.charAt(0) == '\'')) raw = raw.substring(1, raw.length() - 1);
                if (kind == StackRule.Kind.ITEM && raw.startsWith("#")) continue;
                try {
                    if (normalize(kind, raw).equals(key)) found.add(i);
                } catch (IllegalArgumentException ignored) {
                    // Not a valid key; the parser already warns about the line.
                }
            }
            return found;
        }
    }
}
