package fr.traqueur.recipes.internal.match;

import java.util.ArrayList;
import java.util.List;

/**
 * Cells stored row by row, null when empty.
 */
record Grid<T>(int width, List<T> cells) {

    int height() {
        return width == 0 ? 0 : cells.size() / width;
    }

    boolean isEmpty() {
        return cells.isEmpty();
    }

    T at(int column, int row) {
        return cells.get(column + row * width);
    }

    /**
     * @return this grid without its empty outer rows and columns
     */
    Grid<T> trim() {
        int left = width, right = -1, top = height(), bottom = -1;
        for (int row = 0; row < height(); row++) {
            for (int column = 0; column < width; column++) {
                if (at(column, row) != null) {
                    left = Math.min(left, column);
                    right = Math.max(right, column);
                    top = Math.min(top, row);
                    bottom = row;
                }
            }
        }
        if (right < 0) {
            return new Grid<>(0, List.of());
        }
        List<T> kept = new ArrayList<>();
        for (int row = top; row <= bottom; row++) {
            for (int column = left; column <= right; column++) {
                kept.add(at(column, row));
            }
        }
        return new Grid<>(right - left + 1, kept);
    }
}
