# Recipe files

One file is one recipe. The name of the file is the name of the recipe: only `a-z`, `0-9`, `_`, `-` and `.`.

```java
RecipeLoader loader = recipes.createLoader().addFolder("recipes");
LoadReport report = loader.load();
```

- `addFolder` reads the folder and its subfolders. When the folder does not exist, it is created with the files that your
  jar has at the same path.
- `addFile` reads one file, copied from your jar when it does not exist.
- `loader.reload()` reads the files again. It only touches the recipes of this loader.
- `report.loaded()` has the recipes, `report.failures()` the file, the field and the message of each problem, and
  `report.waiting()` the files that wait for [another plugin](hooks.md). The log has them too.

A wrong file never stops the others. When two files have the same name, the first one is kept, in alphabetical order.

## Format

Put quotes around a text that has `#`, `:`, `[` or `{`.

### Shaped

```yaml
type: shaped
pattern:
  - "PPP"
  - "PSP"
  - "PPP"
ingredients:
  P: "#planks"
  S: stone
result:
  item: diamond
  amount: 2
```

### Shapeless

```yaml
type: shapeless
ingredients:
  - gravel
  - gravel
result: flint
```

### Smelting, blasting, smoking, campfire

```yaml
type: smelting
ingredient: rotten_flesh
result: leather
cooking-time: 100
experience: 0.5
```

### Stonecutting

```yaml
type: stonecutting
ingredient: "#planks"
result:
  item: stick
  amount: 4
```

### Smithing

```yaml
type: smithing
template: flint
base: iron_sword
addition: emerald
result: diamond_sword
```

## Fields

| Field | Types | Default |
|---|---|---|
| `type` | all | required |
| `result` | all: an item, or `item` and `amount` | required |
| `priority` | all: [the highest one wins](behaviour.md) | 0 |
| `pattern` | `shaped`: 1 to 3 rows of 1 to 3 symbols, a space being an empty slot | required |
| `ingredients` | `shaped`: an item for each symbol; `shapeless`: a list of 1 to 9 items | required |
| `ingredient` | cooking types and `stonecutting` | required |
| `template`, `base`, `addition` | `smithing` | required |
| `keep-base-data` | `smithing`: the result keeps the enchantments and data of the base | `true` |
| `cooking-time` | cooking types, in ticks | 200, 100 or 600, as in the game |
| `experience` | cooking types | 0 |
| `group` | all but `smithing`: groups recipes in the recipe book | none |
| `category` | crafting: `building`, `redstone`, `equipment`, `misc`; cooking: `food`, `blocks`, `misc` | `misc` |

A field that does not exist for the type is an error, so that a typo is never ignored.

## Ingredients with options

An ingredient can be a text, or a group:

```yaml
type: shapeless
ingredients:
  - item: "paper[custom_data={level:3}]"
    match: exact
result: diamond
```

| Option | Meaning |
|---|---|
| `match: similar` | the default: the item has at least what is written |
| `match: exact` | the item is identical |
| `key: "myplugin:id"` | only the value of this key of the persistent data is compared |

[Items and ingredients](items.md) explains them.
