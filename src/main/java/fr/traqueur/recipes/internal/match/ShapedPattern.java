package fr.traqueur.recipes.internal.match;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Function;

/**
 * The shape of a recipe, reduced to its smallest rectangle like the game does. It can then be placed anywhere in a
 * grid, and mirrored from left to right.
 *
 * @param <I> the type of an ingredient
 */
public final class ShapedPattern<I> {

    private final Grid<I> cells;

    private ShapedPattern(Grid<I> cells) {
        this.cells = cells;
    }

    /**
     * @param rows       the rows of the pattern, a space being an empty slot
     * @param ingredient the ingredient of each symbol
     */
    public static <I> ShapedPattern<I> of(List<String> rows, Function<Character, I> ingredient) {
        int width = rows.stream().mapToInt(String::length).max().orElse(0);
        List<I> cells = new ArrayList<>(width * rows.size());
        for (String row : rows) {
            for (int column = 0; column < width; column++) {
                char symbol = column < row.length() ? row.charAt(column) : ' ';
                cells.add(symbol == ' ' ? null : ingredient.apply(symbol));
            }
        }
        return new ShapedPattern<>(new Grid<>(width, cells).trim());
    }

    /**
     * @param slots the slots of a square crafting grid, row by row, null when empty
     * @param test  whether an ingredient accepts an item
     */
    public <S> boolean matches(List<S> slots, BiPredicate<I, S> test) {
        Grid<S> items = new Grid<>((int) Math.sqrt(slots.size()), slots).trim();
        return !cells.isEmpty() && items.width() == cells.width() && items.height() == cells.height()
                && (matches(items, test, false) || matches(items, test, true));
    }

    private <S> boolean matches(Grid<S> items, BiPredicate<I, S> test, boolean mirrored) {
        for (int row = 0; row < cells.height(); row++) {
            for (int column = 0; column < cells.width(); column++) {
                I ingredient = cells.at(mirrored ? cells.width() - 1 - column : column, row);
                S item = items.at(column, row);
                if (ingredient == null ? item != null : item == null || !test.test(ingredient, item)) {
                    return false;
                }
            }
        }
        return true;
    }
}
