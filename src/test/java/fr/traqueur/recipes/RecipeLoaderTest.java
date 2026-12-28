package fr.traqueur.recipes;

import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.api.LoadReport;
import fr.traqueur.recipes.api.RecipeLoader;
import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.support.FakeServer;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.inventory.CookingRecipe;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Recipe files, right and wrong.
 */
class RecipeLoaderTest {

    private static final String SIMPLE = "type: shapeless\ningredients: [dirt]\nresult: diamond\n";

    @TempDir
    private Path data;
    private RecipesAPI api;
    private RecipeLoader loader;

    @BeforeEach
    void setUp() {
        FakeServer.RECIPES.clear();
        api = new RecipesAPI(FakeServer.plugin("Test", data, Map.of("recipes/default.yml", SIMPLE)), false);
        loader = api.createLoader().addFolder("recipes");
    }

    @Test
    void aShapedRecipe() throws IOException {
        CustomRecipe recipe = load("""
                type: shaped
                pattern: ["#.", ".#"]
                ingredients:
                  "#": "#planks"
                  ".": {item: stone, match: similar}
                result: {item: diamond, amount: 3}
                group: test
                category: building
                priority: 5
                """);
        assertEquals(List.of("#.", ".#"), recipe.pattern());
        assertTrue(recipe.symbols().get('#').matches(new ItemStack(Material.OAK_PLANKS)));
        assertTrue(recipe.symbols().get('.').matches(new ItemStack(Material.STONE)));
        assertEquals(3, recipe.result(null).getAmount());
        assertEquals(5, recipe.priority());
    }

    @ParameterizedTest
    @EnumSource(value = RecipeType.class, names = {"SMELTING", "BLASTING", "SMOKING", "CAMPFIRE"})
    void aCookingRecipe(RecipeType type) throws IOException {
        CustomRecipe recipe = load("type: " + type.name().toLowerCase() + """

                ingredient: stone
                result: diamond
                cooking-time: 40
                experience: 0.5
                category: blocks
                """);
        assertEquals(type, recipe.type());
        assertEquals(40, ((CookingRecipe<?>) recipe.bukkit()).getCookingTime());
        assertEquals(0.5f, ((CookingRecipe<?>) recipe.bukkit()).getExperience());
    }

    @Test
    void aStonecuttingAndASmithingRecipe() throws IOException {
        assertEquals(RecipeType.STONECUTTING, load("type: stonecutting\ningredient: stone\nresult: diamond\n").type());
        assertEquals(3, load("""
                type: smithing
                template: flint
                base: iron_sword
                addition: "#planks"
                result: netherite_sword
                """).ingredients().size());
    }

    @Test
    void everyProblemOfAFileIsReported() throws IOException {
        assertEquals(List.of("ingredients.HH: must be a single symbol of the pattern",
                "ingredients.I: no item is named \"nothing\"",
                "ingredients.J.match: \"other\" is not one of: similar, exact",
                "ingredients.K.item: is missing",
                "category: \"food\" is not one of: building, redstone, equipment, misc",
                "result.amount: must be a whole number, not \"many\"",
                "cooking-time: a shaped recipe has no such field, it can have: type, pattern, ingredients, group, category, result, priority",
                "ingredients.L: is missing, the pattern uses it"), failures("""
                type: shaped
                pattern: [IJ, KL]
                ingredients:
                  HH: stone
                  I: nothing
                  J: {item: stone, match: other}
                  K: {match: exact}
                category: food
                cooking-time: 10
                result: {item: diamond, amount: many}
                """));
    }

    @Test
    void aFileOfVersion3IsExplained() throws IOException {
        List<String> failures = failures("""
                type: CRAFTING_SHAPED
                pattern: ["##"]
                ingredients:
                  - {item: "material:stone", sign: "#"}
                result: {item: "material:diamond"}
                """);
        assertEquals(1, failures.size());
        assertTrue(failures.getFirst().startsWith("type: \"CRAFTING_SHAPED\" is from version 3, the type is now \"shaped\""));
        assertTrue(failures.getFirst().contains("MIGRATING.md"));
        assertTrue(failures("type: smelting\ningredients: [{item: stone}]\nresult: diamond\n")
                .contains("ingredient: is missing"));
    }

    @Test
    void aBrokenFileIsReported() throws IOException {
        assertTrue(failures("type: [shaped\n").getFirst().startsWith("file: is not valid YAML"));
        assertEquals(List.of("type: is missing"), failures(""));
        assertEquals(List.of("type: \"other\" is not one of: shaped, shapeless, smelting, blasting, smoking, campfire, "
                + "stonecutting, smithing"), failures("type: other"));
    }

    @Test
    void aWrongFileDoesNotStopTheOthers() throws IOException {
        write("recipes/a.yml", "type: other");
        write("recipes/b.yml", SIMPLE);
        write("recipes/My recipe.yml", SIMPLE);
        LoadReport report = loader.load();
        assertEquals(List.of("test:b"), report.loaded().stream().map(recipe -> recipe.key().toString()).toList());
        assertEquals(List.of("recipes/My recipe.yml", "recipes/a.yml"),
                report.failures().stream().map(LoadReport.Failure::file).toList());
    }

    @Test
    void theSameNameTwiceKeepsTheFirstFile() throws IOException {
        write("recipes/a/same.yml", SIMPLE);
        write("recipes/b/same.yml", SIMPLE);
        LoadReport report = loader.load();
        assertEquals(1, report.loaded().size());
        assertEquals("recipes/b/same.yml: name: recipes/a/same.yml has the same name",
                report.failures().getFirst().toString());
    }

    @Test
    void aFileFoundTwiceIsLoadedOnce() throws IOException {
        write("recipes/sub/one.yml", SIMPLE);
        LoadReport report = loader.addFolder("recipes/sub").addFile("recipes/sub/one.yml").load();
        assertEquals(1, report.loaded().size());
        assertTrue(report.isSuccess());
    }

    @Test
    void reloadOnlyTouchesItsRecipes() throws IOException {
        write("recipes/one.yml", SIMPLE);
        write("recipes/two.yml", SIMPLE);
        api.shapeless("code").ingredient("dirt").result("coal").register();
        loader.load();
        Files.delete(data.resolve("recipes/two.yml"));
        loader.reload();
        assertEquals(List.of("test:code", "test:one"), server());
    }

    @Test
    void theHighestPriorityIsAddedLast() throws IOException {
        write("recipes/a.yml", SIMPLE + "priority: 10\n");
        write("recipes/b.yml", SIMPLE);
        loader.load();
        assertEquals(List.of("test:b", "test:a"), server());
    }

    @Test
    void aMissingFileIsReportedOrCopiedFromTheJar() {
        LoadReport report = loader.addFile("recipes/default.yml").addFile("nothing.yml").load();
        assertEquals("test:default", report.loaded().getFirst().key().toString());
        assertEquals(List.of("nothing.yml: file: does not exist"),
                report.failures().stream().map(LoadReport.Failure::toString).toList());
    }

    private static List<String> server() {
        return FakeServer.RECIPES.stream().map(recipe -> ((Keyed) recipe).getKey().toString()).toList();
    }

    private CustomRecipe load(String yaml) throws IOException {
        write("recipes/test.yml", yaml);
        LoadReport report = loader.load();
        assertEquals(List.of(), report.failures());
        return report.loaded().getFirst();
    }

    private List<String> failures(String yaml) throws IOException {
        write("recipes/test.yml", yaml);
        return loader.load().failures().stream().map(failure -> failure.field() + ": " + failure.message()).toList();
    }

    private void write(String path, String yaml) throws IOException {
        Files.createDirectories(data.resolve(path).getParent());
        Files.writeString(data.resolve(path), yaml);
    }
}
