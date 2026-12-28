package fr.traqueur.recipes.internal.listener;

import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.internal.server.RecipeRegistry;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Finds recipes, ours and the ones of the server. The server picks a recipe from the materials only, so that one of
 * ours can hide another one: see {@link #hidden}.
 */
final class RecipeLookup {

    private final RecipeRegistry registry;

    RecipeLookup(RecipeRegistry registry) {
        this.registry = registry;
    }

    static boolean isEmpty(ItemStack item) {
        return item == null || item.getType() == Material.AIR;
    }

    /**
     * @return our recipes of these types, the highest priority first
     */
    List<CustomRecipe> ours(RecipeType... types) {
        List<RecipeType> wanted = List.of(types);
        return registry.all().stream().filter(recipe -> wanted.contains(recipe.type())).toList();
    }

    /**
     * The recipe of the server that one of ours hides: the last one that matches, as the server chooses. There is none
     * for an item that is a custom ingredient of ours, which must not be used up by mistake.
     *
     * @param ours    our recipes of the same kind
     * @param items   the items used, null when a slot is empty
     * @param matches whether a recipe of the server accepts them
     */
    Optional<Recipe> hidden(List<CustomRecipe> ours, List<ItemStack> items, Predicate<Recipe> matches) {
        boolean custom = ours.stream()
                .flatMap(recipe -> recipe.ingredients().stream())
                .filter(Ingredient::isCustom)
                .anyMatch(ingredient -> items.stream().filter(Objects::nonNull).anyMatch(ingredient::matches));
        if (custom) {
            return Optional.empty();
        }
        Set<NamespacedKey> keys = ours.stream().map(CustomRecipe::key).collect(Collectors.toSet());
        Recipe found = null;
        for (Iterator<Recipe> all = registry.plugin().getServer().recipeIterator(); all.hasNext(); ) {
            Recipe recipe = all.next();
            if (recipe instanceof Keyed keyed && !keys.contains(keyed.getKey()) && matches.test(recipe)) {
                found = recipe;
            }
        }
        return Optional.ofNullable(found);
    }
}
