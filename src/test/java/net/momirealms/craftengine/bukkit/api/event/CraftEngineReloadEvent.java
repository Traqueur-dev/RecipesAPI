package net.momirealms.craftengine.bukkit.api.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Stands for the event of CraftEngine, which is not there in the tests. */
public final class CraftEngineReloadEvent extends Event {

    @Override
    public HandlerList getHandlers() {
        return new HandlerList();
    }
}
