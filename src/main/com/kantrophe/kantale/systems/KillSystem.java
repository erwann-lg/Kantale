package com.kantrophe.kantale.systems;

import com.hypixel.hytale.component.Archetype;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathSystems;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.kantrophe.kantale.components.PlayerMagicComponent;
import com.kantrophe.kantale.events.GiveStatExpEvent;
import com.kantrophe.kantale.Interactions.SpellInteraction;
import com.kantrophe.kantale.spells.SpellTable;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.checkerframework.checker.nullness.compatqual.NullableDecl;

import java.util.UUID;

public class KillSystem extends DeathSystems.OnDeathSystem {

    private static final long EXP_ON_KILL = 50L;

    @NullableDecl
    @Override
    public Query<EntityStore> getQuery() {
        return Archetype.of(DeathComponent.getComponentType());
    }

    @Override
    public void onComponentAdded(
            @NonNullDecl Ref<EntityStore> ref,
            @NonNullDecl DeathComponent deathComponent,
            @NonNullDecl Store<EntityStore> store,
            @NonNullDecl CommandBuffer<EntityStore> commandBuffer
    ) {
        var deathInfo = deathComponent.getDeathInfo();
        if (deathInfo == null) return;

        DamageCause cause = deathComponent.getDeathCause();

        if (cause == null || cause.getInherits() == null ) return;

        if (!cause.getInherits().equals("Spell_Magic")) return;

        if (deathInfo.getSource() instanceof Damage.EntitySource source){

            UUIDComponent uuidComponent = commandBuffer.getComponent(ref, UUIDComponent.getComponentType());
            UUID victimId = uuidComponent.getUuid();
            SpellInteraction.clearEffects(victimId);

            var damagerRef = source.getRef();
            if (!damagerRef.isValid()) return;

            PlayerRef player = store.getComponent(damagerRef, PlayerRef.getComponentType());
            if (player == null) return;

            var playerMagicComponent = store.getComponent(damagerRef, PlayerMagicComponent.getComponentType());
            if (playerMagicComponent == null) return;

            final long exp = EXP_ON_KILL / playerMagicComponent.getCurrentSpellConfig().getSubSpells().length;
            for(SpellTable.SubSpell spell : playerMagicComponent.getCurrentSpellConfig().getSubSpells()){
                GiveStatExpEvent.dispatch(damagerRef, exp, spell.effect().getSchool().getStatIndex());
            }
        }
    }
}