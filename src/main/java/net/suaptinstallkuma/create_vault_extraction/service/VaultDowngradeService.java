package net.suaptinstallkuma.create_vault_extraction.service;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.suaptinstallkuma.create_vault_extraction.block.AutomatableVaultBlock;
import net.suaptinstallkuma.create_vault_extraction.block.AutomatableVaultBlockEntity;
import net.suaptinstallkuma.create_vault_extraction.worldgen.LoadedChunkTracker;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

public final class VaultDowngradeService {

    private static final Logger LOGGER = LogUtils.getLogger();

    private VaultDowngradeService() {
    }

    public record Result(int converted, int lootLostWarnings) {
    }

    public static Result downgradeLoadedChunks(ServerLevel level) {
        List<BlockPos> targets = new ArrayList<>();
        for (ChunkPos chunkPos : LoadedChunkTracker.getLoadedChunks(level)) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(chunkPos.x, chunkPos.z);
            if (chunk == null) {
                continue;
            }
            for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                if (blockEntity instanceof AutomatableVaultBlockEntity) {
                    targets.add(blockEntity.getBlockPos().immutable());
                }
            }
        }

        int converted = 0;
        int lootLostWarnings = 0;

        for (BlockPos pos : targets) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof AutomatableVaultBlock)) {
                continue;
            }
            if (!(level.getBlockEntity(pos) instanceof AutomatableVaultBlockEntity vault)) {
                continue;
            }

            if (hasUnretrievedLoot(vault)) {
                lootLostWarnings++;
                LOGGER.warn("[VaultDowngrade] Vault at {} still contained unretrieved loot when converted back to a vanilla vault - that loot is lost.", pos);
            }

            boolean ominous = state.getValue(AutomatableVaultBlock.OMINOUS);
            BlockState replacement = Blocks.VAULT.defaultBlockState()
                    .setValue(VaultBlock.FACING, state.getValue(AutomatableVaultBlock.FACING))
                    .setValue(VaultBlock.OMINOUS, ominous);
            level.setBlock(pos, replacement, 3);
            converted++;
        }

        LOGGER.info("[VaultDowngrade] Converted {} automated vault(s) back to vanilla in loaded chunks of {} ({} with lost loot).",
                converted, level.dimension().location(), lootLostWarnings);
        return new Result(converted, lootLostWarnings);
    }

    private static boolean hasUnretrievedLoot(AutomatableVaultBlockEntity vault) {
        ItemStackHandler inventory = vault.getInventory();
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
