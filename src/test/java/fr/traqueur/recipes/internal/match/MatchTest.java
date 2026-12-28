package fr.traqueur.recipes.internal.match;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchTest {

    private static final BiPredicate<String, String> ACCEPTS = String::contains;

    @Test
    void anEmptyGridOrPatternNeverMatches() {
        assertFalse(shape("A").matches(grid("    "), ACCEPTS));
        assertFalse(shape("  ", "  ").matches(grid("    "), ACCEPTS));
        assertFalse(ShapelessMatch.matches(List.of(), List.of(), ACCEPTS));
    }

    @Test
    void theShapeIsNotTurnedNorFlippedVertically() {
        assertTrue(shape("AB").matches(grid("AB  "), ACCEPTS));
        assertFalse(shape("AB").matches(grid("A B "), ACCEPTS));
        assertFalse(shape("A", "B").matches(grid("B A "), ACCEPTS));
    }

    @Test
    void aRowPatternFitsEveryRowOfTheTable() {
        assertTrue(shape("ABC").matches(grid("   ABC   "), ACCEPTS));
        assertTrue(shape("ABC").matches(grid("      CBA"), ACCEPTS));
        assertFalse(shape("ABC").matches(grid("AB "), ACCEPTS));
    }

    @Test
    void anExtraItemOutsideTheShapeIsRefused() {
        assertFalse(shape("AA", "AA").matches(grid("AA AA   A"), ACCEPTS));
    }

    @Test
    void shapelessIngredientsShareOutTheItems() {
        assertTrue(ShapelessMatch.matches(List.of("ABC", "AB", "A"), List.of("A", "B", "C"), ACCEPTS));
        assertTrue(ShapelessMatch.matches(List.of("A", "AB", "ABC"), List.of("C", "B", "A"), ACCEPTS));
        assertFalse(ShapelessMatch.matches(List.of("AB", "AB", "AB"), List.of("A", "B", "C"), ACCEPTS));
        assertFalse(ShapelessMatch.matches(List.of("A"), List.of("A", "A"), ACCEPTS));
    }

    private static ShapedPattern<String> shape(String... rows) {
        return ShapedPattern.of(List.of(rows), String::valueOf);
    }

    private static List<String> grid(String slots) {
        List<String> grid = new ArrayList<>();
        slots.chars().forEach(c -> grid.add(c == ' ' ? null : String.valueOf((char) c)));
        return grid;
    }
}
