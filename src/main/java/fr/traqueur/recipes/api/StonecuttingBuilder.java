package fr.traqueur.recipes.api;

import fr.traqueur.recipes.api.RecipeException.Problem;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.StonecuttingRecipe;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A recipe of the stonecutter.
 */
public final class StonecuttingBuilder extends RecipeBuilder<StonecuttingBuilder> {

    private Ingredient ingredient;
    private String group = "";

    StonecuttingBuilder(RecipesAPI api, String name) {
        super(api, RecipeType.STONECUTTING, name);
    }

    /**
     * Sets the item to cut.
     *
     * @param ingredient the ingredient
     * @return this builder
     */
    public @NotNull StonecuttingBuilder ingredient(@NotNull Ingredient ingredient) {
        return attempt("ingredient", () -> this.ingredient = ingredient);
    }

    /**
     * Sets the item to cut.
     *
     * @param material the material, any item of it is accepted
     * @return this builder
     */
    public @NotNull StonecuttingBuilder ingredient(@NotNull Material material) {
        return attempt("ingredient", () -> this.ingredient = Ingredient.of(material));
    }

    /**
     * Sets the item to cut.
     *
     * @param item the text of the item, as in a recipe file
     * @return this builder
     */
    public @NotNull StonecuttingBuilder ingredient(@NotNull String item) {
        return attempt("ingredient", () -> this.ingredient = parse(item));
    }

    /**
     * Groups recipes in the recipe book.
     *
     * @param group the name of the group
     * @return this builder
     */
    public @NotNull StonecuttingBuilder group(@NotNull String group) {
        this.group = group;
        return this;
    }

    @Override
    void check(List<Problem> problems) {
        require(problems, "ingredient", ingredient);
    }

    @Override
    List<Ingredient> ingredients() {
        return List.of(ingredient);
    }

    @Override
    Recipe bukkit(NamespacedKey key, ItemStack result) {
        StonecuttingRecipe recipe = new StonecuttingRecipe(key, result, ingredient.choice());
        recipe.setGroup(group);
        return recipe;
    }
}
