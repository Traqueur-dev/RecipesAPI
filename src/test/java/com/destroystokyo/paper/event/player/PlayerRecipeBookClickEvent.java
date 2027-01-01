package com.destroystokyo.paper.event.player;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/** Stands for the event of Paper, which is not there in the tests. */
public final class PlayerRecipeBookClickEvent extends PlayerEvent implements Cancellable {

    private final NamespacedKey recipe;
    private final boolean makeAll;
    private boolean cancelled;

    public PlayerRecipeBookClickEvent(Player player, NamespacedKey recipe, boolean makeAll) {
        super(player);
        this.recipe = recipe;
        this.makeAll = makeAll;
    }

    public NamespacedKey getRecipe() {
        return recipe;
    }

    public boolean isMakeAll() {
        return makeAll;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public HandlerList getHandlers() {
        return new HandlerList();
    }
}
