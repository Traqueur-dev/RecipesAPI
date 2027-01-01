package fr.traqueur.recipes.internal.server;

import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.function.Consumer;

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
        listen(plugin, loader, event, EventPriority.MONITOR, received -> {
            if (plugin.getServer().isPrimaryThread()) {
                action.run();
            } else {
                plugin.getServer().getScheduler().runTask(plugin, action);
            }
        });
    }

    /**
     * @param action runs on the thread of the event, unless it is cancelled
     */
    public static void listen(Plugin plugin, ClassLoader loader, String event, EventPriority priority, Consumer<Event> action) {
        Class<? extends Event> type;
        try {
            type = Class.forName(event, false, loader).asSubclass(Event.class);
        } catch (ClassNotFoundException | LinkageError | ClassCastException e) {
            return;
        }
        plugin.getServer().getPluginManager().registerEvent(type, new Listener() { }, priority, (listener, received) -> {
            if (type.isInstance(received)) {
                action.accept(received);
            }
        }, plugin, true);
    }
}
