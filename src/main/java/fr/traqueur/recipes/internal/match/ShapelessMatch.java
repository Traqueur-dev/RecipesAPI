package fr.traqueur.recipes.internal.match;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;

/**
 * Gives each ingredient its own item, whatever their order. An ingredient that accepts several items gives one back
 * when another ingredient needs it.
 */
public final class ShapelessMatch {

    private ShapelessMatch() {
    }

    /**
     * @param ingredients the ingredients of the recipe
     * @param items       the items of the grid, without the empty slots
     * @param test        whether an ingredient accepts an item
     */
    public static <I, S> boolean matches(List<I> ingredients, List<S> items, BiPredicate<I, S> test) {
        return !ingredients.isEmpty() && ingredients.size() == items.size() && pick(ingredients, items, test).isPresent();
    }

    /**
     * @param items the items to choose from, there can be more of them than ingredients
     * @return the item of each ingredient, nothing when one of them has none
     */
    public static <I, S> Optional<List<S>> pick(List<I> ingredients, List<S> items, BiPredicate<I, S> test) {
        boolean[][] accepts = new boolean[ingredients.size()][items.size()];
        for (int i = 0; i < ingredients.size(); i++) {
            for (int j = 0; j < items.size(); j++) {
                accepts[i][j] = test.test(ingredients.get(i), items.get(j));
            }
        }
        int[] owner = new int[items.size()];
        Arrays.fill(owner, -1);
        for (int i = 0; i < ingredients.size(); i++) {
            if (!assign(i, accepts, owner, new boolean[items.size()])) {
                return Optional.empty();
            }
        }
        List<S> picked = new ArrayList<>(Collections.nCopies(ingredients.size(), null));
        for (int j = 0; j < owner.length; j++) {
            if (owner[j] >= 0) {
                picked.set(owner[j], items.get(j));
            }
        }
        return Optional.of(picked);
    }

    private static boolean assign(int ingredient, boolean[][] accepts, int[] owner, boolean[] tried) {
        for (int item = 0; item < owner.length; item++) {
            if (accepts[ingredient][item] && !tried[item]) {
                tried[item] = true;
                if (owner[item] < 0 || assign(owner[item], accepts, owner, tried)) {
                    owner[item] = ingredient;
                    return true;
                }
            }
        }
        return false;
    }
}
