package fr.traqueur.recipes.internal.listener;

import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.internal.match.ShapedPattern;
import fr.traqueur.recipes.internal.match.ShapelessMatch;
import fr.traqueur.recipes.internal.server.RecipeRegistry;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.block.Crafter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Checks the custom ingredients of the crafting table, the inventory grid and the crafter.
 */
public final class CraftingListener implements Listener {

    private final RecipeRegistry registry;
    private final RecipeLookup lookup;

    public CraftingListener(RecipeRegistry registry) {
        this.registry = registry;
        this.lookup = new RecipeLookup(registry);
    }

    /**
     * @param event the event of the crafting table and of the inventory grid
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepare(PrepareItemCraftEvent event) {
        Player player = event.getViewers().stream()
                .filter(Player.class::isInstance)
                .map(Player.class::cast)
                .findFirst()
                .orElse(null);
        resolve(event.getRecipe(), event.getInventory().getMatrix(), player, event.getInventory()::setResult,
                () -> event.getInventory().setResult(new ItemStack(Material.AIR)));
    }

    /**
     * @param event the event of the crafter block
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (event.getBlock().getState() instanceof Crafter crafter) {
            resolve(event.getRecipe(), crafter.getInventory().getContents(), null, event::setResult,
                    () -> event.setCancelled(true));
        }
    }

    /**
     * The server picks a recipe from the materials only: among recipes that share them, it may pick the wrong one. The
     * result is the one of our first recipe, by priority, whose ingredients really match.
     */
    private void resolve(Recipe picked, ItemStack[] grid, Player player, Consumer<ItemStack> accept, Runnable refuse) {
        if (!(picked instanceof ShapedRecipe) && !(picked instanceof ShapelessRecipe)) {
            return;
        }
        List<ItemStack> slots = Arrays.stream(grid).map(item -> RecipeLookup.isEmpty(item) ? null : item).toList();
        List<CustomRecipe> ours = lookup.ours(RecipeType.SHAPED, RecipeType.SHAPELESS);
        for (CustomRecipe recipe : ours) {
            if (matches(recipe, slots)) {
                registry.debug("The recipe %s is good.", recipe.key());
                accept.accept(recipe.result(player));
                return;
            }
        }
        if (ours.stream().anyMatch(recipe -> recipe.key().equals(((Keyed) picked).getKey()))) {
            registry.debug("The recipe %s is not good.", ((Keyed) picked).getKey());
            lookup.hidden(ours, slots, recipe -> matches(recipe, slots))
                    .map(Recipe::getResult)
                    .ifPresentOrElse(accept, refuse);
        }
    }

    private static boolean matches(CustomRecipe recipe, List<ItemStack> slots) {
        if (recipe.type() == RecipeType.SHAPELESS) {
            return ShapelessMatch.matches(recipe.ingredients(), items(slots), Ingredient::matches);
        }
        return ShapedPattern.of(recipe.pattern(), recipe.symbols()::get).matches(slots, Ingredient::matches);
    }

    private static boolean matches(Recipe recipe, List<ItemStack> slots) {
        if (recipe instanceof ShapelessRecipe shapeless) {
            return ShapelessMatch.matches(shapeless.getChoiceList(), items(slots), RecipeChoice::test);
        }
        return recipe instanceof ShapedRecipe shaped
                && ShapedPattern.of(List.of(shaped.getShape()), shaped.getChoiceMap()::get)
                .matches(slots, RecipeChoice::test);
    }

    private static List<ItemStack> items(List<ItemStack> slots) {
        return slots.stream().filter(Objects::nonNull).toList();
    }
}
