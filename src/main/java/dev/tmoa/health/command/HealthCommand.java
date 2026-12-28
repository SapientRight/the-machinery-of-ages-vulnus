package dev.tmoa.health.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.tmoa.health.HealthMod;
import dev.tmoa.health.HealthNetwork;
import dev.tmoa.health.body.PlayerBody;
import dev.tmoa.health.damage.DamageEvents;
import dev.tmoa.health.rules.Illnesses;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;
import dev.tmoa.health.rules.WoundType;
import dev.tmoa.health.rules.Wounding;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.function.Function;
import java.util.stream.Stream;

/**
 * For operators and tests:
 * <ul>
 * <li>/tmoa_health heal &lt;player&gt;
 * <li>/tmoa_health wound &lt;player&gt; &lt;part&gt; &lt;wound&gt;
 * <li>/tmoa_health ill &lt;player&gt; &lt;illness&gt; &lt;stage&gt;, where stage 0 ends the illness
 * </ul>
 */
@EventBusSubscriber(modid = HealthMod.ID)
public final class HealthCommand {
    private HealthCommand() {
    }

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(HealthMod.ID).requires(source -> source.hasPermission(2))
                .then(heal()).then(ill()).then(wound()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> heal() {
        return Commands.literal("heal").then(player().executes(HealthCommand::heal));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> ill() {
        return Commands.literal("ill").then(player()
                .then(word("illness", Illnesses.Kind.ALL, kind -> kind.id)
                        .then(Commands.argument("stage", IntegerArgumentType.integer(0, 3)).executes(HealthCommand::ill))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> wound() {
        return Commands.literal("wound").then(player()
                .then(word("part", Part.ALL, part -> part.id)
                        .then(word("wound", WoundType.ALL, type -> type.id).executes(HealthCommand::wound))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> player() {
        return Commands.argument("player", EntityArgument.player());
    }

    /** An argument with one of these names, suggested while typing. */
    private static <T> RequiredArgumentBuilder<CommandSourceStack, String> word(String name, T[] all, Function<T, String> id) {
        return Commands.argument(name, StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(Stream.of(all).map(id), builder));
    }

    private static int heal(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        PlayerBody state = player.getData(HealthMod.BODY);
        state.body.clear();
        state.owed = 0;
        state.awake = true;
        player.setHealth(player.getMaxHealth());
        HealthNetwork.sync(player, state);
        return done(context, Component.translatable("tmoa_health.command.healed", player.getDisplayName()));
    }

    private static int ill(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        String id = StringArgumentType.getString(context, "illness");
        Illnesses.Kind kind = Illnesses.Kind.byId(id);
        if (kind == null) {
            return failed(context, Component.translatable("tmoa_health.command.unknown", id));
        }
        PlayerBody state = player.getData(HealthMod.BODY);
        int stage = Math.min(kind.worst, IntegerArgumentType.getInteger(context, "stage"));
        state.body.ill.set(kind, stage, Tuning.active);
        state.awake = true;
        HealthNetwork.sync(player, state);
        return done(context, Component.translatable("tmoa_health.command.added", player.getDisplayName(), id, stage));
    }

    private static int wound(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        String partId = StringArgumentType.getString(context, "part"), typeId = StringArgumentType.getString(context, "wound");
        Part part = Part.byId(partId);
        WoundType type = WoundType.byId(typeId);
        if (part == null || type == null) {
            return failed(context, Component.translatable("tmoa_health.command.unknown", part == null ? partId : typeId));
        }
        PlayerBody state = player.getData(HealthMod.BODY);
        Wound wound = Wounding.put(state.body, part, type, Tuning.active);
        if (wound == null) {
            return failed(context, Component.translatable("tmoa_health.command.full"));
        }
        DamageEvents.made(player, wound, null);
        HealthNetwork.sync(player, state);
        return done(context, Component.translatable("tmoa_health.command.added", player.getDisplayName(),
                Component.translatable("tmoa_health.part." + part.id), Component.translatable("tmoa_health.wound." + type.id)));
    }

    private static int done(CommandContext<CommandSourceStack> context, Component text) {
        context.getSource().sendSuccess(() -> text, true);
        return 1;
    }

    private static int failed(CommandContext<CommandSourceStack> context, Component text) {
        context.getSource().sendFailure(text);
        return 0;
    }
}
