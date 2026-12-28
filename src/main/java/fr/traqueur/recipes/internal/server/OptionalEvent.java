package fr.traqueur.recipes.internal.server;

import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/**
 * Listens to an event that only exists on some servers.
 */
public final class OptionalEvent {

    private OptionalEvent() {
    }

    /**
     * @param action runs on the main thread
     */
    public static void listen(Plugin plugin, ClassLoader loader, String event, Runnable action) {
        Class<? extends Event> type;
        try {
            type = Class.forName(event, false, loader).asSubclass(Event.class);
        } catch (ClassNotFoundException | LinkageError | ClassCastException e) {
            return;
        }
        plugin.getServer().getPluginManager().registerEvent(type, new Listener() { }, EventPriority.MONITOR, (listener, received) -> {
            if (!type.isInstance(received)) {
                return;
            }
            if (plugin.getServer().isPrimaryThread()) {
                action.run();
            } else {
                plugin.getServer().getScheduler().runTask(plugin, action);
            }
        }, plugin);
    }
}
