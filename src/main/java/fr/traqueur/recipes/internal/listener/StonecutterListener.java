package fr.traqueur.recipes.internal.listener;

import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.internal.server.RecipeRegistry;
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

    private final RecipeRegistry registry;
    private final RecipeLookup lookup;

    public StonecutterListener(RecipeRegistry registry) {
        this.registry = registry;
        this.lookup = new RecipeLookup(registry);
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
        List<CustomRecipe> ours = lookup.ours(RecipeType.STONECUTTING);
        List<CustomRecipe> sameResult = ours.stream()
                .filter(recipe -> recipe.ingredients().getFirst().choice().test(input))
                .filter(recipe -> recipe.result(null).isSimilar(result))
                .toList();
        if (sameResult.isEmpty() || sameResult.stream().anyMatch(recipe -> recipe.ingredients().getFirst().matches(input))) {
            return;
        }
        boolean other = lookup.hidden(ours, List.of(input), recipe -> recipe instanceof StonecuttingRecipe cutting
                && cutting.getInputChoice().test(input) && cutting.getResult().isSimilar(result)).isPresent();
        if (!other) {
            registry.debug("No custom recipe cuts this %s.", input.getType());
            event.setCancelled(true);
        }
    }
}
