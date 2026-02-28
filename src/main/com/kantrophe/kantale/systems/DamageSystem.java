package com.kantrophe.kantale.systems;

import com.hypixel.hytale.component.*;
import com.hypixel.hytale.server.core.modules.entity.damage.*;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage.EntitySource;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.kantrophe.kantale.components.PlayerMagicComponent;
import com.kantrophe.kantale.events.GiveStatExpEvent;
import com.kantrophe.kantale.spells.SpellTable.SubSpell;

import javax.annotation.Nonnull;

public class DamageSystem extends DamageSystems.ApplyDamage {

    private static final long EXP_ON_HIT = 5L;

    @Override
    public void handle(int index,
                       @Nonnull ArchetypeChunk<EntityStore> archetypeChunk,
                       @Nonnull Store<EntityStore> store,
                       @Nonnull CommandBuffer<EntityStore> commandBuffer,
                       @Nonnull Damage damage
    ) {
        DamageCause cause = DamageCause.getAssetMap().getAsset(damage.getDamageCauseIndex());

        if (cause == null || cause.getInherits() == null ) return;

        if (!cause.getInherits().equals("Spell_Magic")) return;

        if (damage.getSource() instanceof EntitySource source){

            var damagerRef = source.getRef();
            if (!damagerRef.isValid()) return;

            PlayerRef player = store.getComponent(damagerRef, PlayerRef.getComponentType());
            if (player == null) return;

            var playerMagicComponent = store.getComponent(damagerRef, PlayerMagicComponent.getComponentType());
            if (playerMagicComponent == null) return;

            for(SubSpell spell : playerMagicComponent.getCurrentSpellConfig().getSubSpells()){
                GiveStatExpEvent.dispatch(damagerRef, EXP_ON_HIT, spell.effect().getSchool().getStatIndex());
            }
        }
    }
}