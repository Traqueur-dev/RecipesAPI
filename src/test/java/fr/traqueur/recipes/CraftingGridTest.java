package fr.traqueur.recipes;

import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.api.domains.Ingredient;
import fr.traqueur.recipes.impl.PrepareCraftListener;
import fr.traqueur.recipes.impl.domains.ItemRecipe;
import fr.traqueur.recipes.impl.domains.recipes.RecipeConfiguration;
import fr.traqueur.recipes.support.FakeServer;
import fr.traqueur.recipes.support.Fakes;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * What the crafting table and the inventory grid give, once the server has picked one of our recipes.
 * A grid is written as its rows: D is dirt, F is flint, and a space is an empty slot.
 */
class CraftingGridTest {

    private RecipesAPI api;
    private PrepareCraftListener listener;

    @BeforeEach
    void setUp() {
        api = new RecipesAPI(FakeServer.plugin("Test"), false);
        listener = new PrepareCraftListener(api);
    }

    @ParameterizedTest
    @ValueSource(strings = {"DD /DD /   ", " DD/ DD/   ", "   /DD /DD ", "   / DD/ DD", "DD/DD"})
    void aTwoByTwoRecipeWorksAnywhere(String grid) {
        for (String pattern : List.of("['DD', 'DD']", "['DD ', 'DD ', '   ']", "['   ', ' DD', ' DD']")) {
            assertEquals(Material.DIAMOND, craft(shaped(pattern), grid), pattern);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"DD/DF", "DD/FD", "DD /DF /   ", "   / DD/ FD"})
    void theMirroredShapeIsAccepted(String grid) {
        assertEquals(Material.DIAMOND, craft(shaped("['DD', 'DF']"), grid));
    }

    @ParameterizedTest
    @ValueSource(strings = {"DF/DD", "DD/D ", "DD /DF /  D", "FF/FF"})
    void anotherShapeIsRefused(String grid) {
        assertEquals(Material.AIR, craft(shaped("['DD', 'DF']"), grid));
    }

    @Test
    void emptySlotsInsideThePatternStayEmpty() {
        assertEquals(Material.DIAMOND, craft(shaped("['DDD', 'D D', 'DDF']"), "DDD/D D/DDF"));
        assertEquals(Material.AIR, craft(shaped("['DDD', 'D D', 'DDF']"), "DDD/DDD/DDF"));
    }

    @Test
    void aShapelessRecipeDoesNotDependOnTheOrder() {
        // The tag-like ingredient accepts both items: it must leave the dirt to the ingredient that needs it
        ItemRecipe recipe = new ItemRecipe("test", "", "", RecipeType.CRAFTING_SHAPELESS,
                "DIAMOND", 1, new Ingredient[]{anyOf(Material.DIRT, Material.FLINT),
                anyOf(Material.DIRT)}, null, 0, 0, 0);
        assertEquals(Material.DIAMOND, craft(recipe, "DF/  "));
        assertEquals(Material.DIAMOND, craft(recipe, "FD/  "));
        assertEquals(Material.AIR, craft(recipe, "FF/  "));
        assertEquals(Material.AIR, craft(recipe, "DD/D "));
    }

    private static Ingredient anyOf(Material... materials) {
        return new Ingredient(null) {
            @Override
            public boolean isSimilar(ItemStack item) {
                return List.of(materials).contains(item.getType());
            }

            @Override
            public RecipeChoice choice() {
                throw new UnsupportedOperationException();
            }
        };
    }

    private ItemRecipe shaped(String pattern) {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString("""
                    type: CRAFTING_SHAPED
                    pattern: %s
                    ingredients:
                      - {item: DIRT, sign: D}
                      - {item: FLINT, sign: F}
                    result: {item: DIAMOND}
                    """.formatted(pattern));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        return new RecipeConfiguration("test", yaml).build();
    }

    private Material craft(ItemRecipe recipe, String rows) {
        ItemStack[] matrix = rows.replace("/", "").chars().mapToObj(c -> switch (c) {
            case 'D' -> new ItemStack(Material.DIRT);
            case 'F' -> new ItemStack(Material.FLINT);
            default -> null;
        }).toArray(ItemStack[]::new);
        api.getRecipes().clear();
        api.getRecipes().add(recipe);
        Recipe picked = recipe.pattern() == null
                ? new ShapelessRecipe(recipe.getKey(), new ItemStack(Material.DIAMOND))
                : new ShapedRecipe(recipe.getKey(), new ItemStack(Material.DIAMOND));
        ItemStack[] result = {picked.getResult()};
        Map<String, Function<Object[], Object>> methods = new HashMap<>();
        methods.put("getMatrix", args -> matrix);
        methods.put("getRecipe", args -> picked);
        methods.put("getResult", args -> result[0]);
        methods.put("setResult", args -> {
            result[0] = (ItemStack) args[0];
            return null;
        });
        methods.put("getViewers", args -> List.of(Fakes.of(Player.class, Map.of())));
        CraftingInventory inventory = Fakes.of(CraftingInventory.class, methods);
        InventoryView view = Fakes.of(InventoryView.class, Map.of("getTopInventory", args -> inventory));
        listener.onPrepareCraft(new PrepareItemCraftEvent(inventory, view, false));
        return result[0] == null ? Material.AIR : result[0].getType();
    }
}
