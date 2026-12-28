package fr.traqueur.recipes.internal.match;

import java.util.Arrays;
import java.util.List;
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
        if (ingredients.isEmpty() || ingredients.size() != items.size()) {
            return false;
        }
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
                return false;
            }
        }
        return true;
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
