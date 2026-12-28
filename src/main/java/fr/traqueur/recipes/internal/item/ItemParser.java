package fr.traqueur.recipes.internal.item;

import fr.traqueur.recipes.api.Hook;
import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.internal.hook.Hooks;
import fr.traqueur.recipes.internal.ingredient.HookIngredient;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;
import java.util.function.Function;

/**
 * Reads the text of an item: a material, or {@code hook:id}.
 */
public final class ItemParser {

    private final Hooks hooks;

    public ItemParser(Hooks hooks) {
        this.hooks = hooks;
    }

    public Ingredient ingredient(String text) {
        int colon = text.indexOf(':');
        if (colon < 0) {
            return Ingredient.of(material(text));
        }
        Hook hook = hook(text.substring(0, colon));
        String id = text.substring(colon + 1);
        return new HookIngredient(hook, id, item(hook, id, null).getType());
    }

    public Function<Player, ItemStack> result(String text) {
        int colon = text.indexOf(':');
        if (colon < 0) {
            Material material = material(text);
            return player -> new ItemStack(material);
        }
        Hook hook = hook(text.substring(0, colon));
        String id = text.substring(colon + 1);
        return player -> item(hook, id, player);
    }

    private Hook hook(String name) {
        return hooks.find(name).orElseThrow(() -> new IllegalArgumentException("no plugin gives \"" + name + "\" items"));
    }

    private static ItemStack item(Hook hook, String id, Player player) {
        ItemStack item = hook.item(id, player);
        if (item == null || item.getType() == Material.AIR) {
            throw new IllegalArgumentException(hook.name() + " has no item \"" + id + "\"");
        }
        return item;
    }

    private static Material material(String name) {
        Material material = Material.getMaterial(name.toUpperCase(Locale.ROOT));
        if (material == null) {
            throw new IllegalArgumentException("no item is named \"" + name + "\"");
        }
        return material;
    }
}
