package fr.traqueur.recipes.internal.ingredient;

import fr.traqueur.recipes.api.Ingredient;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;

/**
 * Any item of a tag.
 */
public record TagIngredient(Tag<Material> tag) implements Ingredient {

    @Override
    public boolean matches(ItemStack item) {
        return tag.isTagged(item.getType());
    }

    @Override
    public RecipeChoice choice() {
        return new RecipeChoice.MaterialChoice(tag);
    }

    @Override
    public boolean isCustom() {
        return false;
    }
}
