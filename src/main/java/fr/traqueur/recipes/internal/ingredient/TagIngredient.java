package fr.traqueur.recipes.internal.ingredient;

import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.internal.item.ItemData;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;

/**
 * The ordinary items of a tag.
 */
public record TagIngredient(Tag<Material> tag) implements Ingredient {

    @Override
    public boolean matches(ItemStack item) {
        return tag.isTagged(item.getType()) && !ItemData.of(item).isCustom();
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
