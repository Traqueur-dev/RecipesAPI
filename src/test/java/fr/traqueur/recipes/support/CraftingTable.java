package fr.traqueur.recipes.support;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Sends the event of a crafting grid to a listener, as the server does once it has picked a recipe.
 */
public final class CraftingTable {

    private CraftingTable() {
    }

    /**
     * @param picked  the recipe the server picked
     * @param viewers whether a player looks at the grid
     * @return the type of the result, air when there is none
     */
    public static Material craft(Consumer<PrepareItemCraftEvent> listener, Recipe picked, boolean viewers, ItemStack... grid) {
        ItemStack[] result = {picked.getResult()};
        List<Player> players = viewers ? List.of(Fakes.of(Player.class, Map.of())) : List.of();
        CraftingInventory inventory = Fakes.of(CraftingInventory.class, Map.of(
                "getMatrix", args -> grid,
                "getRecipe", args -> picked,
                "getResult", args -> result[0],
                "getViewers", args -> players,
                "setResult", args -> {
                    result[0] = (ItemStack) args[0];
                    return null;
                }));
        InventoryView view = Fakes.of(InventoryView.class, Map.of("getTopInventory", args -> inventory));
        listener.accept(new PrepareItemCraftEvent(inventory, view, false));
        return result[0] == null ? Material.AIR : result[0].getType();
    }
}
