package fr.traqueur.recipes.support;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;

/**
 * Choices by material. Bukkit's own ones ask the server which materials are items.
 */
public final class Choices {

    private Choices() {
    }

    public static RecipeChoice material(Material material) {
        return new RecipeChoice() {
            @Override
            public ItemStack getItemStack() {
                return new ItemStack(material);
            }

            @Override
            public RecipeChoice clone() {
                return this;
            }

            @Override
            public boolean test(ItemStack item) {
                return item.getType() == material;
            }
        };
    }
}
