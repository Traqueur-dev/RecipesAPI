package fr.traqueur.recipes.internal.hook;

/**
 * An item is asked for before its plugin has loaded it.
 */
public final class NotReadyException extends IllegalArgumentException {

    private final String hook;

    public NotReadyException(String hook, String id) {
        super(hook + " has not loaded its items yet, \"" + id + "\" is unknown for now");
        this.hook = hook;
    }

    public String hook() {
        return hook;
    }
}
