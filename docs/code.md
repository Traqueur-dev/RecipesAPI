# Recipes in code

Create one `RecipesAPI` when your plugin is enabled, and keep it. Use it from the main thread.

```java
RecipesAPI recipes = new RecipesAPI(this, false);
```

The second argument is the debug mode: the log then tells why a recipe is accepted or refused.

## Builders

Each type of recipe has its builder. The name must be unique for your plugin: the key of the recipe is `myplugin:name`.

```java
recipes.shaped("two_by_two").pattern("SS", "SS").ingredient('S', Material.STONE).result(Material.STONE_BRICKS).register();

recipes.shapeless("flint").ingredient("gravel").ingredient("gravel").result("flint").amount(2).register();

recipes.smelting("leather").ingredient(Material.ROTTEN_FLESH).result(Material.LEATHER)
        .cookingTime(100).experience(0.5f).register();

recipes.stonecutting("sticks").ingredient("#planks").result(Material.STICK).amount(4).register();

recipes.smithing("emerald_sword").template(Material.FLINT).base(Material.IRON_SWORD).addition(Material.EMERALD)
        .result(Material.DIAMOND_SWORD).register();
```

| Builder | Its own methods |
|---|---|
| `shaped` | `pattern`, `ingredient(symbol, item)`, `group`, `category` |
| `shapeless` | `ingredient(item)`, once per item, up to 9; `group`, `category` |
| `smelting`, `blasting`, `smoking`, `campfire` | `ingredient`, `cookingTime`, `experience`, `group`, `category` |
| `stonecutting` | `ingredient`, `group` |
| `smithing` | `template`, `base`, `addition`, `keepBaseData` |

They all have `result`, `amount`, `priority`, `build` and `register`.

- An item is a `Material`, a text [as in the files](items.md), or for an ingredient an `Ingredient`.
- `result(ItemStack)` keeps the amount of the item, unless you call `amount`.
- `result(player -> item)` depends on the player. The player is null in a furnace or a crafter, and when the recipe is
  registered.
- The cooking time is in ticks. By default it is the one of the game: 200 in a furnace, 100 in a blast furnace or a
  smoker, 600 on a campfire.
- In a pattern, a space is an empty slot. The recipe works anywhere in the grid, and mirrored.
- The result of a smithing recipe keeps the enchantments, the name and the data of the base item, as in the game.
  `keepBaseData(false)` turns it off.

## Errors

You can call the methods in any order. `build()` and `register()` check everything, and throw a `RecipeException` with
all the problems at once:

```java
try {
    recipes.shaped("test").pattern("AB").ingredient('A', "stonne").register();
} catch (RecipeException e) {
    e.problems().forEach(problem -> getLogger().warning(problem.field() + ": " + problem.message()));
}
```

```
ingredients.A: no item is named "stonne"
result: is missing
ingredients.B: is missing, the pattern uses it
```

## Removing recipes

```java
CustomRecipe recipe = recipes.shapeless("test").ingredient(Material.DIRT).result(Material.DIAMOND).register();
recipes.unregister(recipe);
recipes.recipe("test");       // an Optional
recipes.recipes();            // all of them, the highest priority first
recipes.unregisterAll();      // when the plugin is disabled
```
