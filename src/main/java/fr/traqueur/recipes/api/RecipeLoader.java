package fr.traqueur.recipes.api;

import fr.traqueur.recipes.api.LoadReport.Failure;
import fr.traqueur.recipes.internal.hook.NotReadyException;
import fr.traqueur.recipes.internal.loader.RecipeFiles;
import fr.traqueur.recipes.internal.loader.RecipeReader;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Logger;

/**
 * Loads recipes from YAML files. The name of a recipe is the name of its file, without the extension. A wrong file does
 * not stop the others.
 *
 * <pre>{@code
 * RecipeLoader loader = api.createLoader().addFolder("recipes");
 * LoadReport report = loader.load();
 * }</pre>
 */
public final class RecipeLoader {

    private final RecipesAPI api;
    private final RecipeFiles files;
    private final RecipeReader reader;
    private final Set<String> folders = new LinkedHashSet<>();
    private final Set<String> single = new LinkedHashSet<>();
    private List<CustomRecipe> loaded = List.of();
    private boolean listening;

    RecipeLoader(RecipesAPI api) {
        this.api = api;
        this.files = new RecipeFiles(api.plugin());
        this.reader = new RecipeReader(api, api.items());
    }

    /**
     * Adds a folder, with its subfolders. When it does not exist, it is created with the files that the jar of the
     * plugin has at the same path.
     *
     * @param path the path from the folder of the plugin
     * @return this loader
     */
    public @NotNull RecipeLoader addFolder(@NotNull String path) {
        folders.add(path);
        return this;
    }

    /**
     * Adds a file. When it does not exist, it is copied from the jar of the plugin.
     *
     * @param path the path from the folder of the plugin
     * @return this loader
     */
    public @NotNull RecipeLoader addFile(@NotNull String path) {
        single.add(path);
        return this;
    }

    /**
     * Reads the files and adds their recipes to the server. The recipes that this loader added before are removed
     * first, the other ones are not touched. The problems are also written in the log.
     *
     * <p>The files that use an item of ItemsAdder, Nexo, Oraxen or CraftEngine are loaded again each time this
     * plugin loads its items.
     *
     * @return what was loaded, and what was not
     */
    public @NotNull LoadReport load() {
        if (!listening) {
            listening = true;
            api.hooks().onItemsLoaded(this::load);
        }
        List<Failure> failures = new ArrayList<>();
        List<String> waiting = new ArrayList<>();
        Set<String> hooks = new TreeSet<>();
        Map<String, Path> names = new LinkedHashMap<>();
        List<CustomRecipe> recipes = new ArrayList<>();
        for (Path file : find(failures)) {
            String name = file.getFileName().toString().replaceFirst("\\.ya?ml$", "");
            Path other = names.putIfAbsent(name, file);
            if (other != null) {
                failures.add(new Failure(files.name(file), "name", files.name(other) + " has the same name"));
                continue;
            }
            try {
                recipes.add(reader.read(name, file));
            } catch (NotReadyException e) {
                waiting.add(files.name(file));
                hooks.add(e.hook());
            } catch (RecipeException e) {
                e.problems().forEach(problem ->
                        failures.add(new Failure(files.name(file), problem.field(), problem.message())));
            }
        }

        api.registry().remove(loaded);
        // The server prefers the recipe added last: the highest priority goes last
        recipes.sort(Comparator.comparingInt(CustomRecipe::priority));
        Map<CustomRecipe, String> refused = api.registry().add(recipes);
        refused.forEach((recipe, reason) -> failures.add(new Failure(files.name(names.get(recipe.name())), "name", reason)));
        recipes.removeAll(refused.keySet());
        loaded = List.copyOf(recipes);

        Logger logger = api.plugin().getLogger();
        failures.forEach(failure -> logger.warning("Recipe not loaded, " + failure));
        logger.info(loaded.size() + " recipes loaded" + (waiting.isEmpty() ? "." : ", " + waiting.size() + " wait for the items of "
                + String.join(", ", hooks) + "."));
        return new LoadReport(loaded, failures, waiting);
    }

    /**
     * Loads the files again, for a reload command. This is the same as {@link #load()}.
     *
     * @return what was loaded, and what was not
     */
    public @NotNull LoadReport reload() {
        return load();
    }

    private Set<Path> find(List<Failure> failures) {
        // The same file can be found by several paths
        Set<Path> found = new LinkedHashSet<>();
        for (String folder : folders) {
            try {
                found.addAll(files.folder(folder));
            } catch (IOException e) {
                failures.add(new Failure(folder, "folder", e.getMessage()));
            }
        }
        for (String file : single) {
            try {
                found.add(files.file(file));
            } catch (IOException e) {
                failures.add(new Failure(file, "file", e.getMessage()));
            }
        }
        return found;
    }
}
