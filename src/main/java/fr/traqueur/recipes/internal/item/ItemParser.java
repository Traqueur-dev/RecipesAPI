package fr.traqueur.recipes.internal.item;

import fr.traqueur.recipes.api.Hook;
import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.internal.hook.Hooks;
import fr.traqueur.recipes.internal.hook.IncludedHook;
import fr.traqueur.recipes.internal.hook.NotReadyException;
import fr.traqueur.recipes.internal.ingredient.HookIngredient;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Reads and writes the text of an item: {@code stone}, {@code #planks}, {@code hook:id}, or an item as the
 * {@code /give} command writes it.
 */
public final class ItemParser {

    private static final String MINECRAFT = NamespacedKey.MINECRAFT + ":";

    /** What replaces the prefixes of version 3. */
    private static final Map<String, String> REMOVED = Map.of(
            "material", "write the item alone, such as \"stone\"",
            "item", "write the item alone, such as \"stone\"",
            "tag", "write \"#\" before the tag, such as \"#planks\"",
            "base64", "write the item as the /give command does");

    private final Hooks hooks;

    public ItemParser(Hooks hooks) {
        this.hooks = hooks;
    }

    public Ingredient ingredient(String text) {
        if (text.startsWith("#")) {
            return Ingredient.of(tag(text.substring(1)));
        }
        HookItem custom = hookItem(text);
        if (custom != null) {
            return new HookIngredient(custom.hook, custom.id, custom.create(null).getType());
        }
        return text.indexOf('[') < 0 ? Ingredient.of(material(text)) : Ingredient.of(gameItem(text));
    }

    /**
     * Reads one item, for a result or an ingredient compared in another way.
     */
    public Function<Player, ItemStack> item(String text) {
        if (text.startsWith("#")) {
            throw new IllegalArgumentException("a tag cannot be used here, write one item");
        }
        HookItem custom = hookItem(text);
        if (custom != null) {
            return custom::create;
        }
        ItemStack item = text.indexOf('[') < 0 ? new ItemStack(material(text)) : gameItem(text);
        return player -> item;
    }

    public static String text(ItemStack item) {
        String key = item.getType().getKey().getKey();
        String data = item.hasItemMeta() ? item.getItemMeta().getAsComponentString() : "[]";
        return data.equals("[]") ? key : key + data;
    }

    private HookItem hookItem(String text) {
        int colon = text.indexOf(':'), data = text.indexOf('[');
        if (colon < 0 || (data >= 0 && data < colon) || text.startsWith(MINECRAFT)) {
            return null;
        }
        String name = text.substring(0, colon);
        Hook hook = hooks.find(name).orElseThrow(() -> {
            String help = REMOVED.get(name.toLowerCase(Locale.ROOT));
            return new IllegalArgumentException(help == null
                    ? "no plugin gives \"" + name + "\" items"
                    : "\"" + name + ":\" was removed in version 4, " + help);
        });
        return new HookItem(hook, text.substring(colon + 1));
    }

    private static Tag<Material> tag(String name) {
        NamespacedKey key = NamespacedKey.fromString(name.toLowerCase(Locale.ROOT));
        Tag<Material> tag = key == null ? null : Bukkit.getTag(Tag.REGISTRY_ITEMS, key, Material.class);
        if (tag == null) {
            throw new IllegalArgumentException("no item tag is named \"" + name + "\"");
        }
        return tag;
    }

    private static Material material(String text) {
        String name = text.startsWith(MINECRAFT) ? text.substring(MINECRAFT.length()) : text;
        Material material = Material.getMaterial(name.toUpperCase(Locale.ROOT));
        if (material == null || !material.isItem() || material == Material.AIR) {
            throw new IllegalArgumentException("no item is named \"" + text + "\"");
        }
        return material;
    }

    private static ItemStack gameItem(String text) {
        try {
            return Bukkit.getItemFactory().createItemStack(text);
        } catch (IllegalArgumentException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            throw new IllegalArgumentException("the game cannot read \"" + text + "\": " + cause.getMessage(), e);
        }
    }

    private record HookItem(Hook hook, String id) {

        private ItemStack create(Player player) {
            ItemStack item;
            try {
                item = hook.item(id, player);
            } catch (LinkageError e) {
                throw new IllegalArgumentException("the classes of " + hook.name() + " cannot be reached: put RecipesAPI in the "
                        + "jar of your plugin, and " + hook.name() + " in its softdepend", e);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException(hook.name() + " cannot create \"" + id + "\": " + e.getMessage(), e);
            }
            if (item == null || item.getType() == Material.AIR) {
                if (hook instanceof IncludedHook included && !included.isReady()) {
                    throw new NotReadyException(hook.name(), id);
                }
                throw new IllegalArgumentException(hook.name() + " has no item \"" + id + "\"");
            }
            return item;
        }
    }
}
