package fr.traqueur.recipes.internal.hook;

import fr.traqueur.recipes.api.Hook;
import org.bukkit.plugin.PluginManager;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The hooks of a plugin: the ones it registers, and the ones of this library when their plugin is there.
 */
public final class Hooks {

    /** By exact name of plugin: Spigot looks them up with their case. */
    private static final Map<String, Supplier<Hook>> INCLUDED = Map.of(
            "ItemsAdder", ItemsAdderHook::new,
            "Nexo", NexoHook::new,
            "Oraxen", OraxenHook::new);

    private final PluginManager plugins;
    private final Map<String, Hook> hooks = new HashMap<>();

    public Hooks(PluginManager plugins) {
        this.plugins = plugins;
    }

    public void add(Hook hook) {
        hooks.put(key(hook.name()), hook);
    }

    public Optional<Hook> find(String name) {
        Hook registered = hooks.get(key(name));
        if (registered != null) {
            return Optional.of(registered);
        }
        return INCLUDED.entrySet().stream()
                .filter(included -> included.getKey().equalsIgnoreCase(name))
                .filter(included -> plugins.getPlugin(included.getKey()) != null)
                .map(included -> included.getValue().get())
                .findFirst();
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
