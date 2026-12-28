package fr.traqueur.recipes;

import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.api.ShapelessBuilder;
import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.internal.listener.CraftingListener;
import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.support.Choices;
import fr.traqueur.recipes.support.CraftingTable;
import fr.traqueur.recipes.support.FakeServer;
import fr.traqueur.recipes.support.Ingredients;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Several recipes made of the same materials: the server only sees the materials and picks one of them, right or not.
 * Custom papers are told apart by their amount, the only thing an item can carry without a server.
 */
class RecipeSelectionTest {

    private static final int MAGIC = 5, CURSED = 6;

    private RecipesAPI api;
    private CraftingListener listener;

    @BeforeEach
    void setUp() {
        FakeServer.RECIPES.clear();
        api = new RecipesAPI(FakeServer.plugin("Test"), false);
        listener = FakeServer.listener(CraftingListener.class);
    }

    @Test
    void theHighestPriorityWinsWhateverTheServerPicked() {
        CustomRecipe any = recipe("any", Material.COAL, 0, plain(Material.PAPER));
        CustomRecipe magic = recipe("magic", Material.DIAMOND, 10, custom(MAGIC));
        for (CustomRecipe picked : new CustomRecipe[]{any, magic}) {
            assertEquals(Material.DIAMOND, craft(bukkit(picked), paper(MAGIC)));
            assertEquals(Material.COAL, craft(bukkit(picked), paper(1)));
        }
    }

    @Test
    void twoCustomItemsOfTheSameMaterialBothWork() {
        CustomRecipe magic = recipe("magic", Material.DIAMOND, 0, custom(MAGIC));
        CustomRecipe cursed = recipe("cursed", Material.EMERALD, 0, custom(CURSED));
        for (CustomRecipe picked : new CustomRecipe[]{magic, cursed}) {
            assertEquals(Material.DIAMOND, craft(bukkit(picked), paper(MAGIC)));
            assertEquals(Material.EMERALD, craft(bukkit(picked), paper(CURSED)));
            assertEquals(Material.AIR, craft(bukkit(picked), paper(1)));
        }
    }

    @Test
    void aVanillaRecipeHiddenByOursStillWorks() {
        ShapelessRecipe vanilla = new ShapelessRecipe(NamespacedKey.minecraft("book"), new ItemStack(Material.BOOK));
        vanilla.addIngredient(Choices.material(Material.PAPER));
        FakeServer.RECIPES.add(vanilla);
        CustomRecipe magic = recipe("magic", Material.DIAMOND, 0, custom(MAGIC));
        recipe("both", Material.EMERALD, 0, custom(MAGIC), custom(CURSED));

        assertEquals(Material.BOOK, craft(bukkit(magic), paper(1)));
        assertEquals(Material.DIAMOND, craft(bukkit(magic), paper(MAGIC)));
        // One of our custom items is not wasted in a vanilla recipe
        assertEquals(Material.AIR, craft(bukkit(magic), paper(CURSED)));
    }

    @Test
    void aRecipeOfTheServerThatIsNotOursIsLeftAlone() {
        recipe("magic", Material.DIAMOND, 0, custom(MAGIC));
        ShapelessRecipe other = new ShapelessRecipe(NamespacedKey.minecraft("other"), new ItemStack(Material.STICK));
        assertEquals(Material.STICK, craft(other, paper(1)));
    }

    @Test
    void aGridNobodyLooksAtWorks() {
        CustomRecipe magic = recipe("magic", Material.DIAMOND, 0, custom(MAGIC));
        assertEquals(Material.DIAMOND,
                CraftingTable.craft(listener::onPrepare, bukkit(magic), false, paper(MAGIC), null, null, null));
    }

    private Material craft(Recipe picked, ItemStack item) {
        return CraftingTable.craft(listener::onPrepare, picked, true, null, item, null, null);
    }

    private CustomRecipe recipe(String name, Material result, int priority, Ingredient... ingredients) {
        ShapelessBuilder builder = api.shapeless(name).result(result).priority(priority);
        for (Ingredient ingredient : ingredients) {
            builder.ingredient(ingredient);
        }
        return builder.register();
    }

    private static Recipe bukkit(CustomRecipe recipe) {
        return recipe.bukkit();
    }

    private static ItemStack paper(int amount) {
        return new ItemStack(Material.PAPER, amount);
    }

    private static Ingredient plain(Material material) {
        return Ingredients.plain(material);
    }

    private static Ingredient custom(int amount) {
        return Ingredients.custom(Material.PAPER, amount);
    }
}
