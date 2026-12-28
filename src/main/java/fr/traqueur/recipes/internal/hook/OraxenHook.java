package fr.traqueur.recipes.internal.hook;

import fr.traqueur.recipes.api.Hook;
import io.th0rgal.oraxen.api.OraxenItems;
import io.th0rgal.oraxen.items.ItemBuilder;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The items of Oraxen: {@code oraxen:id}.
 */
final class OraxenHook implements Hook {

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
    public boolean matches(String id, ItemStack item) {
        return id.equals(OraxenItems.getIdByItem(item));
    }
}
