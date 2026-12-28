package fr.traqueur.recipes;

import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.internal.listener.CraftingListener;
import fr.traqueur.recipes.internal.listener.SmithingListener;
import fr.traqueur.recipes.internal.listener.StonecutterListener;
import fr.traqueur.recipes.support.Choices;
import fr.traqueur.recipes.support.FakeServer;
import fr.traqueur.recipes.support.Fakes;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.Crafter;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.inventory.CraftingRecipe;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.SmithingInventory;
import org.bukkit.inventory.StonecutterInventory;
import org.bukkit.inventory.StonecuttingRecipe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static fr.traqueur.recipes.support.Ingredients.custom;
import static fr.traqueur.recipes.support.Ingredients.plain;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The crafter, the stonecutter and the smithing table.
 */
class BlocksTest {

    private static final int MAGIC = 5;
    private static final ItemStack ORDINARY = new ItemStack(Material.STONE), SPECIAL = new ItemStack(Material.STONE, MAGIC);

    private RecipesAPI api;

    @BeforeEach
    void setUp() {
        FakeServer.RECIPES.clear();
        api = new RecipesAPI(FakeServer.plugin("Test"), false);
    }

    @Test
    void theCrafterRefusesAnOrdinaryItem() {
        api.shapeless("test").ingredient(custom(Material.STONE, MAGIC)).result(Material.DIAMOND).register();
        assertTrue(crafter(ORDINARY).isCancelled());
        assertFalse(crafter(SPECIAL).isCancelled());
        assertEquals(Material.DIAMOND, crafter(SPECIAL).getResult().getType());
    }

    @Test
    void theStonecutterRefusesAnOrdinaryItem() {
        api.stonecutting("test").ingredient(custom(Material.STONE, MAGIC)).result(Material.DIAMOND).register();
        assertTrue(cut(ORDINARY, Material.DIAMOND));
        assertFalse(cut(SPECIAL, Material.DIAMOND));
        assertFalse(cut(ORDINARY, Material.STONE_BRICKS), "another result is not ours");
    }

    @Test
    void theStonecutterKeepsAVanillaRecipeWithTheSameResult() {
        api.stonecutting("test").ingredient(custom(Material.STONE, MAGIC)).result(Material.STONE_BRICKS).register();
        FakeServer.RECIPES.add(new StonecuttingRecipe(NamespacedKey.minecraft("bricks"),
                new ItemStack(Material.STONE_BRICKS), Choices.material(Material.STONE)));
        assertFalse(cut(ORDINARY, Material.STONE_BRICKS));
    }

    @Test
    void theSmithingTableChecksEveryIngredient() {
        api.smithing("test").template(plain(Material.FLINT)).base(custom(Material.STONE, MAGIC))
                .addition(plain(Material.DIRT)).result(Material.DIAMOND).register();
        assertEquals(Material.AIR, smith(ORDINARY));
        assertEquals(Material.DIAMOND, smith(SPECIAL));
    }

    private CrafterCraftEvent crafter(ItemStack item) {
        Inventory inventory = Fakes.of(Inventory.class, Map.of("getContents", args -> new ItemStack[]{null, item, null, null}));
        Crafter state = Fakes.of(Crafter.class, Map.of("getInventory", args -> inventory));
        Block block = Fakes.of(Block.class, Map.of("getState", args -> state));
        CrafterCraftEvent event = new CrafterCraftEvent(block, (CraftingRecipe) picked(), new ItemStack(Material.DIAMOND));
        FakeServer.listener(CraftingListener.class).onCrafter(event);
        return event;
    }

    private boolean cut(ItemStack input, Material result) {
        StonecutterInventory inventory = Fakes.of(StonecutterInventory.class, Map.of(
                "getItem", args -> (int) args[0] == 0 ? input : new ItemStack(result)));
        InventoryView view = Fakes.of(InventoryView.class, Map.of("getTopInventory", args -> inventory,
                "getInventory", args -> inventory, "convertSlot", args -> args[0]));
        InventoryClickEvent event = new InventoryClickEvent(view, InventoryType.SlotType.RESULT, 1, ClickType.LEFT,
                InventoryAction.PICKUP_ALL);
        FakeServer.listener(StonecutterListener.class).onTake(event);
        return event.isCancelled();
    }

    private Material smith(ItemStack base) {
        Recipe picked = picked();
        ItemStack[] items = {new ItemStack(Material.FLINT), base, new ItemStack(Material.DIRT), new ItemStack(Material.DIAMOND)};
        SmithingInventory inventory = Fakes.of(SmithingInventory.class, Map.of("getRecipe", args -> picked,
                "getItem", args -> items[(int) args[0]], "getViewers", args -> List.of(),
                "getResult", args -> items[3], "getSize", args -> 4,
                "setItem", args -> items[(int) args[0]] = (ItemStack) args[1],
                "setResult", args -> items[3] = (ItemStack) args[0]));
        InventoryView view = Fakes.of(InventoryView.class, Map.of("getTopInventory", args -> inventory));
        PrepareSmithingEvent event = new PrepareSmithingEvent(view, items[3]);
        FakeServer.listener(SmithingListener.class).onPrepare(event);
        return event.getResult().getType();
    }

    private Recipe picked() {
        return api.recipe("test").orElseThrow().bukkit();
    }
}
