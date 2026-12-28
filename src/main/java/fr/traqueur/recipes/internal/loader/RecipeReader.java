package fr.traqueur.recipes.internal.loader;

import fr.traqueur.recipes.api.CookingBuilder;
import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.api.RecipeBuilder;
import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.api.ShapedBuilder;
import fr.traqueur.recipes.api.ShapelessBuilder;
import fr.traqueur.recipes.api.SmithingBuilder;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reads a recipe file.
 */
public final class RecipeReader {

    private RecipeReader() {
    }

    public static CustomRecipe read(RecipesAPI api, String name, YamlConfiguration yaml) {
        RecipeType type = RecipeType.valueOf(yaml.getString("type", "").toUpperCase(Locale.ROOT));
        List<Map<?, ?>> ingredients = yaml.getMapList("ingredients");
        List<String> items = ingredients.stream().map(ingredient -> String.valueOf(ingredient.get("item"))).toList();
        RecipeBuilder<?> builder = switch (type) {
            case SHAPED -> {
                ShapedBuilder shaped = api.shaped(name).pattern(yaml.getStringList("pattern").toArray(String[]::new));
                ingredients.forEach(ingredient -> shaped.ingredient(String.valueOf(ingredient.get("sign")).charAt(0),
                        String.valueOf(ingredient.get("item"))));
                yield shaped;
            }
            case SHAPELESS -> {
                ShapelessBuilder shapeless = api.shapeless(name);
                items.forEach(shapeless::ingredient);
                yield shapeless;
            }
            case SMELTING -> cooking(api.smelting(name), yaml, items);
            case BLASTING -> cooking(api.blasting(name), yaml, items);
            case SMOKING -> cooking(api.smoking(name), yaml, items);
            case CAMPFIRE -> cooking(api.campfire(name), yaml, items);
            case STONECUTTING -> api.stonecutting(name).ingredient(items.getFirst());
            case SMITHING -> {
                SmithingBuilder smithing = api.smithing(name);
                yield smithing.template(items.get(0)).base(items.get(1)).addition(items.get(2));
            }
        };
        builder.result(yaml.getString("result.item", "")).amount(yaml.getInt("result.amount", 1));
        return builder.priority(yaml.getInt("priority")).build();
    }

    private static CookingBuilder cooking(CookingBuilder builder, YamlConfiguration yaml, List<String> items) {
        if (yaml.contains("cooking-time")) {
            builder.cookingTime(yaml.getInt("cooking-time"));
        }
        return builder.ingredient(items.getFirst()).experience((float) yaml.getDouble("experience"));
    }
}
