package com.kantrophe.kantale.Interactions;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInstantInteraction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.kantrophe.kantale.ui.SpellMakerPage;

import javax.annotation.Nonnull;

public class SpellMakerInteraction extends SimpleInstantInteraction {

    public static final BuilderCodec<SpellMakerInteraction> CODEC;
    public static final HytaleLogger LOGGER;

    static {
        CODEC = BuilderCodec.builder(SpellMakerInteraction.class, SpellMakerInteraction::new, SimpleInstantInteraction.CODEC).build();
        LOGGER = HytaleLogger.forEnclosingClass();
    }

    @Override
    protected void firstRun(@Nonnull InteractionType interactionType, @Nonnull InteractionContext interactionContext, @Nonnull CooldownHandler cooldownHandler) {
        CommandBuffer<EntityStore> commandBuffer = interactionContext.getCommandBuffer();

        if (commandBuffer != null) {
            Ref<EntityStore> ref = interactionContext.getEntity();

            if (ref.isValid()) {

                Player player = (Player) ref.getStore().getComponent(ref, Player.getComponentType());
                PlayerRef playerRef = ref.getStore().getComponent(ref, PlayerRef.getComponentType());

                if (playerRef != null && player != null){
                    SpellMakerPage page = new SpellMakerPage(playerRef);
                    player.getPageManager().openCustomPage(ref, ref.getStore(), page);
                }
            }
        }
    }
}
