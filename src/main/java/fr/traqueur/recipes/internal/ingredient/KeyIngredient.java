package fr.traqueur.recipes.internal.ingredient;

import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.internal.item.ItemData;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;

/**
 * The items that have the same value as a given one for a key of their persistent data. Nothing else is compared.
 */
public final class KeyIngredient implements Ingredient {

    private final Material material;
    private final NamespacedKey key;
    private final String value;

    public KeyIngredient(ItemStack item, NamespacedKey key) {
        this.material = item.getType();
        this.key = key;
        this.value = ItemData.of(item).persistent(key);
        if (value == null) {
            throw new IllegalArgumentException("the item has no persistent data \"" + key + "\"");
        }
    }

    @Override
    public boolean matches(ItemStack other) {
        return other.getType() == material && value.equals(ItemData.of(other).persistent(key));
    }

    @Override
    public RecipeChoice choice() {
        return new RecipeChoice.MaterialChoice(material);
    }
}
