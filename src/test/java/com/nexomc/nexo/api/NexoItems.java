package com.nexomc.nexo.api;

import com.nexomc.nexo.items.ItemBuilder;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Stands for the class of Nexo, which is not there in the tests. */
public final class NexoItems {

    public static final Map<String, ItemBuilder> ITEMS = new HashMap<>();

    private NexoItems() {
    }

    public static ItemBuilder itemFromId(String id) {
        return ITEMS.get(id);
    }

    public static String idFromItem(ItemStack item) {
        return ITEMS.entrySet().stream().filter(entry -> entry.getValue().material() == item.getType())
                .map(Map.Entry::getKey).findFirst().orElse(null);
    }

    public static Set<String> itemNames() {
        return ITEMS.keySet();
    }
}
