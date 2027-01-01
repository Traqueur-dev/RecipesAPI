package fr.traqueur.recipes.internal.ingredient;

import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.internal.item.ItemData;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;

/**
 * The items that have at least the data of a given one.
 */
public final class ItemIngredient implements Ingredient {

    private final ItemStack item;
    private final ItemData data;

    public ItemIngredient(ItemStack item) {
        this.item = item.clone();
        this.data = ItemData.of(item);
    }

    @Override
    public boolean matches(ItemStack other) {
        return other.getType() == item.getType() && data.isIncludedIn(ItemData.of(other));
    }

    @Override
    public RecipeChoice choice() {
        return new RecipeChoice.MaterialChoice(item.getType());
    }

    @Override
    public ItemStack displayItem() {
        return isCustom() ? item.clone() : null;
    }

    @Override
    public boolean isCustom() {
        return data.isCustom();
    }
}
