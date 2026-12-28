package fr.traqueur.recipes.internal.loader;

import fr.traqueur.recipes.api.CookingBuilder;
import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.api.RecipeBuilder;
import fr.traqueur.recipes.api.RecipeException;
import fr.traqueur.recipes.api.RecipeException.Problem;
import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.api.RecipesAPI;
import fr.traqueur.recipes.api.ShapedBuilder;
import fr.traqueur.recipes.api.ShapelessBuilder;
import fr.traqueur.recipes.api.SmithingBuilder;
import fr.traqueur.recipes.api.StonecuttingBuilder;
import fr.traqueur.recipes.internal.hook.NotReadyException;
import fr.traqueur.recipes.internal.item.ItemParser;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.recipe.CookingBookCategory;
import org.bukkit.inventory.recipe.CraftingBookCategory;

import java.io.IOException;
import java.nio.charset.MalformedInputException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Reads a recipe file, and reports everything that is wrong in it at once.
 */
public final class RecipeReader {

    private static final String GUIDE = ", see MIGRATING.md in the repository of RecipesAPI";

    /** The types of version 3 that have another name now. */
    private static final Map<String, String> OLD_TYPES = Map.of(
            "crafting_shaped", "shaped",
            "crafting_shapeless", "shapeless",
            "campfire_cooking", "campfire",
            "stone_cutting", "stonecutting",
            "smithing_transform", "smithing");

    private final RecipesAPI api;
    private final ItemParser items;

    public RecipeReader(RecipesAPI api, ItemParser items) {
        this.api = api;
        this.items = items;
    }

    /**
     * @throws RecipeException   with every problem of the file
     * @throws NotReadyException when nothing is wrong, except that a plugin has not loaded its items yet
     */
    public CustomRecipe read(String name, Path file) {
        YamlConfiguration yaml = new YamlConfiguration();
        // A dot can be a symbol of the pattern
        yaml.options().pathSeparator('\0');
        try {
            yaml.loadFromString(Files.readString(file));
        } catch (MalformedInputException e) {
            throw new RecipeException(name, List.of(new Problem("file", "is not written in UTF-8")));
        } catch (IOException e) {
            throw new RecipeException(name, List.of(new Problem("file", "cannot be read: " + e)));
        } catch (InvalidConfigurationException e) {
            throw new RecipeException(name, List.of(new Problem("file", "is not valid YAML: " + e.getMessage())));
        }

        List<Problem> problems = new ArrayList<>();
        Fields fields = Fields.of(yaml, problems);
        RecipeType type = type(fields);
        if (type == null) {
            throw new RecipeException(name, problems);
        }
        RecipeBuilder<?> builder = builder(type, name, fields);
        result(fields, builder);
        fields.integer("priority", builder::priority);
        fields.end("a " + type.name().toLowerCase(Locale.ROOT) + " recipe");

        CustomRecipe recipe = null;
        NotReadyException waiting = fields.waiting();
        try {
            recipe = builder.build();
        } catch (RecipeException e) {
            // A value that could not be read is missing for the builder: report it once
            Set<String> known = problems.stream().map(Problem::field).collect(Collectors.toSet());
            known.addAll(fields.waitingFields());
            e.problems().stream()
                    .filter(problem -> known.stream().noneMatch(field -> (field + ".").startsWith(problem.field() + ".")))
                    .forEach(problems::add);
        }
        if (!problems.isEmpty()) {
            throw new RecipeException(name, problems);
        }
        if (waiting != null) {
            throw waiting;
        }
        return recipe;
    }

    private static RecipeType type(Fields fields) {
        Object value = fields.value("type");
        String old = value == null ? null : OLD_TYPES.get(value.toString().toLowerCase(Locale.ROOT));
        if (value == null) {
            fields.problem("type", "is missing");
        } else if (old != null) {
            fields.problem("type", "\"" + value + "\" is from version 3, the type is now \"" + old
                    + "\" and other fields changed" + GUIDE);
        } else {
            RecipeType[] type = new RecipeType[1];
            fields.choice("type", RecipeType.class, found -> type[0] = found);
            return type[0];
        }
        return null;
    }

    private RecipeBuilder<?> builder(RecipeType type, String name, Fields fields) {
        return switch (type) {
            case SHAPED -> {
                ShapedBuilder builder = api.shaped(name);
                pattern(fields, builder);
                symbols(fields, builder);
                fields.text("group", builder::group);
                fields.choice("category", CraftingBookCategory.class, builder::category);
                yield builder;
            }
            case SHAPELESS -> {
                ShapelessBuilder builder = api.shapeless(name);
                list(fields, builder);
                fields.text("group", builder::group);
                fields.choice("category", CraftingBookCategory.class, builder::category);
                yield builder;
            }
            case SMELTING -> cooking(fields, api.smelting(name));
            case BLASTING -> cooking(fields, api.blasting(name));
            case SMOKING -> cooking(fields, api.smoking(name));
            case CAMPFIRE -> cooking(fields, api.campfire(name));
            case STONECUTTING -> {
                StonecuttingBuilder builder = api.stonecutting(name);
                ingredient(fields, "ingredient", builder::ingredient);
                fields.text("group", builder::group);
                yield builder;
            }
            case SMITHING -> {
                SmithingBuilder builder = api.smithing(name);
                ingredient(fields, "template", builder::template);
                ingredient(fields, "base", builder::base);
                ingredient(fields, "addition", builder::addition);
                fields.bool("keep-base-data", builder::keepBaseData);
                yield builder;
            }
        };
    }

    private CookingBuilder cooking(Fields fields, CookingBuilder builder) {
        ingredient(fields, "ingredient", builder::ingredient);
        fields.integer("cooking-time", builder::cookingTime);
        fields.decimal("experience", builder::experience);
        fields.text("group", builder::group);
        fields.choice("category", CookingBookCategory.class, builder::category);
        return builder;
    }

    private static void pattern(Fields fields, ShapedBuilder builder) {
        Object value = fields.value("pattern");
        if (value instanceof List<?> rows) {
            builder.pattern(rows.stream().map(String::valueOf).toArray(String[]::new));
        } else if (value != null) {
            fields.problem("pattern", "must be a list of rows");
        }
    }

    private void symbols(Fields fields, ShapedBuilder builder) {
        Fields symbols = fields.part("ingredients");
        if (symbols == null) {
            if (fields.value("ingredients") != null) {
                fields.problem("ingredients", "must give an item to each symbol, such as \"H: stone\"" + GUIDE);
            }
            return;
        }
        for (String symbol : symbols.names()) {
            if (symbol.length() == 1) {
                ingredient(symbols, symbol, ingredient -> builder.ingredient(symbol.charAt(0), ingredient));
            } else {
                symbols.problem(symbol, "must be a single symbol of the pattern");
            }
        }
    }

    private void list(Fields fields, ShapelessBuilder builder) {
        Object value = fields.value("ingredients");
        if (value instanceof List<?> list) {
            for (int i = 0; i < list.size(); i++) {
                ingredient(fields, "ingredients." + (i + 1), list.get(i), builder::ingredient);
            }
        } else if (value != null) {
            fields.problem("ingredients", "must be a list of items");
        }
    }

    private void ingredient(Fields fields, String field, Consumer<Ingredient> action) {
        ingredient(fields, field, fields.value(field), action);
    }

    /** An item, or a group with an item and the way to compare it. */
    private void ingredient(Fields fields, String field, Object value, Consumer<Ingredient> action) {
        Fields part = fields.part(field, value);
        if (value instanceof List) {
            fields.problem(field, "must be an item, not a list");
        } else if (part == null) {
            if (value != null) {
                attempt(fields, field, () -> action.accept(items.ingredient(value.toString())));
            }
        } else {
            Object item = part.value("item");
            boolean[] exact = new boolean[1];
            part.choice("match", Match.class, match -> exact[0] = match == Match.EXACT);
            Object key = part.value("key");
            part.end("an ingredient");
            if (item == null) {
                part.problem("item", "is missing");
            } else if (exact[0] && key != null) {
                part.problem("key", "cannot be used with \"match: exact\"");
            } else if (key != null) {
                NamespacedKey parsed = NamespacedKey.fromString(key.toString());
                if (parsed == null || key.toString().indexOf(':') < 0) {
                    part.problem("key", "\"" + key + "\" is not a key such as \"myplugin:id\"");
                } else {
                    attempt(part, "item", () -> action.accept(Ingredient.byKey(one(item), parsed)));
                }
            } else {
                attempt(part, "item", () -> action.accept(
                        exact[0] ? Ingredient.exact(one(item)) : items.ingredient(item.toString())));
            }
        }
    }

    private ItemStack one(Object item) {
        return items.item(item.toString()).apply(null);
    }

    private void result(Fields fields, RecipeBuilder<?> builder) {
        Object value = fields.value("result");
        Fields part = fields.part("result");
        if (value instanceof List) {
            fields.problem("result", "must be an item, not a list");
        } else if (part == null) {
            if (value != null) {
                attempt(fields, "result", () -> result(builder, value.toString()));
            }
        } else {
            if (part.value("item") == null) {
                part.problem("item", "is missing");
            }
            part.text("item", item -> attempt(part, "item", () -> result(builder, item)));
            part.integer("amount", builder::amount);
            part.end("a result");
        }
    }

    private void result(RecipeBuilder<?> builder, String text) {
        Function<Player, ItemStack> item = items.item(text);
        // Reports an unknown item here, with its field
        item.apply(null);
        builder.result(item);
    }

    private static void attempt(Fields fields, String field, Runnable action) {
        try {
            action.run();
        } catch (NotReadyException e) {
            fields.waitFor(field, e);
        } catch (IllegalArgumentException e) {
            fields.problem(field, e.getMessage());
        }
    }

    private enum Match { SIMILAR, EXACT }
}
