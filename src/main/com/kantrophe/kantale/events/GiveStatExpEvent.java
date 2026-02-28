package com.kantrophe.kantale.events;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.event.IEvent;
import com.hypixel.hytale.event.IEventDispatcher;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;

public record GiveStatExpEvent(
        @Nonnull Ref<EntityStore> playerRef,
        long amount,
        int stat
) implements IEvent<Void> {

    public static void dispatch(Ref<EntityStore> playerRef, long amount, int stat) {
        IEventDispatcher<GiveStatExpEvent, GiveStatExpEvent> dispatcher =
                HytaleServer.get().getEventBus().dispatchFor(GiveStatExpEvent.class);

        if (dispatcher.hasListener()) {
            dispatcher.dispatch(new GiveStatExpEvent(playerRef, amount, stat));
        }
    }
}