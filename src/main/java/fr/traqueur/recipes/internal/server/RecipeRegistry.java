package fr.traqueur.recipes.internal.server;

import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.internal.listener.CookingListener;
import fr.traqueur.recipes.internal.listener.CraftingListener;
import fr.traqueur.recipes.internal.listener.RecipeBookListener;
import fr.traqueur.recipes.internal.listener.SmithingListener;
import fr.traqueur.recipes.internal.listener.StonecutterListener;
import org.bukkit.NamespacedKey;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The recipes of a plugin, on the server and here.
 */
public final class RecipeRegistry {

    private final Plugin plugin;
    private final boolean debug;
    private final ServerRecipes server;
    private final RecipeBook book;
    /** The highest priority first, then in the order they were added. */
    private List<CustomRecipe> recipes = List.of();

    public RecipeRegistry(Plugin plugin, boolean debug) {
        this.plugin = plugin;
        this.debug = debug;
        this.server = new ServerRecipes(plugin.getServer());
        this.book = new RecipeBook(this);
    }

    public void listen() {
        for (Listener listener : List.of(new CraftingListener(this), new CookingListener(this),
                new StonecutterListener(this), new SmithingListener(this))) {
            plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        }
        new RecipeBookListener(this).listen();
        book.keepUpToDate();
        // /minecraft:reload forgets the recipes of the plugins
        OptionalEvent.listen(plugin, plugin.getServer().getClass().getClassLoader(),
                "io.papermc.paper.event.server.ServerResourcesReloadedEvent", this::restore);
    }

    /**
     * @return why some recipes were refused
     */
    public Map<CustomRecipe, String> add(List<CustomRecipe> added) {
        Map<CustomRecipe, String> refused = new LinkedHashMap<>();
        Set<NamespacedKey> keys = recipes.stream().map(CustomRecipe::key).collect(Collectors.toSet());
        List<CustomRecipe> accepted = new ArrayList<>();
        for (CustomRecipe recipe : added) {
            if (keys.add(recipe.key())) {
                accepted.add(recipe);
            } else {
                refused.put(recipe, "a recipe is already named \"" + recipe.name() + "\"");
            }
        }
        refused.putAll(send(accepted));
        accepted.removeAll(refused.keySet());

        List<CustomRecipe> all = new ArrayList<>(recipes);
        all.addAll(accepted);
        all.sort(Comparator.comparingInt(CustomRecipe::priority).reversed());
        recipes = List.copyOf(all);
        debug("%d recipes added: %s", accepted.size(), accepted);
        return refused;
    }

    public void remove(Collection<CustomRecipe> removed) {
        Set<CustomRecipe> known = new HashSet<>(removed);
        known.retainAll(recipes);
        server.remove(known.stream().map(CustomRecipe::key).toList());
        recipes = recipes.stream().filter(recipe -> !known.contains(recipe)).toList();
        debug("%d recipes removed.", known.size());
    }

    private void restore() {
        List<CustomRecipe> lost = recipes.stream()
                .filter(recipe -> plugin.getServer().getRecipe(recipe.key()) == null)
                .sorted(Comparator.comparingInt(CustomRecipe::priority))
                .toList();
        send(lost).forEach((recipe, reason) -> plugin.getLogger().warning("Recipe " + recipe.name() + " is lost: " + reason));
        debug("%d recipes added again after a reload of the server.", lost.size());
    }

    private Map<CustomRecipe, String> send(List<CustomRecipe> added) {
        Map<CustomRecipe, String> refused = new LinkedHashMap<>();
        // Left by a previous instance of the plugin: the server refuses the same key twice
        server.remove(added.stream().map(CustomRecipe::key)
                .filter(key -> plugin.getServer().getRecipe(key) != null).toList());
        if (server.addAtOnce(added.stream().map(CustomRecipe::bukkit).toList())) {
            return refused;
        }
        for (CustomRecipe recipe : added) {
            try {
                // A part of them may be there, when the server stopped at a wrong one
                if (plugin.getServer().getRecipe(recipe.key()) == null) {
                    plugin.getServer().addRecipe(recipe.bukkit());
                }
            } catch (RuntimeException e) {
                refused.put(recipe, "the server refuses it: " + e.getMessage());
            }
        }
        return refused;
    }

    public List<CustomRecipe> all() {
        return recipes;
    }

    public RecipeBook book() {
        return book;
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
