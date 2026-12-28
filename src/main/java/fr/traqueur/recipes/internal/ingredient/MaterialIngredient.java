package fr.traqueur.recipes.internal.ingredient;

import fr.traqueur.recipes.api.Ingredient;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;

/**
 * Any item of a material.
 */
public record MaterialIngredient(Material material) implements Ingredient {

    @Override
    public boolean matches(ItemStack item) {
        return item.getType() == material;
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
