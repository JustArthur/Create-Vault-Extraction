package net.suaptinstallkuma.create_vault_extraction.client.config;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.suaptinstallkuma.create_vault_extraction.Config;

public class ClothConfigScreenFactory implements IConfigScreenFactory {

    private static final String PREFIX = "config.create_vault_extraction.";

    @Override
    public Screen createScreen(ModContainer container, Screen modListScreen) {
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(modListScreen)
                .setTitle(Component.translatable(PREFIX + "title"))
                .setSavingRunnable(Config.SPEC::save);
        ConfigEntryBuilder entryBuilder = builder.entryBuilder();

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

        return builder.build();
    }
}
