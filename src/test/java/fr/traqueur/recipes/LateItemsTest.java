package fr.traqueur.recipes;

import com.nexomc.nexo.api.NexoItems;
import com.nexomc.nexo.api.events.NexoItemsLoadedEvent;
import com.nexomc.nexo.items.ItemBuilder;
import fr.traqueur.recipes.api.Hook;
import fr.traqueur.recipes.api.LoadReport;
import fr.traqueur.recipes.api.RecipeLoader;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.support.FakeServer;
import fr.traqueur.recipes.support.Fakes;
import io.papermc.paper.event.server.ServerResourcesReloadedEvent;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.bukkit.api.event.CraftEngineReloadEvent;
import net.momirealms.craftengine.bukkit.item.BukkitItemDefinition;
import net.momirealms.craftengine.core.util.Key;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What happens to the recipes after the server has started.
 */
class LateItemsTest {

    @TempDir
    private Path data;
    private RecipesAPI api;
    private RecipeLoader loader;

    @BeforeEach
    void setUp() throws IOException {
        FakeServer.reset();
        NexoItems.ITEMS.clear();
        FakeServer.PLUGINS_THERE.put("Nexo", FakeServer.plugin("Nexo"));
        api = new RecipesAPI(FakeServer.plugin("Test", data, Map.of()), false);
        loader = api.createLoader().addFolder("recipes");
        Files.createDirectories(data.resolve("recipes"));
        write("plain", "dirt", "diamond");
    }

    @Test
    void aRecipeWaitsForTheItemsOfAnotherPlugin() throws IOException {
        write("ingredient", "nexo:gem", "diamond");
        write("result", "dirt", "nexo:gem");
        LoadReport report = loader.load();
        assertEquals(List.of("recipes/ingredient.yml", "recipes/result.yml"), report.waiting());
        assertTrue(report.isSuccess());
        assertEquals(List.of("test:plain"), server());

        NexoItems.ITEMS.put("gem", new ItemBuilder(Material.EMERALD));
        FakeServer.call(new NexoItemsLoadedEvent());
        assertEquals(List.of("test:ingredient", "test:plain", "test:result"), server());
    }

    @Test
    void theItemsOfCraftEngineHaveANamespace() throws IOException {
        CraftEngineItems.ITEMS.clear();
        FakeServer.PLUGINS_THERE.put("CraftEngine", FakeServer.plugin("CraftEngine"));
        api = new RecipesAPI(FakeServer.plugin("Test", data, Map.of()), false);
        loader = api.createLoader().addFolder("recipes");
        write("ruby", "craftengine:pack:ruby", "craftengine:pack:ruby");
        assertEquals(List.of("recipes/ruby.yml"), loader.load().waiting());

        Key ruby = new Key("pack", "ruby");
        Key topaz = new Key("pack", "topaz");
        CraftEngineItems.ITEMS.put(ruby, new BukkitItemDefinition(ruby, Material.EMERALD));
        CraftEngineItems.ITEMS.put(topaz, new BukkitItemDefinition(topaz, Material.GOLD_INGOT));
        FakeServer.call(new CraftEngineReloadEvent());
        assertEquals(List.of("test:plain", "test:ruby"), server());

        for (String text : List.of("craftengine:pack:ruby", "craftengine:ruby")) {
            assertTrue(api.ingredient(text).matches(new ItemStack(Material.EMERALD)));
            assertFalse(api.ingredient(text).matches(new ItemStack(Material.GOLD_INGOT)));
            assertFalse(api.ingredient(text).matches(new ItemStack(Material.DIRT)));
        }
    }

    @Test
    void anUnknownItemIsAFailureOnceTheItemsAreThere() throws IOException {
        NexoItems.ITEMS.put("gem", new ItemBuilder(Material.EMERALD));
        write("wrong", "nexo:other", "diamond");
        LoadReport report = loader.load();
        assertEquals(List.of(), report.waiting());
        assertEquals("recipes/wrong.yml: ingredients.1: nexo has no item \"other\"", report.failures().getFirst().toString());
    }

    @Test
    void aProblemIsReportedWithoutWaiting() throws IOException {
        write("wrong", "nexo:gem", "nothing");
        LoadReport report = loader.load();
        assertEquals(List.of(), report.waiting());
        assertEquals(List.of("result"), report.failures().stream().map(LoadReport.Failure::field).toList());
    }

    @Test
    void aHookThatFailsDoesNotStopTheOtherFiles() throws IOException {
        api.registerHook(failing("bad", () -> new IllegalStateException("no settings")));
        api.registerHook(failing("far", () -> new NoClassDefFoundError("Item")));
        write("a", "bad:gem", "diamond");
        write("b", "far:gem", "diamond");
        LoadReport report = loader.load();
        assertEquals(List.of("test:plain"), server());
        assertEquals("bad cannot create \"gem\": no settings", report.failures().get(0).message());
        assertTrue(report.failures().get(1).message().startsWith("the classes of far cannot be reached"));
    }

    private static Hook failing(String name, Supplier<Throwable> error) {
        return Fakes.of(Hook.class, Map.of("name", args -> name, "item", args -> {
            throw LateItemsTest.<RuntimeException>unchecked(error.get());
        }));
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> T unchecked(Throwable error) throws T {
        throw (T) error;
    }

    @Test
    void theRecipesComeBackAfterAReloadOfTheServer() {
        loader.load();
        api.shapeless("code").ingredient("dirt").result("coal").priority(5).register();
        FakeServer.RECIPES.clear();
        FakeServer.call(new ServerResourcesReloadedEvent());
        assertEquals(List.of("test:plain", "test:code"), server());
    }

    private void write(String name, String ingredient, String result) throws IOException {
        Files.writeString(data.resolve("recipes/" + name + ".yml"),
                "type: shapeless\ningredients: ['" + ingredient + "']\nresult: " + result + "\n");
    }

    private static List<String> server() {
        return FakeServer.RECIPES.stream().map(recipe -> ((Keyed) recipe).getKey().toString()).toList();
    }
}
