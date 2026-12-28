package fr.traqueur.recipes.internal;

import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.internal.listener.CookingListener;
import fr.traqueur.recipes.internal.listener.CraftingListener;
import fr.traqueur.recipes.internal.listener.SmithingListener;
import fr.traqueur.recipes.internal.listener.StonecutterListener;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The recipes of a plugin, on the server and here.
 */
public final class RecipeRegistry {

    private final Plugin plugin;
    private final boolean debug;
    /** The highest priority first, then in the order they were added. */
    private List<CustomRecipe> recipes = List.of();

    public RecipeRegistry(Plugin plugin, boolean debug) {
        this.plugin = plugin;
        this.debug = debug;
    }

    public void listen() {
        for (Listener listener : List.of(new CraftingListener(this), new CookingListener(this),
                new StonecutterListener(this), new SmithingListener(this))) {
            plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        }
    }

    public void add(CustomRecipe recipe) {
        if (recipes.stream().anyMatch(other -> other.key().equals(recipe.key()))) {
            throw new IllegalArgumentException("A recipe is already named \"" + recipe.name() + "\"");
        }
        // Left by a previous instance of the plugin: the server refuses the same key twice
        plugin.getServer().removeRecipe(recipe.key());
        plugin.getServer().addRecipe(recipe.bukkit());
        List<CustomRecipe> all = new ArrayList<>(recipes);
        all.add(recipe);
        all.sort(Comparator.comparingInt(CustomRecipe::priority).reversed());
        recipes = List.copyOf(all);
        debug("Recipe %s added.", recipe);
    }

    public void remove(Collection<CustomRecipe> removed) {
        Set<CustomRecipe> known = new HashSet<>(removed);
        known.retainAll(recipes);
        known.forEach(recipe -> plugin.getServer().removeRecipe(recipe.key()));
        recipes = recipes.stream().filter(recipe -> !known.contains(recipe)).toList();
        debug("%d recipes removed.", known.size());
    }

    public List<CustomRecipe> all() {
        return recipes;
    }

    public Plugin plugin() {
        return plugin;
    }

    public void debug(String message, Object... args) {
        if (debug) {
            plugin.getLogger().info(String.format(message, args));
        }
    }
}
