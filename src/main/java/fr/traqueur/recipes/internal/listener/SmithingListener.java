package fr.traqueur.recipes.internal.listener;

import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.api.domains.Ingredient;
import fr.traqueur.recipes.impl.domains.ItemRecipe;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.SmithingTransformRecipe;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

/**
 * Checks the custom ingredients of the smithing table. As in the game, the result keeps the data of the base item: its
 * enchantments, name, damage...
 */
public final class SmithingListener implements Listener {

    private final RecipesAPI api;
    private final RecipeLookup lookup;

    public SmithingListener(RecipesAPI api) {
        this.api = api;
        this.lookup = new RecipeLookup(api);
    }

    /**
     * @param event the event of the smithing table
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepare(PrepareSmithingEvent event) {
        if (!(event.getInventory().getRecipe() instanceof SmithingTransformRecipe picked)) {
            return;
        }
        ItemStack template = event.getInventory().getItem(0);
        ItemStack base = event.getInventory().getItem(1);
        ItemStack addition = event.getInventory().getItem(2);
        if (RecipeLookup.isEmpty(template) || RecipeLookup.isEmpty(base) || RecipeLookup.isEmpty(addition)) {
            return;
        }
        List<ItemRecipe> ours = lookup.ours(RecipeType.SMITHING_TRANSFORM);
        for (ItemRecipe recipe : ours) {
            Ingredient[] ingredients = recipe.ingredients();
            if (ingredients[0].isSimilar(template) && ingredients[1].isSimilar(base) && ingredients[2].isSimilar(addition)) {
                api.debug("The smithing recipe %s is good.", recipe.getKey());
                ItemStack result = recipe.toBukkitItemStack(viewer(event));
                // The server has already built this one, with everything the base item carries
                if (!recipe.getKey().equals(picked.getKey()) || !result.isSimilar(picked.getResult())) {
                    event.setResult(withDataOf(base, result));
                }
                return;
            }
        }
        if (ours.stream().anyMatch(recipe -> recipe.getKey().equals(picked.getKey()))) {
            api.debug("The smithing recipe %s is not good.", picked.getKey());
            event.setResult(lookup.hidden(ours, List.of(template, base, addition),
                            recipe -> matches(recipe, template, base, addition))
                    .map(recipe -> withDataOf(base, recipe.getResult()))
                    .orElseGet(() -> new ItemStack(Material.AIR)));
        }
    }

    private static boolean matches(Recipe recipe, ItemStack template, ItemStack base, ItemStack addition) {
        return recipe instanceof SmithingTransformRecipe smithing && smithing.getTemplate().test(template)
                && smithing.getBase().test(base) && smithing.getAddition().test(addition);
    }

    private static Player viewer(PrepareSmithingEvent event) {
        return event.getViewers().stream()
                .filter(Player.class::isInstance)
                .map(Player.class::cast)
                .findFirst()
                .orElse(null);
    }

    /**
     * @return the result with the data of the base item that it does not define itself
     */
    static ItemStack withDataOf(ItemStack base, ItemStack result) {
        if (!base.hasItemMeta()) {
            return result;
        }
        ItemStack merged = result.clone();
        ItemMeta from = base.getItemMeta(), to = merged.getItemMeta();
        if (to == null) {
            return merged;
        }
        from.getEnchants().forEach((enchantment, level) -> {
            if (!to.hasEnchant(enchantment)) {
                to.addEnchant(enchantment, level, true);
            }
        });
        from.getPersistentDataContainer().copyTo(to.getPersistentDataContainer(), false);
        if (from.hasDisplayName() && !to.hasDisplayName()) {
            to.setDisplayName(from.getDisplayName());
        }
        if (from.hasLore() && !to.hasLore()) {
            to.setLore(from.getLore());
        }
        if (from instanceof Damageable old && to instanceof Damageable now && old.hasDamage() && !now.hasDamage()) {
            now.setDamage(old.getDamage());
        }
        merged.setItemMeta(to);
        return merged;
    }
}
