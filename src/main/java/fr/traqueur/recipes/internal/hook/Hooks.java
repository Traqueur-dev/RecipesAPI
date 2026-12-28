package fr.traqueur.recipes.internal.hook;

import fr.traqueur.recipes.api.Hook;
import fr.traqueur.recipes.internal.server.OptionalEvent;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The hooks of a plugin: the ones it registers, and the ones of this library when their plugin is there.
 */
public final class Hooks {

    /** The names of the plugins are exact: Spigot looks them up with their case. */
    private static final List<Included> INCLUDED = List.of(
            new Included("ItemsAdder", ItemsAdderHook::new, "dev.lone.itemsadder.api.Events.ItemsAdderLoadDataEvent"),
            new Included("Nexo", NexoHook::new, "com.nexomc.nexo.api.events.NexoItemsLoadedEvent"),
            new Included("Oraxen", OraxenHook::new, "io.th0rgal.oraxen.api.events.OraxenItemsLoadedEvent"),
            new Included("CraftEngine", CraftEngineHook::new, "net.momirealms.craftengine.bukkit.api.event.CraftEngineReloadEvent"));

    private final Plugin plugin;
    private final Map<String, Hook> hooks = new HashMap<>();
    private final Set<Included> used = new HashSet<>();

    public Hooks(Plugin plugin) {
        this.plugin = plugin;
    }

    public void add(Hook hook) {
        hooks.put(key(hook.name()), hook);
    }

    public Optional<Hook> find(String name) {
        Hook known = hooks.get(key(name));
        if (known != null) {
            return Optional.of(known);
        }
        return INCLUDED.stream()
                .filter(included -> included.plugin.equalsIgnoreCase(name) && find(included) != null)
                .findFirst()
                .map(included -> {
                    used.add(included);
                    return included.hook.get();
                });
    }

    /**
     * Runs an action each time a plugin whose items were asked for has loaded them, the first time or again.
     */
    public void onItemsLoaded(Runnable action) {
        for (Included included : INCLUDED) {
            Plugin owner = find(included);
            if (owner != null) {
                OptionalEvent.listen(plugin, owner.getClass().getClassLoader(), included.event, () -> {
                    if (used.contains(included)) {
                        action.run();
                    }
                });
            }
        }
    }

    private Plugin find(Included included) {
        return plugin.getServer().getPluginManager().getPlugin(included.plugin);
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    private record Included(String plugin, Supplier<Hook> hook, String event) {
    }
}
