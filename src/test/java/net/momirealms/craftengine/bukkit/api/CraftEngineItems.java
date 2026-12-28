package net.momirealms.craftengine.bukkit.api;

import net.momirealms.craftengine.bukkit.item.BukkitItemDefinition;
import net.momirealms.craftengine.core.util.Key;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

/** Stands for the class of CraftEngine, which is not there in the tests. */
public final class CraftEngineItems {

    public static final Map<Key, BukkitItemDefinition> ITEMS = new HashMap<>();

    private CraftEngineItems() {
    }

    public static Map<Key, BukkitItemDefinition> loadedItems() {
        return ITEMS;
    }

    public static BukkitItemDefinition byId(String id) {
        return ITEMS.values().stream()
                .filter(item -> id.equals(item.id().value()) || id.equals(item.id().namespace() + ":" + item.id().value()))
                .findFirst().orElse(null);
    }

    public static Key getCustomItemId(ItemStack item) {
        return ITEMS.values().stream().filter(known -> known.material() == item.getType())
                .map(BukkitItemDefinition::id).findFirst().orElse(null);
    }
}
