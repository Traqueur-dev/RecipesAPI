package fr.traqueur.recipes.api;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * A recipe of this library. It cannot change once it is built.
 *
 * @see RecipesAPI#register(CustomRecipe)
 */
public final class CustomRecipe {

    private final NamespacedKey key;
    private final RecipeType type;
    private final int priority;
    private final List<Ingredient> ingredients;
    private final List<String> pattern;
    private final Map<Character, Ingredient> symbols;
    private final Function<Player, ItemStack> result;
    private final Recipe bukkit;
    private final boolean keepingBaseData;

    CustomRecipe(NamespacedKey key, RecipeType type, int priority, List<Ingredient> ingredients, List<String> pattern,
                 Map<Character, Ingredient> symbols, Function<Player, ItemStack> result, Recipe bukkit,
                 boolean keepingBaseData) {
        this.key = key;
        this.type = type;
        this.priority = priority;
        this.ingredients = List.copyOf(ingredients);
        this.pattern = List.copyOf(pattern);
        this.symbols = Map.copyOf(symbols);
        this.result = result;
        this.bukkit = bukkit;
        this.keepingBaseData = keepingBaseData;
    }

    /**
     * The name of the recipe, unique for a plugin.
     *
     * @return the name
     */
    public @NotNull String name() {
        return key.getKey();
    }

    /**
     * The key of the recipe on the server: {@code plugin:name}.
     *
     * @return the key
     */
    public @NotNull NamespacedKey key() {
        return key;
    }

    /**
     * The kind of the recipe.
     *
     * @return the type
     */
    public @NotNull RecipeType type() {
        return type;
    }

    /**
     * When several recipes accept the same items, the highest priority wins.
     *
     * @return the priority, 0 by default
     */
    public int priority() {
        return priority;
    }

    /**
     * The ingredients. In a smithing recipe: the template, the base and the addition.
     *
     * @return the ingredients
     */
    public @NotNull List<Ingredient> ingredients() {
        return ingredients;
    }

    /**
     * The rows of a shaped recipe.
     *
     * @return the rows, empty for any other type
     */
    public @NotNull List<String> pattern() {
        return pattern;
    }

    /**
     * The ingredient of each symbol of the pattern.
     *
     * @return the symbols, empty for any other type than a shaped recipe
     */
    public @NotNull Map<Character, Ingredient> symbols() {
        return symbols;
    }

    /**
     * Creates the result.
     *
     * @param player the player who crafts, null when there is none
     * @return a new item
     */
    public @NotNull ItemStack result(@Nullable Player player) {
        return result.apply(player);
    }

    /**
     * Tells whether the result of a smithing recipe keeps the data of its base item.
     *
     * @return true by default for a smithing recipe
     */
    public boolean isKeepingBaseData() {
        return keepingBaseData;
    }

    /**
     * The recipe as the server knows it. Its ingredients only check what the server can check.
     *
     * @return the Bukkit recipe
     */
    public @NotNull Recipe bukkit() {
        return bukkit;
    }

    @Override
    public String toString() {
        return type + " " + key;
    }
}
