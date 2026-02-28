package com.kantrophe.kantale.components;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.map.MapCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.kantrophe.kantale.spells.SpellConfig;
import com.kantrophe.kantale.spells.SpellTable.SubSpell;
import com.kantrophe.kantale.spells.SpellTable;
import com.kantrophe.kantale.spells.SpellTable.SkillsId;
import org.checkerframework.checker.nullness.compatqual.NullableDecl;

import java.util.*;

public class PlayerMagicComponent implements Component<EntityStore> {

    final int MAX_SPELLS = 15;

    private static ComponentType<EntityStore, PlayerMagicComponent> TYPE;

    public static void setComponentType(ComponentType<EntityStore, PlayerMagicComponent> type) { TYPE = type; }

    public static ComponentType<EntityStore, PlayerMagicComponent> getComponentType() { return TYPE; }

    public static final BuilderCodec<PlayerMagicComponent> CODEC = BuilderCodec
        .builder(PlayerMagicComponent.class, PlayerMagicComponent::new)
        .append(
            new KeyedCodec<>("SkillsExperience",
                new MapCodec<>(Codec.LONG, HashMap::new, false)),
                (component, stringMap) -> {
                    Map<Integer, Long> result = new HashMap<>();
                    for (Map.Entry<String, Long> entry : stringMap.entrySet()) {
                        SkillsId skill = SkillsId.fromName(entry.getKey());
                        result.put(skill.getStatIndex(), entry.getValue());
                    }
                    component.skillsExperience = result;
                },
                (component) -> {
                    Map<String, Long> result = new HashMap<>();
                    for (Map.Entry<Integer, Long> entry : component.skillsExperience.entrySet()) {
                        SkillsId skill = SkillsId.fromIndex(entry.getKey());
                        result.put(skill.getDisplayName(), entry.getValue());
                    }
                    return result;
                }
        ).add()
        .append(
            new KeyedCodec<>("SpellConfigs",
                new MapCodec<>(SpellConfig.CODEC, HashMap::new)),
            (component, createdSpells) -> {
                if (createdSpells != null) {
                    component.createdSpells.putAll(createdSpells);
                }
            },
                component -> component.createdSpells
        ).add()
            .append(
                new KeyedCodec<String>("CurrentSpellConfigName", Codec.STRING),
                (component, currentSpellConfigName) -> component.currentSpellName = currentSpellConfigName,
                component -> component.currentSpellName
            )
            .add()
        .build();

    private Map<Integer, Long> skillsExperience = new HashMap<>();

    private Map<String, SpellConfig> createdSpells = new HashMap<>();

    private String currentSpellName;

    public PlayerMagicComponent(){ for (SkillsId skill : SkillsId.values()) skillsExperience.put(skill.getStatIndex(), 0L); }

    public PlayerMagicComponent(PlayerMagicComponent other) {
        this.skillsExperience = other.skillsExperience;
        this.createdSpells = other.createdSpells;
        this.currentSpellName = other.currentSpellName;
    }

    public Map<Integer, Long> getSkills() { return skillsExperience; }

    public Long getSkill(Integer skill) { return skillsExperience.get(skill); }

    public boolean hasSpells() { return !createdSpells.isEmpty(); }

    public Set<String> getSpells() { return createdSpells.keySet(); }

    // No check
    public SpellConfig getCurrentSpellConfig() { return createdSpells.get(currentSpellName); }

    public void addSpell(SpellConfig newSpell) { if(createdSpells.size() < MAX_SPELLS) createdSpells.put(newSpell.getName(), newSpell); }

    public void removeSpell(String spellName) { createdSpells.remove(spellName); }

    public void setSkill(Integer skill, Long experience) { this.skillsExperience.put(skill, experience); }

    @NullableDecl
    @Override
    public PlayerMagicComponent clone() { return new PlayerMagicComponent(this); }

    @Override
    public String toString()
    {
        StringBuilder serialized = new StringBuilder("PlayerMagicComponent{");
        serialized.append("skillsExperience{");
        for (Map.Entry<Integer, Long> skill : skillsExperience.entrySet())
            serialized.append("[").append(SkillsId.fromIndex(skill.getKey())).append(":").append(skill.getValue().toString()).append("]");
        serialized.append("}");

        serialized.append("createdSpells{");
        for (SpellConfig createdSpell : createdSpells.values())
            serialized.append(createdSpell.toString());
        serialized.append("}");

        serialized.append("currentSpellName{").append(currentSpellName).append("}");
        serialized.append("}");

        return serialized.toString();
    }

    public void updateSpellCosts() {
        for(SpellConfig spellConfig : createdSpells.values()){
            int cost = 0;
            for(SubSpell subSpell : spellConfig.getSubSpells()){
                int schoolLevel = SpellTable.getStatLevel(skillsExperience.get(subSpell.effect().getSchool()));
                cost += SpellTable.getCost(schoolLevel, subSpell);
            }
            spellConfig.setCost(cost);
        }
    }

    public void selectSpell(String spellName) { currentSpellName = spellName; }

    public SpellConfig getSpellConfig(String spellName) {
        return createdSpells.get(spellName);
    }
}
