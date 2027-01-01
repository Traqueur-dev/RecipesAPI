# Changelog

All notable changes to RecipesAPI. Versions follow [semantic versioning](https://semver.org): a minor version adds features
without breaking existing code.

## 4.1.0 — Custom items in the recipe book

### Added

- `Ingredient.displayItem`: the item to show for an ingredient of your own. Existing ingredients work without it.

### Fixed

- On Paper 1.21.2 or later, the recipe book and the ghost items of the grid show the custom items, and no longer their
  material.
- On Paper, a click in the recipe book moves the items that the recipe really accepts. It could move an ordinary item, or
  another custom item of the same material, and never found a custom item that has a name.

## 4.0.1 — A larger item cache

### Changed

- The data of the last 256 items used are kept, instead of the last 16 read: large grids and busy servers read the same
  item less often.

## 4.0.0 — Every recipe checked, in every block

A rewrite of the library: a new API, a new file format, and the ingredients checked in every block. Nothing of 3.x works
without a change: [MIGRATING.md](https://github.com/Traqueur-dev/RecipesAPI/blob/v4.0.0/MIGRATING.md) lists everything.

### Added

- One builder per type of recipe. The calls work in any order, and every problem is reported at once.
- A new recipe file format. Items are written as in the game: `stone`, `#planks`, `paper[...]`, `nexo:ruby`.
- `RecipeLoader.load()` returns a report with the file, the field and the message of each problem.
- `Ingredient.byKey` compares one key of the persistent data only.
- `itemText` and `itemTextCommand` give the text of an item for a recipe file.
- The items of Nexo and CraftEngine.
- The recipes that use ItemsAdder, Nexo, Oraxen or CraftEngine wait for the items of these plugins, and are loaded
  again when they reload.
- The recipes come back after `/minecraft:reload` on Paper.
- Many recipes are added at once on Paper 26.3 or later.

### Changed

- The library is on Maven Central: `dev.traqueur.recipes:core`.
- A hook has three methods: `name`, `item` and `matches`.
- The key of a recipe is `plugin:name`, without its type.
- An ordinary ingredient refuses a custom item, and accepts a renamed, damaged or enchanted one.
- The result of a smithing recipe keeps the data of the base item.

### Fixed

- A shaped recipe works anywhere in the grid, in the inventory, and mirrored.
- A shapeless recipe no longer depends on the order of the items.
- The highest priority wins. It was the opposite.
- Two recipes with different custom items of the same material both work, and vanilla recipes are no longer hidden.
- Blast furnaces, smokers, campfires, crafters and stonecutters no longer accept an ordinary item in place of a custom one.
- A furnace recipe no longer blocks the other recipes that have the same result, and refused items no longer burn fuel.
- Two plugins that use the library no longer break each other.
- Arrays and containers of the persistent data are compared.
- A wrong file, a duplicate name or overlapping folders no longer stop the loading.
- The library works when the computer is in Turkish.

### Removed

- Items in Base64.
- The update check, which blocked the server when it started.

## 4.0.0-rc1 — Release candidate

The first release candidate of 4.0.0. The items of CraftEngine came after it.
