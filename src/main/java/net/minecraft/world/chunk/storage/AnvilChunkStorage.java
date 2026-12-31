package net.minecraft.world.chunk.storage;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entities;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.resource.Identifier;
import net.minecraft.server.world.ScheduledTick;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkNibbleStorage;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.WorldChunkSection;
import net.minecraft.world.chunk.storage.io.ChunkIo;
import net.minecraft.world.chunk.storage.io.ChunkIoTask;
import net.minecraft.world.storage.exception.SessionLockException;
import net.ornithemc.feather.constants.NbtTypes;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class AnvilChunkStorage implements ChunkStorage, ChunkIoTask {
    private static final Logger LOGGER = LogManager.getLogger();
    private Map<ChunkPos, NbtCompound> chunkSaveQueue = new ConcurrentHashMap<>();
    private Set<ChunkPos> queuedChunks = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final File dir;
    private boolean saving = false;

    public AnvilChunkStorage(File dir) {
        this.dir = dir;
    }

    @Override
    public WorldChunk loadChunk(World world, int chunkX, int chunkZ) throws IOException {
        ChunkPos chunkPos = new ChunkPos(chunkX, chunkZ);
        NbtCompound nbtCompound = this.chunkSaveQueue.get(chunkPos);
        if (nbtCompound == null) {
            DataInputStream dataInputStream = RegionIo.getChunkInputStream(this.dir, chunkX, chunkZ);
            if (dataInputStream == null) {
                return null;
            }

            nbtCompound = NbtIo.read(dataInputStream);
        }

        return this.loadChunk(world, chunkX, chunkZ, nbtCompound);
    }

    protected WorldChunk loadChunk(World world, int chunkX, int chunkZ, NbtCompound nbt) {
        if (!nbt.contains("Level", NbtTypes.COMPOUND)) {
            LOGGER.error("Chunk file at " + chunkX + "," + chunkZ + " is missing level data, skipping");
            return null;
        }

        NbtCompound nbtCompound = nbt.getCompound("Level");
        if (!nbtCompound.contains("Sections", NbtTypes.LIST)) {
            LOGGER.error("Chunk file at " + chunkX + "," + chunkZ + " is missing block data, skipping");
            return null;
        }

        WorldChunk worldChunk = this.createChunkFromNbt(world, nbtCompound);
        if (!worldChunk.isAt(chunkX, chunkZ)) {
            LOGGER.error(
                "Chunk file at "
                    + chunkX
                    + ","
                    + chunkZ
                    + " is in the wrong location; relocating. (Expected "
                    + chunkX
                    + ", "
                    + chunkZ
                    + ", got "
                    + worldChunk.chunkX
                    + ", "
                    + worldChunk.chunkZ
                    + ")"
            );
            nbtCompound.putInt("xPos", chunkX);
            nbtCompound.putInt("zPos", chunkZ);
            worldChunk = this.createChunkFromNbt(world, nbtCompound);
        }

        return worldChunk;
    }

    @Override
    public void saveChunk(World world, WorldChunk chunk) throws IOException, SessionLockException {
        world.checkSessionLock();

        try {
            NbtCompound nbtCompound = new NbtCompound();
            NbtCompound nbtCompound2 = new NbtCompound();
            nbtCompound.put("Level", nbtCompound2);
            this.writeChunkToNbt(chunk, world, nbtCompound2);
            this.queueChunkSave(chunk.getPos(), nbtCompound);
        } catch (Exception exception) {
            LOGGER.error("Failed to save chunk", exception);
        }
    }

    protected void queueChunkSave(ChunkPos pos, NbtCompound nbt) {
        if (!this.queuedChunks.contains(pos)) {
            this.chunkSaveQueue.put(pos, nbt);
        }

        ChunkIo.getInstance().registerTask(this);
    }

    @Override
    public boolean run() {
        if (this.chunkSaveQueue.isEmpty()) {
            if (this.saving) {
                LOGGER.info("ThreadedAnvilChunkStorage ({}): All chunks are saved", new Object[]{this.dir.getName()});
            }

            return false;
        } else {
            ChunkPos chunkPos = this.chunkSaveQueue.keySet().iterator().next();

            try {
                this.queuedChunks.add(chunkPos);
                NbtCompound nbtCompound = this.chunkSaveQueue.remove(chunkPos);
                if (nbtCompound != null) {
                    try {
                        this.saveChunk(chunkPos, nbtCompound);
                    } catch (Exception exception) {
                        LOGGER.error("Failed to save chunk", exception);
                    }
                }

                return true;
            } finally {
                this.queuedChunks.remove(chunkPos);
            }
        }
    }

    private void saveChunk(ChunkPos pos, NbtCompound nbt) throws IOException {
        DataOutputStream dataOutputStream = RegionIo.getChunkOutputStream(this.dir, pos.x, pos.z);
        NbtIo.write(nbt, dataOutputStream);
        dataOutputStream.close();
    }

    @Override
    public void saveEntities(World world, WorldChunk chunk) throws IOException {
    }

    @Override
    public void tick() {
    }

    @Override
    public void flush() {
        try {
            this.saving = true;

            while (this.run()) {
            }
        } finally {
            this.saving = false;
        }
    }

    private void writeChunkToNbt(WorldChunk chunk, World world, NbtCompound nbt) {
        nbt.putByte("V", (byte)1);
        nbt.putInt("xPos", chunk.chunkX);
        nbt.putInt("zPos", chunk.chunkZ);
        nbt.putLong("LastUpdate", world.getTime());
        nbt.putIntArray("HeightMap", chunk.getHeightMap());
        nbt.putBoolean("TerrainPopulated", chunk.isTerrainPopulated());
        nbt.putBoolean("LightPopulated", chunk.isLightPopulated());
        nbt.putLong("InhabitedTime", chunk.getInhabitedTime());
        WorldChunkSection[] worldChunkSections = chunk.getSections();
        NbtList nbtList = new NbtList();
        boolean bl = !world.dimension.hasNoSky();

        for (WorldChunkSection worldChunkSection : worldChunkSections) {
            if (worldChunkSection != null) {
                NbtCompound nbtCompound = new NbtCompound();
                nbtCompound.putByte("Y", (byte)(worldChunkSection.getOffsetY() >> 4 & 0xFF));
                byte[] bs = new byte[worldChunkSection.getBlockStates().length];
                ChunkNibbleStorage chunkNibbleStorage = new ChunkNibbleStorage();
                ChunkNibbleStorage chunkNibbleStorage2 = null;

                for (int k = 0; k < worldChunkSection.getBlockStates().length; k++) {
                    char c = worldChunkSection.getBlockStates()[k];
                    int l = k & 15;
                    int m = k >> 8 & 15;
                    int n = k >> 4 & 15;
                    if (c >> '\f' != 0) {
                        if (chunkNibbleStorage2 == null) {
                            chunkNibbleStorage2 = new ChunkNibbleStorage();
                        }

                        chunkNibbleStorage2.set(l, m, n, c >> '\f');
                    }

                    bs[k] = (byte)(c >> 4 & 0xFF);
                    chunkNibbleStorage.set(l, m, n, c & 15);
                }

                nbtCompound.putByteArray("Blocks", bs);
                nbtCompound.putByteArray("Data", chunkNibbleStorage.getData());
                if (chunkNibbleStorage2 != null) {
                    nbtCompound.putByteArray("Add", chunkNibbleStorage2.getData());
                }

                nbtCompound.putByteArray("BlockLight", worldChunkSection.getBlockLightStorage().getData());
                if (bl) {
                    nbtCompound.putByteArray("SkyLight", worldChunkSection.getSkyLightStorage().getData());
                } else {
                    nbtCompound.putByteArray("SkyLight", new byte[worldChunkSection.getBlockLightStorage().getData().length]);
                }

                nbtList.addElement(nbtCompound);
            }
        }

        nbt.put("Sections", nbtList);
        nbt.putByteArray("Biomes", chunk.getBiomes());
        chunk.setHasEntities(false);
        NbtList nbtList2 = new NbtList();

        for (int o = 0; o < chunk.getEntities().length; o++) {
            for (Entity entity : chunk.getEntities()[o]) {
                NbtCompound nbtCompound2 = new NbtCompound();
                if (entity.writeNbtIfNotMount(nbtCompound2)) {
                    chunk.setHasEntities(true);
                    nbtList2.addElement(nbtCompound2);
                }
            }
        }

        nbt.put("Entities", nbtList2);
        NbtList nbtList3 = new NbtList();

        for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
            NbtCompound nbtCompound3 = new NbtCompound();
            blockEntity.writeNbt(nbtCompound3);
            nbtList3.addElement(nbtCompound3);
        }

        nbt.put("TileEntities", nbtList3);
        List<ScheduledTick> list = world.getScheduledTicks(chunk, false);
        if (list != null) {
            long p = world.getTime();
            NbtList nbtList4 = new NbtList();

            for (ScheduledTick scheduledTick : list) {
                NbtCompound nbtCompound4 = new NbtCompound();
                Identifier identifier = Block.REGISTRY.getKey(scheduledTick.getBlock());
                nbtCompound4.putString("i", identifier == null ? "" : identifier.toString());
                nbtCompound4.putInt("x", scheduledTick.pos.getX());
                nbtCompound4.putInt("y", scheduledTick.pos.getY());
                nbtCompound4.putInt("z", scheduledTick.pos.getZ());
                nbtCompound4.putInt("t", (int)(scheduledTick.time - p));
                nbtCompound4.putInt("p", scheduledTick.priority);
                nbtList4.addElement(nbtCompound4);
            }

            nbt.put("TileTicks", nbtList4);
        }
    }

    private WorldChunk createChunkFromNbt(World world, NbtCompound nbt) {
        int i = nbt.getInt("xPos");
        int j = nbt.getInt("zPos");
        WorldChunk worldChunk = new WorldChunk(world, i, j);
        worldChunk.setHeightMap(nbt.getIntArray("HeightMap"));
        worldChunk.setTerrainPopulated(nbt.getBoolean("TerrainPopulated"));
        worldChunk.setLightPopulated(nbt.getBoolean("LightPopulated"));
        worldChunk.setInhabitedTime(nbt.getLong("InhabitedTime"));
        NbtList nbtList = nbt.getList("Sections", NbtTypes.COMPOUND);
        int k = 16;
        WorldChunkSection[] worldChunkSections = new WorldChunkSection[k];
        boolean bl = !world.dimension.hasNoSky();

        for (int l = 0; l < nbtList.size(); l++) {
            NbtCompound nbtCompound = nbtList.getCompound(l);
            int m = nbtCompound.getByte("Y");
            WorldChunkSection worldChunkSection = new WorldChunkSection(m << 4, bl);
            byte[] bs = nbtCompound.getByteArray("Blocks");
            ChunkNibbleStorage chunkNibbleStorage = new ChunkNibbleStorage(nbtCompound.getByteArray("Data"));
            ChunkNibbleStorage chunkNibbleStorage2 = nbtCompound.contains("Add", NbtTypes.BYTE_ARRAY)
                ? new ChunkNibbleStorage(nbtCompound.getByteArray("Add"))
                : null;
            char[] cs = new char[bs.length];

            for (int n = 0; n < cs.length; n++) {
                int o = n & 15;
                int p = n >> 8 & 15;
                int q = n >> 4 & 15;
                int r = chunkNibbleStorage2 != null ? chunkNibbleStorage2.get(o, p, q) : 0;
                cs[n] = (char)(r << 12 | (bs[n] & 255) << 4 | chunkNibbleStorage.get(o, p, q));
            }

            worldChunkSection.setBlockStates(cs);
            worldChunkSection.setBlockLightStorage(new ChunkNibbleStorage(nbtCompound.getByteArray("BlockLight")));
            if (bl) {
                worldChunkSection.setSkyLightStorage(new ChunkNibbleStorage(nbtCompound.getByteArray("SkyLight")));
            }

            worldChunkSection.validateBlockCounters();
            worldChunkSections[m] = worldChunkSection;
        }

        worldChunk.setSections(worldChunkSections);
        if (nbt.contains("Biomes", NbtTypes.BYTE_ARRAY)) {
            worldChunk.setBiomes(nbt.getByteArray("Biomes"));
        }

        NbtList nbtList2 = nbt.getList("Entities", NbtTypes.COMPOUND);
        if (nbtList2 != null) {
            for (int s = 0; s < nbtList2.size(); s++) {
                NbtCompound nbtCompound2 = nbtList2.getCompound(s);
                Entity entity = Entities.create(nbtCompound2, world);
                worldChunk.setHasEntities(true);
                if (entity != null) {
                    worldChunk.addEntity(entity);
                    Entity entity2 = entity;

                    for (NbtCompound nbtCompound3 = nbtCompound2;
                        nbtCompound3.contains("Riding", NbtTypes.COMPOUND);
                        nbtCompound3 = nbtCompound3.getCompound("Riding")
                    ) {
                        Entity entity3 = Entities.create(nbtCompound3.getCompound("Riding"), world);
                        if (entity3 != null) {
                            worldChunk.addEntity(entity3);
                            entity2.startRiding(entity3);
                        }

                        entity2 = entity3;
                    }
                }
            }
        }

        NbtList nbtList3 = nbt.getList("TileEntities", NbtTypes.COMPOUND);
        if (nbtList3 != null) {
            for (int t = 0; t < nbtList3.size(); t++) {
                NbtCompound nbtCompound4 = nbtList3.getCompound(t);
                BlockEntity blockEntity = BlockEntity.fromNbt(nbtCompound4);
                if (blockEntity != null) {
                    worldChunk.addBlockEntity(blockEntity);
                }
            }
        }

        if (nbt.contains("TileTicks", NbtTypes.LIST)) {
            NbtList nbtList4 = nbt.getList("TileTicks", NbtTypes.COMPOUND);
            if (nbtList4 != null) {
                for (int u = 0; u < nbtList4.size(); u++) {
                    NbtCompound nbtCompound5 = nbtList4.getCompound(u);
                    Block block;
                    if (nbtCompound5.contains("i", NbtTypes.STRING)) {
                        block = Block.byKey(nbtCompound5.getString("i"));
                    } else {
                        block = Block.byId(nbtCompound5.getInt("i"));
                    }

                    world.loadScheduledTick(
                        new BlockPos(nbtCompound5.getInt("x"), nbtCompound5.getInt("y"), nbtCompound5.getInt("z")),
                        block,
                        nbtCompound5.getInt("t"),
                        nbtCompound5.getInt("p")
                    );
                }
            }
        }

        return worldChunk;
    }
}
