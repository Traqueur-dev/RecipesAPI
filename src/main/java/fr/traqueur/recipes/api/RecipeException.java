package fr.traqueur.recipes.api;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.stream.Collectors;

/**
 * A recipe that cannot be created. It lists every problem at once.
 */
public final class RecipeException extends IllegalArgumentException {

    private final transient List<Problem> problems;

    /**
     * Creates the exception of a recipe.
     *
     * @param recipe   the name of the recipe
     * @param problems what is wrong
     */
    public RecipeException(@NotNull String recipe, @NotNull List<Problem> problems) {
        super(problems.stream().map(Problem::toString)
                .collect(Collectors.joining("; ", "Recipe \"" + recipe + "\": ", "")));
        this.problems = List.copyOf(problems);
    }

    /**
     * Lists what is wrong.
     *
     * @return the problems, never empty
     */
    public @NotNull List<Problem> problems() {
        return problems;
    }

    /**
     * Something wrong in a recipe.
     *
     * @param field   the field to fix, such as {@code ingredients.H}
     * @param message what is wrong with it
     */
    public record Problem(@NotNull String field, @NotNull String message) {

        @Override
        public String toString() {
            return field + ": " + message;
        }
    }
}
