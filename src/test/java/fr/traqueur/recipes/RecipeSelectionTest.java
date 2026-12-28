package fr.traqueur.recipes;

import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.api.domains.Ingredient;
import fr.traqueur.recipes.impl.PrepareCraftListener;
import fr.traqueur.recipes.impl.domains.ItemRecipe;
import fr.traqueur.recipes.support.CraftingTable;
import fr.traqueur.recipes.support.FakeServer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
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
    private PrepareCraftListener listener;

    @BeforeEach
    void setUp() {
        FakeServer.RECIPES.clear();
        api = new RecipesAPI(FakeServer.plugin("Test"), false);
        listener = new PrepareCraftListener(api);
    }

    @Test
    void theHighestPriorityWinsWhateverTheServerPicked() {
        ItemRecipe any = recipe("any", Material.COAL, 0, plain(Material.PAPER));
        ItemRecipe magic = recipe("magic", Material.DIAMOND, 10, custom(MAGIC));
        for (ItemRecipe picked : new ItemRecipe[]{any, magic}) {
            assertEquals(Material.DIAMOND, craft(bukkit(picked), paper(MAGIC)));
            assertEquals(Material.COAL, craft(bukkit(picked), paper(1)));
        }
    }

    @Test
    void twoCustomItemsOfTheSameMaterialBothWork() {
        ItemRecipe magic = recipe("magic", Material.DIAMOND, 0, custom(MAGIC));
        ItemRecipe cursed = recipe("cursed", Material.EMERALD, 0, custom(CURSED));
        for (ItemRecipe picked : new ItemRecipe[]{magic, cursed}) {
            assertEquals(Material.DIAMOND, craft(bukkit(picked), paper(MAGIC)));
            assertEquals(Material.EMERALD, craft(bukkit(picked), paper(CURSED)));
            assertEquals(Material.AIR, craft(bukkit(picked), paper(1)));
        }
    }

    @Test
    void aVanillaRecipeHiddenByOursStillWorks() {
        ShapelessRecipe vanilla = new ShapelessRecipe(NamespacedKey.minecraft("book"), new ItemStack(Material.BOOK));
        vanilla.addIngredient(choice(Material.PAPER));
        FakeServer.RECIPES.add(vanilla);
        ItemRecipe magic = recipe("magic", Material.DIAMOND, 0, custom(MAGIC));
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
        ItemRecipe magic = recipe("magic", Material.DIAMOND, 0, custom(MAGIC));
        assertEquals(Material.DIAMOND,
                CraftingTable.craft(listener::onPrepareCraft, bukkit(magic), false, paper(MAGIC), null, null, null));
    }

    private Material craft(Recipe picked, ItemStack item) {
        return CraftingTable.craft(listener::onPrepareCraft, picked, true, null, item, null, null);
    }

    private ItemRecipe recipe(String name, Material result, int priority, Ingredient... ingredients) {
        ItemRecipe recipe = new ItemRecipe(name, "", "", RecipeType.CRAFTING_SHAPELESS, result.name(), 1, ingredients,
                null, 0, 0, priority);
        api.addRecipe(recipe);
        return recipe;
    }

    private static Recipe bukkit(ItemRecipe recipe) {
        return new ShapelessRecipe(recipe.getKey(), recipe.toBukkitItemStack(null));
    }

    private static ItemStack paper(int amount) {
        return new ItemStack(Material.PAPER, amount);
    }

    private static Ingredient plain(Material material) {
        return new fr.traqueur.recipes.impl.domains.ingredients.MaterialIngredient(material) {
            @Override
            public RecipeChoice choice() {
                return RecipeSelectionTest.choice(material);
            }
        };
    }

    private static Ingredient custom(int amount) {
        return new Ingredient(null) {
            @Override
            public boolean isSimilar(ItemStack item) {
                return item.getType() == Material.PAPER && item.getAmount() == amount;
            }

            @Override
            public RecipeChoice choice() {
                return RecipeSelectionTest.choice(Material.PAPER);
            }
        };
    }

    /** Bukkit's own choice asks the server which materials are items. */
    private static RecipeChoice choice(Material material) {
        return new RecipeChoice() {
            @Override
            public ItemStack getItemStack() {
                return new ItemStack(material);
            }

            @Override
            public RecipeChoice clone() {
                return this;
            }

            @Override
            public boolean test(ItemStack item) {
                return item.getType() == material;
            }
        };
    }
}
