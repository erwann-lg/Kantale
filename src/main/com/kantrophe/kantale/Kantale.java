package com.kantrophe.kantale;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.kantrophe.kantale.commands.PlayerStatsCommand;
import com.kantrophe.kantale.components.PlayerMagicComponent;
import com.kantrophe.kantale.events.GiveStatExpEvent;
import com.kantrophe.kantale.events.StatLevelUpEvent;
import com.kantrophe.kantale.handlers.GiveStatExpHandler;
import com.kantrophe.kantale.handlers.StatLevelUpHandler;
import com.kantrophe.kantale.Interactions.SpellInteraction;
import com.kantrophe.kantale.Interactions.SpellMakerInteraction;
import com.kantrophe.kantale.Interactions.SpellSelectInteraction;
import com.kantrophe.kantale.spells.SpellTable;
import com.kantrophe.kantale.systems.DamageSystem;
import com.kantrophe.kantale.systems.KillSystem;
import com.kantrophe.kantale.systems.MovementExpSystem;
import com.kantrophe.kantale.systems.PlayerLogSystem;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

public class Kantale extends JavaPlugin {

    private static Kantale instance;

    /**
     * Constructor for the plugin.
     *
     * @param init Plugin initialization context.
     */
    public Kantale(@NonNullDecl JavaPluginInit init) {
        super(init);
    }

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    public static Kantale get() {
        return instance;
    }

    @Override
    protected void setup() {

        var registry = getEntityStoreRegistry();

        var rpgType = registry.registerComponent(
                PlayerMagicComponent.class,
                "Kantale_PlayerData",
                PlayerMagicComponent.CODEC
        );
        PlayerMagicComponent.setComponentType(rpgType);

        registry.registerSystem(new PlayerLogSystem());
        registry.registerSystem(new KillSystem());
        registry.registerSystem(new DamageSystem());
        registry.registerSystem(new MovementExpSystem());

        getEventRegistry().register(GiveStatExpEvent.class, new GiveStatExpHandler());
        getEventRegistry().register(StatLevelUpEvent.class, new StatLevelUpHandler());

        getCommandRegistry().registerCommand(new PlayerStatsCommand());

        (LOGGER.atInfo()).log("Setting up plugin " + this.getName());
        Interaction.CODEC.register("SpellCastInteraction", SpellInteraction.class, SpellInteraction.CODEC);
        Interaction.CODEC.register("SpellMakerInteraction", SpellMakerInteraction.class, SpellMakerInteraction.CODEC);
        Interaction.CODEC.register("SpellSelectInteraction", SpellSelectInteraction.class, SpellSelectInteraction.CODEC);

        SpellTable.SkillsId.setIndices();
    }
}
