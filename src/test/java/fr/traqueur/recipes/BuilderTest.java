package fr.traqueur.recipes;

import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.api.Hook;
import fr.traqueur.recipes.api.RecipeBuilder;
import fr.traqueur.recipes.api.RecipeException;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.support.FakeServer;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static fr.traqueur.recipes.support.Ingredients.plain;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the builders accept, and what they report.
 */
class BuilderTest {

    private RecipesAPI api;

    @BeforeEach
    void setUp() {
        FakeServer.RECIPES.clear();
        api = new RecipesAPI(FakeServer.plugin("Test"), false);
    }

    @Test
    void theOrderOfTheCallsDoesNotMatter() {
        CustomRecipe recipe = api.shaped("test").amount(3).result(new ItemStack(Material.DIAMOND))
                .ingredient('D', plain(Material.DIRT)).pattern("DD", "DD").build();
        assertEquals(List.of("DD", "DD"), recipe.pattern());
        assertEquals(3, recipe.result(null).getAmount());
        assertEquals("test:test", recipe.key().toString());
    }

    @Test
    void theAmountOfTheItemIsKept() {
        assertEquals(5, api.shapeless("test").ingredient(plain(Material.DIRT)).result(new ItemStack(Material.DIAMOND, 5))
                .build().result(null).getAmount());
    }

    @Test
    void everyProblemIsReportedAtOnce() {
        assertEquals(List.of("name", "result.amount", "result", "ingredients.A", "ingredients.B"),
                problems(api.shaped("My recipe").pattern("AA").ingredient('B', plain(Material.DIRT)).amount(0)));
        assertEquals(List.of("result", "template", "addition"),
                problems(api.smithing("test").base(plain(Material.DIRT))));
        assertEquals(List.of("ingredient", "cooking-time", "experience"),
                problems(api.smelting("test").result(Material.DIAMOND).cookingTime(0).experience(-1)));
        assertEquals(List.of("ingredient"), problems(api.stonecutting("test").result(Material.DIAMOND)));
        assertEquals(List.of("ingredients"), problems(api.shapeless("test").result(Material.DIAMOND)));
    }

    @Test
    void aPatternMustBeARectangle() {
        for (String[] pattern : new String[][]{{}, {"  "}, {"DD", "D"}, {"DDDD"}, {"D", "D", "D", "D"}, {""}}) {
            assertTrue(problems(api.shaped("test").pattern(pattern).ingredient('D', plain(Material.DIRT))
                    .result(Material.DIAMOND)).contains("pattern"), String.join("/", pattern));
        }
    }

    @Test
    void anUnknownItemIsReportedWithItsField() {
        RecipeException error = assertThrows(RecipeException.class, () -> api.shaped("test").pattern("D")
                .ingredient('D', "no_such_item").result("nothing:here").build());
        assertEquals("Recipe \"test\": ingredients.D: no item is named \"no_such_item\"; "
                + "result: no plugin gives \"nothing\" items", error.getMessage());
    }

    @Test
    void aCorrectedValueIsNoLongerAProblem() {
        api.shapeless("test").ingredient(plain(Material.DIRT)).result("no_such_item").result(Material.DIAMOND).build();
    }

    @Test
    void theSameNameTwiceIsRefused() {
        api.shapeless("test").ingredient(plain(Material.DIRT)).result(Material.DIAMOND).register();
        assertThrows(IllegalArgumentException.class, () -> api.smelting("test").ingredient(plain(Material.DIRT))
                .result(Material.COAL).register());
        assertEquals(1, FakeServer.RECIPES.size());
        assertEquals(1, api.recipes().size());
    }

    @Test
    void twoPluginsDoNotShareAnything() {
        api.registerHook(hook("magic", Material.PAPER));
        RecipesAPI other = new RecipesAPI(FakeServer.plugin("Other"), false);
        api.shapeless("test").ingredient(plain(Material.DIRT)).result("magic:wand").register();
        other.shapeless("test").ingredient(plain(Material.DIRT)).result(Material.COAL).register();
        assertThrows(IllegalArgumentException.class, () -> other.ingredient("magic:wand"));

        api.unregisterAll();
        assertEquals(List.of("other:test"),
                FakeServer.RECIPES.stream().map(recipe -> ((Keyed) recipe).getKey().toString()).toList());
    }

    @Test
    void aHookGivesTheResultAndReportsAnUnknownItem() {
        api.registerHook(hook("Magic", Material.PAPER));
        assertEquals(Material.PAPER, api.shapeless("test").ingredient(plain(Material.DIRT)).result("magic:wand").build()
                .result(null).getType());
        assertEquals("Magic has no item \"a:b\"",
                assertThrows(IllegalArgumentException.class, () -> api.ingredient("magic:a:b")).getMessage());
    }

    @Test
    void theLanguageOfTheComputerChangesNothing() {
        Locale before = Locale.getDefault();
        try {
            Locale.setDefault(Locale.of("tr", "TR"));
            api.registerHook(hook("ITEMS", Material.PAPER));
            assertEquals(Material.IRON_INGOT, api.shapeless("iron").ingredient(plain(Material.DIRT)).result("iron_ingot")
                    .build().result(null).getType());
            api.shapeless("item").ingredient(plain(Material.DIRT)).result("items:wand").build();
        } finally {
            Locale.setDefault(before);
        }
    }

    private static List<String> problems(RecipeBuilder<?> builder) {
        return assertThrows(RecipeException.class, builder::build).problems().stream()
                .map(RecipeException.Problem::field).toList();
    }

    private static Hook hook(String name, Material material) {
        return new Hook() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public ItemStack item(String id, Player player) {
                return id.equals("wand") ? new ItemStack(material) : null;
            }

            @Override
            public boolean matches(String id, ItemStack item) {
                return item.getType() == material;
            }
        };
    }
}
