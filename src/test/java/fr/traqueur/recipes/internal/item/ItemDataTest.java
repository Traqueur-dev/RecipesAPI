package fr.traqueur.recipes.internal.item;

import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The texts are written as a server writes them.
 */
class ItemDataTest {

    private static final String NAME = "minecraft:custom_name='{\"text\":\"It\\'s, a [test]=1\"}'";

    @Test
    void aTextIsSplitWithoutLookingInsideTheValues() {
        assertEquals(Map.of("minecraft:custom_name", "'{\"text\":\"It\\'s, a [test]=1\"}'", "minecraft:damage", "3",
                "!minecraft:food", ""), ItemData.entries("[" + NAME + ",minecraft:damage=3,!minecraft:food]", '='));
        assertEquals(Map.of("a:b", "[B;1b,2b]", "c", "{d:1,e:2}"), ItemData.entries("{\"a:b\":[B;1b,2b],c:{d:1,e:2}}", ':'));
        assertEquals(Map.of(), ItemData.entries("[]", '='));
    }

    @Test
    void anOrdinaryIngredientAcceptsAnItemThatWasRenamedDamagedOrEnchanted() {
        assertTrue(accepts("[]", "[" + NAME + ",minecraft:damage=3,minecraft:enchantments={levels:{\"minecraft:unbreaking\":3}}]"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"minecraft:custom_data={PublicBukkitValues:{\"a:b\":1}}", "minecraft:custom_data={x:1}",
            "minecraft:custom_model_data={floats:[1.0f]}", "minecraft:item_model=\"a:b\""})
    void anOrdinaryIngredientRefusesACustomItem(String component) {
        assertFalse(accepts("[]", "[" + component + "]"));
        assertFalse(accepts("[" + NAME + "]", "[" + NAME + "," + component + "]"));
        assertTrue(accepts("[" + component + "]", "[" + NAME + "," + component + "]"));
        assertFalse(accepts("[" + component + "]", "[]"));
    }

    @Test
    void damageIsIgnored() {
        assertTrue(accepts("[minecraft:damage=3]", "[]"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1b", "1s", "1", "1L", "1.0f", "1.0d", "\"text\"", "[B;1b]", "[I;1]", "[L;1L]", "{\"a:c\":1}",
            "[{\"a:c\":1}]", "[\"x\",\"y\"]"})
    void everyTypeOfPersistentDataIsCompared(String value) {
        String other = value.replace('1', '2').replace("x", "z").replace("text", "txt");
        assertTrue(accepts(data("\"a:b\":" + value), data("\"a:b\":" + value + ",\"other:key\":2")));
        assertFalse(accepts(data("\"a:b\":" + value), data("\"a:b\":" + other)));
        assertFalse(accepts(data("\"a:b\":" + value), data("\"other:key\":2")));
    }

    @Test
    void aKeyIsFoundInThePersistentData() {
        NamespacedKey key = NamespacedKey.fromString("a:b");
        assertEquals("[B;1b,2b]", new ItemData(data("\"a:b\":[B;1b,2b],\"a:c\":1")).persistent(key));
        assertNull(new ItemData(data("\"a:c\":1")).persistent(key));
        assertNull(new ItemData("[minecraft:custom_data={x:1}]").persistent(key));
        assertNull(new ItemData("[]").persistent(key));
    }

    private static boolean accepts(String ingredient, String item) {
        return new ItemData(ingredient).isIncludedIn(new ItemData(item));
    }

    private static String data(String values) {
        return "[minecraft:custom_data={PublicBukkitValues:{" + values + "}}]";
    }
}
