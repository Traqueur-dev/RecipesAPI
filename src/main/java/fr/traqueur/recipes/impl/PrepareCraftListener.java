package fr.traqueur.recipes.impl;

import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.api.domains.Ingredient;
import fr.traqueur.recipes.impl.domains.ItemRecipe;
import fr.traqueur.recipes.impl.domains.ingredients.MaterialIngredient;
import fr.traqueur.recipes.impl.domains.ingredients.TagIngredient;
import fr.traqueur.recipes.internal.match.ShapedPattern;
import fr.traqueur.recipes.internal.match.ShapelessMatch;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockCookEvent;
import org.bukkit.event.inventory.FurnaceSmeltEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.inventory.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * This class is used to listen to events that are related to the api.
 */
public class PrepareCraftListener implements Listener {

    /**
     * The API instance.
     */
    private final RecipesAPI api;

    /**
     * Creates a new PrepareCraftListener instance.
     * @param api the API instance
     */
    public PrepareCraftListener(RecipesAPI api) {
        this.api = api;
    }

    /**
     * Get the recipes for an item.
     * @param item the item
     * @param recipeType the recipe type
     */
    private <T extends Recipe> List<T> getRecipeFor(ItemStack item, Class<T> recipeType) {
        List<T> recipes = new ArrayList<>();
        for (Recipe recipe : api.getPlugin().getServer().getRecipesFor(item)) {
            if (recipeType.isInstance(recipe)) {
                recipes.add(recipeType.cast(recipe));
            }
        }
        return recipes;
    }


    /**
     * This method is called when a block is smelted.
     * @param event the event
     */
    @EventHandler
    public void onSmelt(BlockCookEvent event) {
        if(event.isCancelled()) {
            return;
        }

        ItemStack item = event.getSource();
        if (item == null || item.getType() == Material.AIR) return;
        ItemStack result = event.getResult();
        var recipes = getRecipeFor(result, FurnaceRecipe.class);

        List<ItemRecipe> itemRecipes = api.getRecipes().stream()
                .filter(itemRecipe ->  RecipeType.smeltingRecipes().contains(itemRecipe.recipeType()))
                .toList();

        for (ItemRecipe itemRecipe : itemRecipes) {
            recipes.stream()
                    .filter(recipe -> recipe.getKey().equals(itemRecipe.getKey()))
                    .findFirst()
                    .ifPresent(recipe -> {
                if(!isSimilar(item, itemRecipe.ingredients()[0])) {
                    this.api.debug("The smelting recipe %s is not good.", itemRecipe.getKey());
                    event.setCancelled(true);
                } else {
                    this.api.debug("The smelting recipe %s is good.", itemRecipe.getKey());
                    event.setResult(itemRecipe.toBukkitItemStack(null));
                }
            });
        }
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
        List<ItemRecipe> recipes = api.getRecipes().stream()
                .filter(recipe -> recipe.recipeType() == RecipeType.CRAFTING_SHAPED
                        || recipe.recipeType() == RecipeType.CRAFTING_SHAPELESS)
                .sorted(Comparator.comparingInt(ItemRecipe::priority).reversed())
                .toList();

        for (ItemRecipe recipe : recipes) {
            if (matches(recipe, slots)) {
                this.api.debug("The recipe %s is good.", recipe.getKey());
                event.getInventory().setResult(recipe.toBukkitItemStack(viewer(event)));
                return;
            }
        }

        Set<NamespacedKey> ours = recipes.stream().map(ItemRecipe::getKey).collect(Collectors.toSet());
        if (ours.contains(((Keyed) picked).getKey())) {
            this.api.debug("The recipe %s is not good.", ((Keyed) picked).getKey());
            event.getInventory().setResult(hiddenResult(recipes, ours, slots));
        }
    }

    /**
     * Our recipe took the place of another one made of the same materials: give the result of that one. An item that is
     * a custom ingredient of ours is never used up this way.
     */
    private ItemStack hiddenResult(List<ItemRecipe> recipes, Set<NamespacedKey> ours, List<ItemStack> slots) {
        ItemStack result = new ItemStack(Material.AIR);
        boolean custom = recipes.stream()
                .flatMap(recipe -> Arrays.stream(recipe.ingredients()))
                .filter(ingredient -> !(ingredient instanceof MaterialIngredient) && !(ingredient instanceof TagIngredient))
                .anyMatch(ingredient -> slots.stream().anyMatch(item -> item != null && ingredient.isSimilar(item)));
        if (custom) {
            return result;
        }
        Iterator<Recipe> all = api.getPlugin().getServer().recipeIterator();
        while (all.hasNext()) {
            Recipe recipe = all.next();
            // The last recipe wins, as on the server
            if (recipe instanceof Keyed keyed && !ours.contains(keyed.getKey()) && matches(recipe, slots)) {
                result = recipe.getResult();
            }
        }
        return result;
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
