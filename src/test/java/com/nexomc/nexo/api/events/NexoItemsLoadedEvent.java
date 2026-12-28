package com.nexomc.nexo.api.events;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Stands for the event of Nexo, which is not there in the tests. */
public final class NexoItemsLoadedEvent extends Event {

    @Override
    public HandlerList getHandlers() {
        return new HandlerList();
    }
}
