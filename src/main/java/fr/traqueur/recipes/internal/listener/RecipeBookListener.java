package fr.traqueur.recipes.internal.listener;

import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.internal.match.ShapedPattern;
import fr.traqueur.recipes.internal.server.OptionalEvent;
import fr.traqueur.recipes.internal.server.RecipeRegistry;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.FurnaceInventory;
import org.bukkit.inventory.Inventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Fills the grid after a click in the recipe book. The server looks for the materials: it would move an ordinary item
 * in place of a custom one, and never a custom item that has a name.
 * <p>
 * Only Paper has an event that can be cancelled for it.
 */
public final class RecipeBookListener {

    private final RecipeRegistry registry;

    public RecipeBookListener(RecipeRegistry registry) {
        this.registry = registry;
    }

    public void listen() {
        OptionalEvent.listen(registry.plugin(), registry.plugin().getServer().getClass().getClassLoader(),
                "com.destroystokyo.paper.event.player.PlayerRecipeBookClickEvent", EventPriority.HIGHEST, this::onClick);
    }

    private void onClick(Event event) {
        Object key, all;
        try {
            key = event.getClass().getMethod("getRecipe").invoke(event);
            all = event.getClass().getMethod("isMakeAll").invoke(event);
        } catch (ReflectiveOperationException e) {
            return;
        }
        Player player = ((PlayerEvent) event).getPlayer();
        registry.all().stream().filter(recipe -> recipe.key().equals(key)).findFirst()
                .filter(recipe -> fill(player, recipe, Boolean.TRUE.equals(all)))
                .ifPresent(recipe -> ((Cancellable) event).setCancelled(true));
    }

    /**
     * @return false to let the server do it
     */
    private boolean fill(Player player, CustomRecipe recipe, boolean all) {
        Inventory top = player.getOpenInventory().getTopInventory();
        int first = top instanceof CraftingInventory ? 1 : 0;
        int size = top instanceof CraftingInventory ? top.getSize() - 1 : 1;
        if (!(top instanceof CraftingInventory) && !(top instanceof FurnaceInventory)) {
            return false;
        }
        Optional<List<Ingredient>> slots = slots(recipe, size);
        if (slots.isEmpty()) {
            return false;
        }
        GridFilling filling = new GridFilling(slots.get(), top, first, player.getInventory());
        if (!filling.isPossible()) {
            return true;
        }
        int already = filling.crafts();
        if (filling.fill(all ? filling.most() : already + 1)) {
            registry.debug("The recipe book fills the grid for %s.", recipe.key());
            return true;
        }
        if (already > 0) {
            return true;
        }
        if (!registry.book().showGhost(player, recipe)) {
            return false;
        }
        filling.empty();
        registry.debug("The items of %s are not there, they are only shown.", recipe.key());
        return true;
    }

    private static Optional<List<Ingredient>> slots(CustomRecipe recipe, int size) {
        if (recipe.type() == RecipeType.SHAPED) {
            return ShapedPattern.of(recipe.pattern(), recipe.symbols()::get).in((int) Math.sqrt(size));
        }
        if (recipe.ingredients().size() > size) {
            return Optional.empty();
        }
        List<Ingredient> slots = new ArrayList<>(recipe.ingredients());
        slots.addAll(Collections.nCopies(size - slots.size(), null));
        return Optional.of(slots);
    }
}
