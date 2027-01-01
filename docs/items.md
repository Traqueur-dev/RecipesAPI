# Items and ingredients

## Writing an item

| Item | Text |
|---|---|
| A material | `stone` |
| A tag, for an ingredient only | `#planks` |
| The item of a plugin | `nexo:my_item`, see [Items of other plugins](hooks.md) |
| Any other item | as in the `/give` command: `paper[custom_model_data={floats:[1f]}]` |

The same texts work in the files and in the builders. `recipes.ingredient("#planks")` gives an `Ingredient`.

## Getting the text of an item

Nobody writes a complex item by hand. The library has a command that gives the text of the item in hand, ready to paste
in a file. You choose its name and its permission in your `plugin.yml`:

```java
getCommand("itemtext").setExecutor(recipes.itemTextCommand());
```

`recipes.itemText(item)` does the same in code.

The text is the one of the game, and Mojang changes it from time to time: since 1.21.5 for example, a name is no longer
written in JSON. After an update of the server, check the items that have a name or a lore. The item of a
[hook](hooks.md) does not have this problem.

## Comparing items

| In code | In a file | Accepts |
|---|---|---|
| `Ingredient.of(material)` | `stone` | ordinary items of this material |
| `Ingredient.of(tag)` | `"#planks"` | ordinary items of this tag |
| `Ingredient.of(item)` | `"paper[...]"` | items that have at least the same data |
| `Ingredient.exact(item)` | `match: exact` | identical items only |
| `Ingredient.byKey(item, key)` | `key: "myplugin:id"` | items with the same value for this key |

- An **ordinary** item can be renamed, damaged or enchanted. An item with persistent data, custom data, a custom model
  data or an item model is a **custom** item: an ordinary ingredient refuses it, so that nobody loses a custom item in a
  recipe by mistake.
- With `Ingredient.of(item)`, the damage is ignored.
- For the items of your plugin, prefer `byKey`: you can change their name and their lore later, the old items still work.

## Your own check

`Ingredient` is an interface:

```java
public record AnyPotion() implements Ingredient {

    @Override
    public boolean matches(ItemStack item) {
        return item.getItemMeta() instanceof PotionMeta;
    }

    @Override
    public RecipeChoice choice() {
        return new RecipeChoice.MaterialChoice(Material.POTION, Material.SPLASH_POTION);
    }
}
```

`choice()` is what the server knows of it. It must accept every item that `matches` accepts.

To show a custom item in the recipe book, give it in `displayItem()`. It is only shown, never compared. Without it, the book
shows the materials of `choice()`.
