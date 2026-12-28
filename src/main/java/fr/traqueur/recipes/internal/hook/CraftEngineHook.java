package fr.traqueur.recipes.internal.hook;

import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.bukkit.item.BukkitItemDefinition;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The items of CraftEngine: {@code craftengine:namespace:id}.
 */
final class CraftEngineHook implements IncludedHook {

    @Override
    public String name() {
        return "craftengine";
    }

    @Override
    public ItemStack item(String id, Player player) {
        BukkitItemDefinition definition = CraftEngineItems.byId(id);
        if (definition == null) {
            return null;
        }
        return player == null ? definition.buildBukkitItem() : definition.buildBukkitItem(player);
    }

    @Override
    public boolean isReady() {
        return !CraftEngineItems.loadedItems().isEmpty();
    }

    @Override
    public boolean matches(String id, ItemStack item) {
        // CraftEngine also finds an item without its namespace, or by an alias
        BukkitItemDefinition definition = CraftEngineItems.byId(id);
        return definition != null && definition.id().equals(CraftEngineItems.getCustomItemId(item));
    }
}
