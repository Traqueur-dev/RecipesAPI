package fr.traqueur.recipes.internal.server;

import fr.traqueur.recipes.api.CustomRecipe;
import fr.traqueur.recipes.api.Ingredient;
import fr.traqueur.recipes.api.RecipeType;
import fr.traqueur.recipes.internal.match.ShapedPattern;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/**
 * What the server tells the players about its recipes, since Minecraft 1.21.2: the recipe book and the ghost items of a
 * grid are both read from there. The server fills it from the choices of the recipes, which are only materials for
 * ours. The custom items are put in their place, and the recipes themselves are not changed.
 * <p>
 * None of it is in the API of Bukkit. The constructor fails when the server is not as expected.
 */
final class RecipeDisplays {

    private static final String DISPLAYS = "net.minecraft.world.item.crafting.display.";

    private final Server server;
    private final Method resend;
    private final Object minecraft;
    private final Method manager;
    /** A list of displays, whose index is the number the players know. */
    private final Field all;
    /** The same displays, by recipe. */
    private final Field byRecipe;
    /** Gives the key of a recipe from its id. */
    private final Method toKey;
    private final Class<?> slotType;
    private final Constructor<?> itemSlot;
    private final Method toServerItem;
    /** What an item slot holds instead of an item in recent versions, null before. */
    private final Method toTemplate;
    private final Constructor<?> ghostPacket;
    private final Class<?> packetType;
    /** The list of the last time: the server creates another one each time its recipes change. */
    private Object seen;

    RecipeDisplays(Server server) throws ReflectiveOperationException {
        ClassLoader loader = server.getClass().getClassLoader();
        this.server = server;
        this.resend = server.getClass().getMethod("updateRecipes");
        this.minecraft = server.getClass().getMethod("getServer").invoke(server);
        this.manager = minecraft.getClass().getMethod("getRecipeManager");
        this.all = field("allDisplays");
        this.byRecipe = field("recipeToDisplay");
        this.toKey = toKey(Class.forName("net.minecraft.resources.ResourceKey", false, loader));
        this.slotType = Class.forName(DISPLAYS + "SlotDisplay", false, loader);
        this.itemSlot = Class.forName(DISPLAYS + "SlotDisplay$ItemStackSlotDisplay", false, loader).getConstructors()[0];
        this.toServerItem = Class.forName(server.getClass().getPackageName() + ".inventory.CraftItemStack", false, loader)
                .getMethod("asNMSCopy", ItemStack.class);
        Class<?> held = itemSlot.getParameterTypes()[0], item = toServerItem.getReturnType();
        this.toTemplate = held == item ? null : held.getMethod("fromNonEmptyStack", item);
        this.packetType = Class.forName("net.minecraft.network.protocol.Packet", false, loader);
        this.ghostPacket = Class.forName("net.minecraft.network.protocol.game.ClientboundPlaceGhostRecipePacket", false, loader)
                .getConstructor(int.class, Class.forName(DISPLAYS + "RecipeDisplay", false, loader));
    }

    private Field field(String name) throws ReflectiveOperationException {
        Field field = manager.getReturnType().getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static Method toKey(Class<?> type) throws NoSuchMethodException {
        try {
            return type.getMethod("identifier");
        } catch (NoSuchMethodException e) {
            // Before Minecraft 1.21.11
            return type.getMethod("location");
        }
    }

    /**
     * @return whether the server has prepared its recipes again since the last {@link #show}
     */
    boolean isOutdated() throws ReflectiveOperationException {
        return all.get(manager.invoke(minecraft)) != seen;
    }

    /**
     * Puts the custom items in the displays of these recipes.
     *
     * @return whether something has changed
     */
    boolean show(Collection<CustomRecipe> recipes) throws ReflectiveOperationException {
        Object current = manager.invoke(minecraft);
        List<Object> displays = list(all.get(current));
        seen = displays;
        Map<String, CustomRecipe> ours = recipes.stream()
                .filter(recipe -> recipe.ingredients().stream().anyMatch(Ingredient::isCustom))
                .collect(Collectors.toMap(recipe -> recipe.key().toString(), Function.identity()));
        boolean changed = false;
        for (int i = 0; i < displays.size() && !ours.isEmpty(); i++) {
            Object info = displays.get(i);
            CustomRecipe recipe = ours.get(key(info));
            if (recipe == null) {
                continue;
            }
            Object entry = part(info, "display"), display = part(entry, "display");
            Object shown = withItems(display, recipe);
            Object shownEntry = copy(entry, value -> value == display ? shown : value);
            Object shownInfo = copy(info, value -> value == entry ? shownEntry : value);
            displays.set(i, shownInfo);
            list(((Map<?, ?>) byRecipe.get(current)).get(recipeId(info))).replaceAll(other -> other == info ? shownInfo : other);
            changed = true;
        }
        return changed;
    }

    /**
     * Sends the recipe book again to the players who are there.
     */
    void resend() throws ReflectiveOperationException {
        if (!server.getOnlinePlayers().isEmpty()) {
            resend.invoke(server);
        }
    }

    /**
     * Shows a recipe in the grid the player looks at, as the server does when the player does not have the items.
     *
     * @return false when the recipe has no display
     */
    boolean sendGhost(Player player, NamespacedKey recipe) throws ReflectiveOperationException {
        for (Object info : list(all.get(manager.invoke(minecraft)))) {
            if (key(info).equals(recipe.toString())) {
                Object handle = player.getClass().getMethod("getHandle").invoke(player);
                Object menu = handle.getClass().getField("containerMenu").get(handle);
                Object connection = handle.getClass().getField("connection").get(handle);
                Object packet = ghostPacket.newInstance(menu.getClass().getField("containerId").getInt(menu),
                        part(part(info, "display"), "display"));
                connection.getClass().getMethod("send", packetType).invoke(connection, packet);
                return true;
            }
        }
        return false;
    }

    /** Every display has its ingredients first, in the order of the recipe, then the result and the block. */
    private Object withItems(Object display, CustomRecipe recipe) throws ReflectiveOperationException {
        List<Ingredient> ingredients = recipe.type() == RecipeType.SHAPED
                ? ShapedPattern.of(recipe.pattern(), recipe.symbols()::get).cells() : recipe.ingredients();
        List<Object> slots = new ArrayList<>();
        for (Ingredient ingredient : ingredients) {
            slots.add(ingredient == null ? null : itemSlot(ingredient));
        }
        int[] next = {0};
        return copy(display, value -> {
            if (value instanceof List<?> values) {
                if (values.size() != slots.size()) {
                    throw new IllegalStateException(recipe.key() + " is shown with " + values.size() + " slots, not " + slots.size());
                }
                List<Object> shown = new ArrayList<>(values);
                for (Object slot : slots) {
                    if (slot != null) {
                        shown.set(next[0], slot);
                    }
                    next[0]++;
                }
                return List.copyOf(shown);
            }
            if (!slotType.isInstance(value) || next[0] >= slots.size()) {
                return value;
            }
            Object slot = slots.get(next[0]++);
            return slot == null ? value : slot;
        });
    }

    /**
     * @return null to keep what the server shows
     */
    private Object itemSlot(Ingredient ingredient) throws ReflectiveOperationException {
        ItemStack item;
        try {
            item = ingredient.displayItem();
        } catch (RuntimeException | LinkageError e) {
            // The plugin that gives this item has a problem: the other items can still be shown
            return null;
        }
        if (item == null || item.getType().isAir()) {
            return null;
        }
        ItemStack one = item.clone();
        one.setAmount(1);
        Object held = toServerItem.invoke(null, one);
        return itemSlot.newInstance(toTemplate == null ? held : toTemplate.invoke(null, held));
    }

    private Object recipeId(Object info) throws ReflectiveOperationException {
        return part(part(info, "parent"), "id");
    }

    private String key(Object info) throws ReflectiveOperationException {
        return toKey.invoke(recipeId(info)).toString();
    }

    @SuppressWarnings("unchecked")
    private static List<Object> list(Object value) {
        return (List<Object>) value;
    }

    private static Object part(Object record, String name) throws ReflectiveOperationException {
        Method accessor = record.getClass().getMethod(name);
        accessor.setAccessible(true);
        return accessor.invoke(record);
    }

    /**
     * @return the same record, with its values changed in their order
     */
    private static Object copy(Object record, UnaryOperator<Object> change) throws ReflectiveOperationException {
        RecordComponent[] components = record.getClass().getRecordComponents();
        Class<?>[] types = new Class<?>[components.length];
        Object[] values = new Object[components.length];
        for (int i = 0; i < components.length; i++) {
            types[i] = components[i].getType();
            values[i] = change.apply(part(record, components[i].getName()));
        }
        Constructor<?> constructor = record.getClass().getDeclaredConstructor(types);
        constructor.setAccessible(true);
        return constructor.newInstance(values);
    }
}
