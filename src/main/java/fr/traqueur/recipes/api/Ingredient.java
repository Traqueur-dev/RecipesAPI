package fr.traqueur.recipes.api;

import fr.traqueur.recipes.internal.ingredient.ItemIngredient;
import fr.traqueur.recipes.internal.ingredient.MaterialIngredient;
import fr.traqueur.recipes.internal.ingredient.TagIngredient;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.jetbrains.annotations.NotNull;

/**
 * An item that a recipe needs. Use a method of this interface, {@link RecipesAPI#ingredient(String)} for a text, or
 * implement it for a check of your own.
 */
public interface Ingredient {

    /**
     * Accepts any item of a material.
     *
     * @param material the material
     * @return the ingredient
     */
    static @NotNull Ingredient of(@NotNull Material material) {
        return new MaterialIngredient(material);
    }

    /**
     * Accepts any item of a tag.
     *
     * @param tag the tag
     * @return the ingredient
     */
    static @NotNull Ingredient of(@NotNull Tag<Material> tag) {
        return new TagIngredient(tag);
    }

    /**
     * Accepts the items that have at least what this one defines: name, lore, custom model data and persistent data.
     *
     * @param item the item, whose amount is ignored
     * @return the ingredient
     */
    static @NotNull Ingredient of(@NotNull ItemStack item) {
        return new ItemIngredient(item, false);
    }

    /**
     * Accepts only the items that stack with this one.
     *
     * @param item the item, whose amount is ignored
     * @return the ingredient
     */
    static @NotNull Ingredient exact(@NotNull ItemStack item) {
        return new ItemIngredient(item, true);
    }

    /**
     * Tells whether an item can be used. Called each time a grid changes: it should be fast.
     *
     * @param item the item, never empty
     * @return true when it can be used
     */
    boolean matches(@NotNull ItemStack item);

    /**
     * What the server knows of this ingredient. It must accept every item that {@link #matches} accepts, and it is
     * shown in the recipe book. A choice by material is the safest.
     *
     * @return the choice
     */
    @NotNull RecipeChoice choice();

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
