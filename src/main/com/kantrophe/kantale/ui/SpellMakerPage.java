package com.kantrophe.kantale.ui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.protocol.packets.interface_.Page;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.DropdownEntryInfo;
import com.hypixel.hytale.server.core.ui.LocalizableString;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.kantrophe.kantale.components.PlayerMagicComponent;
import com.kantrophe.kantale.spells.SpellConfig;
import com.kantrophe.kantale.spells.SpellTable.SkillsId;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import javax.annotation.Nonnull;

import com.kantrophe.kantale.spells.SpellTable.TargetType;
import com.kantrophe.kantale.spells.SpellTable.SubSpell;
import com.kantrophe.kantale.spells.SpellTable;
import com.kantrophe.kantale.spells.SpellTable.EffectId;

import java.util.*;

public class SpellMakerPage extends InteractiveCustomUIPage<SpellMakerPage.SpellMakingData> {

    private final int maxSubSpells = 6;
    private final String subSpellForm = "Pages/SubSpellMakerForm.ui";
    private final String subSpellTabButton = "Pages/SubSpellTabButton.ui";
    private int subSpellCount = 1;
    private int currentTab = -1;
    private final Map<Integer, SubSpell> subSpells = new HashMap<>();

    public static class SpellMakingData {

        public String action;           // Button action identifier

        // Spell Config
        public String spellName; // TextField
        private String spellSchool; // DropdownBox
        private String spellEffect; // DropdownBox
        private String spellTarget; // DropdownBox
        private float spellMagnitude; // FloatSliderNumberField
        private float spellDuration; // FloatSliderNumberField
        private String subSpellID;
        private int subSpellCount;

        public static final BuilderCodec<SpellMakingData> CODEC = BuilderCodec.builder(SpellMakingData.class, SpellMakingData::new)

            // Regular field - which button was clicked
            .append(new KeyedCodec<>("Action", Codec.STRING), (SpellMakingData o, String v) -> o.action = v, (SpellMakingData o) -> o.action)
            .add()
            .append(new KeyedCodec<>("@SpellName", Codec.STRING), (o, v) -> o.spellName = v, (o) -> o.spellName)
            .add()
            .append(new KeyedCodec<>("@SpellSchool", Codec.STRING), (o, v) -> o.spellSchool = v, (o) -> o.spellSchool)
            .add()
            .append(new KeyedCodec<>("@SpellEffect", Codec.STRING), (o, v) -> o.spellEffect = v, (o) -> o.spellEffect)
            .add()
            .append(new KeyedCodec<>("@SpellTarget", Codec.STRING), (o, v) -> o.spellTarget = v, (o) -> o.spellTarget)
            .add()
            .append(new KeyedCodec<>("@SpellMagnitude", Codec.FLOAT), (o, v) -> o.spellMagnitude = v, (o) -> o.spellMagnitude)
            .add()
            .append(new KeyedCodec<>("@SpellDuration", Codec.FLOAT), ( o,  v) -> o.spellDuration = v, (o) -> o.spellDuration)
            .add()
            .append(new KeyedCodec<>("SubSpellID", Codec.STRING), (o, v) -> o.subSpellID = v, (o) -> o.subSpellID)
            .add()
            .append(new KeyedCodec<>("@SubSpellCount", Codec.INTEGER), (o, v) -> o.subSpellCount = v, (o) -> o.subSpellCount)
            .add()
            .build();
    }

    public SpellMakerPage(@Nonnull PlayerRef playerRef) {
        super(playerRef, CustomPageLifetime.CanDismissOrCloseThroughInteraction, SpellMakingData.CODEC);
    }

    @Override
    public void build(
            @Nonnull Ref<EntityStore> ref,
            @Nonnull UICommandBuilder commandBuilder,
            @Nonnull UIEventBuilder eventBuilder,
            @Nonnull Store<EntityStore> store
    ) {
        // Load the form UI
        commandBuilder.append("Pages/SpellMakerPage.ui");

        buildSubSpells(commandBuilder, eventBuilder, false);

        EventData save = new EventData().append("Action", "Save").append("@SpellName", "#SpellInput.Value");
        EventData add = new EventData().append("Action", "Add");
        EventData remove = new EventData().append("Action", "Remove");

        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating,"#SaveButton",save);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating,"#AddButton",add);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating,"#RemoveButton",remove);

        eventBuilder.addEventBinding(
            CustomUIEventBindingType.Activating,
            "#CancelButton",
            new EventData().append("Action", "Cancel")
        );
    }

    private void buildSubSpells(@Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, boolean onlyLast){

        ObjectArrayList<DropdownEntryInfo> targets = new ObjectArrayList<>();
        ObjectArrayList<DropdownEntryInfo> schools = new ObjectArrayList<>();
        ObjectArrayList<DropdownEntryInfo> effects = new ObjectArrayList<>();

        for (TargetType targetType : TargetType.values())
            if (targetType != TargetType.INVALID)
                targets.add(new DropdownEntryInfo(LocalizableString.fromString(targetType.toString()), targetType.toString()));

        for (SkillsId skill : SkillsId.values())
            schools.add(new DropdownEntryInfo(LocalizableString.fromString(skill.getDisplayName()), skill.getDisplayName()));

        if(!onlyLast){
            commandBuilder.clear("#SubSpellsConfig");
            commandBuilder.clear("#SubSpellsTabs");
        }

        for (int i = onlyLast ? subSpellCount - 1 : 0; i < subSpellCount; i++){

            String subGroup = "#SubSpellsConfig[" + i + "]";
            String subTab = "#SubSpellsTabs[" + i + "]";

            commandBuilder.append("#SubSpellsConfig", subSpellForm);
            commandBuilder.append("#SubSpellsTabs", subSpellTabButton);
            commandBuilder.set(subTab + " #ToggleButton.Text", String.valueOf(i));

            commandBuilder.set(subGroup + " #SchoolOption.Entries", schools);
            commandBuilder.set(subGroup + " #SchoolOption.Value", schools.getFirst().toString());

            commandBuilder.set(subGroup + " #EffectOption.Entries", effects);
            commandBuilder.set(subGroup + " #EffectOption.Value", "None");

            commandBuilder.set(subGroup + " #TargetOption.Entries", targets);
            commandBuilder.set(subGroup + " #TargetOption.Value", targets.getFirst().toString());

            EventData update = new EventData()
                    .append("Action", "Update")
                    .append("@SpellSchool", subGroup + " #SchoolOption.Value")
                    .append("@SpellEffect", subGroup + " #EffectOption.Value")
                    .append("@SpellTarget", subGroup + " #TargetOption.Value")
                    .append("@SpellMagnitude", subGroup + " #MagnitudeOption.Value")
                    .append("@SpellDuration", subGroup + " #DurationOption.Value")
                    .append("SubSpellID", String.valueOf(i));

            eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged,subGroup + " #EffectOption",update);
            eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged,subGroup + " #TargetOption",update);
            eventBuilder.addEventBinding(CustomUIEventBindingType.MouseButtonReleased,subGroup + " #MagnitudeOption",update);
            eventBuilder.addEventBinding(CustomUIEventBindingType.MouseButtonReleased,subGroup + " #DurationOption",update);

            EventData setSchool = new EventData()
                    .append("Action", "SetSchool")
                    .append("@SpellSchool", subGroup + " #SchoolOption.Value")
                    .append("SubSpellID", String.valueOf(i));

            eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged,subGroup + " #SchoolOption",setSchool);

            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, subTab + " #ToggleButton", EventData
                    .of("Action", "Toggle")
                    .append("SubSpellID", String.valueOf(i)), false);
        }
    }

    @Override
    public void handleDataEvent(
            @Nonnull Ref<EntityStore> ref,
            @Nonnull Store<EntityStore> store,
            @Nonnull SpellMakingData data
    ) {
        Player player = store.getComponent(ref, Player.getComponentType());
        switch(data.action) {
            case "Update" -> {
                UICommandBuilder commandBuilder = new UICommandBuilder();
                update(data, store, commandBuilder);
                sendUpdate(commandBuilder);
            }
            case "Save" -> {
                String name = data.spellName;
                PlayerMagicComponent magicComponent = store.getComponent(playerRef.getReference(), PlayerMagicComponent.getComponentType());
                if (!name.isBlank() && magicComponent != null && !subSpells.isEmpty()) {
                    SpellConfig newSpell = new SpellConfig(
                            data.spellName,
                            subSpells.values().toArray(SubSpell[]::new),
                            getCost(magicComponent, data.spellSchool)
                    );
                    magicComponent.addSpell(newSpell);
                    player.getPageManager().setPage(ref, store, Page.None);
                    playerRef.sendMessage(Message.raw("Saved! Spell: " + name));
                } else if (name.isBlank())
                    playerRef.sendMessage(Message.raw("Spell has no name!"));
            }
            case "Add" -> {
                if (subSpellCount < maxSubSpells) {
                    UICommandBuilder commandBuilder = new UICommandBuilder();
                    UIEventBuilder eventBuilder = new UIEventBuilder();
                    subSpellCount++;
                    buildSubSpells(commandBuilder, eventBuilder, true);
                    sendUpdate(commandBuilder, eventBuilder, false);
                }
            }
            case "Remove" -> {
                if (subSpellCount > 1) {
                    UICommandBuilder commandBuilder = new UICommandBuilder();
                    UIEventBuilder eventBuilder = new UIEventBuilder();
                    subSpellCount--;
                    commandBuilder.remove("#SubSpellsTabs[" + subSpellCount + "]");
                    commandBuilder.remove("#SubSpellsConfig[" + subSpellCount + "]");
                    subSpells.remove(subSpellCount);
                    sendUpdate(commandBuilder, eventBuilder, false);
                }
            }
            case "SetSchool" -> {
                UICommandBuilder commandBuilder = new UICommandBuilder();
                ObjectArrayList<DropdownEntryInfo> effects = new ObjectArrayList<>();
                String subGroup = "#SubSpellsConfig[" + data.subSpellID + "]";
                if (SpellTable.hasEffectsForSchool(data.spellSchool))
                    for (String skill : SpellTable.getEffects(data.spellSchool))
                        effects.add(new DropdownEntryInfo(LocalizableString.fromString(skill), skill));

                commandBuilder.set(subGroup + " #EffectOption.Entries", effects);
                sendUpdate(commandBuilder);
            }
            case "Cancel" -> {
                player.getPageManager().setPage(ref, store, Page.None);
            }
            case "Toggle" -> {
                UICommandBuilder commandBuilder = new UICommandBuilder();
                String subGroup = "#SubSpellsConfig[" + data.subSpellID + "]";
                if (currentTab != -1){
                    String subGroupOld = "#SubSpellsConfig[" + currentTab + "]";
                    commandBuilder.set(subGroupOld + " #MainContent.Visible", false);
                }
                if(currentTab != Integer.parseInt(data.subSpellID)){
                    commandBuilder.set(subGroup + " #MainContent.Visible", true);
                    currentTab = Integer.parseInt(data.subSpellID);
                }
                else
                    currentTab = -1;
                sendUpdate(commandBuilder);
            }
            default -> {}
        }
        UICommandBuilder commandBuilder = new UICommandBuilder();
        sendUpdate(commandBuilder);
    }

    private void update(@Nonnull SpellMakingData data, @Nonnull Store<EntityStore> store, @Nonnull UICommandBuilder commandBuilder ){

        SubSpell subSpell = new SubSpell(
            EffectId.get(data.spellEffect),
            data.spellMagnitude,
            ((long) data.spellDuration),
            TargetType.get(data.spellTarget)
        );

        String subGroup = "#SubSpellsConfig[" + data.subSpellID + "]";
        commandBuilder.set(subGroup + " #DurationValue.Text", Float.toString(data.spellDuration));
        commandBuilder.set(subGroup + " #MagnitudeValue.Text", Float.toString(data.spellMagnitude));

        if (subSpell.effect() == null || subSpell.target() == null)
            return;

        subSpells.put(Integer.parseInt(data.subSpellID), subSpell);

        PlayerMagicComponent magicComponent = store.getComponent(playerRef.getReference(), PlayerMagicComponent.getComponentType());

        if (magicComponent != null && !data.spellEffect.isBlank()){
            int manaCost = getCost(magicComponent,data.spellSchool);
            commandBuilder.set("#ManaCost.Text", Integer.toString(manaCost));
        }
        else {
            commandBuilder.set("#ManaCost.Text", "Invalid Spell");
        }
    }

    private int getCost(PlayerMagicComponent magicComponent, String school){
        Long schoolExperience = magicComponent.getSkill(SkillsId.fromName(school).getStatIndex()) != null ? magicComponent.getSkill(SkillsId.fromName(school).getStatIndex()) : 0;
        int manaCost = 0;
        for (SubSpell savedSubSpell : subSpells.values()){
            manaCost +=
                    SpellTable.getCost(
                            SpellTable.getStatLevel(schoolExperience),
                            savedSubSpell.effect(),
                            savedSubSpell.target(),
                            savedSubSpell.magnitude(),
                            savedSubSpell.duration());
        }
        return manaCost;
    }
}
