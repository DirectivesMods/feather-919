package net.minecraft.server.world.chunk;

import com.google.common.collect.Lists;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.entity.living.mob.MobCategory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Long2ObjectHashMap;
import net.minecraft.util.ProgressListener;
import net.minecraft.util.crash.CrashException;
import net.minecraft.util.crash.CrashReport;
import net.minecraft.util.crash.CrashReportCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.chunk.EmptyChunk;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.storage.ChunkStorage;
import net.minecraft.world.storage.exception.SessionLockException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ServerChunkCache implements ChunkSource {
    private static final Logger LOGGER = LogManager.getLogger();
    private Set<Long> chunksToUnload = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private WorldChunk empty;
    private ChunkSource generator;
    private ChunkStorage storage;
    public boolean forceLoad = true;
    private Long2ObjectHashMap<WorldChunk> chunksByPos = new Long2ObjectHashMap<>();
    private List<WorldChunk> chunks = Lists.newArrayList();
    private ServerWorld world;

    public ServerChunkCache(ServerWorld world, ChunkStorage storage, ChunkSource generator) {
        this.empty = new EmptyChunk(world, 0, 0);
        this.world = world;
        this.storage = storage;
        this.generator = generator;
    }

    @Override
    public boolean hasChunk(int chunkX, int chunkZ) {
        return this.chunksByPos.contains(ChunkPos.toLong(chunkX, chunkZ));
    }

    public List<WorldChunk> getChunks() {
        return this.chunks;
    }

    public void unloadChunk(int chunkX, int chunkZ) {
        if (this.world.dimension.hasSpawnPoint()) {
            if (!this.world.isSpawnChunk(chunkX, chunkZ)) {
                this.chunksToUnload.add(ChunkPos.toLong(chunkX, chunkZ));
            }
        } else {
            this.chunksToUnload.add(ChunkPos.toLong(chunkX, chunkZ));
        }
    }

    public void unloadAllChunks() {
        for (WorldChunk worldChunk : this.chunks) {
            this.unloadChunk(worldChunk.chunkX, worldChunk.chunkZ);
        }
    }

    public WorldChunk loadChunk(int chunkX, int chunkZ) {
        long l = ChunkPos.toLong(chunkX, chunkZ);
        this.chunksToUnload.remove(l);
        WorldChunk worldChunk = this.chunksByPos.get(l);
        if (worldChunk == null) {
            worldChunk = this.loadChunkFromStorage(chunkX, chunkZ);
            if (worldChunk == null) {
                if (this.generator == null) {
                    worldChunk = this.empty;
                } else {
                    try {
                        worldChunk = this.generator.getChunk(chunkX, chunkZ);
                    } catch (Throwable throwable) {
                        CrashReport crashReport = CrashReport.of(throwable, "Exception generating new chunk");
                        CrashReportCategory crashReportCategory = crashReport.addCategory("Chunk to be generated");
                        crashReportCategory.add("Location", String.format("%d,%d", chunkX, chunkZ));
                        crashReportCategory.add("Position hash", l);
                        crashReportCategory.add("Generator", this.generator.getDebugInfo());
                        throw new CrashException(crashReport);
                    }
                }
            }

            this.chunksByPos.put(l, worldChunk);
            this.chunks.add(worldChunk);
            worldChunk.load();
            worldChunk.populate(this, this, chunkX, chunkZ);
        }

        return worldChunk;
    }

    @Override
    public WorldChunk getChunk(int chunkX, int chunkZ) {
        WorldChunk worldChunk = this.chunksByPos.get(ChunkPos.toLong(chunkX, chunkZ));
        if (worldChunk == null) {
            return !this.world.isSearchingSpawnPoint() && !this.forceLoad ? this.empty : this.loadChunk(chunkX, chunkZ);
        } else {
            return worldChunk;
        }
    }

    private WorldChunk loadChunkFromStorage(int chunkX, int chunkZ) {
        if (this.storage == null) {
            return null;
        }

        try {
            WorldChunk worldChunk = this.storage.loadChunk(this.world, chunkX, chunkZ);
            if (worldChunk != null) {
                worldChunk.setLastSaveTime(this.world.getTime());
                if (this.generator != null) {
                    this.generator.placeStructures(worldChunk, chunkX, chunkZ);
                }
            }

            return worldChunk;
        } catch (Exception exception) {
            LOGGER.error("Couldn't load chunk", exception);
            return null;
        }
    }

    private void saveEntities(WorldChunk chunk) {
        if (this.storage != null) {
            try {
                this.storage.saveEntities(this.world, chunk);
            } catch (Exception exception) {
                LOGGER.error("Couldn't save entities", exception);
            }
        }
    }

    private void saveChunk(WorldChunk chunk) {
        if (this.storage != null) {
            try {
                chunk.setLastSaveTime(this.world.getTime());
                this.storage.saveChunk(this.world, chunk);
            } catch (IOException iOException) {
                LOGGER.error("Couldn't save chunk", iOException);
            } catch (SessionLockException sessionLockException) {
                LOGGER.error("Couldn't save chunk; already in use by another instance of Minecraft?", sessionLockException);
            }
        }
    }

    @Override
    public void populateChunk(ChunkSource source, int chunkX, int chunkZ) {
        WorldChunk worldChunk = this.getChunk(chunkX, chunkZ);
        if (!worldChunk.isTerrainPopulated()) {
            worldChunk.populateLight();
            if (this.generator != null) {
                this.generator.populateChunk(source, chunkX, chunkZ);
                worldChunk.markDirty();
            }
        }
    }

    @Override
    public boolean populateChunkAfterTerrain(ChunkSource source, WorldChunk chunk, int chunkX, int chunkZ) {
        if (this.generator != null && this.generator.populateChunkAfterTerrain(source, chunk, chunkX, chunkZ)) {
            WorldChunk worldChunk = this.getChunk(chunkX, chunkZ);
            worldChunk.markDirty();
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean save(boolean saveEntities, ProgressListener listener) {
        int i = 0;
        List<WorldChunk> list = Lists.newArrayList(this.chunks);

        for (int j = 0; j < list.size(); j++) {
            WorldChunk worldChunk = list.get(j);
            if (saveEntities) {
                this.saveEntities(worldChunk);
            }

            if (worldChunk.shouldSave(saveEntities)) {
                this.saveChunk(worldChunk);
                worldChunk.setDirty(false);
                if (++i == 24 && !saveEntities) {
                    return false;
                }
            }
        }

        return true;
    }

    @Override
    public void flush() {
        if (this.storage != null) {
            this.storage.flush();
        }
    }

    @Override
    public boolean tick() {
        if (!this.world.savingDisabled) {
            for (int i = 0; i < 100; i++) {
                if (!this.chunksToUnload.isEmpty()) {
                    Long long_ = this.chunksToUnload.iterator().next();
                    WorldChunk worldChunk = this.chunksByPos.get(long_);
                    if (worldChunk != null) {
                        worldChunk.unload();
                        this.saveChunk(worldChunk);
                        this.saveEntities(worldChunk);
                        this.chunksByPos.remove(long_);
                        this.chunks.remove(worldChunk);
                    }

                    this.chunksToUnload.remove(long_);
                }
            }

            if (this.storage != null) {
                this.storage.tick();
            }
        }

        return this.generator.tick();
    }

    @Override
    public boolean shouldSave() {
        return !this.world.savingDisabled;
    }

    @Override
    public String getDebugInfo() {
        return "ServerChunkCache: " + this.chunksByPos.size() + " Drop: " + this.chunksToUnload.size();
    }

    @Override
    public List<Biome.SpawnEntry> getSpawnEntries(MobCategory category, BlockPos pos) {
        return this.generator.getSpawnEntries(category, pos);
    }

    @Override
    public BlockPos findNearestStructure(World world, String type, BlockPos pos) {
        return this.generator.findNearestStructure(world, type, pos);
    }

    @Override
    public int size() {
        return this.chunksByPos.size();
    }

    @Override
    public void placeStructures(WorldChunk chunk, int chunkX, int chunkZ) {
    }

    @Override
    public WorldChunk getChunk(BlockPos pos) {
        return this.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }
}
