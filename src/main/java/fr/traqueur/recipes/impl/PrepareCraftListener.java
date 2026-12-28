package fr.traqueur.recipes.impl;

import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.api.domains.Ingredient;
import fr.traqueur.recipes.impl.domains.ItemRecipe;
import fr.traqueur.recipes.internal.listener.RecipeLookup;
import fr.traqueur.recipes.internal.match.ShapedPattern;
import fr.traqueur.recipes.internal.match.ShapelessMatch;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.inventory.*;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * This class is used to listen to events that are related to the api.
 */
public class PrepareCraftListener implements Listener {

    /**
     * The API instance.
     */
    private final RecipesAPI api;

    private final RecipeLookup lookup;

    /**
     * Creates a new PrepareCraftListener instance.
     * @param api the API instance
     */
    public PrepareCraftListener(RecipesAPI api) {
        this.api = api;
        this.lookup = new RecipeLookup(api);
    }

    /**
     * This method is called when a smithing transformation is prepared.
     * @param event the event
     */
    @EventHandler
    public void onSmithingTransform(PrepareSmithingEvent event) {
        if(event.getInventory().getRecipe() == null) {
            return;
        }
        SmithingRecipe recipe =  (SmithingRecipe) event.getInventory().getRecipe();

        ItemStack item = event.getResult();
        if (item == null || item.getType() == Material.AIR) return;

        ItemStack template = event.getInventory().getItem(0);
        ItemStack base = event.getInventory().getItem(1);
        ItemStack addition = event.getInventory().getItem(2);

        if(recipe instanceof SmithingTrimRecipe) {
            return;
        }


        List<ItemRecipe> itemRecipes = api.getRecipes().stream()
                .filter(itemRecipe -> itemRecipe.recipeType() == RecipeType.SMITHING_TRANSFORM)
                .toList();
        for (ItemRecipe itemRecipe : itemRecipes) {
            if (!itemRecipe.getKey()
                    .equals(recipe.getKey()))
                continue;
            this.api.debug("The recipe %s is a smithing recipe.", itemRecipe.getKey());
            Ingredient templateIngredient = itemRecipe.ingredients()[0];
            Ingredient baseIngredient = itemRecipe.ingredients()[1];
            Ingredient additionIngredient = itemRecipe.ingredients()[2];

            boolean isSimilar = isSimilar(template, templateIngredient)
                    && isSimilar(base, baseIngredient)
                    && isSimilar(addition, additionIngredient);

            if(!isSimilar) {
                this.api.debug("The smithing recipe %s is not good.", itemRecipe.getKey());
                event.setResult(new ItemStack(Material.AIR));
                return;
            }
            this.api.debug("The smithing recipe %s is good.", itemRecipe.getKey());
            event.setResult(itemRecipe.toBukkitItemStack((Player) event.getViewers().getFirst()));
        }
    }

    /**
     * Check if an item is similar to an ingredient.
     * @param item the item
     * @param itemIngredient the ingredient
     * @return true if the item is similar to the ingredient, false otherwise
     */
    private boolean isSimilar(ItemStack item, Ingredient itemIngredient) {
        return itemIngredient.isSimilar(item);
    }

    /**
     * The server picks a recipe from the materials only: among recipes that share them, it may pick the wrong one.
     * The result is the one of our first recipe, by priority, whose ingredients really match.
     * @param event the event
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        Recipe picked = event.getRecipe();
        if (!(picked instanceof ShapedRecipe) && !(picked instanceof ShapelessRecipe)) return;

        List<ItemStack> slots = Arrays.stream(event.getInventory().getMatrix())
                .map(item -> item == null || item.getType() == Material.AIR ? null : item)
                .toList();
        List<ItemRecipe> recipes = lookup.ours(RecipeType.CRAFTING_SHAPED, RecipeType.CRAFTING_SHAPELESS);

        for (ItemRecipe recipe : recipes) {
            if (matches(recipe, slots)) {
                this.api.debug("The recipe %s is good.", recipe.getKey());
                event.getInventory().setResult(recipe.toBukkitItemStack(viewer(event)));
                return;
            }
        }

        NamespacedKey key = ((Keyed) picked).getKey();
        if (recipes.stream().anyMatch(recipe -> recipe.getKey().equals(key))) {
            this.api.debug("The recipe %s is not good.", key);
            event.getInventory().setResult(lookup.hidden(recipes, slots, recipe -> matches(recipe, slots))
                    .map(Recipe::getResult)
                    .orElseGet(() -> new ItemStack(Material.AIR)));
        }
    }

    private static boolean matches(ItemRecipe recipe, List<ItemStack> slots) {
        if (recipe.recipeType() == RecipeType.CRAFTING_SHAPELESS) {
            return ShapelessMatch.matches(List.of(recipe.ingredients()), items(slots), Ingredient::isSimilar);
        }
        return ShapedPattern.of(List.of(recipe.pattern()), symbol -> Arrays.stream(recipe.ingredients())
                        .filter(ingredient -> symbol.equals(ingredient.sign()))
                        .findFirst()
                        .orElseThrow())
                .matches(slots, Ingredient::isSimilar);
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

    private static Player viewer(PrepareItemCraftEvent event) {
        return event.getViewers().stream()
                .filter(Player.class::isInstance)
                .map(Player.class::cast)
                .findFirst()
                .orElse(null);
    }
}
