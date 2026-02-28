package com.kantrophe.kantale.handlers;

import com.hypixel.hytale.protocol.MovementSettings;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementManager;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.kantrophe.kantale.components.PlayerMagicComponent;
import com.kantrophe.kantale.events.StatLevelUpEvent;

import java.util.function.Consumer;

import static com.kantrophe.kantale.spells.SpellTable.SkillsId;

public class StatLevelUpHandler implements Consumer<StatLevelUpEvent> {

    @Override
    public void accept(StatLevelUpEvent event) {
        if (!event.playerRef().isValid()) return;

        var store = event.playerRef().getStore();

        var magicComponent = store.getComponent(event.playerRef(), PlayerMagicComponent.getComponentType());
        if (magicComponent == null) return;

        var playerRef = store.getComponent(event.playerRef(), PlayerRef.getComponentType());
        playerRef.sendMessage(Message.raw(SkillsId.fromIndex(event.stat()).getDisplayName() + ": Level %d".formatted(event.level())));

        EntityStatMap statMap = event.playerRef().getStore().getComponent(event.playerRef(), EntityStatMap.getComponentType());
        statMap.setStatValue(event.stat(), event.level());

        if(event.stat() == SkillsId.ACROBATICS.getStatIndex()) {
            MovementManager manager = event.playerRef().getStore().getComponent(event.playerRef(), MovementManager.getComponentType());
            MovementSettings settings = manager.getSettings();
            MovementSettings defaultSettings = manager.getDefaultSettings();
            settings.jumpForce = defaultSettings.jumpForce * (1 + (float) event.level() /100);
            settings.airSpeedMultiplier = defaultSettings.airSpeedMultiplier * (1 + (float) event.level() /100);
            manager.update(playerRef.getPacketHandler());
        }
        else if (event.stat() == SkillsId.ATHLETICS.getStatIndex()) {
            MovementManager manager = event.playerRef().getStore().getComponent(event.playerRef(), MovementManager.getComponentType());
            MovementSettings settings = manager.getSettings();
            MovementSettings defaultSettings = manager.getDefaultSettings();
            settings.baseSpeed = defaultSettings.baseSpeed * (1 + (float) event.level() /100);
            settings.forwardSprintSpeedMultiplier = defaultSettings.forwardSprintSpeedMultiplier * (1 + (float) event.level() /100);
            manager.update(playerRef.getPacketHandler());
        }

        magicComponent.updateSpellCosts();
    }
}