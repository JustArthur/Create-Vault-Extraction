package net.suaptinstallkuma.create_vault_extraction.compat.create;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.suaptinstallkuma.create_vault_extraction.registry.ModBlocks;

/**
 * Matches only {@link net.suaptinstallkuma.create_vault_extraction.block.AutomatableVaultBlock} — a
 * mod-specific block instance, so there's no risk of a vanilla Create {@code ArmInteractionPointType}
 * (Depot, Funnel, Chest, ...) matching it first regardless of registration/priority order.
 */
public class VaultArmInteractionPointType extends ArmInteractionPointType {

    @Override
    public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
        return state.is(ModBlocks.AUTOMATABLE_VAULT.get());
    }

    @Override
    public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
        return new VaultArmInteractionPoint(this, level, pos, state);
    }
}
