# Migrating to RecipesAPI 4.0

4.0 changes everything at once: the coordinates, the API, the recipe files and the keys of the recipes. Nothing of 3.x
works without a change.

## Dependency

| Before | After |
|---|---|
| repository `https://jitpack.io` or `https://repo.groupez.dev/releases` | Maven Central |
| `com.github.Traqueur-dev:RecipesAPI:3.2.1` or `fr.traqueur:recipesapi:3.2.1` | `dev.traqueur.recipes:core:4.0.1` |

The Java package is still `fr.traqueur.recipes`: your relocation does not change.

## Recipe files

| Before | After |
|---|---|
| `type: CRAFTING_SHAPED` | `type: shaped` |
| `type: CRAFTING_SHAPELESS` | `type: shapeless` |
| `type: CAMPFIRE_COOKING` | `type: campfire` |
| `type: STONE_CUTTING` | `type: stonecutting` |
| `type: SMITHING_TRANSFORM` | `type: smithing` |
| `material:stone`, `item:stone` | `stone` |
| `tag:planks` | `"#planks"` |
| `base64:...` | the text of the item, see below |
| a list of `item` and `sign` | shaped: `ingredients: {H: stone}` |
| a list of `item` | shapeless: `ingredients: [stone, dirt]` |
| a list with one `item` | cooking and stonecutting: `ingredient: stone` |
| a list with three `item` | smithing: `template`, `base`, `addition` |
| `strict: true` | `match: exact` |

Before:

```yaml
type: CRAFTING_SHAPED
category: MISC
pattern:
  - "HH"
  - "HH"
ingredients:
  - item: "myplugin:honey"
    sign: H
result:
  item: "material:honey_block"
  amount: 1
```

After:

```yaml
type: shaped
pattern: ["HH", "HH"]
ingredients:
  H: "myplugin:honey"
result: honey_block
```

An unknown field is now an error. A file of 3.x is refused with a message, the others are still loaded.

### Base64 items

There is no reader for them any more. Before you update, craft or give yourself these items and keep them in a chest. Once
your plugin is on 4.0, hold each of them and use the
[item text command](docs/items.md#getting-the-text-of-an-item): it gives the text to write in the file.

For the items of a plugin, use its [hook](docs/hooks.md) instead of a copy of the item.

## Code

| Before | After |
|---|---|
| `new RecipeBuilder().setType(RecipeType.CRAFTING_SHAPED).setName("x")` | `api.shaped("x")` |
| `new RecipeBuilder().setType(RecipeType.SMELTING).setName("x")` | `api.smelting("x")`, and so on for each type |
| `.setPattern(...)` | `.pattern(...)` |
| `.addIngredient(Material.STONE, 'S')` | `.ingredient('S', Material.STONE)` |
| `.addIngredient(item)` | `.ingredient(Ingredient.of(item))` |
| `.addIngredient(item, true)` | `.ingredient(Ingredient.exact(item))` |
| `.setResult(item).setAmount(2)` | `.result(item).amount(2)` |
| `.setCookingTime(100).setExperience(1)` | `.cookingTime(100).experience(1)` |
| `.build()` then `api.addRecipe(recipe)` | `.register()` |
| `ItemRecipe` | `CustomRecipe` |
| `api.removeRecipe(recipe)` | `api.unregister(recipe)` |
| `api.unregisterRecipes()` | `api.unregisterAll()` |
| `api.getRecipes()` | `api.recipes()`, which cannot be modified |
| `int count = loader.load()` | `loader.load().loaded().size()` |
| `Hook.addHook(hook)` | `api.registerHook(hook)`, for each `RecipesAPI` |
| `class X extends Ingredient` | `class X implements Ingredient` |
| `Ingredient.isSimilar(item)` | `Ingredient.matches(item)` |
| `Ingredient.of(item, true)` | `Ingredient.exact(item)` |
| `Ingredient.ofHook("Nexo", "ruby")` | `api.ingredient("nexo:ruby")` |
| `Util.fromItemStack(item)` | `api.itemText(item)` |

`Util`, `RecipeConfiguration`, `Updater` and `RecipeType.registerPlugin` are gone.

### Hooks

Before:

```java
public class MyHook implements Hook {
    public String getPluginName() { return "MyPlugin"; }
    public Ingredient getIngredient(String data, Character sign) { return new MyIngredient(data, sign); }
    public ItemStack getItemStack(Player player, String data) { return items.create(data); }
}
```

After, without any ingredient class:

```java
public class MyHook implements Hook {
    public String name() { return "myplugin"; }
    public ItemStack item(String id, Player player) { return items.create(id); }
    public boolean matches(String id, ItemStack item) { return id.equals(items.idOf(item)); }
}
```

An unknown id gives `null`: the loader reports the file.

## What behaves in another way

- **Keys** are `myplugin:name`, not `myplugin:crafting_shaped_name`. The recipes that players had unlocked in their recipe
  book are locked again. Two recipes of different types cannot have the same name any more.
- **Priorities** work: the highest one wins. In 3.x, the last recipe added won.
- **An ordinary ingredient refuses a custom item**, and accepts a renamed, damaged or enchanted one.
- **Smithing keeps the data of the base item.** Use `keepBaseData(false)` for the old behaviour.
- **Every cooking block, the crafter and the stonecutter** now check custom items.
