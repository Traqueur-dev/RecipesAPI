package fr.traqueur.recipes.api;

import fr.traqueur.recipes.internal.ingredient.ExactIngredient;
import fr.traqueur.recipes.internal.ingredient.ItemIngredient;
import fr.traqueur.recipes.internal.ingredient.KeyIngredient;
import fr.traqueur.recipes.internal.ingredient.MaterialIngredient;
import fr.traqueur.recipes.internal.ingredient.TagIngredient;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * An item that a recipe needs. Use a method of this interface, {@link RecipesAPI#ingredient(String)} for a text, or
 * implement it for a check of your own.
 */
public interface Ingredient {

    /**
     * Accepts the ordinary items of a material. They can be renamed, damaged or enchanted, but a custom item, with
     * persistent data or a custom model, is refused.
     *
     * @param material the material
     * @return the ingredient
     */
    static @NotNull Ingredient of(@NotNull Material material) {
        return new MaterialIngredient(material);
    }

    /**
     * Accepts the ordinary items of a tag, as {@link #of(Material)} does.
     *
     * @param tag the tag
     * @return the ingredient
     */
    static @NotNull Ingredient of(@NotNull Tag<Material> tag) {
        return new TagIngredient(tag);
    }

    /**
     * Accepts the items that have at least what this one defines: name, lore, enchantments, custom model, persistent
     * data... The damage is ignored. When this item is not a custom one, custom items are refused.
     *
     * @param item the item, whose amount is ignored
     * @return the ingredient
     */
    static @NotNull Ingredient of(@NotNull ItemStack item) {
        return new ItemIngredient(item);
    }

    /**
     * Accepts only the items that stack with this one.
     *
     * @param item the item, whose amount is ignored
     * @return the ingredient
     */
    static @NotNull Ingredient exact(@NotNull ItemStack item) {
        return new ExactIngredient(item);
    }

    /**
     * Accepts the items that have the same value as this one for a key of their persistent data. Their name, their lore
     * and the rest can change without breaking the recipe: this is the best choice for the items of your plugin.
     *
     * @param item the item
     * @param key  the key
     * @return the ingredient
     * @throws IllegalArgumentException when the item does not have this key
     */
    static @NotNull Ingredient byKey(@NotNull ItemStack item, @NotNull NamespacedKey key) {
        return new KeyIngredient(item, key);
    }

    /**
     * Tells whether an item can be used. Called each time a grid changes: it should be fast.
     *
     * @param item the item, never empty
     * @return true when it can be used
     */
    boolean matches(@NotNull ItemStack item);

    /**
     * What the server knows of this ingredient. It must accept every item that {@link #matches} accepts. A choice by
     * material is the safest.
     *
     * @return the choice
     */
    @NotNull RecipeChoice choice();

    /**
     * The item to show in the recipe book and in the grid, for a custom item. It is only shown, never compared.
     *
     * @return the item, whose amount is ignored, or null to show the materials of {@link #choice}
     */
    default @Nullable ItemStack displayItem() {
        return null;
    }

    /**
     * Tells whether this ingredient is a custom item, which must not be used up by a vanilla recipe made of the same
     * materials.
     *
     * @return true unless the ingredient is an ordinary item
     */
    default boolean isCustom() {
        return true;
    }
}
