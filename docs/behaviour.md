# How recipes are chosen

The server picks a recipe from the materials only. RecipesAPI then looks at the real items:

1. Among your recipes, the one with the highest `priority` whose ingredients all match gives the result. With the same
   priority, the first one added wins.
2. If none matches, the vanilla recipe made of the same materials gives its result. A custom recipe never breaks a
   vanilla one.
3. A custom item that one of your recipes uses is never consumed by such a vanilla recipe.

Two recipes can use different custom items of the same material: both work.

## Each block

| Block | When the item is not the right one |
|---|---|
| Crafting table, inventory | there is no result |
| Crafter | it does not craft |
| Furnace, blast furnace, smoker | it does not cook, and no fuel is burnt |
| Campfire | the item is given back at the end |
| Stonecutter | the result is shown, but it cannot be taken |
| Smithing table | there is no result |

## Server reload

On Paper, `/minecraft:reload` removes the recipes of every plugin. RecipesAPI adds them again. Spigot has no event for it:
reload your plugin after this command.

## Known limits

- **Furnaces compare the output slot with the recipe that the server picked.** When two recipes use the same material but
  give different items, a furnace can wait until its output slot is empty.
- **The recipe book only knows materials.** It shows an ordinary item in place of a custom one, and can fill the grid with
  it. There is then no result.
- **Armor trims, brewing and villager trades** are not covered.
- **Folia** is not supported.
