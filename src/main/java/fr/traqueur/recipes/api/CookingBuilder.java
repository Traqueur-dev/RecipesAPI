package fr.traqueur.recipes.api;

import fr.traqueur.recipes.api.RecipeException.Problem;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.BlastingRecipe;
import org.bukkit.inventory.CampfireRecipe;
import org.bukkit.inventory.CookingRecipe;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.SmokingRecipe;
import org.bukkit.inventory.recipe.CookingBookCategory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A recipe of a furnace, a blast furnace, a smoker or a campfire.
 */
public final class CookingBuilder extends RecipeBuilder<CookingBuilder> {

    private final RecipeType type;
    private Ingredient ingredient;
    private int cookingTime;
    private float experience;
    private String group = "";
    private CookingBookCategory category = CookingBookCategory.MISC;

    CookingBuilder(RecipesAPI api, RecipeType type, String name) {
        super(api, type, name);
        this.type = type;
        this.cookingTime = switch (type) {
            case SMELTING -> 200;
            case BLASTING, SMOKING -> 100;
            case CAMPFIRE -> 600;
            default -> throw new IllegalArgumentException(type + " does not cook");
        };
    }

    /**
     * Sets the item to cook.
     *
     * @param ingredient the ingredient
     * @return this builder
     */
    public @NotNull CookingBuilder ingredient(@NotNull Ingredient ingredient) {
        return attempt("ingredient", () -> this.ingredient = ingredient);
    }

    /**
     * Sets the item to cook.
     *
     * @param material the material, any item of it is accepted
     * @return this builder
     */
    public @NotNull CookingBuilder ingredient(@NotNull Material material) {
        return attempt("ingredient", () -> this.ingredient = Ingredient.of(material));
    }

    /**
     * Sets the item to cook.
     *
     * @param item the text of the item, as in a recipe file
     * @return this builder
     */
    public @NotNull CookingBuilder ingredient(@NotNull String item) {
        return attempt("ingredient", () -> this.ingredient = parse(item));
    }

    /**
     * Sets how long it takes.
     *
     * @param ticks the time in ticks; by default the one of the game: 200 in a furnace, 100 in a blast furnace or a
     *              smoker, 600 on a campfire
     * @return this builder
     */
    public @NotNull CookingBuilder cookingTime(int ticks) {
        this.cookingTime = ticks;
        return this;
    }

    /**
     * Sets the experience given for each item.
     *
     * @param experience the experience, 0 by default
     * @return this builder
     */
    public @NotNull CookingBuilder experience(float experience) {
        this.experience = experience;
        return this;
    }

    /**
     * Groups recipes in the recipe book.
     *
     * @param group the name of the group
     * @return this builder
     */
    public @NotNull CookingBuilder group(@NotNull String group) {
        this.group = group;
        return this;
    }

    /**
     * Sets the tab of the recipe book.
     *
     * @param category the category
     * @return this builder
     */
    public @NotNull CookingBuilder category(@NotNull CookingBookCategory category) {
        this.category = category;
        return this;
    }

    @Override
    void check(List<Problem> problems) {
        require(problems, "ingredient", ingredient);
        if (cookingTime < 1) {
            problems.add(new Problem("cooking-time", "must be at least 1, not " + cookingTime));
        }
        if (!(experience >= 0)) {
            problems.add(new Problem("experience", "must be at least 0, not " + experience));
        }
    }

    @Override
    List<Ingredient> ingredients() {
        return List.of(ingredient);
    }

    @Override
    Recipe bukkit(NamespacedKey key, ItemStack result) {
        RecipeChoice choice = ingredient.choice();
        CookingRecipe<?> recipe = switch (type) {
            case BLASTING -> new BlastingRecipe(key, result, choice, experience, cookingTime);
            case SMOKING -> new SmokingRecipe(key, result, choice, experience, cookingTime);
            case CAMPFIRE -> new CampfireRecipe(key, result, choice, experience, cookingTime);
            default -> new FurnaceRecipe(key, result, choice, experience, cookingTime);
        };
        recipe.setGroup(group);
        recipe.setCategory(category);
        return recipe;
    }
}
