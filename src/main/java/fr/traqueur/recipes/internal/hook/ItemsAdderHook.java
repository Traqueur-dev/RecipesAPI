package fr.traqueur.recipes.internal.hook;

import dev.lone.itemsadder.api.CustomStack;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The items of ItemsAdder: {@code itemsadder:namespace:id}.
 */
final class ItemsAdderHook implements IncludedHook {

    @Override
    public String name() {
        return "itemsadder";
    }

    @Override
    public ItemStack item(String id, Player player) {
        CustomStack stack = CustomStack.getInstance(id);
        return stack == null ? null : stack.getItemStack();
    }

    @Override
    public boolean isReady() {
        return !CustomStack.getNamespacedIdsInRegistry().isEmpty();
    }

    @Override
    public boolean matches(String id, ItemStack item) {
        CustomStack stack = CustomStack.byItemStack(item);
        if (stack == null) {
            return false;
        }
        // ItemsAdder also finds an item without its namespace
        String full = stack.getNamespacedID();
        return full.equals(id) || (id.indexOf(':') < 0 && full.endsWith(":" + id));
    }
}
