package com.kantrophe.kantale.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.kantrophe.kantale.components.PlayerMagicComponent;
import com.kantrophe.kantale.spells.SpellTable.SkillsId;
import com.kantrophe.kantale.spells.SpellTable;

import javax.annotation.Nonnull;
import java.util.Map;

public class PlayerStatsCommand extends AbstractPlayerCommand {

    public PlayerStatsCommand() {
        super("spellstats", "Shows player stats");
    }

    @Override
    protected void execute(
            @Nonnull CommandContext context,
            @Nonnull Store<EntityStore> store,
            @Nonnull Ref<EntityStore> ref,
            @Nonnull PlayerRef playerRef,
            @Nonnull World world
    ) {
        PlayerMagicComponent magicComponent = store.getComponent(ref, PlayerMagicComponent.getComponentType());
        for (Map.Entry<Integer,Long> skill : magicComponent.getSkills().entrySet()){
            playerRef.sendMessage(
                    Message.raw(SkillsId.fromIndex(skill.getKey()).getDisplayName() + ": Level %d, Experience %d".formatted(
                            SpellTable.getStatLevel(skill.getValue()),
                            skill.getValue()
                            )
                    )
            );
        }
    }
}