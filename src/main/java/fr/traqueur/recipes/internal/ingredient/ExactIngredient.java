package fr.traqueur.recipes.internal.ingredient;

import fr.traqueur.recipes.api.Ingredient;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;

/**
 * Only the items that stack with a given one.
 */
public final class ExactIngredient implements Ingredient {

    private final ItemStack item;

    public ExactIngredient(ItemStack item) {
        this.item = item.clone();
        this.item.setAmount(1);
    }

    @Override
    public boolean matches(ItemStack other) {
        return item.isSimilar(other);
    }

    @Override
    public RecipeChoice choice() {
        // By material: with an exact choice, the server would not even look at our other recipes
        return new RecipeChoice.MaterialChoice(item.getType());
    }

    @Override
    public ItemStack displayItem() {
        return isCustom() ? item.clone() : null;
    }

    @Override
    public boolean isCustom() {
        return item.hasItemMeta();
    }
}
