package fr.traqueur.recipes.internal.listener;

import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.internal.server.RecipeRegistry;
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

    private final RecipeRegistry registry;
    private final RecipeLookup lookup;

    public SmithingListener(RecipeRegistry registry) {
        this.registry = registry;
        this.lookup = new RecipeLookup(registry);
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
        List<CustomRecipe> ours = lookup.ours(RecipeType.SMITHING);
        for (CustomRecipe recipe : ours) {
            List<Ingredient> ingredients = recipe.ingredients();
            if (ingredients.get(0).matches(template) && ingredients.get(1).matches(base) && ingredients.get(2).matches(addition)) {
                registry.debug("The smithing recipe %s is good.", recipe.key());
                ItemStack result = recipe.result(viewer(event));
                event.setResult(recipe.isKeepingBaseData() ? withDataOf(base, result) : result);
                return;
            }
        }
        if (ours.stream().anyMatch(recipe -> recipe.key().equals(picked.getKey()))) {
            registry.debug("The smithing recipe %s is not good.", picked.getKey());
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
