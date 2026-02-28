package com.kantrophe.kantale.spells;

import com.hypixel.hytale.server.core.modules.entitystats.asset.EntityStatType;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;

public class SpellTable {

    public record SubSpell (EffectId effect, float magnitude, long duration, TargetType target){}

    public enum SkillsId {
        ATHLETICS("Athletics"),
        ACROBATICS("Acrobatics"),
        ALTERATION("Alteration"),
        CONJURATION("Conjuration"),
        DESTRUCTION("Destruction"),
        ILLUSION("Illusion"),
        RESTORATION("Restoration"),
        INVALID("Invalid");


        private final String displayName;
        private int statIndex = -1;
        private static final Map<String, SkillsId> SkillsLookup = new HashMap<>();
        private static final Map<Integer, SkillsId> IndexLookup = new HashMap<>();

        SkillsId(String displayName) {
            this.displayName = displayName;
        }

        public static void setIndices() {
            for (SkillsId id : values()) {
                id.statIndex = EntityStatType.getAssetMap().getIndex(id.displayName);
                IndexLookup.putIfAbsent(id.statIndex, id);
            }
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getStatIndex() {
            if(statIndex < 0){
                statIndex = EntityStatType.getAssetMap().getIndex(displayName);
                IndexLookup.putIfAbsent(statIndex, this);
            }
            return statIndex;
        }

        static {
            for (SkillsId id : values()) {
                SkillsLookup.put(id.displayName, id);
            }
        }

        @Nonnull
        public static SkillsId fromName(@Nullable String str) {
            if (str == null) return INVALID;
            return SkillsLookup.get(str);
        }

        @Nonnull
        public static SkillsId fromIndex(@Nullable Integer index) {
            if (index == null) return INVALID;
            return IndexLookup.get(index);
        }
    }

    public static final Map<EffectId, Integer> EffectLevels = new HashMap<EffectId, Integer>(){{
        put(EffectId.JUMP, 20);
        put(EffectId.SPRINT, 15);
        put(EffectId.LEVITATE, 50);
        put(EffectId.SUMMON_SKELETAL_MINION, 10);
        put(EffectId.FIRE_DAMAGE, 15);
        put(EffectId.ICE_DAMAGE, 15);
        put(EffectId.PARALYZE, 20);
        put(EffectId.CHARM, 30);
        put(EffectId.RESTORE_HEALTH, 20);
    }};

    public enum EffectId {
        JUMP                    (SkillsId.ALTERATION,"Jump"),
        SPRINT                  (SkillsId.ALTERATION,"Sprint"),
        LEVITATE                (SkillsId.ALTERATION,"Levitate"),
        SUMMON_SKELETAL_MINION  (SkillsId.CONJURATION,"Summon Skeletal Minion"),
        FIRE_DAMAGE             (SkillsId.DESTRUCTION,"Fire Damage"),
        ICE_DAMAGE              (SkillsId.DESTRUCTION,"Ice Damage"),
        PARALYZE                (SkillsId.ILLUSION,"Paralyze"),
        CHARM                   (SkillsId.ILLUSION,"Charm"),
        RESTORE_HEALTH          (SkillsId.RESTORATION,"Restore Health"),
        INVALID                 (SkillsId.INVALID,"Invalid");

        private final SkillsId school;
        private final String text;

        private static final Map<String, EffectId> EffectLookup = new HashMap<>();

        private static final Map<SkillsId, String[]> SchoolLookup = new HashMap<>();

        static {
            Map<SkillsId, List<String>> tempSchoolLookup = new HashMap<>();
            for (EffectId id : values()) {
                EffectLookup.put(id.text, id);
                tempSchoolLookup.computeIfAbsent(id.school, k -> new ArrayList<>()).add(id.text);
            }
            for (Map.Entry<SkillsId, List<String>> entry : tempSchoolLookup.entrySet()) {
                SchoolLookup.put( entry.getKey(), entry.getValue().toArray(String[]::new));
            }
        }

        EffectId(final SkillsId school, final String text) { this.school = school; this.text = text; }

        @Override
        public String toString() { return text; }

        @Nonnull
        public static EffectId get(@Nullable String str) {
            if (str == null) return INVALID;
            return EffectLookup.get(str);
        }

        @Nonnull
        public SkillsId getSchool() { return school; }

        public static String[] getSchoolEffects(@Nullable String str){
            return SchoolLookup.getOrDefault(SkillsId.fromName(str), new String[] {INVALID.text});
        }
    }

    public static String[] getEffects(String spellSchool) {
        return EffectId.getSchoolEffects(spellSchool);
    }

    public static Boolean hasEffectsForSchool(String spellSchool) {
        return EffectId.getSchoolEffects(spellSchool).length > 0;
    }

    public enum TargetType {
        SELF("Self"),
        TOUCH("Touch"),
        TARGET("Target"),
        INVALID("Invalid");

        private final String text;

        TargetType(final String text) { this.text = text; }

        private static final Map<String, TargetType> TargetLookup = new HashMap<>();

        static { for (TargetType id : values()) TargetLookup.put(id.text, id); }

        @Override
        public String toString() { return this.text; }

        @Nonnull
        public static TargetType get(@Nullable String str) {
            if (str == null) return INVALID;
            return TargetLookup.get(str);
        }
    }

    public static int getStatLevel(Long experience){
        if (experience == null)
            return 0;
        return (int)((-90 + Math.sqrt(8100 + 40 * experience)) / 20);
    }

    public static int getCost(int level, EffectId spellEffect, TargetType spellTarget, Float spellMagnitude, long spellDuration){
        if (spellEffect == null || spellTarget == null || spellMagnitude == null)
            return 0;
        Integer cost = 0;
        Integer effectLevel = EffectLevels.get(spellEffect);

        return (int) Math.clamp(spellMagnitude * spellDuration / 4.0, 1.0, 200.0);
    }

    public static int getCost(int level, SubSpell subSpell){
        return getCost(level, subSpell.effect(), subSpell.target(), subSpell.magnitude(), subSpell.duration());
    }
}
