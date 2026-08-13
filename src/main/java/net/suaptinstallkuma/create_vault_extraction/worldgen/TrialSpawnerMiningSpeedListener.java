package net.suaptinstallkuma.create_vault_extraction.worldgen;

import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.suaptinstallkuma.create_vault_extraction.Config;
import net.suaptinstallkuma.create_vault_extraction.Create_vault_extraction;

@EventBusSubscriber(modid = Create_vault_extraction.MODID)
public class TrialSpawnerMiningSpeedListener {

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (!event.getState().is(Blocks.TRIAL_SPAWNER)) {
            return;
        }
        event.setNewSpeed((float) (event.getOriginalSpeed() * Config.trialSpawnerBreakSpeedMultiplier));
    }
}
