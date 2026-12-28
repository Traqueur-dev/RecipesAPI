package fr.traqueur.recipes.internal.item;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * What an item carries, read from the text the game gives: {@code [minecraft:custom_name='...',...]}. The game always
 * writes the same data in the same way, so that comparing texts works for every component and every type of persistent
 * data, including those of future versions.
 */
public final class ItemData {

    private static final String CUSTOM_DATA = "minecraft:custom_data", BUKKIT = "PublicBukkitValues";

    /** What makes an item another one than the ordinary item of its material. */
    private static final Set<String> IDENTITY = Set.of(CUSTOM_DATA, "minecraft:custom_model_data", "minecraft:item_model");

    /** What an item gets when it is used. */
    private static final Set<String> IGNORED = Set.of("minecraft:damage", "minecraft:repair_cost");

    private static final ItemData NONE = new ItemData("[]");

    /** The last items read: a grid is compared with many recipes, and reading an item is slow. */
    private static final Deque<Read> LAST = new ArrayDeque<>();
    private static final int LAST_SIZE = 16;

    private final Map<String, String> components;

    ItemData(String text) {
        this.components = entries(text, '=');
    }

    public static ItemData of(ItemStack item) {
        if (!item.hasItemMeta()) {
            return NONE;
        }
        synchronized (LAST) {
            for (Read read : LAST) {
                if (read.item.isSimilar(item)) {
                    return read.data;
                }
            }
            if (LAST.size() == LAST_SIZE) {
                LAST.removeLast();
            }
            ItemData data = new ItemData(item.getItemMeta().getAsComponentString());
            LAST.addFirst(new Read(item.clone(), data));
            return data;
        }
    }

    /**
     * @return whether these are the data of a custom item
     */
    public boolean isCustom() {
        return components.keySet().stream().anyMatch(IDENTITY::contains);
    }

    /**
     * @return whether the other item has at least these data, and is not a custom item when this one is not
     */
    public boolean isIncludedIn(ItemData other) {
        if (!isCustom() && other.isCustom()) {
            return false;
        }
        return components.entrySet().stream().filter(component -> !IGNORED.contains(component.getKey())).allMatch(component -> {
            String value = other.components.get(component.getKey());
            return component.getKey().equals(CUSTOM_DATA)
                    ? value != null && isIncluded(component.getValue(), value)
                    : component.getValue().equals(value);
        });
    }

    /**
     * @return the persistent data of a key, null when there is none
     */
    public String persistent(NamespacedKey key) {
        String data = components.get(CUSTOM_DATA);
        String values = data == null ? null : entries(data, ':').get(BUKKIT);
        return values == null ? null : entries(values, ':').get(key.toString());
    }

    /** Compares compounds key by key, only as deep as the persistent data: a value is compared as a whole. */
    private static boolean isIncluded(String expected, String actual) {
        Map<String, String> found = entries(actual, ':');
        return entries(expected, ':').entrySet().stream().allMatch(entry -> {
            String value = found.get(entry.getKey());
            return entry.getKey().equals(BUKKIT)
                    ? value != null && isIncluded(entry.getValue(), value)
                    : entry.getValue().equals(value);
        });
    }

    /**
     * Splits {@code {a:1,b:{c:2}}} or {@code [a=1,b={c:2}]} into its entries, without looking inside the values.
     */
    static Map<String, String> entries(String text, char separator) {
        Map<String, String> entries = new LinkedHashMap<>();
        int depth = 0, start = 1, middle = -1;
        char quote = 0;
        for (int i = 1; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quote != 0) {
                if (c == '\\') {
                    i++;
                } else if (c == quote) {
                    quote = 0;
                }
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (depth == 0 && middle < 0 && c == separator) {
                middle = i;
            } else if (depth == 0 && (c == ',' || i == text.length() - 1)) {
                if (i > start) {
                    String key = text.substring(start, middle < 0 ? i : middle).trim();
                    entries.put(unquote(key), middle < 0 ? "" : text.substring(middle + 1, i).trim());
                }
                start = i + 1;
                middle = -1;
            } else if (c == '{' || c == '[') {
                depth++;
            } else if (c == '}' || c == ']') {
                depth--;
            }
        }
        return entries;
    }

    private static String unquote(String key) {
        boolean quoted = key.length() > 1 && (key.charAt(0) == '"' || key.charAt(0) == '\'');
        return quoted ? key.substring(1, key.length() - 1) : key;
    }

    private record Read(ItemStack item, ItemData data) {
    }
}
