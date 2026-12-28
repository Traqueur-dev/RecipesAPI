package fr.traqueur.recipes.api;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * What a {@link RecipeLoader} did.
 *
 * @param loaded   the recipes that are now on the server
 * @param failures what is wrong in the other files
 */
public record LoadReport(@NotNull List<CustomRecipe> loaded, @NotNull List<Failure> failures) {

    /**
     * Copies the lists.
     *
     * @param loaded   the recipes that are now on the server
     * @param failures what is wrong in the other files
     */
    public LoadReport {
        loaded = List.copyOf(loaded);
        failures = List.copyOf(failures);
    }

    /**
     * Tells whether every file was loaded.
     *
     * @return true when there is no failure
     */
    public boolean isSuccess() {
        return failures.isEmpty();
    }

    /**
     * Something wrong in a file. The same file can have several ones.
     *
     * @param file    the file, from the folder of the plugin
     * @param field   the field to fix, such as {@code ingredients.H}
     * @param message what is wrong with it
     */
    public record Failure(@NotNull String file, @NotNull String field, @NotNull String message) {

        @Override
        public String toString() {
            return file + ": " + field + ": " + message;
        }
    }
}
