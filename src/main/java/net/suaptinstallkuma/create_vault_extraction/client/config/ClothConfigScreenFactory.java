package net.suaptinstallkuma.create_vault_extraction.client.config;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.suaptinstallkuma.create_vault_extraction.Config;

import java.util.Optional;

public class ClothConfigScreenFactory implements IConfigScreenFactory {

    private static final String PREFIX = "config.create_vault_extraction.";

    @Override
    public Screen createScreen(ModContainer container, Screen modListScreen) {
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(modListScreen)
                .setTitle(Component.translatable(PREFIX + "title"))
                .setSavingRunnable(Config.SPEC::save);
        ConfigEntryBuilder entryBuilder = builder.entryBuilder();
        Screen[] configScreen = new Screen[1];

        ConfigCategory vault = builder.getOrCreateCategory(Component.translatable(PREFIX + "category.vault"));

        vault.addEntry(entryBuilder.startIntField(
                        Component.translatable(PREFIX + "cooldown_normal"),
                        Config.COOLDOWN_TICKS_NORMAL.get())
                .setDefaultValue(6000)
                .setMin(0)
                .setMax(Integer.MAX_VALUE)
                .setTooltip(Component.translatable(PREFIX + "cooldown_normal.tooltip"))
                .setSaveConsumer(Config.COOLDOWN_TICKS_NORMAL::set)
                .build());

        vault.addEntry(entryBuilder.startIntField(
                        Component.translatable(PREFIX + "cooldown_ominous"),
                        Config.COOLDOWN_TICKS_OMINOUS.get())
                .setDefaultValue(12000)
                .setMin(0)
                .setMax(Integer.MAX_VALUE)
                .setTooltip(Component.translatable(PREFIX + "cooldown_ominous.tooltip"))
                .setSaveConsumer(Config.COOLDOWN_TICKS_OMINOUS::set)
                .build());

        ConfigCategory worldgen = builder.getOrCreateCategory(Component.translatable(PREFIX + "category.worldgen"));

        worldgen.addEntry(entryBuilder.startBooleanToggle(
                        Component.translatable(PREFIX + "replace_vaults_in_worldgen"),
                        Config.REPLACE_VAULTS_IN_WORLDGEN.get())
                .setDefaultValue(true)
                .setTooltip(Component.translatable(PREFIX + "replace_vaults_in_worldgen.tooltip"))
                .setSaveConsumer(Config.REPLACE_VAULTS_IN_WORLDGEN::set)
                .build());

        worldgen.addEntry(entryBuilder.startBooleanToggle(
                        Component.translatable(PREFIX + "replace_ominous_vaults"),
                        Config.REPLACE_OMINOUS_VAULTS.get())
                .setDefaultValue(true)
                .setTooltip(Component.translatable(PREFIX + "replace_ominous_vaults.tooltip"))
                .setSaveConsumer(Config.REPLACE_OMINOUS_VAULTS::set)
                .build());

        ConfigCategory trialSpawner = builder.getOrCreateCategory(Component.translatable(PREFIX + "category.trial_spawner"));

        trialSpawner.addEntry(entryBuilder.startDoubleField(
                        Component.translatable(PREFIX + "trial_spawner_break_speed_multiplier"),
                        Config.TRIAL_SPAWNER_BREAK_SPEED_MULTIPLIER.get())
                .setDefaultValue(25.0)
                .setMin(1.0)
                .setMax(1000.0)
                .setTooltip(Component.translatable(PREFIX + "trial_spawner_break_speed_multiplier.tooltip"))
                .setSaveConsumer(Config.TRIAL_SPAWNER_BREAK_SPEED_MULTIPLIER::set)
                .build());

        ConfigCategory maintenance = builder.getOrCreateCategory(Component.translatable(PREFIX + "category.maintenance"));

        maintenance.addEntry(new ActionButtonEntry(
                Component.translatable(PREFIX + "downgrade_button"),
                Component.translatable(PREFIX + "downgrade_button.action"),
                () -> Minecraft.getInstance().level != null && Minecraft.getInstance().player != null
                        && Minecraft.getInstance().player.hasPermissions(2),
                () -> Optional.of(new Component[]{Component.translatable(
                        Minecraft.getInstance().level != null
                                ? PREFIX + "downgrade_button.tooltip"
                                : PREFIX + "downgrade_button.disabled_tooltip")}),
                entry -> onDowngradePressed(configScreen[0])));

        Screen screen = builder.build();
        configScreen[0] = screen;
        return screen;
    }

    private void onDowngradePressed(Screen parentScreen) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }

        ConfirmScreen confirmScreen = new ConfirmScreen(
                confirmed -> {
                    if (confirmed && minecraft.player != null && minecraft.player.connection != null) {
                        minecraft.player.connection.sendCommand("create_vault_extraction downgrade confirm");
                        minecraft.player.displayClientMessage(
                                Component.translatable(PREFIX + "downgrade_button.requested"), false);
                    }
                    minecraft.setScreen(parentScreen);
                },
                Component.translatable(PREFIX + "downgrade_confirm.title"),
                Component.translatable(PREFIX + "downgrade_confirm.message"));
        minecraft.setScreen(confirmScreen);
    }
}
