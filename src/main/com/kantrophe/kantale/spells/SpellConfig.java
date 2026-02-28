package com.kantrophe.kantale.spells;

import com.hypixel.hytale.assetstore.map.IndexedLookupTableAssetMap;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.server.core.modules.entitystats.asset.EntityStatType;

import com.kantrophe.kantale.spells.SpellTable.TargetType;
import com.kantrophe.kantale.spells.SpellTable.EffectId;
import com.kantrophe.kantale.spells.SpellTable.SubSpell;

import java.util.*;

/**
 * Component that stores the config data for a created spell.
 *
 */

public class SpellConfig {

    public static final BuilderCodec<SpellConfig> CODEC = BuilderCodec
            .builder(SpellConfig.class, SpellConfig::new)
            .append(
                    new KeyedCodec<String>("Name", Codec.STRING),
                    (spellConfig, name) -> spellConfig.name = name,
                    spellConfig -> spellConfig.name
            )
            .add()
            .append(
                    new KeyedCodec<>("Effects", new ArrayCodec<>(Codec.STRING, String[]::new)),
                    (spellConfig, effectStrings) -> {
                        if (effectStrings == null)
                            spellConfig.effects = new EffectId[0];
                        else
                            spellConfig.effects = Arrays.stream(effectStrings).map(EffectId::get).toArray(EffectId[]::new);
                    },
                    spellConfig -> {
                        if (spellConfig.effects == null)
                            return new String[0];
                        else
                            return Arrays.stream(spellConfig.effects).map(EffectId::toString).toArray(String[]::new);
                    }
            )
            .add()
            .append(
                    new KeyedCodec<>("Magnitudes", new ArrayCodec<>(Codec.FLOAT, Float[]::new)),
                    (spellConfig, magnitudes) -> spellConfig.magnitudes = magnitudes,
                    spellConfig -> spellConfig.magnitudes
            )
            .add()
            .append(
                    new KeyedCodec<>("Durations", new ArrayCodec<>(Codec.FLOAT, Float[]::new)),
                    (spellConfig, durations) -> spellConfig.durations = durations,
                    spellConfig -> spellConfig.durations
            )
            .add()
            .append(
                    new KeyedCodec<>("TargetTypes",
                            new ArrayCodec<>(Codec.STRING, String[]::new)
                    ),
                    (spellConfig, targets) -> {
                        if (targets == null || targets.length == 0)
                            spellConfig.targetTypes = new TargetType[]{TargetType.INVALID};
                        else
                            spellConfig.targetTypes = Arrays.stream(targets).map(t -> {
                                    try {
                                        return TargetType.valueOf(t.toUpperCase());
                                    } catch (IllegalArgumentException e) {
                                        return TargetType.INVALID;
                                    }
                                }).toArray(TargetType[]::new);
                    },
                    spellConfig -> {
                        if (spellConfig.targetTypes == null)
                            return new String[]{TargetType.INVALID.toString()};
                        else
                            return Arrays.stream(spellConfig.targetTypes).map(TargetType::toString).toArray(String[]::new);
                    }
            )
            .add()
            .append(
                    new KeyedCodec<>("Cost", Codec.INTEGER),
                    (spellConfig, cost) -> spellConfig.cost = cost,
                    spellConfig -> spellConfig.cost
            )
            .add()
            .build();

    /**
     * Name
     * Name of the spell
     */
    private String name;

    /**
     * Effect
     * Name of the matching effect
     */
    private EffectId[] effects;
    //EntityEffect + custom effects;

    /**
     * Magnitude
     * Scaling factor without skill scaling
     */
    private Float[] magnitudes = {1.0f};

    /**
     * Duration of the effect
     */
    private Float[] durations = {1.0f};

    /**
     * Cost
     * Mana consumed without skill scaling
     */
    private int cost = 1;

    /**
     * How to cast the spell
     * Self or projectile (touch/throw)
     */
    private TargetType[] targetTypes = {TargetType.SELF};

    public String getName() { return name; }

    public EffectId[] getEffects() { return effects; }

    public Integer getCost() { return cost;}

    public void setCost(int cost) { this.cost = cost; }

    public SpellConfig(){}

    public SpellConfig(
            String name,
            SubSpell[] subSpells,
            int cost
    ){
        this.name = name;
        this.cost = cost;

        if (subSpells == null || subSpells.length == 0) {
            this.effects = new EffectId[0];
            this.magnitudes = new Float[0];
            this.durations = new Float[0];
            this.targetTypes = new TargetType[0];
            return;
        }

        int size = subSpells.length;

        this.effects = new EffectId[size];
        this.magnitudes = new Float[size];
        this.durations = new Float[size];
        this.targetTypes = new TargetType[size];

        for (int i = 0; i < size; i++) {
            SubSpell sub = subSpells[i];
            this.effects[i] = sub.effect();
            this.magnitudes[i] = sub.magnitude();
            this.durations[i] = (float) sub.duration(); // convert long → Float
            this.targetTypes[i] = sub.target();
        }
    }

    public SpellConfig(
            String name,
            EffectId[] effects,
            Float[] magnitudes,
            Float[] durations,
            TargetType[] targets,
            int cost
    ){
        this.name = name;
        this.effects = effects;
        this.magnitudes = magnitudes;
        this.durations = durations;
        this.targetTypes = targets;
        this.cost = cost;
        //EntityStatType playerSkillValue = assetMap.getAsset(this.school);
    }

    @Override
    public String toString(){
        return "SpellConfig{" +
            '[' + "name:" + name + ']' +
            '[' + "effect:" + Arrays.toString(effects) + ']' +
            '[' + "magnitude:" + Arrays.toString(magnitudes) + ']' +
            '[' + "duration:" + Arrays.toString(durations) + ']' +
            '[' + "targetType:" + Arrays.toString(targetTypes) + ']' +
            '[' + "cost:" + cost + ']' +
        '}';
    }

    public SubSpell[] getSubSpells() {
        List<SubSpell> subSpells = new ArrayList<>();
        for (int i = 0; i < effects.length; i++){
            subSpells.add(new SubSpell(effects[i], magnitudes[i], durations[i].longValue(), targetTypes[i]));
        }
        return subSpells.toArray(SpellTable.SubSpell[]::new);
    }
}
