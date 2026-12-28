package fr.traqueur.recipes.internal.listener;

import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.internal.server.RecipeRegistry;
import org.bukkit.Material;
import org.bukkit.block.Furnace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockCookEvent;
import org.bukkit.event.inventory.FurnaceBurnEvent;
import org.bukkit.inventory.BlastingRecipe;
import org.bukkit.inventory.CampfireRecipe;
import org.bukkit.inventory.CookingRecipe;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.SmokingRecipe;

import java.util.List;
import java.util.Optional;

/**
 * Checks the custom ingredients of furnaces, blast furnaces, smokers and campfires.
 */
public final class CookingListener implements Listener {

    private final RecipeRegistry registry;
    private final RecipeLookup lookup;

    public CookingListener(RecipeRegistry registry) {
        this.registry = registry;
        this.lookup = new RecipeLookup(registry);
    }

    /**
     * Gives the result of the recipe that really accepts the item.
     * @param event the event
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCook(BlockCookEvent event) {
        Kind kind = Kind.of(event.getBlock().getType());
        if (kind == null || RecipeLookup.isEmpty(event.getSource())) {
            return;
        }
        Optional<ItemStack> result = result(kind, event.getSource());
        if (result == null) {
            return;
        }
        if (result.isPresent()) {
            event.setResult(result.get());
        } else if (kind == Kind.CAMPFIRE) {
            // A cancelled campfire tries again on every tick and keeps the item: hand it back as it came
            event.setResult(event.getSource().clone());
        } else {
            event.setCancelled(true);
        }
    }

    /**
     * Does not burn fuel for an item that will be refused.
     * @param event the event
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBurn(FurnaceBurnEvent event) {
        Kind kind = Kind.of(event.getBlock().getType());
        if (kind == null || !(event.getBlock().getState() instanceof Furnace furnace)) {
            return;
        }
        ItemStack source = furnace.getInventory().getSmelting();
        if (RecipeLookup.isEmpty(source)) {
            return;
        }
        Optional<ItemStack> result = result(kind, source);
        if (result != null && result.isEmpty()) {
            event.setCancelled(true);
        }
    }

    /**
     * @return the result, empty when the item must be refused, null when none of our recipes is about this material
     */
    private Optional<ItemStack> result(Kind kind, ItemStack source) {
        List<CustomRecipe> ours = lookup.ours(kind.type);
        for (CustomRecipe recipe : ours) {
            if (recipe.ingredients().getFirst().matches(source)) {
                registry.debug("The cooking recipe %s is good.", recipe.key());
                return Optional.of(recipe.result(null));
            }
        }
        if (ours.stream().noneMatch(recipe -> recipe.ingredients().getFirst().choice().test(source))) {
            return null;
        }
        Optional<ItemStack> hidden = lookup.hidden(ours, List.of(source), recipe -> kind.recipe.isInstance(recipe)
                && ((CookingRecipe<?>) recipe).getInputChoice().test(source)).map(Recipe::getResult);
        registry.debug("No custom recipe cooks this %s.", source.getType());
        return hidden;
    }

    private enum Kind {
        FURNACE(RecipeType.SMELTING, FurnaceRecipe.class),
        BLAST_FURNACE(RecipeType.BLASTING, BlastingRecipe.class),
        SMOKER(RecipeType.SMOKING, SmokingRecipe.class),
        CAMPFIRE(RecipeType.CAMPFIRE, CampfireRecipe.class);

        private final RecipeType type;
        private final Class<? extends Recipe> recipe;

        Kind(RecipeType type, Class<? extends Recipe> recipe) {
            this.type = type;
            this.recipe = recipe;
        }

        private static Kind of(Material block) {
            return switch (block) {
                case FURNACE -> FURNACE;
                case BLAST_FURNACE -> BLAST_FURNACE;
                case SMOKER -> SMOKER;
                case CAMPFIRE, SOUL_CAMPFIRE -> CAMPFIRE;
                default -> null;
            };
        }
    }
}
