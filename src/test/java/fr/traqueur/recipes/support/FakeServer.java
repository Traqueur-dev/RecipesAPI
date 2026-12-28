package fr.traqueur.recipes.support;

import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Server;
import org.bukkit.Tag;
import org.bukkit.block.BlockType;
import org.bukkit.event.Event;
import org.bukkit.event.EventException;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.inventory.ItemType;
import org.bukkit.inventory.Recipe;
import org.bukkit.plugin.EventExecutor;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.logging.Logger;

/**
 * The server Bukkit's own classes reach for. Bukkit accepts only one: it is shared by the tests. It only remembers its recipes and the last
 * listener of each class.
 */
public final class FakeServer {

    private static final ItemFactory ITEMS = Fakes.of(ItemFactory.class, Map.of(
            "equals", args -> args.length == 2 && Objects.equals(args[0], args[1])));

    private static final Map<Class<?>, Object> LISTENERS = new HashMap<>();

    private static final Map<Class<?>, List<EventExecutor>> EXECUTORS = new HashMap<>();

    /** The other plugins, by exact name. */
    public static final Map<String, Plugin> PLUGINS_THERE = new HashMap<>();

    private static final PluginManager PLUGINS = Fakes.of(PluginManager.class, Map.of(
            "registerEvents", args -> LISTENERS.put(args[0].getClass(), args[0]),
            "registerEvent", args -> EXECUTORS.computeIfAbsent((Class<?>) args[0], type -> new ArrayList<>()).add((EventExecutor) args[3]),
            "getPlugin", args -> PLUGINS_THERE.get(args[0].toString())));

    /** The recipes the server knows, in the order they were added. */
    public static final List<Recipe> RECIPES = new ArrayList<>();

    private static final Tag<?> PLANKS = Fakes.of(Tag.class, Map.of(
            "isTagged", args -> args[0] == Material.OAK_PLANKS,
            "getValues", args -> Set.of(Material.OAK_PLANKS)));

    public static final Server SERVER = Fakes.of(Server.class, methods(Map.of(
            "getRegistry", args -> Fakes.of(Registry.class, Map.of("get", key -> args[0] == BlockType.class
                    ? Fakes.of(BlockType.Typed.class, Map.of()) : Fakes.of(ItemType.Typed.class, Map.of()))),
            "getTag", args -> args[1].equals(NamespacedKey.minecraft("planks")) ? PLANKS : null,
            "getLogger", args -> Logger.getAnonymousLogger(),
            "getItemFactory", args -> ITEMS,
            "recipeIterator", args -> List.copyOf(RECIPES).iterator(),
            "addRecipe", args -> RECIPES.add((Recipe) args[0]),
            "removeRecipe", args -> RECIPES.removeIf(recipe -> ((Keyed) recipe).getKey().equals(args[0]))), Map.of(
            "isPrimaryThread", args -> true,
            "getRecipe", args -> RECIPES.stream().filter(recipe -> ((Keyed) recipe).getKey().equals(args[0])).findFirst().orElse(null),
            "getPluginManager", args -> PLUGINS)));

    static {
        Bukkit.setServer(SERVER);
    }

    private FakeServer() {
    }

    private static Map<String, Function<Object[], Object>> methods(Map<String, Function<Object[], Object>> some,
                                                                  Map<String, Function<Object[], Object>> others) {
        Map<String, Function<Object[], Object>> all = new HashMap<>(some);
        all.putAll(others);
        return all;
    }

    public static void reset() {
        RECIPES.clear();
        EXECUTORS.clear();
        PLUGINS_THERE.clear();
    }

    /** Sends an event to what listens to its class only. */
    public static void call(Event event) {
        for (EventExecutor executor : EXECUTORS.getOrDefault(event.getClass(), List.of())) {
            try {
                executor.execute(new Listener() { }, event);
            } catch (EventException e) {
                throw new AssertionError(e);
            }
        }
    }

    /** The listener of the last library created. */
    public static <T extends Listener> T listener(Class<T> type) {
        return type.cast(LISTENERS.get(type));
    }

    public static Plugin plugin(String name) {
        return plugin(name, Path.of("."), Map.of());
    }

    /** @param resources the content of the jar */
    public static Plugin plugin(String name, Path data, Map<String, String> resources) {
        return Fakes.of(Plugin.class, Map.of(
                "getName", args -> name,
                "getServer", args -> SERVER,
                "getDataFolder", args -> data.toFile(),
                "getResource", args -> resources.containsKey(args[0].toString())
                        ? new ByteArrayInputStream(resources.get(args[0].toString()).getBytes(StandardCharsets.UTF_8)) : null,
                "getLogger", args -> Logger.getLogger(name)));
    }
}
