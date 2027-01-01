package fr.traqueur.recipes;

import com.destroystokyo.paper.event.player.PlayerRecipeBookClickEvent;
import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.support.Choices;
import fr.traqueur.recipes.support.FakeServer;
import fr.traqueur.recipes.support.Fakes;
import fr.traqueur.recipes.support.Ingredients;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.RecipeChoice;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What a click in the recipe book moves to the grid. A grid is written slot by slot, such as {@code "- 2magic"}.
 */
class RecipeBookClickTest {

    private final ItemStack[] table = new ItemStack[10];
    private final ItemStack[] inventory = new ItemStack[6];
    private RecipesAPI api;
    private Player player;

    @BeforeEach
    void setUp() {
        FakeServer.reset();
        api = new RecipesAPI(FakeServer.plugin("Test"), false);
        CraftingInventory top = Fakes.of(CraftingInventory.class, Map.of(
                "getSize", args -> table.length,
                "getItem", args -> table[(int) args[0]],
                "setItem", args -> table[(int) args[0]] = (ItemStack) args[1]));
        PlayerInventory bottom = Fakes.of(PlayerInventory.class, Map.of(
                "getStorageContents", args -> inventory.clone(),
                "setStorageContents", args -> {
                    System.arraycopy((ItemStack[]) args[0], 0, inventory, 0, inventory.length);
                    return null;
                }));
        InventoryView view = Fakes.of(InventoryView.class, Map.of("getTopInventory", args -> top));
        player = Fakes.of(Player.class, Map.of("getOpenInventory", args -> view, "getInventory", args -> bottom));
    }

    @Test
    void theCustomItemIsMovedAndNotTheOrdinaryOne() {
        inventory[0] = paper("plain", 5);
        inventory[1] = paper("other", 5);
        inventory[3] = paper("magic", 2);
        assertTrue(click(shapeless("magic"), false));
        assertEquals("1magic", grid());
        assertEquals("5plain 5other 1magic", inventory());
    }

    @Test
    void anItemThatTheIngredientAcceptsIsMovedEvenWhenItWasChanged() {
        inventory[0] = paper("plain", 5);
        inventory[1] = paper("magic-renamed", 1);
        assertTrue(click(shapeless("magic"), false));
        assertEquals("1magic-renamed", grid());
    }

    @Test
    void theServerDoesItWhenTheItemsAreMissingAndCannotBeShown() {
        inventory[0] = paper("plain", 5);
        table[5] = paper("other", 1);
        assertFalse(click(shapeless("magic"), false));
        assertEquals("- - - - 1other", grid());
        assertEquals("5plain", inventory());
    }

    @Test
    void anotherClickAddsOneMore() {
        CustomRecipe recipe = shapeless("magic", "other");
        inventory[0] = paper("magic", 2);
        inventory[1] = paper("other", 9);
        click(recipe, false);
        click(recipe, false);
        assertEquals("2magic 2other", grid());
        assertTrue(click(recipe, false));
        assertEquals("2magic 2other", grid());
        assertEquals("7other", inventory());
    }

    @Test
    void aShiftClickMovesAsManyAsPossible() {
        inventory[0] = paper("magic", 40);
        inventory[2] = paper("magic", 30);
        inventory[3] = paper("other", 64);
        click(shapeless("magic", "magic", "other"), true);
        assertEquals("35magic 35magic 35other", grid());
        assertEquals("29other", inventory());
    }

    @Test
    void whatWasInTheGridGoesBackToTheInventory() {
        table[9] = paper("other", 3);
        inventory[0] = paper("other", 62);
        inventory[1] = paper("magic", 1);
        click(shapeless("magic"), false);
        assertEquals("1magic", grid());
        assertEquals("64other 1other", inventory());
    }

    @Test
    void nothingMovesWhenTheGridCannotBeEmptied() {
        Arrays.setAll(inventory, i -> paper("magic", 64));
        table[9] = paper("other", 3);
        assertTrue(click(shapeless("magic"), false));
        assertEquals("- - - - - - - - 3other", grid());
    }

    @Test
    void aShapeIsPlacedLikeTheGameDoes() {
        inventory[0] = paper("magic", 9);
        CustomRecipe column = api.shaped("column").pattern(" M ", " M ").ingredient('M', custom("magic"))
                .result(Material.DIAMOND).register();
        click(column, false);
        assertEquals("- 1magic - - 1magic", grid());
    }

    @Test
    void aRecipeThatIsNotOursIsLeftToTheServer() {
        inventory[0] = paper("magic", 9);
        CustomRecipe recipe = shapeless("magic");
        api.unregister(recipe);
        assertFalse(click(recipe, false));
        assertEquals("9magic", inventory());
    }

    @Test
    void onlyACustomIngredientHasAnItemToShow() {
        ItemStack item = new ItemStack(Material.PAPER);
        assertEquals(null, Ingredient.of(Material.PAPER).displayItem());
        assertEquals(null, Ingredient.exact(item).displayItem());
        assertEquals(null, Ingredients.custom(Material.PAPER, 1).displayItem());
    }

    /** @return whether the server is stopped */
    private boolean click(CustomRecipe recipe, boolean all) {
        PlayerRecipeBookClickEvent event = new PlayerRecipeBookClickEvent(player, recipe.key(), all);
        FakeServer.call(event);
        return event.isCancelled();
    }

    private CustomRecipe shapeless(String... names) {
        var builder = api.shapeless("test").result(Material.DIAMOND);
        Stream.of(names).forEach(name -> builder.ingredient(custom(name)));
        return builder.register();
    }

    private String grid() {
        return IntStream.range(1, table.length).mapToObj(slot -> text(table[slot])).collect(Collectors.joining(" "))
                .replaceAll("( -)+$", "");
    }

    private String inventory() {
        return Stream.of(inventory).filter(item -> item != null).map(RecipeBookClickTest::text)
                .collect(Collectors.joining(" "));
    }

    private static String text(ItemStack item) {
        return item == null ? "-" : item.getAmount() + ((NamedPaper) item).name;
    }

    private static ItemStack paper(String name, int amount) {
        return new NamedPaper(name, amount);
    }

    private static Ingredient custom(String name) {
        return new Ingredient() {
            @Override
            public boolean matches(ItemStack item) {
                return item instanceof NamedPaper paper && paper.name.split("-")[0].equals(name);
            }

            @Override
            public RecipeChoice choice() {
                return Choices.material(Material.PAPER);
            }
        };
    }

    /** An item that is told apart without a server. */
    private static final class NamedPaper extends ItemStack {

        private final String name;

        private NamedPaper(String name, int amount) {
            super(Material.PAPER, amount);
            this.name = name;
        }

        @Override
        public boolean isSimilar(ItemStack other) {
            return other instanceof NamedPaper paper && paper.name.equals(name);
        }

        @Override
        public int getMaxStackSize() {
            return 64;
        }

        @Override
        public ItemStack clone() {
            return new NamedPaper(name, getAmount());
        }
    }
}
