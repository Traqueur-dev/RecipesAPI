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

## Recipe book

On Paper 1.21.2 or later, the recipe book shows your custom items. They are only shown: the items are still checked as
written above, so a renamed item, or one with more data, still works.

A click on a recipe moves the items that its ingredients accept. When some are missing, nothing is moved and the recipe is
shown in the grid. As in the game, an ordinary item that is renamed, enchanted or damaged is never moved by a click.

The book marks a recipe as possible from the materials only: this part is decided by the game of the player.

## Server reload

On Paper, `/minecraft:reload` removes the recipes of every plugin. RecipesAPI adds them again. Spigot has no event for it:
reload your plugin after this command.

## Known limits

- **Furnaces compare the output slot with the recipe that the server picked.** When two recipes use the same material but
  give different items, a furnace can wait until its output slot is empty.
- **On Spigot, the recipe book only knows materials.** It shows an ordinary item in place of a custom one, and can fill the
  grid with it. There is then no result. Paper 1.21 and 1.21.1 show the ordinary item too.
- **Armor trims, brewing and villager trades** are not covered.
- **Folia** is not supported.
