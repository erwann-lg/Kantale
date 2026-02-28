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
import com.kantrophe.kantale.spells.SpellTable.SubSpell;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import javax.annotation.Nonnull;

public class SpellSelectPage extends InteractiveCustomUIPage<SpellSelectPage.SpellSelectData> {

    public static class SpellSelectData {

        public String action; // Button action identifier
        public String spellName; // TextField

        public static final BuilderCodec<SpellSelectData> CODEC = BuilderCodec.builder(SpellSelectData.class, SpellSelectData::new)

                // Regular field - which button was clicked
                .append(new KeyedCodec<>("Action", Codec.STRING), (SpellSelectData o, String v) -> o.action = v, (SpellSelectData o) -> o.action)
                .add()
                .append(new KeyedCodec<>("@SpellName", Codec.STRING), (SpellSelectData o, String v) -> o.spellName = v, (SpellSelectData o) -> o.spellName)
                .add()
                .build();
    }

    public SpellSelectPage(@Nonnull PlayerRef playerRef) {
        super(playerRef, CustomPageLifetime.CanDismissOrCloseThroughInteraction, SpellSelectData.CODEC);
    }

    @Override
    public void build(
            @Nonnull Ref<EntityStore> ref,
            @Nonnull UICommandBuilder commandBuilder,
            @Nonnull UIEventBuilder eventBuilder,
            @Nonnull Store<EntityStore> store
    ) {
        // Load the form UI
        commandBuilder.append("Pages/SpellSelectPage.ui");

        ObjectArrayList<DropdownEntryInfo> spells = new ObjectArrayList<>();
        PlayerMagicComponent magicComponent = store.getComponent(playerRef.getReference(), PlayerMagicComponent.getComponentType());

        if (magicComponent != null && magicComponent.hasSpells()){
            for (String spellName : magicComponent.getSpells())
                spells.add(new DropdownEntryInfo(LocalizableString.fromString(spellName), spellName));

            commandBuilder.set("#SpellOption.Entries", spells);
        }

        EventData update = new EventData()
                .append("Action", "Update")
                .append("@SpellName", "#SpellOption.Value");

        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged,"#SpellOption",update);

        EventData save = new EventData()
                .append("Action", "Save")
                .append("@SpellName", "#SpellOption.Value");

        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating,"#SaveButton",save);

        eventBuilder.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#CancelButton",
                new EventData().append("Action", "Cancel")
        );

        EventData remove = new EventData()
                .append("Action", "Remove")
                .append("@SpellName", "#SpellOption.Value");

        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating,"#RemoveButton",remove);
    }

    @Override
    public void handleDataEvent(
            @Nonnull Ref<EntityStore> ref,
            @Nonnull Store<EntityStore> store,
            @Nonnull SpellSelectData data
    ) {
        Player player = store.getComponent(ref, Player.getComponentType());

        switch (data.action) {
            case "Update" -> {
                UICommandBuilder commandBuilder = new UICommandBuilder();
                commandBuilder.set("#SpellName.Text", data.spellName);
                PlayerMagicComponent magicComponent = store.getComponent(playerRef.getReference(), PlayerMagicComponent.getComponentType());
                final SpellConfig config = magicComponent.getSpellConfig(data.spellName);
                commandBuilder.clear("#SpellInfo");
                int index = 0;

                for (SubSpell subSpell : config.getSubSpells()) {
                    commandBuilder.append("#SpellInfo", "Pages/SubSpellInfoLabel.ui");
                    commandBuilder.set("#SpellInfo" + '[' + index + ']' + " #SubSpellInfo.Text", subSpell.effect().toString());
                    index++;
                }
                commandBuilder.set("#ManaCost.Text", config.getCost().toString());
                sendUpdate(commandBuilder);
            }
            case "Save" -> {
                String name = data.spellName != null ? data.spellName : "unnamed";
                playerRef.sendMessage(Message.raw("Selected spell: " + name));
                PlayerMagicComponent magicComponent = store.getComponent(playerRef.getReference(), PlayerMagicComponent.getComponentType());

                if (magicComponent != null)
                    magicComponent.selectSpell(data.spellName);

                player.getPageManager().setPage(ref, store, Page.None);
            }
            case "Remove" -> {
                String name = data.spellName != null ? data.spellName : "unnamed";
                playerRef.sendMessage(Message.raw("Selected spell: " + name));
                PlayerMagicComponent magicComponent = store.getComponent(playerRef.getReference(), PlayerMagicComponent.getComponentType());

                if (magicComponent != null) {
                    magicComponent.removeSpell(data.spellName);
                    ObjectArrayList<DropdownEntryInfo> spells = new ObjectArrayList<>();

                    if (magicComponent.hasSpells())
                        for (String spellName : magicComponent.getSpells())
                            spells.add(new DropdownEntryInfo(LocalizableString.fromString(spellName), spellName));

                    UICommandBuilder commandBuilder = new UICommandBuilder();
                    commandBuilder.clear("#SpellInfo");
                    commandBuilder.set("#SpellOption.Entries", spells);
                    commandBuilder.set("#SpellName.Text", "");
                    sendUpdate(commandBuilder);
                }
            }
            case null, default -> player.getPageManager().setPage(ref, store, Page.None);
        }
    }
}