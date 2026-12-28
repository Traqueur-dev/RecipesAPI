package fr.traqueur.recipes.api;

import fr.traqueur.recipes.internal.hook.Hooks;
import fr.traqueur.recipes.internal.item.ItemParser;
import fr.traqueur.recipes.internal.item.ItemTextCommand;
import fr.traqueur.recipes.internal.server.RecipeRegistry;
import org.bukkit.command.CommandExecutor;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * The entry point of the library. A plugin creates one when it is enabled, and keeps it. It must be used from the main
 * thread.
 *
 * <pre>{@code
 * RecipesAPI api = new RecipesAPI(this, false);
 * api.shaped("diamond_from_dirt")
 *         .pattern("DD", "DD")
 *         .ingredient('D', Material.DIRT)
 *         .result(Material.DIAMOND)
 *         .register();
 * }</pre>
 */
public final class RecipesAPI {

    private final RecipeRegistry registry;
    private final Hooks hooks;
    private final ItemParser items;

    /**
     * Creates the library for a plugin.
     *
     * @param plugin the plugin that owns the recipes
     * @param debug  whether to log why a recipe is accepted or refused
     */
    public RecipesAPI(@NotNull Plugin plugin, boolean debug) {
        this.registry = new RecipeRegistry(plugin, debug);
        this.hooks = new Hooks(plugin);
        this.items = new ItemParser(hooks);
        registry.listen();
    }

    /**
     * Starts a recipe of the crafting table, with a pattern.
     *
     * @param name the name of the recipe, unique for the plugin
     * @return the builder
     */
    public @NotNull ShapedBuilder shaped(@NotNull String name) {
        return new ShapedBuilder(this, name);
    }

    /**
     * Starts a recipe of the crafting table, in any order.
     *
     * @param name the name of the recipe, unique for the plugin
     * @return the builder
     */
    public @NotNull ShapelessBuilder shapeless(@NotNull String name) {
        return new ShapelessBuilder(this, name);
    }

    /**
     * Starts a recipe of the furnace.
     *
     * @param name the name of the recipe, unique for the plugin
     * @return the builder
     */
    public @NotNull CookingBuilder smelting(@NotNull String name) {
        return new CookingBuilder(this, RecipeType.SMELTING, name);
    }

    /**
     * Starts a recipe of the blast furnace.
     *
     * @param name the name of the recipe, unique for the plugin
     * @return the builder
     */
    public @NotNull CookingBuilder blasting(@NotNull String name) {
        return new CookingBuilder(this, RecipeType.BLASTING, name);
    }

    /**
     * Starts a recipe of the smoker.
     *
     * @param name the name of the recipe, unique for the plugin
     * @return the builder
     */
    public @NotNull CookingBuilder smoking(@NotNull String name) {
        return new CookingBuilder(this, RecipeType.SMOKING, name);
    }

    /**
     * Starts a recipe of the campfire.
     *
     * @param name the name of the recipe, unique for the plugin
     * @return the builder
     */
    public @NotNull CookingBuilder campfire(@NotNull String name) {
        return new CookingBuilder(this, RecipeType.CAMPFIRE, name);
    }

    /**
     * Starts a recipe of the stonecutter.
     *
     * @param name the name of the recipe, unique for the plugin
     * @return the builder
     */
    public @NotNull StonecuttingBuilder stonecutting(@NotNull String name) {
        return new StonecuttingBuilder(this, name);
    }

    /**
     * Starts a recipe of the smithing table.
     *
     * @param name the name of the recipe, unique for the plugin
     * @return the builder
     */
    public @NotNull SmithingBuilder smithing(@NotNull String name) {
        return new SmithingBuilder(this, name);
    }

    /**
     * Reads an ingredient from a text, as in a recipe file: {@code stone}, {@code #planks} for a tag,
     * {@code nexo:my_item} for the item of a plugin, or an item as the {@code /give} command writes it:
     * {@code paper[custom_model_data={floats:[1f]}]}.
     *
     * @param text the text of the item
     * @return the ingredient
     * @throws IllegalArgumentException when no item has this text
     */
    public @NotNull Ingredient ingredient(@NotNull String text) {
        return items.ingredient(text);
    }

    /**
     * Writes an item as a text for a recipe file, such as {@code paper[minecraft:custom_model_data={floats:[1.0f]}]}.
     *
     * @param item the item, whose amount is ignored
     * @return the text, that {@link #ingredient(String)} can read
     */
    public @NotNull String itemText(@NotNull ItemStack item) {
        return ItemParser.text(item);
    }

    /**
     * Creates a command that gives the text of the item in hand, ready to be copied into a recipe file. The plugin
     * chooses the name of the command and its permission.
     *
     * @return what to give to {@code PluginCommand#setExecutor}
     */
    public @NotNull CommandExecutor itemTextCommand() {
        return new ItemTextCommand();
    }

    /**
     * Makes the items of a plugin usable in recipes, as {@code name:id}. It must be done before the recipes that use
     * them are loaded. The hooks of ItemsAdder, Nexo, Oraxen and CraftEngine are already there.
     *
     * @param hook the hook, which replaces the one of the same name
     */
    public void registerHook(@NotNull Hook hook) {
        hooks.add(hook);
    }

    /**
     * Creates a loader of recipe files.
     *
     * @return the loader
     */
    public @NotNull RecipeLoader createLoader() {
        return new RecipeLoader(this);
    }

    /**
     * Adds a recipe to the server.
     *
     * @param recipe the recipe
     * @throws IllegalArgumentException when a recipe has the same name, or when the server refuses it
     */
    public void register(@NotNull CustomRecipe recipe) {
        registry.add(List.of(recipe)).values().forEach(reason -> {
            throw new IllegalArgumentException(reason);
        });
    }

    /**
     * Removes a recipe from the server. Does nothing when it is not there.
     *
     * @param recipe the recipe
     */
    public void unregister(@NotNull CustomRecipe recipe) {
        registry.remove(List.of(recipe));
    }

    /**
     * Removes all the recipes of this instance from the server.
     */
    public void unregisterAll() {
        registry.remove(registry.all());
    }

    /**
     * Lists the recipes, the highest priority first.
     *
     * @return the recipes, in a list that cannot be changed
     */
    public @NotNull List<CustomRecipe> recipes() {
        return registry.all();
    }

    /**
     * Finds a recipe.
     *
     * @param name the name of the recipe
     * @return the recipe
     */
    public @NotNull Optional<CustomRecipe> recipe(@NotNull String name) {
        return registry.all().stream().filter(recipe -> recipe.name().equals(name)).findFirst();
    }

    Plugin plugin() {
        return registry.plugin();
    }

    Hooks hooks() {
        return hooks;
    }

    ItemParser items() {
        return items;
    }

    RecipeRegistry registry() {
        return registry;
    }
}
