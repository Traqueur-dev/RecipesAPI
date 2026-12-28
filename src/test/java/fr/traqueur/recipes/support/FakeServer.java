package fr.traqueur.recipes.support;

import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * The server Bukkit's own classes reach for. Bukkit accepts only one: it is shared by the tests. It only remembers {@link #RECIPES}.
 */
public final class FakeServer {

    private static final ItemFactory ITEMS = Fakes.of(ItemFactory.class, Map.of());

    /** The recipes the server knows, in the order they were added. */
    public static final List<Recipe> RECIPES = new ArrayList<>();

    public static final Server SERVER = Fakes.of(Server.class, Map.of(
            "getLogger", args -> Logger.getAnonymousLogger(),
            "getItemFactory", args -> ITEMS,
            "recipeIterator", args -> List.copyOf(RECIPES).iterator(),
            "getRecipesFor", args -> RECIPES.stream()
                    .filter(recipe -> recipe.getResult().getType() == ((ItemStack) args[0]).getType())
                    .toList(),
            "addRecipe", args -> RECIPES.add((Recipe) args[0]),
            "getPluginManager", args -> Fakes.of(PluginManager.class, Map.of())));

    static {
        Bukkit.setServer(SERVER);
    }

    private FakeServer() {
    }

    public static Plugin plugin(String name) {
        return Fakes.of(Plugin.class, Map.of(
                "getName", args -> name,
                "getServer", args -> SERVER,
                "getLogger", args -> Logger.getLogger(name)));
    }
}
