package com.kantrophe.kantale.systems;

import com.hypixel.hytale.component.*;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.RefSystem;
import com.hypixel.hytale.protocol.MovementSettings;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementManager;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.kantrophe.kantale.Kantale;
import com.kantrophe.kantale.components.PlayerMagicComponent;
import com.kantrophe.kantale.spells.SpellTable;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.checkerframework.checker.nullness.compatqual.NullableDecl;

import java.util.Map;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class PlayerLogSystem extends RefSystem<EntityStore>{
    @Override
    public void onEntityAdded(
            @NonNullDecl Ref<EntityStore> ref,
            @NonNullDecl AddReason addReason,
            @NonNullDecl Store<EntityStore> store,
            @NonNullDecl CommandBuffer<EntityStore> commandBuffer
    ) {
        if (addReason != AddReason.LOAD) return;

        var playerRef = store.getComponent(ref, PlayerRef.getComponentType());
        if (playerRef == null) return;

        var playerMagicComponent = store.getComponent(ref, PlayerMagicComponent.getComponentType());

        if (playerMagicComponent == null) {
            commandBuffer.addComponent(ref, PlayerMagicComponent.getComponentType(), new PlayerMagicComponent());
            playerRef.sendMessage(Message.raw("Welcome! All skills begin at Level 1."));
        }
        else{
            EntityStatMap statMap = store.getComponent(ref, EntityStatMap.getComponentType());
            int acrobaticsLevel = 0;
            int athleticsLevel = 0;
            for(Map.Entry<Integer, Long> entry : playerMagicComponent.getSkills().entrySet()) {
                int level = SpellTable.getStatLevel(entry.getValue());
                statMap.setStatValue(entry.getKey(), level);

                if (entry.getKey() == SpellTable.SkillsId.ACROBATICS.getStatIndex()) {
                    acrobaticsLevel = level;
                }
                else if (entry.getKey()== SpellTable.SkillsId.ATHLETICS.getStatIndex()) {
                    athleticsLevel = level;
                }
            }

            World world = commandBuffer.getExternalData().getWorld();
            int finalAcrobaticsLevel = acrobaticsLevel;
            int finalAthleticsLevel = athleticsLevel;
            //TODO:Initialize stats after movementManager update
            ScheduledFuture<Void> scheduledFuture = HytaleServer.SCHEDULED_EXECUTOR.schedule(() -> {
                try {
                    world.execute(() -> {
                        try {
                            MovementManager manager = store.getComponent(ref, MovementManager.getComponentType());
                            MovementSettings settings = manager.getSettings();
                            MovementSettings defaultSettings = manager.getDefaultSettings();
                            settings.jumpForce = defaultSettings.jumpForce * (1 + (float) finalAcrobaticsLevel /100);
                            settings.airSpeedMultiplier = defaultSettings.airSpeedMultiplier * (1 + (float) finalAcrobaticsLevel /100);
                            settings.baseSpeed = defaultSettings.baseSpeed * (1 + (float) finalAthleticsLevel /100);
                            settings.forwardSprintSpeedMultiplier = defaultSettings.forwardSprintSpeedMultiplier * (1 + (float) finalAthleticsLevel /100);
                            manager.update(playerRef.getPacketHandler());
                        }
                        catch (RuntimeException _) { }
                    });
                    return null;
                } catch (RuntimeException e) { return null; }
            }, 1000, TimeUnit.MILLISECONDS);
            try {
                Kantale.get().getTaskRegistry().registerTask(scheduledFuture);
            }
            catch (RuntimeException _) {
            }


        }
    }



    @Override
    public void onEntityRemove(
            @NonNullDecl Ref<EntityStore> ref,
            @NonNullDecl RemoveReason removeReason,
            @NonNullDecl Store<EntityStore> store,
            @NonNullDecl CommandBuffer<EntityStore> commandBuffer
    ) {
    }

    @NullableDecl
    @Override
    public Query<EntityStore> getQuery() {
        return Archetype.of(PlayerRef.getComponentType());
    }
}
