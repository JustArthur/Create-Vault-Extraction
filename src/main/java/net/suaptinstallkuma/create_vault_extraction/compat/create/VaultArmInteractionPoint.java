package net.suaptinstallkuma.create_vault_extraction.compat.create;

import com.simibubi.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.suaptinstallkuma.create_vault_extraction.block.AutomatableVaultBlockEntity;

public class VaultArmInteractionPoint extends AllArmInteractionPointTypes.DepositOnlyArmInteractionPoint {

    public VaultArmInteractionPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
        super(type, level, pos, state);
    }

    @Override
    public ItemStack insert(ArmBlockEntity arm, ItemStack stack, boolean simulate) {
        IItemHandler handler = getHandler(arm);
        if (handler == null) {
            return stack;
        }
        return ItemHandlerHelper.insertItemStacked(handler, stack, simulate);
    }

    @Override
    public int getSlotCount(ArmBlockEntity arm) {
        return AutomatableVaultBlockEntity.SLOTS;
    }
}
