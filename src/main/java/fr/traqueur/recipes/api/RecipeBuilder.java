package fr.traqueur.recipes.api;

import fr.traqueur.recipes.api.RecipeException.Problem;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * What every recipe has. The methods can be called in any order: everything is checked by {@link #build()}, which
 * reports all the problems at once.
 *
 * @param <B> the type of the builder
 */
public abstract sealed class RecipeBuilder<B extends RecipeBuilder<B>>
        permits ShapedBuilder, ShapelessBuilder, CookingBuilder, StonecuttingBuilder, SmithingBuilder {

    private final RecipesAPI api;
    private final String name;
    private final RecipeType type;
    /** What the setters refused, by field. */
    private final Map<String, String> refused = new LinkedHashMap<>();

    private Function<Player, ItemStack> result;
    private Integer amount;
    private int priority;

    RecipeBuilder(RecipesAPI api, RecipeType type, String name) {
        this.api = api;
        this.type = type;
        this.name = name;
    }

    /**
     * Sets the result. Its amount is kept, unless {@link #amount(int)} is called.
     *
     * @param item the item
     * @return this builder
     */
    public @NotNull B result(@NotNull ItemStack item) {
        ItemStack copy = item.clone();
        return result(player -> copy);
    }

    /**
     * Sets the result.
     *
     * @param material the material of the item
     * @return this builder
     */
    public @NotNull B result(@NotNull Material material) {
        return attempt("result", () -> result(new ItemStack(material)));
    }

    /**
     * Sets the result from a text, as in a recipe file.
     *
     * @param item the text of the item
     * @return this builder
     */
    public @NotNull B result(@NotNull String item) {
        return attempt("result", () -> result(api.items().result(item)));
    }

    /**
     * Sets a result that depends on the player. It is also called without a player: to register the recipe, and for
     * blocks that work alone.
     *
     * @param item gives the item, for a player that can be null
     * @return this builder
     */
    public @NotNull B result(@NotNull Function<Player, ItemStack> item) {
        refused.remove("result");
        this.result = item;
        return self();
    }

    /**
     * Sets how many items the recipe gives.
     *
     * @param amount the amount, at least 1
     * @return this builder
     */
    public @NotNull B amount(int amount) {
        this.amount = amount;
        return self();
    }

    /**
     * Sets the priority. When several recipes accept the same items, the highest one wins.
     *
     * @param priority the priority, 0 by default
     * @return this builder
     */
    public @NotNull B priority(int priority) {
        this.priority = priority;
        return self();
    }

    /**
     * Checks and creates the recipe, without adding it to the server.
     *
     * @return the recipe
     * @throws RecipeException when something is wrong, with every problem
     */
    public @NotNull CustomRecipe build() {
        List<Problem> problems = new ArrayList<>();
        refused.forEach((field, message) -> problems.add(new Problem(field, message)));
        NamespacedKey key = null;
        try {
            key = new NamespacedKey(api.plugin(), name);
        } catch (IllegalArgumentException e) {
            problems.add(new Problem("name", "\"" + name + "\" can only have a-z, 0-9, '/', '.', '_' and '-'"));
        }
        if (amount != null && amount < 1) {
            problems.add(new Problem("result.amount", "must be at least 1, not " + amount));
        }
        ItemStack item = firstResult(problems);
        check(problems);
        if (!problems.isEmpty()) {
            throw new RecipeException(name, problems);
        }
        Recipe bukkit;
        try {
            bukkit = bukkit(key, item);
        } catch (IllegalArgumentException e) {
            throw new RecipeException(name, List.of(new Problem("recipe", "the server refuses it: " + e.getMessage())));
        }
        Function<Player, ItemStack> result = this.result;
        Integer amount = this.amount;
        return new CustomRecipe(key, type, priority, ingredients(), pattern(), symbols(),
                player -> createResult(result, amount, player), bukkit, keepsBaseData());
    }

    /**
     * Creates the recipe and adds it to the server.
     *
     * @return the recipe
     * @throws RecipeException when something is wrong, with every problem
     */
    public @NotNull CustomRecipe register() {
        CustomRecipe recipe = build();
        api.register(recipe);
        return recipe;
    }

    private ItemStack firstResult(List<Problem> problems) {
        if (refused.containsKey("result")) {
            return null;
        }
        if (result == null) {
            problems.add(new Problem("result", "is missing"));
            return null;
        }
        try {
            return createResult(result, amount, null);
        } catch (IllegalArgumentException e) {
            problems.add(new Problem("result", e.getMessage()));
            return null;
        }
    }

    private static ItemStack createResult(Function<Player, ItemStack> result, Integer amount, Player player) {
        ItemStack item = result.apply(player);
        if (item == null || item.getType() == Material.AIR) {
            throw new IllegalArgumentException("is empty");
        }
        ItemStack copy = item.clone();
        if (amount != null && amount > 0) {
            copy.setAmount(amount);
        }
        return copy;
    }

    /** Runs something that can refuse a value, and keeps the problem for {@link #build()}. */
    final B attempt(String field, Runnable action) {
        try {
            refused.remove(field);
            action.run();
        } catch (IllegalArgumentException e) {
            refused.put(field, e.getMessage());
        }
        return self();
    }

    /** Reports an ingredient that was never given. One that was refused already has its problem. */
    final void require(List<Problem> problems, String field, Ingredient ingredient) {
        if (ingredient == null && !refused.containsKey(field)) {
            problems.add(new Problem(field, "is missing"));
        }
    }

    final boolean isRefused(String field) {
        return refused.containsKey(field);
    }

    final Ingredient parse(String text) {
        return api.ingredient(text);
    }

    @SuppressWarnings("unchecked")
    final B self() {
        return (B) this;
    }

    abstract void check(List<Problem> problems);

    abstract List<Ingredient> ingredients();

    abstract Recipe bukkit(NamespacedKey key, ItemStack result);

    List<String> pattern() {
        return List.of();
    }

    Map<Character, Ingredient> symbols() {
        return Map.of();
    }

    boolean keepsBaseData() {
        return false;
    }
}
