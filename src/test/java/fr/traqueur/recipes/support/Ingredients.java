package fr.traqueur.recipes.support;

import fr.traqueur.recipes.api.domains.Ingredient;
import fr.traqueur.recipes.impl.domains.ingredients.MaterialIngredient;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;

/**
 * Ingredients for the tests. A custom item is told apart by its amount, the only thing an item can carry without a
 * server.
 */
public final class Ingredients {

    private Ingredients() {
    }

    public static Ingredient plain(Material material) {
        return new MaterialIngredient(material) {
            @Override
            public RecipeChoice choice() {
                return Choices.material(material);
            }
        };
    }

    public static Ingredient custom(Material material, int amount) {
        return new Ingredient(null) {
            @Override
            public boolean isSimilar(ItemStack item) {
                return item.getType() == material && item.getAmount() == amount;
            }

            @Override
            public RecipeChoice choice() {
                return Choices.material(material);
            }
        };
    }
}
