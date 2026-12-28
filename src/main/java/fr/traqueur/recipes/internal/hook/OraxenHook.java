package fr.traqueur.recipes.internal.hook;

import io.th0rgal.oraxen.api.OraxenItems;
import io.th0rgal.oraxen.items.ItemBuilder;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The items of Oraxen: {@code oraxen:id}.
 */
final class OraxenHook implements IncludedHook {

    @Override
    public String name() {
        return "oraxen";
    }

    @Override
    public ItemStack item(String id, Player player) {
        ItemBuilder builder = OraxenItems.getItemById(id);
        return builder == null ? null : builder.build();
    }

    @Override
    public boolean isReady() {
        return OraxenItems.getItemNames().length > 0;
    }

    @Override
    public boolean matches(String id, ItemStack item) {
        return id.equals(OraxenItems.getIdByItem(item));
    }
}
