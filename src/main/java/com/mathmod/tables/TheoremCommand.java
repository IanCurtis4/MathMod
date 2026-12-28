package com.mathmod.tables;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mathmod.program.ProgramNameComponents;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramStorage;
import com.mathmod.runes.ProgramGraph;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /mathmod theorem} writes the file of the magic in the hand, so that nobody has to write a program by hand. */
public final class TheoremCommand {
    private static final String KEY = "command.mathmod.theorem.";
    private static final SimpleCommandExceptionType NOTHING = new SimpleCommandExceptionType(Component.translatable(KEY + "nothing"));
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private TheoremCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("mathmod")
                .then(Commands.literal("theorem").requires(source -> source.hasPermission(2)).executes(context -> write(context.getSource()))));
    }

    private static int write(CommandSourceStack source) throws CommandSyntaxException {
        ItemStack held = source.getPlayerOrException().getMainHandItem();
        String file = file(held);
        source.sendSuccess(() -> Component.translatable(KEY + "written", ProgramNameComponents.displayName(held, ProgramStorage.get(held).orElseThrow())).append(" ")
                .append(Component.translatable(KEY + "copy").withStyle(style -> style.withColor(ChatFormatting.GREEN).withUnderlined(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, file))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable(KEY + "copy.hint", TheoremEdit.FOLDER))))), false);
        return 1;
    }

    static String file(ItemStack held) throws CommandSyntaxException {
        ProgramGraph program = ProgramStorage.get(held).orElseThrow(NOTHING::create);
        return GSON.toJson(ProgramPresets.presetForGraph(program).filter(any -> ProgramStorage.getName(held).isEmpty()).map(TheoremEdit::file)
                .orElseGet(() -> TheoremEdit.file(ProgramNameComponents.displayName(held, program).getString(), program)));
    }
}
