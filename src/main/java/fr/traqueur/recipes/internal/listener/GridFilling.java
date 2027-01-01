package fr.traqueur.recipes.internal.listener;

import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.internal.match.ShapelessMatch;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Moves the items of a recipe from an inventory to a grid. Everything is prepared on copies, then written at once: an
 * item is never lost nor doubled.
 */
final class GridFilling {

    /** The ingredient of each slot of the grid, null when it stays empty. */
    private final List<Ingredient> slots;
    private final Inventory grid;
    private final int first;
    private final PlayerInventory inventory;
    /** The inventory once the grid is emptied in it. */
    private final ItemStack[] items;
    private final boolean possible;

    /**
     * @param first the index of the first slot of the grid in its inventory
     */
    GridFilling(List<Ingredient> slots, Inventory grid, int first, PlayerInventory inventory) {
        this.slots = slots;
        this.grid = grid;
        this.first = first;
        this.inventory = inventory;
        this.items = Stream.of(inventory.getStorageContents())
                .map(item -> RecipeLookup.isEmpty(item) ? null : item.clone())
                .toArray(ItemStack[]::new);
        this.possible = IntStream.range(0, slots.size()).mapToObj(this::inGrid)
                .filter(item -> !RecipeLookup.isEmpty(item))
                .allMatch(item -> giveBack(item.clone()));
    }

    /**
     * @return false when the inventory has no room for what is in the grid
     */
    boolean isPossible() {
        return possible;
    }

    /**
     * @return how many times the grid can already craft the recipe, 0 when something else is in it
     */
    int crafts() {
        int crafts = Integer.MAX_VALUE;
        for (int slot = 0; slot < slots.size(); slot++) {
            Ingredient ingredient = slots.get(slot);
            ItemStack item = inGrid(slot);
            if (ingredient == null ? !RecipeLookup.isEmpty(item) : RecipeLookup.isEmpty(item) || !ingredient.matches(item)) {
                return 0;
            }
            if (ingredient != null) {
                crafts = Math.min(crafts, item.getAmount());
            }
        }
        return crafts;
    }

    /**
     * @return how many times the recipe can be crafted at once with all the items
     */
    int most() {
        int most = 0, tooMany = 1 + Stream.of(items).filter(Objects::nonNull).mapToInt(ItemStack::getMaxStackSize).max().orElse(0);
        while (tooMany - most > 1) {
            int middle = (most + tooMany) / 2;
            if (pick(middle).isPresent()) {
                most = middle;
            } else {
                tooMany = middle;
            }
        }
        return most;
    }

    /**
     * Puts the items for this number of crafts in the grid, and what was there in the inventory.
     *
     * @return false when nothing was done, because an item is missing
     */
    boolean fill(int crafts) {
        Optional<List<ItemStack>> picked = crafts < 1 ? Optional.empty() : pick(crafts);
        if (picked.isEmpty()) {
            return false;
        }
        List<ItemStack> moved = picked.get().stream().map(item -> take(item, crafts)).toList();
        int next = 0;
        ItemStack[] filled = new ItemStack[slots.size()];
        for (int slot = 0; slot < filled.length; slot++) {
            filled[slot] = slots.get(slot) == null ? null : moved.get(next++);
        }
        write(filled);
        return true;
    }

    void empty() {
        write(new ItemStack[slots.size()]);
    }

    private void write(ItemStack[] filled) {
        inventory.setStorageContents(items);
        for (int slot = 0; slot < filled.length; slot++) {
            grid.setItem(first + slot, filled[slot]);
        }
    }

    private ItemStack inGrid(int slot) {
        return grid.getItem(first + slot);
    }

    /** One item for each ingredient, each of them being there often enough for the number of crafts. */
    private Optional<List<ItemStack>> pick(int crafts) {
        List<Ingredient> wanted = slots.stream().filter(Objects::nonNull).toList();
        List<ItemStack> offered = new ArrayList<>();
        for (ItemStack item : items) {
            if (item == null || item.getMaxStackSize() < crafts || offered.stream().anyMatch(item::isSimilar)) {
                continue;
            }
            int total = Stream.of(items).filter(item::isSimilar).mapToInt(ItemStack::getAmount).sum();
            for (int i = 0; i < Math.min(total / crafts, wanted.size()); i++) {
                offered.add(item);
            }
        }
        return ShapelessMatch.pick(wanted, offered, GridFilling::accepts);
    }

    /** As the game does, an ordinary item is not taken when the player has named, enchanted or damaged it. */
    private static boolean accepts(Ingredient ingredient, ItemStack item) {
        if (!ingredient.matches(item)) {
            return false;
        }
        if (ingredient.isCustom() || !item.hasItemMeta()) {
            return true;
        }
        ItemMeta meta = item.getItemMeta();
        return !meta.hasDisplayName() && !meta.hasEnchants() && !(meta instanceof Damageable tool && tool.hasDamage());
    }

    private ItemStack take(ItemStack wanted, int amount) {
        ItemStack taken = wanted.clone();
        taken.setAmount(amount);
        int left = amount;
        for (int i = 0; i < items.length && left > 0; i++) {
            if (items[i] != null && taken.isSimilar(items[i])) {
                int part = Math.min(left, items[i].getAmount());
                left -= part;
                if (part == items[i].getAmount()) {
                    items[i] = null;
                } else {
                    items[i].setAmount(items[i].getAmount() - part);
                }
            }
        }
        return taken;
    }

    private boolean giveBack(ItemStack item) {
        for (ItemStack other : items) {
            if (other != null && other.isSimilar(item)) {
                int part = Math.max(0, Math.min(item.getAmount(), other.getMaxStackSize() - other.getAmount()));
                other.setAmount(other.getAmount() + part);
                item.setAmount(item.getAmount() - part);
                if (item.getAmount() == 0) {
                    return true;
                }
            }
        }
        for (int i = 0; i < items.length; i++) {
            if (items[i] == null) {
                items[i] = item;
                return true;
            }
        }
        return false;
    }
}
