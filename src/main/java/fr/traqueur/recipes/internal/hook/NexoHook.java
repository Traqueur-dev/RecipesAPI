package fr.traqueur.recipes.internal.hook;

import com.nexomc.nexo.api.NexoItems;
import com.nexomc.nexo.items.ItemBuilder;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The items of Nexo: {@code nexo:id}.
 */
final class NexoHook implements IncludedHook {

    @Override
    public String name() {
        return "nexo";
    }

    @Override
    public ItemStack item(String id, Player player) {
        ItemBuilder builder = NexoItems.itemFromId(id);
        return builder == null ? null : builder.build();
    }

    @Override
    public boolean isReady() {
        return !NexoItems.itemNames().isEmpty();
    }

    @Override
    public boolean matches(String id, ItemStack item) {
        return id.equals(NexoItems.idFromItem(item));
    }
}
