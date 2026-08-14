package net.suaptinstallkuma.create_vault_extraction.command;

import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.suaptinstallkuma.create_vault_extraction.Create_vault_extraction;
import net.suaptinstallkuma.create_vault_extraction.service.VaultDowngradeService;

@EventBusSubscriber(modid = Create_vault_extraction.MODID)
public class ModCommands {

    private static final int PERMISSION_LEVEL = 2;

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal(Create_vault_extraction.MODID)
                        .then(Commands.literal("downgrade")
                                .requires(source -> source.hasPermission(PERMISSION_LEVEL))
                                .executes(ModCommands::promptConfirmation)
                                .then(Commands.literal("confirm")
                                        .executes(ModCommands::runDowngrade))));
    }

    private static int promptConfirmation(CommandContext<CommandSourceStack> context) {
        context.getSource().sendSuccess(() -> Component.translatable("command.create_vault_extraction.downgrade.confirm_prompt"), false);
        return 1;
    }

    private static int runDowngrade(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();

        VaultDowngradeService.Result result = VaultDowngradeService.downgradeLoadedChunks(level);

        source.sendSuccess(() -> Component.translatable("command.create_vault_extraction.downgrade.result", result.converted()), true);
        if (result.lootLostWarnings() > 0) {
            source.sendSuccess(() -> Component.translatable("command.create_vault_extraction.downgrade.loot_warning", result.lootLostWarnings()), false);
        }
        return result.converted();
    }
}
