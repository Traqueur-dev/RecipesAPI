package fr.traqueur.recipes.api;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * What a {@link RecipeLoader} did.
 *
 * @param loaded   the recipes that are now on the server
 * @param failures what is wrong in the other files
 * @param waiting  the files that need an item that ItemsAdder, Nexo, Oraxen or CraftEngine has not loaded yet. They are
 *                 loaded as soon as it is there
 */
public record LoadReport(@NotNull List<CustomRecipe> loaded, @NotNull List<Failure> failures,
                         @NotNull List<String> waiting) {

    /**
     * Copies the lists.
     *
     * @param loaded   the recipes that are now on the server
     * @param failures what is wrong in the other files
     * @param waiting  the files that wait for an item
     */
    public LoadReport {
        waiting = List.copyOf(waiting);
        loaded = List.copyOf(loaded);
        failures = List.copyOf(failures);
    }

    /**
     * Tells whether no file is wrong.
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
