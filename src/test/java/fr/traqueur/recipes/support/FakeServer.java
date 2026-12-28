package fr.traqueur.recipes.support;

import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Server;
import org.bukkit.Tag;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.inventory.ItemType;
import org.bukkit.inventory.Recipe;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * The server Bukkit's own classes reach for. Bukkit accepts only one: it is shared by the tests. It only remembers its recipes and the last
 * listener of each class.
 */
public final class FakeServer {

    private static final ItemFactory ITEMS = Fakes.of(ItemFactory.class, Map.of(
            "equals", args -> args.length == 2 && Objects.equals(args[0], args[1])));

    private static final Map<Class<?>, Object> LISTENERS = new HashMap<>();

    private static final PluginManager PLUGINS = Fakes.of(PluginManager.class, Map.of(
            "registerEvents", args -> LISTENERS.put(args[0].getClass(), args[0])));

    /** The recipes the server knows, in the order they were added. */
    public static final List<Recipe> RECIPES = new ArrayList<>();

    private static final Tag<?> PLANKS = Fakes.of(Tag.class, Map.of("isTagged", args -> args[0] == Material.OAK_PLANKS));

    public static final Server SERVER = Fakes.of(Server.class, Map.of(
            "getRegistry", args -> Fakes.of(Registry.class, Map.of("get", key -> Fakes.of(ItemType.Typed.class, Map.of()))),
            "getTag", args -> args[1].equals(NamespacedKey.minecraft("planks")) ? PLANKS : null,
            "getLogger", args -> Logger.getAnonymousLogger(),
            "getItemFactory", args -> ITEMS,
            "recipeIterator", args -> List.copyOf(RECIPES).iterator(),
            "addRecipe", args -> RECIPES.add((Recipe) args[0]),
            "removeRecipe", args -> RECIPES.removeIf(recipe -> ((Keyed) recipe).getKey().equals(args[0])),
            "getPluginManager", args -> PLUGINS));

    static {
        Bukkit.setServer(SERVER);
    }

    private FakeServer() {
    }

    /** The listener of the last library created. */
    public static <T extends Listener> T listener(Class<T> type) {
        return type.cast(LISTENERS.get(type));
    }

    public static Plugin plugin(String name) {
        return Fakes.of(Plugin.class, Map.of(
                "getName", args -> name,
                "getServer", args -> SERVER,
                "getLogger", args -> Logger.getLogger(name)));
    }
}
