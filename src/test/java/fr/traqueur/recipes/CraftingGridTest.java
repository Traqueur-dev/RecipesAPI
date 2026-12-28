package fr.traqueur.recipes;

import fr.traqueur.recipes.api.RecipeBuilder;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.api.ShapedBuilder;
import fr.traqueur.recipes.api.ShapelessBuilder;
import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.internal.listener.CraftingListener;
import fr.traqueur.recipes.support.Choices;
import fr.traqueur.recipes.support.CraftingTable;
import fr.traqueur.recipes.support.FakeServer;
import fr.traqueur.recipes.support.Ingredients;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * What the crafting table and the inventory grid give, once the server has picked one of our recipes.
 * A grid is written as its rows: D is dirt, F is flint, and a space is an empty slot.
 */
class CraftingGridTest {

    private RecipesAPI api;
    private CraftingListener listener;

    @BeforeEach
    void setUp() {
        api = new RecipesAPI(FakeServer.plugin("Test"), false);
        listener = FakeServer.listener(CraftingListener.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"DD /DD /   ", " DD/ DD/   ", "   /DD /DD ", "   / DD/ DD", "DD/DD"})
    void aTwoByTwoRecipeWorksAnywhere(String grid) {
        for (String pattern : List.of("DD/DD", "DD /DD /   ", "   / DD/ DD")) {
            assertEquals(Material.DIAMOND, craft(shaped(pattern.split("/")), grid), pattern);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"DD/DF", "DD/FD", "DD /DF /   ", "   / DD/ FD"})
    void theMirroredShapeIsAccepted(String grid) {
        assertEquals(Material.DIAMOND, craft(shaped("DD", "DF"), grid));
    }

    @ParameterizedTest
    @ValueSource(strings = {"DF/DD", "DD/D ", "DD /DF /  D", "FF/FF"})
    void anotherShapeIsRefused(String grid) {
        assertEquals(Material.AIR, craft(shaped("DD", "DF"), grid));
    }

    @Test
    void emptySlotsInsideThePatternStayEmpty() {
        assertEquals(Material.DIAMOND, craft(shaped("DDD", "D D", "DDF"), "DDD/D D/DDF"));
        assertEquals(Material.AIR, craft(shaped("DDD", "D D", "DDF"), "DDD/DDD/DDF"));
    }

    @Test
    void aShapelessRecipeDoesNotDependOnTheOrder() {
        // The tag-like ingredient accepts both items: it must leave the dirt to the ingredient that needs it
        ShapelessBuilder recipe = api.shapeless("test").ingredient(anyOf(Material.DIRT, Material.FLINT))
                .ingredient(anyOf(Material.DIRT));
        assertEquals(Material.DIAMOND, craft(recipe, "DF/  "));
        assertEquals(Material.DIAMOND, craft(recipe, "FD/  "));
        assertEquals(Material.AIR, craft(recipe, "FF/  "));
        assertEquals(Material.AIR, craft(recipe, "DD/D "));
    }

    private static Ingredient anyOf(Material... materials) {
        return new Ingredient() {
            @Override
            public boolean matches(ItemStack item) {
                return List.of(materials).contains(item.getType());
            }

            @Override
            public RecipeChoice choice() {
                return Choices.material(materials[0]);
            }
        };
    }

    private ShapedBuilder shaped(String... pattern) {
        ShapedBuilder builder = api.shaped("test").pattern(pattern);
        if (String.join("", pattern).contains("F")) {
            builder.ingredient('F', Ingredients.plain(Material.FLINT));
        }
        return builder.ingredient('D', Ingredients.plain(Material.DIRT));
    }

    private Material craft(RecipeBuilder<?> builder, String rows) {
        ItemStack[] matrix = rows.replace("/", "").chars().mapToObj(c -> switch (c) {
            case 'D' -> new ItemStack(Material.DIRT);
            case 'F' -> new ItemStack(Material.FLINT);
            default -> null;
        }).toArray(ItemStack[]::new);
        api.unregisterAll();
        Recipe picked = builder.result(Material.DIAMOND).register().bukkit();
        return CraftingTable.craft(listener::onPrepare, picked, true, matrix);
    }
}
