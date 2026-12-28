package fr.traqueur.recipes;

import com.nexomc.nexo.api.NexoItems;
import com.nexomc.nexo.api.events.NexoItemsLoadedEvent;
import com.nexomc.nexo.items.ItemBuilder;
import fr.traqueur.recipes.api.LoadReport;
import fr.traqueur.recipes.api.RecipeLoader;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.support.FakeServer;
import io.papermc.paper.event.server.ServerResourcesReloadedEvent;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
