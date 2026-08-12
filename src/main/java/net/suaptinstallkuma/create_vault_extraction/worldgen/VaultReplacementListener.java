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

/**
 * Replaces vanilla {@code minecraft:vault} blocks generated inside Trial Chamber
 * structures with {@link AutomatableVaultBlock}, preserving facing and the
 * ominous/normal distinction (which determines the loot table and required key).
 * <p>
 * Idempotence: each chunk is scanned at most once, tracked via a persistent
 * {@link ModAttachments#VAULT_SCAN_COMPLETE} attachment. A vanilla vault is only ever
 * replaced while it is still {@code minecraft:vault}, so even a hypothetical repeat
 * scan can never re-trigger a replacement or touch a block the player placed later.
 * <p>
 * Scanning happens inside {@code ChunkEvent.Load}, which fires mid chunk-finalization —
 * other block entities in the same chunk (e.g. {@code TrialSpawnerBlockEntity}) are still
 * ticking/reconciling and read block state at this point. Calling {@code Level.setBlock}
 * directly from that handler corrupts the chunk finalization pipeline. Replacements are
 * therefore only queued during the scan and actually applied on the following global
 * server tick ({@link ServerTickEvent.Post}), once the chunk has fully settled.
 */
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
            LOGGER.debug("[VaultReplacement] Chunk {} in {} already scanned, skipping", chunkPos, level.dimension().location());
            return;
        }

        LOGGER.debug("[VaultReplacement] Scanning chunk {} in {}", chunkPos, level.dimension().location());

        Structure trialChambers = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(BuiltinStructures.TRIAL_CHAMBERS);
        if (trialChambers == null) {
            LOGGER.warn("[VaultReplacement] Could not resolve trial_chambers structure from registry");
        } else {
            StructureStart start = findStructureStart(level, chunk, trialChambers);
            if (start != null && start.isValid()) {
                LOGGER.info("[VaultReplacement] trial_chambers structure detected touching chunk {} (bounding box {})",
                        chunkPos, start.getBoundingBox());
                collectVaultsInChunk(level, chunkPos, start.getBoundingBox());
            } else {
                LOGGER.debug("[VaultReplacement] No trial_chambers structure found for chunk {}", chunkPos);
            }
        }

        chunk.setData(ModAttachments.VAULT_SCAN_COMPLETE, true);
    }

    /**
     * A structure's {@link StructureStart} is only stored via {@link ChunkAccess#getAllStarts()} on the
     * single chunk where the structure originates. Every other chunk the structure spans only carries a
     * reference (packed chunk pos) to that origin chunk via {@link ChunkAccess#getAllReferences()}, so we
     * must resolve the origin chunk to actually find the start for structures larger than one chunk (Trial
     * Chambers commonly span many chunks).
     */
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
                LOGGER.warn("[VaultReplacement] Could not load origin chunk {} referenced by structure from chunk {}",
                        originPos, chunk.getPos());
                continue;
            }
            StructureStart originStart = originChunk.getAllStarts().get(structure);
            if (originStart != null) {
                return originStart;
            }
        }
        return null;
    }

    /**
     * Only detects and queues vault positions found within this chunk — must NOT call
     * {@code Level.setBlock} here, since this runs from inside {@code ChunkEvent.Load}
     * while the chunk is still finalizing (see class javadoc).
     */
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
                        LOGGER.info("[VaultReplacement] Skipping ominous vault at {} (replaceOminousVaults=false)", cursor);
                        continue;
                    }

                    BlockPos queuedPos = cursor.immutable();
                    LOGGER.info("[VaultReplacement] Queued vault at {} (ominous={}) for deferred replacement", queuedPos, ominous);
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
                LOGGER.warn("[VaultReplacement] Skipping deferred replacement at {} in {}: block is no longer minecraft:vault (now {})",
                        pos, level.dimension().location(), state.getBlock());
                continue;
            }

            boolean ominous = state.getValue(net.minecraft.world.level.block.VaultBlock.OMINOUS);
            if (ominous && !Config.replaceOminousVaults) {
                LOGGER.info("[VaultReplacement] Skipping deferred ominous vault at {} (replaceOminousVaults=false)", pos);
                continue;
            }

            BlockState replacement = ModBlocks.AUTOMATABLE_VAULT.get().defaultBlockState()
                    .setValue(AutomatableVaultBlock.FACING, state.getValue(net.minecraft.world.level.block.VaultBlock.FACING))
                    .setValue(AutomatableVaultBlock.OMINOUS, ominous);
            level.setBlock(pos, replacement, 3);
            LOGGER.info("[VaultReplacement] Replaced vault at {} in {} (ominous={}) with AutomatableVaultBlock",
                    pos, level.dimension().location(), ominous);
        }
    }
}
