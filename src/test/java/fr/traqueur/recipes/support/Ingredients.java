package fr.traqueur.recipes.support;

import fr.traqueur.recipes.api.Ingredient;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;

import java.util.function.Predicate;

/**
 * Ingredients for the tests. A custom item is told apart by its amount, the only thing an item can carry without a
 * server.
 */
public final class Ingredients {

    private Ingredients() {
    }

    public static Ingredient plain(Material material) {
        return of(material, false, item -> true);
    }

    public static Ingredient custom(Material material, int amount) {
        return of(material, true, item -> item.getAmount() == amount);
    }

    private static Ingredient of(Material material, boolean custom, Predicate<ItemStack> test) {
        return new Ingredient() {
            @Override
            public boolean matches(ItemStack item) {
                return item.getType() == material && test.test(item);
            }

            @Override
            public RecipeChoice choice() {
                return Choices.material(material);
            }

            @Override
            public boolean isCustom() {
                return custom;
            }
        };
    }
}
