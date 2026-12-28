package fr.traqueur.recipes;

import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.internal.listener.CookingListener;
import fr.traqueur.recipes.api.CookingBuilder;
import fr.traqueur.recipes.support.Choices;
import fr.traqueur.recipes.support.FakeServer;
import fr.traqueur.recipes.support.Fakes;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockCookEvent;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Map;

import static fr.traqueur.recipes.support.Ingredients.custom;
import static fr.traqueur.recipes.support.Ingredients.plain;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * What comes out of a furnace, a blast furnace, a smoker and a campfire.
 */
class CookingTest {

    private static final int MAGIC = 5, CURSED = 6;

    private RecipesAPI api;
    private CookingListener listener;

    @BeforeEach
    void setUp() {
        FakeServer.RECIPES.clear();
        api = new RecipesAPI(FakeServer.plugin("Test"), false);
        listener = FakeServer.listener(CookingListener.class);
    }

    @ParameterizedTest
    @CsvSource({"SMELTING, FURNACE", "BLASTING, BLAST_FURNACE", "SMOKING, SMOKER"})
    void anOrdinaryItemIsRefusedByEveryFurnace(RecipeType type, Material block) {
        recipe(type, "magic", Material.DIAMOND, custom(Material.PAPER, MAGIC));
        assertEquals("cancelled", cook(block, new ItemStack(Material.PAPER), Material.DIAMOND));
        assertEquals("DIAMOND", cook(block, new ItemStack(Material.PAPER, MAGIC), Material.DIAMOND));
    }

    @ParameterizedTest
    @CsvSource({"CAMPFIRE", "SOUL_CAMPFIRE"})
    void aCampfireGivesAnOrdinaryItemBack(Material block) {
        recipe(RecipeType.CAMPFIRE, "magic", Material.DIAMOND, custom(Material.PAPER, MAGIC));
        assertEquals("PAPER", cook(block, new ItemStack(Material.PAPER), Material.DIAMOND));
        assertEquals("DIAMOND", cook(block, new ItemStack(Material.PAPER, MAGIC), Material.DIAMOND));
    }

    @Test
    void aVanillaRecipeWithTheSameResultStillCooks() {
        recipe(RecipeType.SMELTING, "iron", Material.IRON_INGOT, custom(Material.PAPER, MAGIC));
        assertEquals("IRON_INGOT", cook(Material.FURNACE, new ItemStack(Material.RAW_IRON), Material.IRON_INGOT));
    }

    @Test
    void twoRecipesWithTheSameResultBothCook() {
        recipe(RecipeType.SMELTING, "dirt", Material.EMERALD, plain(Material.DIRT));
        recipe(RecipeType.SMELTING, "feather", Material.EMERALD, custom(Material.FEATHER, MAGIC));
        assertEquals("EMERALD", cook(Material.FURNACE, new ItemStack(Material.DIRT), Material.EMERALD));
    }

    @Test
    void twoRecipesOnTheSameMaterialBothCook() {
        recipe(RecipeType.SMELTING, "magic", Material.DIAMOND, custom(Material.PAPER, MAGIC));
        recipe(RecipeType.SMELTING, "cursed", Material.COAL, custom(Material.PAPER, CURSED));
        assertEquals("DIAMOND", cook(Material.FURNACE, new ItemStack(Material.PAPER, MAGIC), Material.COAL));
        assertEquals("COAL", cook(Material.FURNACE, new ItemStack(Material.PAPER, CURSED), Material.COAL));
    }

    @Test
    void aVanillaRecipeHiddenByOursStillCooks() {
        FakeServer.RECIPES.add(new FurnaceRecipe(NamespacedKey.minecraft("iron"), new ItemStack(Material.IRON_INGOT),
                Choices.material(Material.RAW_IRON), 0, 200));
        recipe(RecipeType.SMELTING, "magic", Material.DIAMOND, custom(Material.RAW_IRON, MAGIC));
        assertEquals("IRON_INGOT", cook(Material.FURNACE, new ItemStack(Material.RAW_IRON), Material.DIAMOND));
    }

    @Test
    void theRecipesOfAnotherBlockAreIgnored() {
        recipe(RecipeType.BLASTING, "magic", Material.DIAMOND, custom(Material.PAPER, MAGIC));
        assertEquals("COAL", cook(Material.FURNACE, new ItemStack(Material.PAPER), Material.COAL));
    }

    private void recipe(RecipeType type, String name, Material result, Ingredient ingredient) {
        CookingBuilder builder = switch (type) {
            case SMELTING -> api.smelting(name);
            case BLASTING -> api.blasting(name);
            case SMOKING -> api.smoking(name);
            default -> api.campfire(name);
        };
        builder.ingredient(ingredient).result(result).register();
    }

    /** @param picked the result of the recipe the server picked */
    private String cook(Material type, ItemStack source, Material picked) {
        Block block = Fakes.of(Block.class, Map.of("getType", args -> type));
        BlockCookEvent event = new BlockCookEvent(block, source, new ItemStack(picked));
        listener.onCook(event);
        return event.isCancelled() ? "cancelled" : event.getResult().getType().name();
    }
}
