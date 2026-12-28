package fr.traqueur.recipes.api;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Gives access to the items of a plugin, written {@code name:id} in recipes.
 *
 * @see RecipesAPI#registerHook(Hook)
 */
public interface Hook {

    /**
     * The text before the first colon, usually the name of the plugin. The case is ignored.
     *
     * @return the name of the hook
     */
    @NotNull String name();

    /**
     * Creates an item.
     *
     * @param id     the text after the first colon
     * @param player the player who crafts, null when there is none (a furnace, a crafter, or when the server starts)
     * @return the item, or null when this id does not exist
     */
    @Nullable ItemStack item(@NotNull String id, @Nullable Player player);

    /**
     * Tells whether an item is the one of this id. Called each time a grid changes: it should be fast.
     *
     * @param id   the text after the first colon
     * @param item the item, never empty
     * @return true when the item has this id
     */
    boolean matches(@NotNull String id, @NotNull ItemStack item);
}
