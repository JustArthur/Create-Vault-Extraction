package net.suaptinstallkuma.create_vault_extraction.worldgen;

import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.suaptinstallkuma.create_vault_extraction.Config;
import net.suaptinstallkuma.create_vault_extraction.Create_vault_extraction;

/**
 * Speeds up mining {@code minecraft:trial_spawner} without touching the block itself: no custom
 * block, no reflection/mixin on {@code BlockBehaviour}'s hardness field, and no datapack/loot-table
 * changes — vanilla trial spawners already drop nothing at all (even with Silk Touch), and that stays
 * completely untouched here. Vanilla's mining hardness (50, functionally near-unbreakable) is only an
 * obstacle to clearing a spent farm; this event just scales the effective break speed for that one
 * block via NeoForge's {@link PlayerEvent.BreakSpeed}, which is exactly what it's for. Nothing else
 * about the trial spawner (mob spawning, player detection, mob loot, key generation) is touched — all
 * of that lives in vanilla's own {@code TrialSpawnerBlockEntity}/{@code TrialSpawner} logic, untouched.
 */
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
