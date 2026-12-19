package me.luligabi.amimi.client;

import aztech.modern_industrialization.util.TextHelper;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import me.luligabi.amimi.common.util.Lang;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

public class ClientCommand {

    public static void init() {
        NeoForge.EVENT_BUS.addListener(RegisterClientCommandsEvent.class, event -> {
            LiteralCommandNode<CommandSourceStack> main = event.getDispatcher().register(
                Commands.literal("amimi_client")
                    .then(
                        Commands.literal("dismissHologramTip")
                            .executes(ClientCommand::dismissHologramTip)
                    )
            );

            event.getDispatcher().register(Commands.literal("amimiclient").redirect(main));
            event.getDispatcher().register(Commands.literal("amimi_c").redirect(main));
            event.getDispatcher().register(Commands.literal("amimic").redirect(main));
        });
    }

    private static int dismissHologramTip(CommandContext<CommandSourceStack> ctx) {
        ClientConfig.INSTANCE.dismissHologramTip.set(true);
        ClientConfig.INSTANCE.dismissHologramTip.save();
        ctx.getSource().sendSuccess(() -> Lang.HOLOGRAM_TIP_DISMISSED.text().withStyle(TextHelper.NUMBER_TEXT), false);
        return 1;
    }

}
