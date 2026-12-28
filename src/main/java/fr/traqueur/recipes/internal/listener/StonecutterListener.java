package fr.traqueur.recipes.internal.listener;

import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.impl.domains.ItemRecipe;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.StonecutterInventory;
import org.bukkit.inventory.StonecuttingRecipe;

import java.util.List;

/**
 * Checks the custom ingredients of the stonecutter. Spigot has no event for its recipes: the result is checked when the
 * player takes it.
 */
public final class StonecutterListener implements Listener {

    private static final int INPUT = 0, RESULT = 1;

    private final RecipesAPI api;
    private final RecipeLookup lookup;

    public StonecutterListener(RecipesAPI api) {
        this.api = api;
        this.lookup = new RecipeLookup(api);
    }

    /**
     * @param event the click on the result
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTake(InventoryClickEvent event) {
        if (event.getRawSlot() != RESULT || !(event.getView().getTopInventory() instanceof StonecutterInventory inventory)) {
            return;
        }
        ItemStack input = inventory.getItem(INPUT), result = inventory.getItem(RESULT);
        if (RecipeLookup.isEmpty(input) || RecipeLookup.isEmpty(result)) {
            return;
        }
        List<ItemRecipe> ours = lookup.ours(RecipeType.STONE_CUTTING);
        List<ItemRecipe> sameResult = ours.stream()
                .filter(recipe -> recipe.ingredients()[0].choice().test(input))
                .filter(recipe -> recipe.toBukkitItemStack(null).isSimilar(result))
                .toList();
        if (sameResult.isEmpty() || sameResult.stream().anyMatch(recipe -> recipe.ingredients()[0].isSimilar(input))) {
            return;
        }
        boolean other = lookup.hidden(ours, List.of(input), recipe -> recipe instanceof StonecuttingRecipe cutting
                && cutting.getInputChoice().test(input) && cutting.getResult().isSimilar(result)).isPresent();
        if (!other) {
            api.debug("No custom recipe cuts this %s.", input.getType());
            event.setCancelled(true);
        }
    }
}
