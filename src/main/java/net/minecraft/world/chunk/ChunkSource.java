package net.minecraft.world.chunk;

import java.util.List;
import net.minecraft.entity.living.mob.MobCategory;
import net.minecraft.util.ProgressListener;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

public interface ChunkSource {
    boolean hasChunk(int chunkX, int chunkZ);

    WorldChunk getChunk(int chunkX, int chunkZ);

    WorldChunk getChunk(BlockPos pos);

    void populateChunk(ChunkSource source, int chunkX, int chunkZ);

    boolean populateChunkAfterTerrain(ChunkSource source, WorldChunk chunk, int chunkX, int chunkZ);

    boolean save(boolean saveEntities, ProgressListener listener);

    boolean tick();

    boolean shouldSave();

    String getDebugInfo();

    List<Biome.SpawnEntry> getSpawnEntries(MobCategory category, BlockPos pos);

    BlockPos findNearestStructure(World world, String type, BlockPos pos);

    int size();

    void placeStructures(WorldChunk chunk, int chunkX, int chunkZ);

    void flush();
}
