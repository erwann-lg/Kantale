package com.kantrophe.kantale.systems;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.kantrophe.kantale.events.GiveStatExpEvent;
import com.kantrophe.kantale.spells.SpellTable.SkillsId;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MovementExpSystem extends EntityTickingSystem<EntityStore>{

    private static final long WALK_EXP_ON_GIVE = 4L;
    private static final long JUMP_EXP_ON_GIVE = 15L;
    private static final Map<UUID, Float> PLAYER_JUMP_EXP = new ConcurrentHashMap<>();
    private static final Map<UUID, Float> PLAYER_WALK_EXP = new ConcurrentHashMap<>();

    @Nonnull
    public Query<EntityStore> getQuery() {
        return Query.and(new Query[]{PlayerRef.getComponentType(), MovementStatesComponent.getComponentType()});
    }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {

        PlayerRef playerRef = chunk.getComponent(index, PlayerRef.getComponentType());

        if (playerRef != null) {

            MovementStatesComponent movementComponent = chunk.getComponent(index, MovementStatesComponent.getComponentType());
            UUID playerId = playerRef.getUuid();

            boolean idle = movementComponent.getMovementStates().idle;
            if (idle) { return; }

            if (!movementComponent.getMovementStates().onGround && !movementComponent.getMovementStates().swimming) {
                Float previousJumpExp = PLAYER_JUMP_EXP.getOrDefault(playerId, 0f);
                if (previousJumpExp >= 1) {
                    PLAYER_JUMP_EXP.put(playerId, previousJumpExp - 1 + dt / 2);
                    GiveStatExpEvent.dispatch(chunk.getReferenceTo(index), JUMP_EXP_ON_GIVE, SkillsId.ACROBATICS.getStatIndex());
                }
                else
                    PLAYER_JUMP_EXP.put(playerId, PLAYER_JUMP_EXP.getOrDefault(playerId, 0f) + dt / 2);
            }
            else {
                Float previousWalkExp = PLAYER_WALK_EXP.getOrDefault(playerId, 0f);
                final float gain = movementComponent.getMovementStates().running ? dt / 2 : dt;
                if (previousWalkExp >= 1) {
                    PLAYER_WALK_EXP.put(playerId, previousWalkExp - 1 + gain);
                    GiveStatExpEvent.dispatch(chunk.getReferenceTo(index), WALK_EXP_ON_GIVE, SkillsId.ATHLETICS.getStatIndex());
                }
                else
                    PLAYER_WALK_EXP.put(playerId, PLAYER_WALK_EXP.getOrDefault(playerId, 0f) + gain);
            }
        }
    }
}
