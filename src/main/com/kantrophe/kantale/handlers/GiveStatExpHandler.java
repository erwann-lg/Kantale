package com.kantrophe.kantale.handlers;

import com.kantrophe.kantale.components.PlayerMagicComponent;
import com.kantrophe.kantale.events.GiveStatExpEvent;
import com.kantrophe.kantale.events.StatLevelUpEvent;
import com.kantrophe.kantale.spells.SpellTable;

import java.util.function.Consumer;

public class GiveStatExpHandler implements Consumer<GiveStatExpEvent> {

    @Override
    public void accept(GiveStatExpEvent event) {
        if (!event.playerRef().isValid()) return;

        var store = event.playerRef().getStore();

        var magicComponent = store.getComponent(event.playerRef(), PlayerMagicComponent.getComponentType());
        if (magicComponent == null) return;

        var experience = magicComponent.getSkill(event.stat());
        magicComponent.setSkill(event.stat(), experience + event.amount());

        var oldLevel = SpellTable.getStatLevel(experience);
        var newLevel = SpellTable.getStatLevel(experience + event.amount());

        if (newLevel > oldLevel) {
            StatLevelUpEvent.dispatch(event.playerRef(), event.stat(), newLevel);
        }
    }
}