# RecipesAPI

[![Maven Central](https://img.shields.io/maven-central/v/dev.traqueur.recipes/core?label=Maven%20Central)](https://central.sonatype.com/artifact/dev.traqueur.recipes/core)
[![CI](https://github.com/Traqueur-dev/RecipesAPI/actions/workflows/ci.yml/badge.svg)](https://github.com/Traqueur-dev/RecipesAPI/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
![Java 21+](https://img.shields.io/badge/Java-21%2B-orange)
![Minecraft 1.21+](https://img.shields.io/badge/Minecraft-1.21%2B-green)

**Custom recipes for Spigot and Paper plugins, in code or in YAML, with your own items as ingredients.**

https://github.com/user-attachments/assets/84c96040-4ac4-402c-be20-21b3ca6d3884

The server only looks at the material of an ingredient. RecipesAPI checks the whole item: your magic paper works in the
recipe, an ordinary paper does not. It does so in the crafting table, the crafter, every furnace, the campfire, the
stonecutter and the smithing table.

## Installation

RecipesAPI is on Maven Central. It needs Java 21 and Minecraft 1.21 or later, and brings no other dependency.

Gradle (Kotlin DSL), with the [Shadow](https://gradleup.com/shadow/) plugin:

```kotlin
dependencies {
    implementation("dev.traqueur.recipes:core:4.0.1")
}

tasks.shadowJar {
    relocate("fr.traqueur.recipes", "my.plugin.libs.recipes")
}
```

Maven:

```xml
<dependency>
    <groupId>dev.traqueur.recipes</groupId>
    <artifactId>core</artifactId>
    <version>4.0.1</version>
</dependency>
```

Always relocate it: two plugins can then use two versions. Upgrading from 3.x? See [MIGRATING.md](MIGRATING.md).

## Example

```java
public final class MyPlugin extends JavaPlugin {

    private RecipesAPI recipes;

    @Override
    public void onEnable() {
        recipes = new RecipesAPI(this, false);

        // A recipe in code
        NamespacedKey id = new NamespacedKey(this, "id");
        ItemStack magicPaper = new ItemStack(Material.PAPER);
        ItemMeta meta = magicPaper.getItemMeta();
        meta.setDisplayName("Magic paper");
        meta.getPersistentDataContainer().set(id, PersistentDataType.STRING, "magic_paper");
        magicPaper.setItemMeta(meta);

        recipes.shaped("magic_book")
                .pattern("PP", "PL")
                .ingredient('P', Ingredient.byKey(magicPaper, id))
                .ingredient('L', Material.LEATHER)
                .result(Material.ENCHANTED_BOOK)
                .register();

        // The recipes of the folder plugins/MyPlugin/recipes
        LoadReport report = recipes.createLoader().addFolder("recipes").load();
        if (!report.isSuccess()) {
            getLogger().warning(report.failures().size() + " problems in the recipes");
        }
    }

    @Override
    public void onDisable() {
        recipes.unregisterAll();
    }
}
```

A file of this folder, `recipes/lucky_diamond.yml`:

```yaml
type: shapeless
ingredients:
  - "#planks"
  - gold_ingot
result: diamond
```

When a file is wrong, the log says where:

```
Recipe not loaded, recipes/lucky_diamond.yml: ingredients.2: no item is named "gold_ingott"
```

## Documentation

- [Recipes in code](docs/code.md): the builders, the options of each type, the errors
- [Recipe files](docs/files.md): the YAML format, field by field
- [Items and ingredients](docs/items.md): how to write an item, how items are compared
- [Items of other plugins](docs/hooks.md): ItemsAdder, Nexo, Oraxen, CraftEngine, and your own items
- [How recipes are chosen](docs/behaviour.md): priorities, vanilla recipes, each block, known limits

## Contributing

Issues and pull requests are welcome. `./gradlew build` runs the tests and checks the Javadoc.
`./gradlew :test-plugin:runServer` starts a Paper server with an example plugin. Work happens on branches opened against
`develop`; releases are merged into `main` and published from a tag.

## License

[MIT](LICENSE)
