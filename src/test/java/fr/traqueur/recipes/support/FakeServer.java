package fr.traqueur.recipes.support;

import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import java.util.Map;
import java.util.logging.Logger;

/**
 * The server Bukkit's own classes reach for. Bukkit accepts only one: it is shared by the tests and keeps no state.
 */
public final class FakeServer {

    private static final ItemFactory ITEMS = Fakes.of(ItemFactory.class, Map.of());

    public static final Server SERVER = Fakes.of(Server.class, Map.of(
            "getLogger", args -> Logger.getAnonymousLogger(),
            "getItemFactory", args -> ITEMS,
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
