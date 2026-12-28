package fr.traqueur.recipes;

import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.support.FakeServer;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The text of an item in a recipe.
 */
class ItemTextTest {

    private RecipesAPI api;

    @BeforeEach
    void setUp() {
        FakeServer.reset();
        api = new RecipesAPI(FakeServer.plugin("Test"), false);
    }

    @ParameterizedTest
    @ValueSource(strings = {"stone", "STONE", "minecraft:stone"})
    void aMaterial(String text) {
        assertTrue(api.ingredient(text).matches(new ItemStack(Material.STONE)));
        assertFalse(api.ingredient(text).matches(new ItemStack(Material.DIRT)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"#planks", "#minecraft:planks"})
    void aTag(String text) {
        assertTrue(api.ingredient(text).matches(new ItemStack(Material.OAK_PLANKS)));
        assertFalse(api.ingredient(text).matches(new ItemStack(Material.STONE)));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "nothing | no item is named \"nothing\"",
            "air | no item is named \"air\"",
            "`` | no item is named \"\"",
            "#nothing | no item tag is named \"nothing\"",
            "nexo:sword | no plugin gives \"nexo\" items",
            "material:stone | \"material:\" was removed in version 4, write the item alone, such as \"stone\"",
            "tag:planks | \"tag:\" was removed in version 4, write \"#\" before the tag, such as \"#planks\"",
            "base64:H4sI | \"base64:\" was removed in version 4, write the item as the /give command does"})
    void aWrongTextIsExplained(String text, String message) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, () -> api.ingredient(text)).getMessage());
    }

    @Test
    void anOrdinaryItemIsWrittenAsItsName() {
        assertEquals("iron_sword", api.itemText(new ItemStack(Material.IRON_SWORD, 3)));
    }
}
