package fr.traqueur.recipes.api;

import fr.traqueur.recipes.api.RecipeException.Problem;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.recipe.CraftingBookCategory;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A recipe of the crafting table, with a pattern.
 */
public final class ShapedBuilder extends RecipeBuilder<ShapedBuilder> {

    private final Map<Character, Ingredient> symbols = new LinkedHashMap<>();
    private List<String> pattern = List.of();
    private String group = "";
    private CraftingBookCategory category = CraftingBookCategory.MISC;

    ShapedBuilder(RecipesAPI api, String name) {
        super(api, RecipeType.SHAPED, name);
    }

    /**
     * Sets the pattern. It works anywhere in the grid, and mirrored.
     *
     * @param rows 1 to 3 rows of 1 to 3 symbols, a space being an empty slot
     * @return this builder
     */
    public @NotNull ShapedBuilder pattern(@NotNull String... rows) {
        this.pattern = List.of(rows);
        return this;
    }

    /**
     * Sets the ingredient of a symbol of the pattern.
     *
     * @param symbol the symbol
     * @param ingredient the ingredient
     * @return this builder
     */
    public @NotNull ShapedBuilder ingredient(char symbol, @NotNull Ingredient ingredient) {
        return attempt(field(symbol), () -> symbols.put(symbol, ingredient));
    }

    /**
     * Sets the ingredient of a symbol of the pattern.
     *
     * @param symbol the symbol
     * @param material the material, any item of it is accepted
     * @return this builder
     */
    public @NotNull ShapedBuilder ingredient(char symbol, @NotNull Material material) {
        return attempt(field(symbol), () -> symbols.put(symbol, Ingredient.of(material)));
    }

    /**
     * Sets the ingredient of a symbol of the pattern.
     *
     * @param symbol the symbol
     * @param item the text of the item, as in a recipe file
     * @return this builder
     */
    public @NotNull ShapedBuilder ingredient(char symbol, @NotNull String item) {
        return attempt(field(symbol), () -> symbols.put(symbol, parse(item)));
    }

    /**
     * Groups recipes in the recipe book.
     *
     * @param group the name of the group
     * @return this builder
     */
    public @NotNull ShapedBuilder group(@NotNull String group) {
        this.group = group;
        return this;
    }

    /**
     * Sets the tab of the recipe book.
     *
     * @param category the category
     * @return this builder
     */
    public @NotNull ShapedBuilder category(@NotNull CraftingBookCategory category) {
        this.category = category;
        return this;
    }

    private static String field(char symbol) {
        return "ingredients." + symbol;
    }

    @Override
    void check(List<Problem> problems) {
        if (pattern.isEmpty() || pattern.stream().allMatch(String::isBlank)) {
            problems.add(new Problem("pattern", pattern.isEmpty() ? "is missing" : "is empty"));
            return;
        }
        if (pattern.size() > 3 || pattern.stream().anyMatch(row -> row.isEmpty() || row.length() > 3)) {
            problems.add(new Problem("pattern", "must have 1 to 3 rows of 1 to 3 symbols"));
        }
        if (pattern.stream().mapToInt(String::length).distinct().count() > 1) {
            problems.add(new Problem("pattern", "every row must have the same length, use spaces for empty slots"));
        }
        String used = String.join("", pattern);
        used.chars().distinct().mapToObj(symbol -> (char) symbol)
                .filter(symbol -> symbol != ' ' && !symbols.containsKey(symbol) && !isRefused(field(symbol)))
                .forEach(symbol -> problems.add(new Problem(field(symbol), "is missing, the pattern uses it")));
        symbols.keySet().stream()
                .filter(symbol -> symbol == ' ' || used.indexOf(symbol) < 0)
                .forEach(symbol -> problems.add(new Problem(field(symbol),
                        symbol == ' ' ? "a space is an empty slot" : "is not in the pattern")));
    }

    @Override
    List<Ingredient> ingredients() {
        return List.copyOf(symbols.values());
    }

    @Override
    List<String> pattern() {
        return pattern;
    }

    @Override
    Map<Character, Ingredient> symbols() {
        return symbols;
    }

    @Override
    Recipe bukkit(NamespacedKey key, ItemStack result) {
        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(pattern.toArray(String[]::new));
        symbols.forEach((symbol, ingredient) -> recipe.setIngredient(symbol, ingredient.choice()));
        recipe.setGroup(group);
        recipe.setCategory(category);
        return recipe;
    }
}
