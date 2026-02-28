package com.kantrophe.kantale.Interactions;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.math.vector.Transform;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.protocol.MovementSettings;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.asset.type.attitude.Attitude;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.EntityEffect;
import com.hypixel.hytale.server.core.entity.*;
import com.hypixel.hytale.server.core.entity.effect.EffectControllerComponent;
import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementManager;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageSystems;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInstantInteraction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.TargetUtil;
import com.hypixel.hytale.server.npc.NPCPlugin;
import com.hypixel.hytale.server.npc.entities.NPCEntity;
import com.hypixel.hytale.server.npc.role.Role;
import com.hypixel.hytale.server.npc.role.support.MarkedEntitySupport;
import com.hypixel.hytale.server.npc.role.support.WorldSupport;
import com.hypixel.hytale.server.npc.systems.RoleChangeSystem;
import com.kantrophe.kantale.Kantale;
import com.kantrophe.kantale.components.PlayerMagicComponent;
import com.kantrophe.kantale.spells.SpellConfig;
import com.kantrophe.kantale.spells.SpellTable;
import com.kantrophe.kantale.spells.SpellTable.SubSpell;
import com.kantrophe.kantale.spells.SpellTable.EffectId;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.checkerframework.checker.nullness.compatqual.NullableDecl;

import javax.annotation.Nonnull;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class SpellInteraction extends SimpleInstantInteraction{

    public static final BuilderCodec<SpellInteraction> CODEC;
    public static final HytaleLogger LOGGER;
    private static Field ATTITUDE_FIELD = null;

    private static final ConcurrentHashMap<ActiveBuffKey, Long> ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP; // <UUID, EffectId>, Time of removal
    private record ActiveBuffKey(UUID entityId, EffectId type) {}

    static {
        CODEC = BuilderCodec.builder(SpellInteraction.class, SpellInteraction::new, SimpleInstantInteraction.CODEC).build();
        LOGGER = HytaleLogger.forEnclosingClass();
        ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP = new ConcurrentHashMap<>();
        try {
            ATTITUDE_FIELD = WorldSupport.class.getDeclaredField("defaultPlayerAttitude");
            ATTITUDE_FIELD.setAccessible(true);
        } catch (NoSuchFieldException _) { }
    }

    @Override
    protected void firstRun(@Nonnull InteractionType interactionType, @Nonnull InteractionContext interactionContext, @Nonnull CooldownHandler cooldownHandler) {
        CommandBuffer<EntityStore> commandBuffer = interactionContext.getCommandBuffer();

        if (commandBuffer == null) { return; }

        Ref<EntityStore> ref = interactionContext.getEntity();
        if (!ref.isValid()) { return; }

        PlayerMagicComponent magicComponent = commandBuffer.getComponent(ref, PlayerMagicComponent.getComponentType());
        if (magicComponent == null) { return; }

        SpellConfig spellConfig = magicComponent.getCurrentSpellConfig();
        if(spellConfig == null) { return; }

        EntityStatMap statMap = commandBuffer.getComponent(ref, EntityStatMap.getComponentType());
        float spellCost = (float) spellConfig.getCost();

        if (statMap != null && statMap.get(DefaultEntityStatTypes.getMana()).get() >= spellCost){
            statMap.subtractStatValue(DefaultEntityStatTypes.getMana(), spellCost);
            for (SubSpell subSpell : spellConfig.getSubSpells()){
                switch (subSpell.target()) {
                    case SELF:
                        executeSpellSelf(commandBuffer, subSpell, ref);
                        break;
                    case TOUCH:
                        executeSpellTouch(commandBuffer, subSpell, ref);
                        break;
                    case TARGET:
                        executeSpellRay(commandBuffer, subSpell, ref);
                        break;
                    default:
                        break;
                }
            }
        }
    }

    private void executeSpellTouch( @Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull SubSpell subSpell, @Nonnull Ref<EntityStore> ref){
        //Cylinder collider
        Transform look = TargetUtil.getLook(ref, commandBuffer);
        Vector3d position = look.getPosition();
        Vector3d direction = look.getDirection();
        List<Ref<EntityStore>> entitiesHit = TargetUtil.getAllEntitiesInSphere(position.add(direction.scale(3)), 2.0, commandBuffer);
        for (Ref<EntityStore> entity : entitiesHit){
            if (entity != ref)
                executeSpell(commandBuffer, subSpell, ref, entity);
        }
    }

    private void executeSpellRay( @Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull SubSpell subSpell, @Nonnull Ref<EntityStore> ref){
        //Raycast
        Ref<EntityStore> targetEntity = TargetUtil.getTargetEntity(ref, (float) 20.0, commandBuffer);

        if (targetEntity != null)
            executeSpell(commandBuffer, subSpell, ref, targetEntity);
    }

    private void executeSpellSelf( @Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull SubSpell subSpell, @Nonnull Ref<EntityStore> ref){
        //Self
        executeSpell(commandBuffer, subSpell, ref, ref);
    }

    private void executeSpell(@Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull SubSpell subSpell, @Nonnull Ref<EntityStore> ref, @Nonnull Ref<EntityStore> target) {
        switch (subSpell.effect()) {
            // TODO: Stop effects on death
            case EffectId.SPRINT:
            case EffectId.JUMP:
            case EffectId.PARALYZE:
            case EffectId.LEVITATE:
                updateMovementSettings(commandBuffer, subSpell, target);
                break;
            case EffectId.FIRE_DAMAGE:
            case EffectId.ICE_DAMAGE:
            case EffectId.RESTORE_HEALTH:
                affectTarget(commandBuffer, subSpell, ref, target);
                break;
            case EffectId.CHARM:
                charmTarget(commandBuffer, subSpell, ref, target);
                break;
            case EffectId.SUMMON_SKELETAL_MINION:
                summonEntity(commandBuffer, subSpell, ref, target);
                break;
            default:
                break;
        }
    }

    private void updateMovementSettings(@Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull SubSpell subSpell, @Nonnull Ref<EntityStore> target){
        if (target.isValid()) {
            MovementManager manager = target.getStore().getComponent(target, MovementManager.getComponentType());

            if (manager != null) {
                MovementSettings settings = manager.getSettings();
                MovementSettings defaultSettings = manager.getDefaultSettings();
                World world = commandBuffer.getExternalData().getWorld();
                Runnable resetBuff = null;
                UUIDComponent uuidComponent = commandBuffer.getComponent(target, UUIDComponent.getComponentType());
                final float oldJumpForce = settings.jumpForce;

                if (uuidComponent != null) {
                    UUID playerId = uuidComponent.getUuid();
                    ActiveBuffKey buffKey = new ActiveBuffKey(playerId, subSpell.effect());
                    long duration = subSpell.duration();
                    float magnitude = subSpell.magnitude();
                    long expireAt = System.currentTimeMillis() + duration * 1000;
                    float modifier = 1;
                    EntityStatMap statMap = commandBuffer.getComponent(target, EntityStatMap.getComponentType());

                    switch(subSpell.effect()) {
                        case EffectId.SPRINT -> {
                            if (statMap != null) {
                                modifier += statMap.get(SpellTable.SkillsId.ATHLETICS.getStatIndex()).get() / 100;
                            }
                            settings.forwardSprintSpeedMultiplier = defaultSettings.forwardSprintSpeedMultiplier * modifier * (float) (1.0 + magnitude);
                            ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.put(buffKey, expireAt);
                            float sprintModifier = modifier;
                            resetBuff = () -> settings.forwardSprintSpeedMultiplier = defaultSettings.forwardSprintSpeedMultiplier * sprintModifier;
                        }
                        case EffectId.JUMP -> {
                            // TODO: Figure out fall damage attenuation
                            if (statMap != null) {
                                modifier += statMap.get(SpellTable.SkillsId.ACROBATICS.getStatIndex()).get() / 100;
                            }
                            settings.jumpForce = defaultSettings.jumpForce * modifier * (float) (1.0 + magnitude);
                            settings.airSpeedMultiplier = defaultSettings.airSpeedMultiplier * modifier * (float) (1.0 + magnitude);
                            ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.put(buffKey, expireAt);
                            float jumpModifier = modifier;
                            resetBuff = () -> {
                                settings.jumpForce = defaultSettings.jumpForce * jumpModifier;
                                settings.airSpeedMultiplier = defaultSettings.airSpeedMultiplier * jumpModifier;
                            };
                        }
                        case EffectId.LEVITATE -> {
                            settings.canFly = true;
                            settings.horizontalFlySpeed = defaultSettings.horizontalFlySpeed * (magnitude) / 10;
                            settings.verticalFlySpeed = defaultSettings.verticalFlySpeed * (magnitude) / 10;
                            ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.put(buffKey, expireAt);
                            resetBuff = () -> settings.canFly = defaultSettings.canFly;
                        }
                        case EffectId.PARALYZE -> {
                            if (statMap != null) {
                                modifier += statMap.get(SpellTable.SkillsId.ATHLETICS.getStatIndex()).get() / 100;
                            }
                            float speedModifier = modifier;
                            if (statMap != null) {
                                modifier = 1 + statMap.get(SpellTable.SkillsId.ACROBATICS.getStatIndex()).get() / 100;
                            }
                            float jumpModifier = modifier;

                            settings.baseSpeed = 0;
                            settings.jumpForce = 0;
                            settings.canFly = false;
                            ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.put(buffKey, expireAt);
                            resetBuff = () -> {
                                settings.baseSpeed = defaultSettings.baseSpeed * speedModifier;
                                settings.jumpForce = ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.get(new ActiveBuffKey(playerId, EffectId.JUMP)) != null ? oldJumpForce : defaultSettings.jumpForce * jumpModifier;
                                settings.canFly = ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.get(new ActiveBuffKey(playerId, EffectId.LEVITATE)) != null || defaultSettings.canFly;
                            };
                        }
                        default -> {}
                    }
                    PlayerRef playerRef = target.getStore().getComponent(target, PlayerRef.getComponentType());
                    manager.update(playerRef.getPacketHandler());
                    Runnable finalResetBuff = resetBuff;

                    ScheduledFuture<Void> scheduledFuture = HytaleServer.SCHEDULED_EXECUTOR.schedule(() -> {
                        try {
                            world.execute(() -> {
                                try {
                                    Long expiration = ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.get(buffKey);
                                    if (expiration != null && expiration <= System.currentTimeMillis()){
                                        finalResetBuff.run();
                                        ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.remove(buffKey);
                                        manager.update(playerRef.getPacketHandler());
                                    }
                                }
                                catch (RuntimeException _) { }
                            });
                            return null;
                        } catch (RuntimeException e) { return null; }
                    }, duration, TimeUnit.SECONDS);
                    try {
                        Kantale.get().getTaskRegistry().registerTask(scheduledFuture);
                    }
                    catch (RuntimeException _) {
                    }
                }
            }
            else {
                NPCEntity npcEntity = commandBuffer.getComponent(target, NPCEntity.getComponentType());

                if (npcEntity != null && npcEntity.getRoleIndex() != 53) {
                    UUIDComponent uuidComponent = commandBuffer.getComponent(target, UUIDComponent.getComponentType());
                    UUID targetId = uuidComponent.getUuid();
                    World world = commandBuffer.getExternalData().getWorld();
                    long duration = subSpell.duration();
                    final Role oldRole = npcEntity.getRole();
                    long expireAt = System.currentTimeMillis() + duration * 1000;
                    npcEntity.setRoleIndex(53);
                    RoleChangeSystem.requestRoleChange(target, npcEntity.getRole(), 53, false, world.getEntityStore().getStore());

                    ActiveBuffKey buffKey = new ActiveBuffKey(targetId, EffectId.RESTORE_HEALTH);
                    ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.put(buffKey, expireAt);

                    (LOGGER.atInfo()).log("Entity " + npcEntity.getRoleName() + " charm attempt");

                    ScheduledFuture<Void> scheduledFuture = HytaleServer.SCHEDULED_EXECUTOR.schedule(() -> {
                        try {
                            world.execute(() -> {
                                try {
                                    Long expiration = ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.get(buffKey);
                                    if (expiration != null){
                                        npcEntity.setRole(oldRole);
                                        (LOGGER.atInfo()).log("Entity " + npcEntity.getRoleIndex() + " un-charm attempt");
                                        RoleChangeSystem.requestRoleChange(target, npcEntity.getRole(), oldRole.getRoleIndex(), false, world.getEntityStore().getStore());
                                        ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.remove(buffKey);
                                    }
                                }
                                catch (RuntimeException _) { }
                            });
                            return null;
                        } catch (RuntimeException e) { return null; }
                    }, duration, TimeUnit.SECONDS);
                    try {
                        Kantale.get().getTaskRegistry().registerTask(scheduledFuture);
                    }
                    catch (RuntimeException _) {
                    }
                }
            }
        }
    }

    private Runnable getRunnableEffect(@Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull SubSpell subSpell, @Nonnull Ref<EntityStore> ref, @Nonnull Ref<EntityStore> target){
        EffectControllerComponent effectController = commandBuffer.getComponent(target, EffectControllerComponent.getComponentType());
        Runnable repeatApply = null;
        if(effectController != null){
            EntityEffect effect = EntityEffect.getAssetMap().getAsset(subSpell.effect().toString());
            if (effect != null){
                repeatApply = () -> effectController.addEffect(ref, effect, commandBuffer);
            }
        }
        return repeatApply;
    }

    private void summonEntity(@Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull SubSpell subSpell, @Nonnull Ref<EntityStore> ref, @Nonnull Ref<EntityStore> target){

        World world = commandBuffer.getExternalData().getWorld();
        Transform look = TargetUtil.getLook(ref, commandBuffer);
        Vector3d position = look.getPosition();
        Vector3d direction = look.getDirection();
        Vector3d targetPosition = subSpell.target() == SpellTable.TargetType.TARGET ? TargetUtil.getTargetLocation(ref, 20.0, commandBuffer) : position.add(direction);
        switch(subSpell.effect()) {
            case EffectId.SUMMON_SKELETAL_MINION -> {
                // TODO: create summon templates and spawn here
                //spawnEntity() deprecated
                //world.spawnEntity();
            }
            default -> {}
        }

    }

    private void affectTarget(@Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull SubSpell subSpell, @Nonnull Ref<EntityStore> ref, @Nonnull Ref<EntityStore> target){

        Runnable finalStatApply = getRunnableStatChange(commandBuffer, subSpell, ref, target);
        Runnable finalEffectApply = getRunnableEffect(commandBuffer, subSpell, ref, target);
        long endTime = System.currentTimeMillis() + subSpell.duration() * 1000;
        World world = commandBuffer.getExternalData().getWorld();

        if (finalStatApply != null){
            finalStatApply.run();
            repeatRunnableUntil(world, finalStatApply, endTime, 1000);
        }

        if (finalEffectApply != null){
            finalEffectApply.run();
            repeatRunnableUntil(world, finalEffectApply, endTime, 1000);
        }
    }

    @NullableDecl
    private static Runnable getRunnableStatChange(@Nonnull CommandBuffer<EntityStore> commandBuffer, @NonNullDecl SubSpell subSpell, @Nonnull Ref<EntityStore> ref, @Nonnull Ref<EntityStore> target) {
        Runnable repeatApply = null;
        UUIDComponent uuidComponent = commandBuffer.getComponent(target, UUIDComponent.getComponentType());
        UUID targetId = uuidComponent.getUuid();
        long expireAt = System.currentTimeMillis() + subSpell.duration() * 1000;

        switch(subSpell.effect()) {
            case EffectId.RESTORE_HEALTH -> {
                ActiveBuffKey buffKey = new ActiveBuffKey(targetId, EffectId.RESTORE_HEALTH);
                ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.put(buffKey, expireAt);
                EntityStatMap statMap = commandBuffer.getComponent(target, EntityStatMap.getComponentType());
                repeatApply = () -> {
                    if (ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.get(buffKey) != null)
                        statMap.addStatValue(DefaultEntityStatTypes.getHealth(), subSpell.magnitude());
                };
            }
            case EffectId.FIRE_DAMAGE -> {
                ActiveBuffKey buffKey = new ActiveBuffKey(targetId, EffectId.FIRE_DAMAGE);
                ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.put(buffKey, expireAt);
                Damage fireDamage = new Damage(new Damage.EntitySource(ref), DamageCause.getAssetMap().getAsset("Magic_Fire"), subSpell.magnitude());
                repeatApply = () -> {
                    if (ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.get(buffKey) != null)
                        DamageSystems.executeDamage(target, commandBuffer, fireDamage);
                };
            }
            case EffectId.ICE_DAMAGE -> {
                ActiveBuffKey buffKey = new ActiveBuffKey(targetId, EffectId.ICE_DAMAGE);
                ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.put(buffKey, expireAt);
                Damage iceDamage = new Damage(new Damage.EntitySource(ref), DamageCause.getAssetMap().getAsset("Magic_Ice"), subSpell.magnitude());
                repeatApply = () -> {
                    if (ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.get(buffKey) != null)
                        DamageSystems.executeDamage(target, commandBuffer, iceDamage);
                };
            }
        }
        return repeatApply;
    }

    private void repeatRunnableUntil(World world, Runnable runnable, long endTime, long delay){
        ScheduledFuture<Void> scheduledFuture = HytaleServer.SCHEDULED_EXECUTOR.schedule(() -> {
            try {
                world.execute(() -> {
                    try {
                        if (endTime > System.currentTimeMillis()){
                            runnable.run();
                            repeatRunnableUntil(world, runnable, endTime, delay);
                        }
                    }
                    catch (RuntimeException _) { }
                });
                return null;
            } catch (RuntimeException e) { return null; }
        }, delay, TimeUnit.MILLISECONDS);
        try {
            Kantale.get().getTaskRegistry().registerTask(scheduledFuture);
        }
        catch (RuntimeException _) {
        }
    }

    private void charmTarget(@Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull SubSpell subSpell, @Nonnull Ref<EntityStore> ref, @Nonnull Ref<EntityStore> target) {

        NPCEntity npcEntity = commandBuffer.getComponent(target, NPCEntity.getComponentType());

        if (npcEntity != null) {
            Role role = npcEntity.getRole();
            if (role != null && role.getRoleIndex() != 53) {
                WorldSupport worldSupport = role.getWorldSupport();
                MarkedEntitySupport markedEntitySupport = role.getMarkedEntitySupport();
                int slot = 0;
                for (Ref<EntityStore> markedRef : markedEntitySupport.getEntityTargets()){
                    if (ref == markedRef){
                        markedEntitySupport.clearMarkedEntity(slot);
                        break;
                    }
                    slot++;
                }
                if (worldSupport.getAttitude(target, ref, commandBuffer) == Attitude.HOSTILE){
                    worldSupport.overrideAttitude(ref, Attitude.FRIENDLY, subSpell.duration());
                    (LOGGER.atInfo()).log("Entity " + worldSupport.getOverriddenAttitude(ref));
                }
            }
        }
    }

    public static void clearEffects(UUID entityId){
        ACTIVE_BUFF_KEY_LONG_CONCURRENT_HASH_MAP.keySet().removeIf(key -> key.entityId().equals(entityId));
    }
}
