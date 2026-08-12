package net.suaptinstallkuma.create_vault_extraction;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

@EventBusSubscriber(modid = Create_vault_extraction.MODID)
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static {
        BUILDER.push("vault");
    }

    public static final ModConfigSpec.IntValue COOLDOWN_TICKS_NORMAL = BUILDER
            .comment("Cooldown (in ticks) before a normal (non-ominous) automatable vault can be triggered again. Default: 6000 (5 minutes).")
            .defineInRange("cooldownTicksNormal", 6000, 0, Integer.MAX_VALUE);

    public static final ModConfigSpec.IntValue COOLDOWN_TICKS_OMINOUS = BUILDER
            .comment("Cooldown (in ticks) before an ominous automatable vault can be triggered again. Default: 12000 (10 minutes).")
            .defineInRange("cooldownTicksOminous", 12000, 0, Integer.MAX_VALUE);

    public static final ModConfigSpec.DoubleValue TRIAL_SPAWNER_BREAK_SPEED_MULTIPLIER = BUILDER
            .comment("Multiplier applied to how fast minecraft:trial_spawner can be mined (does not change what it drops — it "
                    + "never drops anything vanilla, with or without Silk Touch, and that is untouched by this setting). "
                    + "Vanilla trial spawners have a hardness of 50, making them extremely slow to mine; a multiplier of 25 "
                    + "brings that down to roughly hardness-2 territory, a bit tougher than stone but breakable in a few "
                    + "seconds with a decent pickaxe. Set to 1.0 to restore vanilla mining time.")
            .defineInRange("trialSpawnerBreakSpeedMultiplier", 25.0, 1.0, 1000.0);

    static {
        BUILDER.pop();
        BUILDER.push("worldgen");
    }

    public static final ModConfigSpec.BooleanValue REPLACE_VAULTS_IN_WORLDGEN = BUILDER
            .comment("Whether vanilla vaults generated in Trial Chambers are automatically replaced with automatable vaults.")
            .define("replaceVaultsInWorldgen", true);

    public static final ModConfigSpec.BooleanValue REPLACE_OMINOUS_VAULTS = BUILDER
            .comment("Whether ominous vaults are included in the automatic worldgen replacement (requires replaceVaultsInWorldgen).")
            .define("replaceOminousVaults", true);

    static {
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    public static int cooldownTicksNormal;
    public static int cooldownTicksOminous;
    public static boolean replaceVaultsInWorldgen;
    public static boolean replaceOminousVaults;
    public static double trialSpawnerBreakSpeedMultiplier;

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {
        cooldownTicksNormal = COOLDOWN_TICKS_NORMAL.get();
        cooldownTicksOminous = COOLDOWN_TICKS_OMINOUS.get();
        replaceVaultsInWorldgen = REPLACE_VAULTS_IN_WORLDGEN.get();
        replaceOminousVaults = REPLACE_OMINOUS_VAULTS.get();
        trialSpawnerBreakSpeedMultiplier = TRIAL_SPAWNER_BREAK_SPEED_MULTIPLIER.get();
    }

    public static int cooldownTicks(boolean ominous) {
        return ominous ? cooldownTicksOminous : cooldownTicksNormal;
    }
}
