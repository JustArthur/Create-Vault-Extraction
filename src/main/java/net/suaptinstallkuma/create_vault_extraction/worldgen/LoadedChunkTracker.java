package net.suaptinstallkuma.create_vault_extraction.worldgen;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.suaptinstallkuma.create_vault_extraction.Create_vault_extraction;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = Create_vault_extraction.MODID)
public class LoadedChunkTracker {

    private static final Map<ResourceKey<Level>, Set<ChunkPos>> LOADED_CHUNKS = new ConcurrentHashMap<>();

    private LoadedChunkTracker() {
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        LOADED_CHUNKS.computeIfAbsent(level.dimension(), key -> ConcurrentHashMap.newKeySet())
                .add(event.getChunk().getPos());
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Set<ChunkPos> chunks = LOADED_CHUNKS.get(level.dimension());
        if (chunks != null) {
            chunks.remove(event.getChunk().getPos());
        }
    }

    public static Set<ChunkPos> getLoadedChunks(ServerLevel level) {
        return LOADED_CHUNKS.getOrDefault(level.dimension(), Set.of());
    }
}
