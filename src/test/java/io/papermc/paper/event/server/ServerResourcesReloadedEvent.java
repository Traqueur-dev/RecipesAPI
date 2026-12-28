package io.papermc.paper.event.server;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Stands for the event of Paper, which is not there in the tests. */
public final class ServerResourcesReloadedEvent extends Event {

    @Override
    public HandlerList getHandlers() {
        return new HandlerList();
    }
}
