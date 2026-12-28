package fr.traqueur.recipes.api;

import fr.traqueur.recipes.api.RecipeException.Problem;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.recipe.CraftingBookCategory;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * A recipe of the crafting table, in any order.
 */
public final class ShapelessBuilder extends RecipeBuilder<ShapelessBuilder> {

    private final List<Ingredient> ingredients = new ArrayList<>();
    private int count;
    private String group = "";
    private CraftingBookCategory category = CraftingBookCategory.MISC;

    ShapelessBuilder(RecipesAPI api, String name) {
        super(api, RecipeType.SHAPELESS, name);
    }

    /**
     * Adds an ingredient. Add it again to need it several times.
     *
     * @param ingredient the ingredient
     * @return this builder
     */
    public @NotNull ShapelessBuilder ingredient(@NotNull Ingredient ingredient) {
        return attempt("ingredients." + ++count, () -> ingredients.add(ingredient));
    }

    /**
     * Adds an ingredient. Add it again to need it several times.
     *
     * @param material the material, any item of it is accepted
     * @return this builder
     */
    public @NotNull ShapelessBuilder ingredient(@NotNull Material material) {
        return attempt("ingredients." + ++count, () -> ingredients.add(Ingredient.of(material)));
    }

    /**
     * Adds an ingredient. Add it again to need it several times.
     *
     * @param item the text of the item, as in a recipe file
     * @return this builder
     */
    public @NotNull ShapelessBuilder ingredient(@NotNull String item) {
        return attempt("ingredients." + ++count, () -> ingredients.add(parse(item)));
    }

    /**
     * Groups recipes in the recipe book.
     *
     * @param group the name of the group
     * @return this builder
     */
    public @NotNull ShapelessBuilder group(@NotNull String group) {
        this.group = group;
        return this;
    }

    /**
     * Sets the tab of the recipe book.
     *
     * @param category the category
     * @return this builder
     */
    public @NotNull ShapelessBuilder category(@NotNull CraftingBookCategory category) {
        this.category = category;
        return this;
    }

    @Override
    void check(List<Problem> problems) {
        if (count == 0) {
            problems.add(new Problem("ingredients", "is missing"));
        } else if (count > 9) {
            problems.add(new Problem("ingredients", "must have at most 9 items, not " + count));
        }
    }

    @Override
    List<Ingredient> ingredients() {
        return ingredients;
    }

    @Override
    Recipe bukkit(NamespacedKey key, ItemStack result) {
        ShapelessRecipe recipe = new ShapelessRecipe(key, result);
        ingredients.forEach(ingredient -> recipe.addIngredient(ingredient.choice()));
        recipe.setGroup(group);
        recipe.setCategory(category);
        return recipe;
    }
}
