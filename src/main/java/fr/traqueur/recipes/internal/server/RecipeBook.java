package fr.traqueur.recipes.internal.server;

import fr.traqueur.recipes.api.CustomRecipe;
import org.bukkit.entity.Player;

import java.lang.reflect.InvocationTargetException;

/**
 * Shows the custom items of our recipes in the recipe book, where the server only shows their materials. When the
 * server is not as expected, the book stays as the server makes it.
 */
public final class RecipeBook {

    private final RecipeRegistry registry;
    /** Null when the server is not as expected. */
    private RecipeDisplays displays;

    RecipeBook(RecipeRegistry registry) {
        this.registry = registry;
        try {
            this.displays = new RecipeDisplays(registry.plugin().getServer());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            registry.debug("The recipe book cannot show custom items on this server: %s", e);
        }
    }

    /**
     * The server forgets our items each time a plugin adds or removes a recipe, and when it reloads. It has no event for
     * it: one field is compared on every tick, and the rest is only done after a change.
     */
    void keepUpToDate() {
        if (displays != null) {
            registry.plugin().getServer().getScheduler().runTaskTimer(registry.plugin(), this::update, 0, 1);
        }
    }

    private void update() {
        if (displays == null) {
            return;
        }
        try {
            if (displays.isOutdated() && displays.show(registry.all())) {
                // The players who are there already have the book as the server made it
                displays.resend();
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            giveUp(e);
        }
    }

    /**
     * Shows the items of a recipe in the grid the player looks at.
     *
     * @return false when it cannot be done
     */
    public boolean showGhost(Player player, CustomRecipe recipe) {
        if (displays == null) {
            return false;
        }
        try {
            return displays.sendGhost(player, recipe.key());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            giveUp(e);
            return false;
        }
    }

    private void giveUp(Throwable error) {
        displays = null;
        Throwable cause = error instanceof InvocationTargetException && error.getCause() != null ? error.getCause() : error;
        registry.plugin().getLogger().warning("The recipe book shows ordinary items in place of the custom ones: " + cause);
    }
}
