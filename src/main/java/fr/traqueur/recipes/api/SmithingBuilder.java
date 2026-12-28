package fr.traqueur.recipes.api;

import fr.traqueur.recipes.api.RecipeException.Problem;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.SmithingTransformRecipe;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A recipe of the smithing table.
 */
public final class SmithingBuilder extends RecipeBuilder<SmithingBuilder> {

    private Ingredient template;
    private Ingredient base;
    private Ingredient addition;
    private boolean keepBaseData = true;

    SmithingBuilder(RecipesAPI api, String name) {
        super(api, RecipeType.SMITHING, name);
    }

    /**
     * Sets the item of the first slot, a smithing template in the game.
     *
     * @param ingredient the ingredient
     * @return this builder
     */
    public @NotNull SmithingBuilder template(@NotNull Ingredient ingredient) {
        return attempt("template", () -> this.template = ingredient);
    }

    /**
     * Sets the item of the first slot, a smithing template in the game.
     *
     * @param material the material, any item of it is accepted
     * @return this builder
     */
    public @NotNull SmithingBuilder template(@NotNull Material material) {
        return attempt("template", () -> this.template = Ingredient.of(material));
    }

    /**
     * Sets the item of the first slot, a smithing template in the game.
     *
     * @param item the text of the item, as in a recipe file
     * @return this builder
     */
    public @NotNull SmithingBuilder template(@NotNull String item) {
        return attempt("template", () -> this.template = parse(item));
    }

    /**
     * Sets the item of the second slot, the one that is transformed.
     *
     * @param ingredient the ingredient
     * @return this builder
     */
    public @NotNull SmithingBuilder base(@NotNull Ingredient ingredient) {
        return attempt("base", () -> this.base = ingredient);
    }

    /**
     * Sets the item of the second slot, the one that is transformed.
     *
     * @param material the material, any item of it is accepted
     * @return this builder
     */
    public @NotNull SmithingBuilder base(@NotNull Material material) {
        return attempt("base", () -> this.base = Ingredient.of(material));
    }

    /**
     * Sets the item of the second slot, the one that is transformed.
     *
     * @param item the text of the item, as in a recipe file
     * @return this builder
     */
    public @NotNull SmithingBuilder base(@NotNull String item) {
        return attempt("base", () -> this.base = parse(item));
    }

    /**
     * Sets the item of the third slot.
     *
     * @param ingredient the ingredient
     * @return this builder
     */
    public @NotNull SmithingBuilder addition(@NotNull Ingredient ingredient) {
        return attempt("addition", () -> this.addition = ingredient);
    }

    /**
     * Sets the item of the third slot.
     *
     * @param material the material, any item of it is accepted
     * @return this builder
     */
    public @NotNull SmithingBuilder addition(@NotNull Material material) {
        return attempt("addition", () -> this.addition = Ingredient.of(material));
    }

    /**
     * Sets the item of the third slot.
     *
     * @param item the text of the item, as in a recipe file
     * @return this builder
     */
    public @NotNull SmithingBuilder addition(@NotNull String item) {
        return attempt("addition", () -> this.addition = parse(item));
    }

    /**
     * Chooses whether the result keeps what the base item carries: enchantments, name, damage, persistent data...
     *
     * @param keep true by default, as in the game
     * @return this builder
     */
    public @NotNull SmithingBuilder keepBaseData(boolean keep) {
        this.keepBaseData = keep;
        return this;
    }

    @Override
    void check(List<Problem> problems) {
        require(problems, "template", template);
        require(problems, "base", base);
        require(problems, "addition", addition);
    }

    @Override
    List<Ingredient> ingredients() {
        return List.of(template, base, addition);
    }

    @Override
    Recipe bukkit(NamespacedKey key, ItemStack result) {
        return new SmithingTransformRecipe(key, result, template.choice(), base.choice(), addition.choice());
    }

    @Override
    boolean keepsBaseData() {
        return keepBaseData;
    }
}
