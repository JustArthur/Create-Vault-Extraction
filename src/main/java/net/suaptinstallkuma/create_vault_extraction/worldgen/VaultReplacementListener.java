package net.suaptinstallkuma.create_vault_extraction.worldgen;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.suaptinstallkuma.create_vault_extraction.Config;
import net.suaptinstallkuma.create_vault_extraction.Create_vault_extraction;
import net.suaptinstallkuma.create_vault_extraction.block.AutomatableVaultBlock;
import net.suaptinstallkuma.create_vault_extraction.registry.ModAttachments;
import net.suaptinstallkuma.create_vault_extraction.registry.ModBlocks;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.Deque;

@EventBusSubscriber(modid = Create_vault_extraction.MODID)
public class VaultReplacementListener {

    private static final Logger LOGGER = LogUtils.getLogger();

    private record PendingReplacement(ServerLevel level, BlockPos pos) {
    }

    private static final Deque<PendingReplacement> PENDING = new ArrayDeque<>();

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!Config.replaceVaultsInWorldgen) {
            return;
        }

        LevelAccessor levelAccessor = event.getLevel();
        if (!(levelAccessor instanceof ServerLevel level)) {
            return;
        }

        ChunkAccess chunk = event.getChunk();
        ChunkPos chunkPos = chunk.getPos();

        if (chunk.getData(ModAttachments.VAULT_SCAN_COMPLETE)) {
            return;
        }

        Structure trialChambers = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(BuiltinStructures.TRIAL_CHAMBERS);
        if (trialChambers != null) {
            StructureStart start = findStructureStart(level, chunk, trialChambers);
            if (start != null && start.isValid()) {
                collectVaultsInChunk(level, chunkPos, start.getBoundingBox());
            }
        }

        chunk.setData(ModAttachments.VAULT_SCAN_COMPLETE, true);
    }

    private static StructureStart findStructureStart(ServerLevel level, ChunkAccess chunk, Structure structure) {
        StructureStart start = chunk.getAllStarts().get(structure);
        if (start != null) {
            return start;
        }

        LongSet references = chunk.getAllReferences().get(structure);
        if (references == null || references.isEmpty()) {
            return null;
        }

        for (long packedOriginPos : references) {
            ChunkPos originPos = new ChunkPos(packedOriginPos);
            ChunkAccess originChunk = level.getChunk(originPos.x, originPos.z, ChunkStatus.STRUCTURE_STARTS, false);
            if (originChunk == null) {
                continue;
            }
            StructureStart originStart = originChunk.getAllStarts().get(structure);
            if (originStart != null) {
                return originStart;
            }
        }
        return null;
    }

    private static void collectVaultsInChunk(ServerLevel level, ChunkPos chunkPos, BoundingBox structureBounds) {
        int minX = Math.max(structureBounds.minX(), chunkPos.getMinBlockX());
        int maxX = Math.min(structureBounds.maxX(), chunkPos.getMaxBlockX());
        int minZ = Math.max(structureBounds.minZ(), chunkPos.getMinBlockZ());
        int maxZ = Math.min(structureBounds.maxZ(), chunkPos.getMaxBlockZ());
        int minY = structureBounds.minY();
        int maxY = structureBounds.maxY();

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    cursor.set(x, y, z);
                    BlockState state = level.getBlockState(cursor);
                    if (!state.is(Blocks.VAULT)) {
                        continue;
                    }

                    boolean ominous = state.getValue(net.minecraft.world.level.block.VaultBlock.OMINOUS);
                    if (ominous && !Config.replaceOminousVaults) {
                        continue;
                    }

                    BlockPos queuedPos = cursor.immutable();
                    PENDING.add(new PendingReplacement(level, queuedPos));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }

        PendingReplacement pending;
        while ((pending = PENDING.poll()) != null) {
            ServerLevel level = pending.level();
            BlockPos pos = pending.pos();

            BlockState state = level.getBlockState(pos);
            if (!state.is(Blocks.VAULT)) {
                continue;
            }

            boolean ominous = state.getValue(net.minecraft.world.level.block.VaultBlock.OMINOUS);
            if (ominous && !Config.replaceOminousVaults) {
                continue;
            }

            BlockState replacement = ModBlocks.AUTOMATABLE_VAULT.get().defaultBlockState()
                    .setValue(AutomatableVaultBlock.FACING, state.getValue(net.minecraft.world.level.block.VaultBlock.FACING))
                    .setValue(AutomatableVaultBlock.OMINOUS, ominous);
            level.setBlock(pos, replacement, 3);
        }
    }
}
