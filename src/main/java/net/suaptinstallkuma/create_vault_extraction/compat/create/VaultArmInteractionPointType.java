package net.suaptinstallkuma.create_vault_extraction.compat.create;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.suaptinstallkuma.create_vault_extraction.registry.ModBlocks;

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
