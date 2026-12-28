# Items of other plugins

## ItemsAdder, Nexo, Oraxen and CraftEngine

They work without any code: write `itemsadder:namespace:id`, `nexo:id`, `oraxen:id` or `craftengine:namespace:id`.

```yaml
type: shapeless
ingredients:
  - nexo:ruby
result: itemsadder:mypack:ruby_block
```

Two things to do:

- add them to `softdepend` in your `plugin.yml`;
- put RecipesAPI in the jar of your plugin. When the server downloads it (`libraries` in `plugin.yml`), it cannot reach the
  classes of the other plugins.

These plugins load their items after the server has started. The files that use them are in `report.waiting()`, and they
are loaded as soon as the items are there, then again each time the plugin reloads its items. A recipe registered in code
does not wait: register it after the event of the plugin, or put it in a file.

## Your own items

Register a hook before loading the recipes:

```java
recipes.registerHook(new Hook() {

    @Override
    public String name() {
        return "myplugin";
    }

    @Override
    public ItemStack item(String id, Player player) {
        return items.create(id); // null when this id does not exist
    }

    @Override
    public boolean matches(String id, ItemStack item) {
        return id.equals(items.idOf(item));
    }
});
```

Then write `myplugin:my_item` in the recipes.

- `player` is the player who crafts. It is null in a furnace or a crafter, and when the recipes are loaded.
- `matches` is called each time a grid changes. Read an identifier in the persistent data, do not build the item again.
- The id is everything after the first colon, so it can have colons too.
- A hook with the name `nexo`, `itemsadder`, `oraxen` or `craftengine` replaces the one of the library.
