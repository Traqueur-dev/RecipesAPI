package fr.traqueur.recipes.internal.hook;

import fr.traqueur.recipes.api.Hook;

/**
 * A hook of this library. The plugin loads its items some time after the server started.
 */
public interface IncludedHook extends Hook {

    /**
     * @return whether the items can be asked for: an unknown id is then a mistake
     */
    boolean isReady();
}
