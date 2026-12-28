package fr.traqueur.recipes.internal.ingredient;

import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.internal.item.ItemData;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;

/**
 * The ordinary items of a material: renamed, damaged or enchanted, but not a custom item.
 */
public record MaterialIngredient(Material material) implements Ingredient {

    @Override
    public boolean matches(ItemStack item) {
        return item.getType() == material && !ItemData.of(item).isCustom();
    }

    @Override
    public RecipeChoice choice() {
        return new RecipeChoice.MaterialChoice(material);
    }

    @Override
    public boolean isCustom() {
        return false;
    }
}
