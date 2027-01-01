package fr.traqueur.recipes.internal.ingredient;

import fr.traqueur.recipes.api.Hook;
import fr.traqueur.recipes.api.Ingredient;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;

/**
 * An item of another plugin, which tells by itself whether it is the right one.
 */
public record HookIngredient(Hook hook, String id, Material material) implements Ingredient {

    @Override
    public boolean matches(ItemStack item) {
        return hook.matches(id, item);
    }

    @Override
    public RecipeChoice choice() {
        return new RecipeChoice.MaterialChoice(material);
    }

    @Override
    public ItemStack displayItem() {
        return hook.item(id, null);
    }
}
