package fr.traqueur.recipes.internal.server;

import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.inventory.Recipe;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Adds and removes many recipes. Recent versions of Paper do it at once: one by one, the server prepares all its
 * recipes again each time.
 */
final class ServerRecipes {

    private final Server server;
    private final Method add;
    private final Method remove;

    ServerRecipes(Server server) {
        this.server = server;
        this.add = method("addRecipes");
        this.remove = method("removeRecipes");
    }

    /**
     * @return false when nothing was added, because the server cannot do it at once or refused one of them
     */
    boolean addAtOnce(List<Recipe> recipes) {
        return recipes.size() > 1 && call(add, recipes);
    }

    void remove(List<NamespacedKey> keys) {
        if (keys.size() < 2 || !call(remove, keys)) {
            keys.forEach(server::removeRecipe);
        }
    }

    private boolean call(Method method, List<?> argument) {
        if (method == null) {
            return false;
        }
        try {
            method.invoke(server, argument);
            return true;
        } catch (IllegalAccessException | InvocationTargetException e) {
            return false;
        }
    }

    private static Method method(String name) {
        try {
            return Server.class.getMethod(name, Iterable.class);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }
}
