package com.kantrophe.kantale.events;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.event.IEvent;
import com.hypixel.hytale.event.IEventDispatcher;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;

public record StatLevelUpEvent (
        @Nonnull Ref<EntityStore> playerRef,
        int stat,
        int level
) implements IEvent<Void> {

    public static void dispatch(Ref<EntityStore> playerRef, int stat,  int level) {
        IEventDispatcher<StatLevelUpEvent, StatLevelUpEvent> dispatcher =
                HytaleServer.get().getEventBus().dispatchFor(StatLevelUpEvent.class);

        if (dispatcher.hasListener()) {
            dispatcher.dispatch(new StatLevelUpEvent(playerRef, stat, level));
        }
    }
}