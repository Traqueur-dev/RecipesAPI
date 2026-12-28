package fr.traqueur.testplugin;

import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.api.LoadReport;
import fr.traqueur.recipes.api.RecipeLoader;
import fr.traqueur.recipes.api.RecipesAPI;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

public final class TestPlugin extends JavaPlugin {

    private RecipesAPI recipes;

    @Override
    public void onEnable() {
        recipes = new RecipesAPI(this, true);

        recipes.shapeless("example-simple")
                .ingredient(Material.DIRT)
                .result(Material.DIAMOND).amount(64)
                .register();

        recipes.shaped("example-shaped")
                .pattern("DDD", "DID", "DDD")
                .ingredient('D', Material.DIRT)
                .ingredient('I', Material.DIAMOND)
                .result(Material.DIAMOND).amount(64)
                .register();

        ItemStack magic = new ItemStack(Material.PAPER);
        ItemMeta meta = magic.getItemMeta();
        meta.setDisplayName("Dirt Magic");
        meta.setCustomModelData(1);
        magic.setItemMeta(meta);

        recipes.shapeless("example-complex")
                .ingredient(Ingredient.of(magic))
                .result(Material.DIAMOND).amount(64)
                .register();

        recipes.smelting("example-furnace")
                .ingredient(Ingredient.exact(magic))
                .result(Material.DIAMOND).amount(64)
                .cookingTime(10)
                .register();

        // plugins/test-plugin/recipes, with example.yml the first time
        RecipeLoader loader = recipes.createLoader().addFolder("recipes");
        loader.load();

        getCommand("itemtext").setExecutor(recipes.itemTextCommand());
        getCommand("reloadrecipes").setExecutor((sender, command, label, args) -> {
            LoadReport report = loader.reload();
            sender.sendMessage(report.loaded().size() + " recipes loaded, " + report.failures().size() + " problems.");
            report.failures().forEach(failure -> sender.sendMessage(failure.toString()));
            return true;
        });
        getCommand("magicpaper").setExecutor((sender, command, label, args) -> {
            if (sender instanceof Player player) {
                player.getInventory().addItem(magic);
            }
            return true;
        });
    }

    @Override
    public void onDisable() {
        recipes.unregisterAll();
    }
}
