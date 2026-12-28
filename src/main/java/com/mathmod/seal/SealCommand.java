package com.mathmod.seal;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** {@code /mathmod seal}: which sealed blocks there are, and one of them back when its item is lost. */
public final class SealCommand {
    private static final String KEY = "command.mathmod.seal.";
    private static final String NUMBER = "number";
    /** The newest ones, so that the chat is not flooded. */
    private static final int MOST_LINES = 20;
    private static final DynamicCommandExceptionType UNKNOWN = new DynamicCommandExceptionType(number -> Component.translatable(KEY + "unknown", number));
    private static final DynamicCommandExceptionType STANDS = new DynamicCommandExceptionType(message -> (Component) message);

    private SealCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("mathmod").then(Commands.literal("seal").requires(source -> source.hasPermission(2))
                .then(Commands.literal("list").executes(context -> list(context.getSource())))
                .then(Commands.literal("give").then(Commands.argument(NUMBER, IntegerArgumentType.integer(1))
                        .executes(context -> give(context.getSource(), IntegerArgumentType.getInteger(context, NUMBER)))))));
    }

    static int list(CommandSourceStack source) {
        Map<Integer, SealVault.Sealed> waiting = SealVault.get(source.getServer()).waiting();
        if (waiting.isEmpty()) {
            source.sendSuccess(() -> Component.translatable(KEY + "none"), false);
            return 0;
        }
        source.sendSuccess(() -> Component.translatable(KEY + "count", waiting.size()), false);
        List<Integer> numbers = new ArrayList<>(waiting.keySet()).reversed();
        for (int number : numbers.subList(0, Math.min(MOST_LINES, numbers.size()))) {
            Component line = line(number, waiting.get(number)).copy().withStyle(style -> style.withColor(ChatFormatting.GRAY)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/mathmod seal give " + number)));
            source.sendSuccess(() -> line, false);
        }
        return waiting.size();
    }

    private static Component line(int number, SealVault.Sealed sealed) {
        Component name = sealed.content(number).name();
        return sealed.home().<Component>map(home -> {
            BlockPos pos = home.pos();
            return Component.translatable(KEY + "standing", number, name, pos.getX(), pos.getY(), pos.getZ(), home.dimension().location().toString());
        }).orElseGet(() -> Component.translatable(KEY + "carried", number, name));
    }

    static int give(CommandSourceStack source, int number) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SealVault vault = SealVault.get(source.getServer());
        SealVault.Sealed sealed = vault.find(number).orElseThrow(() -> UNKNOWN.create(number));
        GlobalPos home = sealed.home().orElse(null);
        if (home != null && SealVault.stands(source.getServer(), number, home)) {
            throw STANDS.create(Component.translatable(KEY + "stands", number, home.pos().getX(), home.pos().getY(), home.pos().getZ()));
        }
        vault.release(number);
        player.getInventory().placeItemBackInInventory(sealed.content(number).item());
        source.sendSuccess(() -> Component.translatable(KEY + "given", number), true);
        return 1;
    }
}
