package net.minecraft.world.chunk;

import com.google.common.base.Predicate;
import com.google.common.collect.Maps;
import com.google.common.collect.Queues;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.TypeInstanceMultiMap;
import net.minecraft.util.crash.CrashException;
import net.minecraft.util.crash.CrashReport;
import net.minecraft.util.crash.CrashReportCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.gen.WorldGeneratorType;
import net.minecraft.world.gen.chunk.DebugChunkGenerator;
import net.minecraft.world.gen.chunk.ProtoChunk;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class WorldChunk {
    private static final Logger LOGGER = LogManager.getLogger();
    private final WorldChunkSection[] sections = new WorldChunkSection[16];
    private final byte[] biomes = new byte[256];
    private final int[] precipitationHeight = new int[256];
    private final boolean[] recheckGap = new boolean[256];
    private boolean loaded;
    private final World world;
    private final int[] heightMap;
    public final int chunkX;
    public final int chunkZ;
    private boolean recheckGaps;
    private final Map<BlockPos, BlockEntity> blockEntities = Maps.newHashMap();
    private final TypeInstanceMultiMap<Entity>[] entities;
    private boolean terrainPopulated;
    private boolean lightPopulated;
    private boolean hasTicked;
    private boolean dirty;
    private boolean lastSaveHadEntities;
    private long lastSaveTime;
    private int lowestHeight;
    private long inhabitedTime;
    private int nextBorderLightCheck = 4096;
    private ConcurrentLinkedQueue<BlockPos> blockEntitiesToCreate = Queues.newConcurrentLinkedQueue();

    public WorldChunk(World world, int chunkX, int chunkZ) {
        this.entities = new TypeInstanceMultiMap[16];
        this.world = world;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.heightMap = new int[256];

        for (int i = 0; i < this.entities.length; i++) {
            this.entities[i] = new TypeInstanceMultiMap<>(Entity.class);
        }

        Arrays.fill(this.precipitationHeight, -999);
        Arrays.fill(this.biomes, (byte)-1);
    }

    public WorldChunk(World world, ProtoChunk blocks, int chunkX, int chunkZ) {
        this(world, chunkX, chunkZ);
        int i = 256;
        boolean bl = !world.dimension.hasNoSky();

        for (int j = 0; j < 16; j++) {
            for (int k = 0; k < 16; k++) {
                for (int l = 0; l < i; l++) {
                    int m = j * i * 16 | k * i | l;
                    BlockState blockState = blocks.getBlockState(m);
                    if (blockState.getBlock().getMaterial() != Material.AIR) {
                        int n = l >> 4;
                        if (this.sections[n] == null) {
                            this.sections[n] = new WorldChunkSection(n << 4, bl);
                        }

                        this.sections[n].setBlockState(j, l & 15, k, blockState);
                    }
                }
            }
        }
    }

    public boolean isAt(int chunkX, int chunkZ) {
        return chunkX == this.chunkX && chunkZ == this.chunkZ;
    }

    public int getHeight(BlockPos pos) {
        return this.getHeight(pos.getX() & 15, pos.getZ() & 15);
    }

    public int getHeight(int localX, int localZ) {
        return this.heightMap[localZ << 4 | localX];
    }

    public int getHighestSectionOffset() {
        for (int i = this.sections.length - 1; i >= 0; i--) {
            if (this.sections[i] != null) {
                return this.sections[i].getOffsetY();
            }
        }

        return 0;
    }

    public WorldChunkSection[] getSections() {
        return this.sections;
    }

    protected void populateHeightMapOnly() {
        int i = this.getHighestSectionOffset();
        this.lowestHeight = Integer.MAX_VALUE;

        for (int j = 0; j < 16; j++) {
            for (int k = 0; k < 16; k++) {
                this.precipitationHeight[j + (k << 4)] = -999;

                for (int l = i + 16; l > 0; l--) {
                    Block block = this.getBlockAt(j, l - 1, k);
                    if (block.getOpacity() != 0) {
                        this.heightMap[k << 4 | j] = l;
                        if (l < this.lowestHeight) {
                            this.lowestHeight = l;
                        }
                        break;
                    }
                }
            }
        }

        this.dirty = true;
    }

    public void populateHeightMap() {
        int i = this.getHighestSectionOffset();
        this.lowestHeight = Integer.MAX_VALUE;

        for (int j = 0; j < 16; j++) {
            for (int k = 0; k < 16; k++) {
                this.precipitationHeight[j + (k << 4)] = -999;

                for (int l = i + 16; l > 0; l--) {
                    if (this.getOpacityAt(j, l - 1, k) != 0) {
                        this.heightMap[k << 4 | j] = l;
                        if (l < this.lowestHeight) {
                            this.lowestHeight = l;
                        }
                        break;
                    }
                }

                if (!this.world.dimension.hasNoSky()) {
                    int m = 15;
                    int n = i + 16 - 1;

                    while (true) {
                        int o = this.getOpacityAt(j, n, k);
                        if (o == 0 && m != 15) {
                            o = 1;
                        }

                        m -= o;
                        if (m > 0) {
                            WorldChunkSection worldChunkSection = this.sections[n >> 4];
                            if (worldChunkSection != null) {
                                worldChunkSection.setSkyLight(j, n & 15, k, m);
                                this.world.notifyLightChanged(new BlockPos((this.chunkX << 4) + j, n, (this.chunkZ << 4) + k));
                            }
                        }

                        if (--n <= 0 || m <= 0) {
                            break;
                        }
                    }
                }
            }
        }

        this.dirty = true;
    }

    private void recheckGap(int localX, int localZ) {
        this.recheckGap[localX + localZ * 16] = true;
        this.recheckGaps = true;
    }

    private void lightGaps(boolean checkOne) {
        this.world.profiler.push("recheckGaps");
        if (this.world.isAreaLoaded(new BlockPos(this.chunkX * 16 + 8, 0, this.chunkZ * 16 + 8), 16)) {
            for (int i = 0; i < 16; i++) {
                for (int j = 0; j < 16; j++) {
                    if (this.recheckGap[i + j * 16]) {
                        this.recheckGap[i + j * 16] = false;
                        int k = this.getHeight(i, j);
                        int l = this.chunkX * 16 + i;
                        int m = this.chunkZ * 16 + j;
                        int n = Integer.MAX_VALUE;

                        for (Direction direction : Direction.Plane.HORIZONTAL) {
                            n = Math.min(n, this.world.getLowestHeight(l + direction.getOffsetX(), m + direction.getOffsetZ()));
                        }

                        this.lightGap(l, m, n);

                        for (Direction direction2 : Direction.Plane.HORIZONTAL) {
                            this.lightGap(l + direction2.getOffsetX(), m + direction2.getOffsetZ(), k);
                        }

                        if (checkOne) {
                            this.world.profiler.pop();
                            return;
                        }
                    }
                }
            }

            this.recheckGaps = false;
        }

        this.world.profiler.pop();
    }

    private void lightGap(int x, int z, int y) {
        int i = this.world.getHeight(new BlockPos(x, 0, z)).getY();
        if (i > y) {
            this.updateSkyLight(x, z, y, i + 1);
        } else if (i < y) {
            this.updateSkyLight(x, z, i, y + 1);
        }
    }

    private void updateSkyLight(int x, int z, int minY, int maxY) {
        if (maxY > minY && this.world.isAreaLoaded(new BlockPos(x, 0, z), 16)) {
            for (int i = minY; i < maxY; i++) {
                this.world.updateLight(LightType.SKY, new BlockPos(x, i, z));
            }

            this.dirty = true;
        }
    }

    private void updateHeightMap(int localX, int y, int localZ) {
        int i = this.heightMap[localZ << 4 | localX] & 0xFF;
        int j = i;
        if (y > i) {
            j = y;
        }

        while (j > 0 && this.getOpacityAt(localX, j - 1, localZ) == 0) {
            j--;
        }

        if (j != i) {
            this.world.onHeightMapChanged(localX + this.chunkX * 16, localZ + this.chunkZ * 16, j, i);
            this.heightMap[localZ << 4 | localX] = j;
            int k = this.chunkX * 16 + localX;
            int l = this.chunkZ * 16 + localZ;
            if (!this.world.dimension.hasNoSky()) {
                if (j < i) {
                    for (int m = j; m < i; m++) {
                        WorldChunkSection worldChunkSection = this.sections[m >> 4];
                        if (worldChunkSection != null) {
                            worldChunkSection.setSkyLight(localX, m & 15, localZ, 15);
                            this.world.notifyLightChanged(new BlockPos((this.chunkX << 4) + localX, m, (this.chunkZ << 4) + localZ));
                        }
                    }
                } else {
                    for (int n = i; n < j; n++) {
                        WorldChunkSection worldChunkSection2 = this.sections[n >> 4];
                        if (worldChunkSection2 != null) {
                            worldChunkSection2.setSkyLight(localX, n & 15, localZ, 0);
                            this.world.notifyLightChanged(new BlockPos((this.chunkX << 4) + localX, n, (this.chunkZ << 4) + localZ));
                        }
                    }
                }

                int o = 15;

                while (j > 0 && o > 0) {
                    int p = this.getOpacityAt(localX, --j, localZ);
                    if (p == 0) {
                        p = 1;
                    }

                    o -= p;
                    if (o < 0) {
                        o = 0;
                    }

                    WorldChunkSection worldChunkSection3 = this.sections[j >> 4];
                    if (worldChunkSection3 != null) {
                        worldChunkSection3.setSkyLight(localX, j & 15, localZ, o);
                    }
                }
            }

            int q = this.heightMap[localZ << 4 | localX];
            int r = i;
            int s = q;
            if (s < r) {
                int t = r;
                r = s;
                s = t;
            }

            if (q < this.lowestHeight) {
                this.lowestHeight = q;
            }

            if (!this.world.dimension.hasNoSky()) {
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    this.updateSkyLight(k + direction.getOffsetX(), l + direction.getOffsetZ(), r, s);
                }

                this.updateSkyLight(k, l, r, s);
            }

            this.dirty = true;
        }
    }

    public int getOpacity(BlockPos pos) {
        return this.getBlock(pos).getOpacity();
    }

    private int getOpacityAt(int localX, int y, int localZ) {
        return this.getBlockAt(localX, y, localZ).getOpacity();
    }

    private Block getBlockAt(int localX, int y, int localZ) {
        Block block = Blocks.AIR;
        if (y >= 0 && y >> 4 < this.sections.length) {
            WorldChunkSection worldChunkSection = this.sections[y >> 4];
            if (worldChunkSection != null) {
                try {
                    block = worldChunkSection.getBlock(localX, y & 15, localZ);
                } catch (Throwable throwable) {
                    CrashReport crashReport = CrashReport.of(throwable, "Getting block");
                    throw new CrashException(crashReport);
                }
            }
        }

        return block;
    }

    public Block getBlock(int x, int y, int z) {
        try {
            return this.getBlockAt(x & 15, y, z & 15);
        } catch (CrashException crashException) {
            CrashReportCategory crashReportCategory = crashException.getReport().addCategory("Block being got");
            crashReportCategory.add("Location", new Callable<String>() {
                public String call() throws Exception {
                    return CrashReportCategory.formatPosition(new BlockPos(WorldChunk.this.chunkX * 16 + x, y, WorldChunk.this.chunkZ * 16 + z));
                }
            });
            throw crashException;
        }
    }

    public Block getBlock(BlockPos pos) {
        try {
            return this.getBlockAt(pos.getX() & 15, pos.getY(), pos.getZ() & 15);
        } catch (CrashException crashException) {
            CrashReportCategory crashReportCategory = crashException.getReport().addCategory("Block being got");
            crashReportCategory.add("Location", new Callable<String>() {
                public String call() throws Exception {
                    return CrashReportCategory.formatPosition(pos);
                }
            });
            throw crashException;
        }
    }

    public BlockState getBlockState(BlockPos pos) {
        if (this.world.getGeneratorType() == WorldGeneratorType.DEBUG_ALL_BLOCK_STATES) {
            BlockState blockState = null;
            if (pos.getY() == 60) {
                blockState = Blocks.BARRIER.defaultState();
            }

            if (pos.getY() == 70) {
                blockState = DebugChunkGenerator.getBlockState(pos.getX(), pos.getZ());
            }

            return blockState == null ? Blocks.AIR.defaultState() : blockState;
        } else {
            try {
                if (pos.getY() >= 0 && pos.getY() >> 4 < this.sections.length) {
                    WorldChunkSection worldChunkSection = this.sections[pos.getY() >> 4];
                    if (worldChunkSection != null) {
                        int i = pos.getX() & 15;
                        int j = pos.getY() & 15;
                        int k = pos.getZ() & 15;
                        return worldChunkSection.getBlockState(i, j, k);
                    }
                }

                return Blocks.AIR.defaultState();
            } catch (Throwable throwable) {
                CrashReport crashReport = CrashReport.of(throwable, "Getting block state");
                CrashReportCategory crashReportCategory = crashReport.addCategory("Block being got");
                crashReportCategory.add("Location", new Callable<String>() {
                    public String call() throws Exception {
                        return CrashReportCategory.formatPosition(pos);
                    }
                });
                throw new CrashException(crashReport);
            }
        }
    }

    private int getBlockMetadataAt(int localX, int y, int localZ) {
        if (y >> 4 >= this.sections.length) {
            return 0;
        }

        WorldChunkSection worldChunkSection = this.sections[y >> 4];
        return worldChunkSection != null ? worldChunkSection.getBlockMetadata(localX, y & 15, localZ) : 0;
    }

    public int getBlockMetadata(BlockPos pos) {
        return this.getBlockMetadataAt(pos.getX() & 15, pos.getY(), pos.getZ() & 15);
    }

    public BlockState setBlockState(BlockPos pos, BlockState state) {
        int i = pos.getX() & 15;
        int j = pos.getY();
        int k = pos.getZ() & 15;
        int l = k << 4 | i;
        if (j >= this.precipitationHeight[l] - 1) {
            this.precipitationHeight[l] = -999;
        }

        int m = this.heightMap[l];
        BlockState blockState = this.getBlockState(pos);
        if (blockState == state) {
            return null;
        }

        Block block = state.getBlock();
        Block block2 = blockState.getBlock();
        WorldChunkSection worldChunkSection = this.sections[j >> 4];
        boolean bl = false;
        if (worldChunkSection == null) {
            if (block == Blocks.AIR) {
                return null;
            }

            worldChunkSection = this.sections[j >> 4] = new WorldChunkSection(j >> 4 << 4, !this.world.dimension.hasNoSky());
            bl = j >= m;
        }

        worldChunkSection.setBlockState(i, j & 15, k, state);
        if (block2 != block) {
            if (!this.world.isClient) {
                block2.onRemoved(this.world, pos, blockState);
            } else if (block2 instanceof BlockEntityProvider) {
                this.world.removeBlockEntity(pos);
            }
        }

        if (worldChunkSection.getBlock(i, j & 15, k) != block) {
            return null;
        }

        if (bl) {
            this.populateHeightMap();
        } else {
            int n = block.getOpacity();
            int o = block2.getOpacity();
            if (n > 0) {
                if (j >= m) {
                    this.updateHeightMap(i, j + 1, k);
                }
            } else if (j == m - 1) {
                this.updateHeightMap(i, j, k);
            }

            if (n != o && (n < o || this.getLight(LightType.SKY, pos) > 0 || this.getLight(LightType.BLOCK, pos) > 0)) {
                this.recheckGap(i, k);
            }
        }

        if (block2 instanceof BlockEntityProvider) {
            BlockEntity blockEntity = this.getBlockEntity(pos, WorldChunk.BlockEntityCreationType.CHECK);
            if (blockEntity != null) {
                blockEntity.clearBlockCache();
            }
        }

        if (!this.world.isClient && block2 != block) {
            block.onAdded(this.world, pos, state);
        }

        if (block instanceof BlockEntityProvider) {
            BlockEntity blockEntity2 = this.getBlockEntity(pos, WorldChunk.BlockEntityCreationType.CHECK);
            if (blockEntity2 == null) {
                blockEntity2 = ((BlockEntityProvider)block).createBlockEntity(this.world, block.getMetadataFromState(state));
                this.world.setBlockEntity(pos, blockEntity2);
            }

            if (blockEntity2 != null) {
                blockEntity2.clearBlockCache();
            }
        }

        this.dirty = true;
        return blockState;
    }

    public int getLight(LightType type, BlockPos pos) {
        int i = pos.getX() & 15;
        int j = pos.getY();
        int k = pos.getZ() & 15;
        WorldChunkSection worldChunkSection = this.sections[j >> 4];
        if (worldChunkSection == null) {
            return this.hasSkyAccess(pos) ? type.defaultValue : 0;
        } else if (type == LightType.SKY) {
            return this.world.dimension.hasNoSky() ? 0 : worldChunkSection.getSkyLight(i, j & 15, k);
        } else {
            return type == LightType.BLOCK ? worldChunkSection.getBlockLight(i, j & 15, k) : type.defaultValue;
        }
    }

    public void setLight(LightType type, BlockPos pos, int light) {
        int i = pos.getX() & 15;
        int j = pos.getY();
        int k = pos.getZ() & 15;
        WorldChunkSection worldChunkSection = this.sections[j >> 4];
        if (worldChunkSection == null) {
            worldChunkSection = this.sections[j >> 4] = new WorldChunkSection(j >> 4 << 4, !this.world.dimension.hasNoSky());
            this.populateHeightMap();
        }

        this.dirty = true;
        if (type == LightType.SKY) {
            if (!this.world.dimension.hasNoSky()) {
                worldChunkSection.setSkyLight(i, j & 15, k, light);
            }
        } else if (type == LightType.BLOCK) {
            worldChunkSection.setBlockLight(i, j & 15, k, light);
        }
    }

    public int getLight(BlockPos pos, int ambientDarkness) {
        int i = pos.getX() & 15;
        int j = pos.getY();
        int k = pos.getZ() & 15;
        WorldChunkSection worldChunkSection = this.sections[j >> 4];
        if (worldChunkSection == null) {
            return !this.world.dimension.hasNoSky() && ambientDarkness < LightType.SKY.defaultValue ? LightType.SKY.defaultValue - ambientDarkness : 0;
        }

        int l = this.world.dimension.hasNoSky() ? 0 : worldChunkSection.getSkyLight(i, j & 15, k);
        l -= ambientDarkness;
        int m = worldChunkSection.getBlockLight(i, j & 15, k);
        if (m > l) {
            l = m;
        }

        return l;
    }

    public void addEntity(Entity entity) {
        this.lastSaveHadEntities = true;
        int i = MathHelper.floor(entity.x / 16.0);
        int j = MathHelper.floor(entity.z / 16.0);
        if (i != this.chunkX || j != this.chunkZ) {
            LOGGER.warn("Wrong location! (" + i + ", " + j + ") should be (" + this.chunkX + ", " + this.chunkZ + "), " + entity, new Object[]{entity});
            entity.remove();
        }

        int k = MathHelper.floor(entity.y / 16.0);
        if (k < 0) {
            k = 0;
        }

        if (k >= this.entities.length) {
            k = this.entities.length - 1;
        }

        entity.inChunk = true;
        entity.chunkX = this.chunkX;
        entity.chunkY = k;
        entity.chunkZ = this.chunkZ;
        this.entities[k].add(entity);
    }

    public void removeEntity(Entity entity) {
        this.removeEntity(entity, entity.chunkY);
    }

    public void removeEntity(Entity entity, int chunkY) {
        if (chunkY < 0) {
            chunkY = 0;
        }

        if (chunkY >= this.entities.length) {
            chunkY = this.entities.length - 1;
        }

        this.entities[chunkY].remove(entity);
    }

    public boolean hasSkyAccess(BlockPos pos) {
        int i = pos.getX() & 15;
        int j = pos.getY();
        int k = pos.getZ() & 15;
        return j >= this.heightMap[k << 4 | i];
    }

    private BlockEntity createBlockEntity(BlockPos pos) {
        Block block = this.getBlock(pos);
        return !block.hasBlockEntity() ? null : ((BlockEntityProvider)block).createBlockEntity(this.world, this.getBlockMetadata(pos));
    }

    public BlockEntity getBlockEntity(BlockPos pos, WorldChunk.BlockEntityCreationType creationType) {
        BlockEntity blockEntity = this.blockEntities.get(pos);
        if (blockEntity == null) {
            if (creationType == WorldChunk.BlockEntityCreationType.IMMEDIATE) {
                blockEntity = this.createBlockEntity(pos);
                this.world.setBlockEntity(pos, blockEntity);
            } else if (creationType == WorldChunk.BlockEntityCreationType.QUEUED) {
                this.blockEntitiesToCreate.add(pos);
            }
        } else if (blockEntity.isRemoved()) {
            this.blockEntities.remove(pos);
            return null;
        }

        return blockEntity;
    }

    public void addBlockEntity(BlockEntity blockEntity) {
        this.setBlockEntity(blockEntity.getPos(), blockEntity);
        if (this.loaded) {
            this.world.addBlockEntity(blockEntity);
        }
    }

    public void setBlockEntity(BlockPos pos, BlockEntity blockEntity) {
        blockEntity.setWorld(this.world);
        blockEntity.setPos(pos);
        if (this.getBlock(pos) instanceof BlockEntityProvider) {
            if (this.blockEntities.containsKey(pos)) {
                this.blockEntities.get(pos).markRemoved();
            }

            blockEntity.cancelRemoval();
            this.blockEntities.put(pos, blockEntity);
        }
    }

    public void removeBlockEntity(BlockPos pos) {
        if (this.loaded) {
            BlockEntity blockEntity = this.blockEntities.remove(pos);
            if (blockEntity != null) {
                blockEntity.markRemoved();
            }
        }
    }

    public void load() {
        this.loaded = true;
        this.world.loadBlockEntities(this.blockEntities.values());

        for (int i = 0; i < this.entities.length; i++) {
            for (Entity entity : this.entities[i]) {
                entity.load();
            }

            this.world.loadEntities(this.entities[i]);
        }
    }

    public void unload() {
        this.loaded = false;

        for (BlockEntity blockEntity : this.blockEntities.values()) {
            this.world.unloadBlockEntity(blockEntity);
        }

        for (int i = 0; i < this.entities.length; i++) {
            this.world.unloadEntities(this.entities[i]);
        }
    }

    public void markDirty() {
        this.dirty = true;
    }

    public void getEntities(Entity exclude, Box bounds, List<Entity> entities, Predicate<? super Entity> filter) {
        int i = MathHelper.floor((bounds.minY - 2.0) / 16.0);
        int j = MathHelper.floor((bounds.maxY + 2.0) / 16.0);
        i = MathHelper.clamp(i, 0, this.entities.length - 1);
        j = MathHelper.clamp(j, 0, this.entities.length - 1);

        for (int k = i; k <= j; k++) {
            if (!this.entities[k].isEmpty()) {
                for (Entity entity : this.entities[k]) {
                    if (entity.getShape().intersects(bounds) && entity != exclude) {
                        if (filter == null || filter.apply(entity)) {
                            entities.add(entity);
                        }

                        Entity[] entitys = entity.getParts();
                        if (entitys != null) {
                            for (int l = 0; l < entitys.length; l++) {
                                entity = entitys[l];
                                if (entity != exclude && entity.getShape().intersects(bounds) && (filter == null || filter.apply(entity))) {
                                    entities.add(entity);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public <T extends Entity> void getEntitiesOfType(Class<? extends T> type, Box bounds, List<T> entities, Predicate<? super T> filter) {
        int i = MathHelper.floor((bounds.minY - 2.0) / 16.0);
        int j = MathHelper.floor((bounds.maxY + 2.0) / 16.0);
        i = MathHelper.clamp(i, 0, this.entities.length - 1);
        j = MathHelper.clamp(j, 0, this.entities.length - 1);

        for (int k = i; k <= j; k++) {
            for (T entity : this.entities[k].find(type)) {
                if (entity.getShape().intersects(bounds) && (filter == null || filter.apply(entity))) {
                    entities.add(entity);
                }
            }
        }
    }

    public boolean shouldSave(boolean saveEntities) {
        if (saveEntities) {
            if (this.lastSaveHadEntities && this.world.getTime() != this.lastSaveTime || this.dirty) {
                return true;
            }
        } else if (this.lastSaveHadEntities && this.world.getTime() >= this.lastSaveTime + 600L) {
            return true;
        }

        return this.dirty;
    }

    public Random getRandomForSlime(long seed) {
        return new Random(
            this.world.getSeed() + this.chunkX * this.chunkX * 4987142 + this.chunkX * 5947611 + this.chunkZ * this.chunkZ * 4392871L + this.chunkZ * 389711
                ^ seed
        );
    }

    public boolean isEmpty() {
        return false;
    }

    public void populate(ChunkSource source, ChunkSource generator, int chunkX, int chunkZ) {
        boolean bl = source.hasChunk(chunkX, chunkZ - 1);
        boolean bl2 = source.hasChunk(chunkX + 1, chunkZ);
        boolean bl3 = source.hasChunk(chunkX, chunkZ + 1);
        boolean bl4 = source.hasChunk(chunkX - 1, chunkZ);
        boolean bl5 = source.hasChunk(chunkX - 1, chunkZ - 1);
        boolean bl6 = source.hasChunk(chunkX + 1, chunkZ + 1);
        boolean bl7 = source.hasChunk(chunkX - 1, chunkZ + 1);
        boolean bl8 = source.hasChunk(chunkX + 1, chunkZ - 1);
        if (bl2 && bl3 && bl6) {
            if (!this.terrainPopulated) {
                source.populateChunk(generator, chunkX, chunkZ);
            } else {
                source.populateChunkAfterTerrain(generator, this, chunkX, chunkZ);
            }
        }

        if (bl4 && bl3 && bl7) {
            WorldChunk worldChunk = source.getChunk(chunkX - 1, chunkZ);
            if (!worldChunk.terrainPopulated) {
                source.populateChunk(generator, chunkX - 1, chunkZ);
            } else {
                source.populateChunkAfterTerrain(generator, worldChunk, chunkX - 1, chunkZ);
            }
        }

        if (bl && bl2 && bl8) {
            WorldChunk worldChunk2 = source.getChunk(chunkX, chunkZ - 1);
            if (!worldChunk2.terrainPopulated) {
                source.populateChunk(generator, chunkX, chunkZ - 1);
            } else {
                source.populateChunkAfterTerrain(generator, worldChunk2, chunkX, chunkZ - 1);
            }
        }

        if (bl5 && bl && bl4) {
            WorldChunk worldChunk3 = source.getChunk(chunkX - 1, chunkZ - 1);
            if (!worldChunk3.terrainPopulated) {
                source.populateChunk(generator, chunkX - 1, chunkZ - 1);
            } else {
                source.populateChunkAfterTerrain(generator, worldChunk3, chunkX - 1, chunkZ - 1);
            }
        }
    }

    public BlockPos getPrecipitationHeight(BlockPos pos) {
        int i = pos.getX() & 15;
        int j = pos.getZ() & 15;
        int k = i | j << 4;
        BlockPos blockPos = new BlockPos(pos.getX(), this.precipitationHeight[k], pos.getZ());
        if (blockPos.getY() == -999) {
            int l = this.getHighestSectionOffset() + 15;
            blockPos = new BlockPos(pos.getX(), l, pos.getZ());
            int m = -1;

            while (blockPos.getY() > 0 && m == -1) {
                Block block = this.getBlock(blockPos);
                Material material = block.getMaterial();
                if (!material.blocksMovement() && !material.isLiquid()) {
                    blockPos = blockPos.down();
                } else {
                    m = blockPos.getY() + 1;
                }
            }

            this.precipitationHeight[k] = m;
        }

        return new BlockPos(pos.getX(), this.precipitationHeight[k], pos.getZ());
    }

    public void tick(boolean skipCheckGaps) {
        if (this.recheckGaps && !this.world.dimension.hasNoSky() && !skipCheckGaps) {
            this.lightGaps(this.world.isClient);
        }

        this.hasTicked = true;
        if (!this.lightPopulated && this.terrainPopulated) {
            this.populateLight();
        }

        while (!this.blockEntitiesToCreate.isEmpty()) {
            BlockPos blockPos = this.blockEntitiesToCreate.poll();
            if (this.getBlockEntity(blockPos, WorldChunk.BlockEntityCreationType.CHECK) == null && this.getBlock(blockPos).hasBlockEntity()) {
                BlockEntity blockEntity = this.createBlockEntity(blockPos);
                this.world.setBlockEntity(blockPos, blockEntity);
                this.world.notifyRegionChanged(blockPos, blockPos);
            }
        }
    }

    public boolean isPopulated() {
        return this.hasTicked && this.terrainPopulated && this.lightPopulated;
    }

    public ChunkPos getPos() {
        return new ChunkPos(this.chunkX, this.chunkZ);
    }

    public boolean isEmpty(int minY, int maxY) {
        if (minY < 0) {
            minY = 0;
        }

        if (maxY >= 256) {
            maxY = 255;
        }

        for (int i = minY; i <= maxY; i += 16) {
            WorldChunkSection worldChunkSection = this.sections[i >> 4];
            if (worldChunkSection != null && !worldChunkSection.isEmpty()) {
                return false;
            }
        }

        return true;
    }

    public void setSections(WorldChunkSection[] sections) {
        if (this.sections.length != sections.length) {
            LOGGER.warn("Could not set level chunk sections, array length is " + sections.length + " instead of " + this.sections.length);
        } else {
            for (int i = 0; i < this.sections.length; i++) {
                this.sections[i] = sections[i];
            }
        }
    }

    public void update(byte[] data, int sections, boolean full) {
        int i = 0;
        boolean bl = !this.world.dimension.hasNoSky();

        for (int j = 0; j < this.sections.length; j++) {
            if ((sections & 1 << j) != 0) {
                if (this.sections[j] == null) {
                    this.sections[j] = new WorldChunkSection(j << 4, bl);
                }

                char[] cs = this.sections[j].getBlockStates();

                for (int k = 0; k < cs.length; k++) {
                    cs[k] = (char)((data[i + 1] & 255) << 8 | data[i] & 0xFF);
                    i += 2;
                }
            } else if (full && this.sections[j] != null) {
                this.sections[j] = null;
            }
        }

        for (int l = 0; l < this.sections.length; l++) {
            if ((sections & 1 << l) != 0 && this.sections[l] != null) {
                ChunkNibbleStorage chunkNibbleStorage = this.sections[l].getBlockLightStorage();
                System.arraycopy(data, i, chunkNibbleStorage.getData(), 0, chunkNibbleStorage.getData().length);
                i += chunkNibbleStorage.getData().length;
            }
        }

        if (bl) {
            for (int m = 0; m < this.sections.length; m++) {
                if ((sections & 1 << m) != 0 && this.sections[m] != null) {
                    ChunkNibbleStorage chunkNibbleStorage2 = this.sections[m].getSkyLightStorage();
                    System.arraycopy(data, i, chunkNibbleStorage2.getData(), 0, chunkNibbleStorage2.getData().length);
                    i += chunkNibbleStorage2.getData().length;
                }
            }
        }

        if (full) {
            System.arraycopy(data, i, this.biomes, 0, this.biomes.length);
            i += this.biomes.length;
        }

        for (int n = 0; n < this.sections.length; n++) {
            if (this.sections[n] != null && (sections & 1 << n) != 0) {
                this.sections[n].validateBlockCounters();
            }
        }

        this.lightPopulated = true;
        this.terrainPopulated = true;
        this.populateHeightMapOnly();

        for (BlockEntity blockEntity : this.blockEntities.values()) {
            blockEntity.clearBlockCache();
        }
    }

    public Biome getBiome(BlockPos pos, BiomeSource source) {
        int i = pos.getX() & 15;
        int j = pos.getZ() & 15;
        int k = this.biomes[j << 4 | i] & 255;
        if (k == 255) {
            Biome biome = source.getBiome(pos, Biome.PLAINS);
            k = biome.id;
            this.biomes[j << 4 | i] = (byte)(k & 0xFF);
        }

        Biome biome2 = Biome.byId(k);
        return biome2 == null ? Biome.PLAINS : biome2;
    }

    public byte[] getBiomes() {
        return this.biomes;
    }

    public void setBiomes(byte[] biomes) {
        if (this.biomes.length != biomes.length) {
            LOGGER.warn("Could not set level chunk biomes, array length is " + biomes.length + " instead of " + this.biomes.length);
        } else {
            for (int i = 0; i < this.biomes.length; i++) {
                this.biomes[i] = biomes[i];
            }
        }
    }

    public void resetBorderLightChecks() {
        this.nextBorderLightCheck = 0;
    }

    public void checkBorderLight() {
        BlockPos blockPos = new BlockPos(this.chunkX << 4, 0, this.chunkZ << 4);

        for (int i = 0; i < 8; i++) {
            if (this.nextBorderLightCheck >= 4096) {
                return;
            }

            int j = this.nextBorderLightCheck % 16;
            int k = this.nextBorderLightCheck / 16 % 16;
            int l = this.nextBorderLightCheck / 256;
            this.nextBorderLightCheck++;

            for (int m = 0; m < 16; m++) {
                BlockPos blockPos2 = blockPos.add(k, (j << 4) + m, l);
                boolean bl = m == 0 || m == 15 || k == 0 || k == 15 || l == 0 || l == 15;
                if (this.sections[j] == null && bl || this.sections[j] != null && this.sections[j].getBlock(k, m, l).getMaterial() == Material.AIR) {
                    for (Direction direction : Direction.values()) {
                        BlockPos blockPos3 = blockPos2.offset(direction);
                        if (this.world.getBlockState(blockPos3).getBlock().getLight() > 0) {
                            this.world.checkLight(blockPos3);
                        }
                    }

                    this.world.checkLight(blockPos2);
                }
            }
        }
    }

    public void populateLight() {
        this.terrainPopulated = true;
        this.lightPopulated = true;
        BlockPos blockPos = new BlockPos(this.chunkX << 4, 0, this.chunkZ << 4);
        if (!this.world.dimension.hasNoSky()) {
            if (this.world.isAreaLoaded(blockPos.add(-1, 0, -1), blockPos.add(16, this.world.getSeaLevel(), 16))) {
                label44:
                for (int i = 0; i < 16; i++) {
                    for (int j = 0; j < 16; j++) {
                        if (!this.checkLightAt(i, j)) {
                            this.lightPopulated = false;
                            break label44;
                        }
                    }
                }

                if (this.lightPopulated) {
                    for (Direction direction : Direction.Plane.HORIZONTAL) {
                        int k = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 16 : 1;
                        this.world.getChunk(blockPos.offset(direction, k)).checkBorderLight(direction.getOpposite());
                    }

                    this.queueLightUpdates();
                }
            } else {
                this.lightPopulated = false;
            }
        }
    }

    private void queueLightUpdates() {
        for (int i = 0; i < this.recheckGap.length; i++) {
            this.recheckGap[i] = true;
        }

        this.lightGaps(false);
    }

    private void checkBorderLight(Direction side) {
        if (this.terrainPopulated) {
            if (side == Direction.EAST) {
                for (int i = 0; i < 16; i++) {
                    this.checkLightAt(15, i);
                }
            } else if (side == Direction.WEST) {
                for (int j = 0; j < 16; j++) {
                    this.checkLightAt(0, j);
                }
            } else if (side == Direction.SOUTH) {
                for (int k = 0; k < 16; k++) {
                    this.checkLightAt(k, 15);
                }
            } else if (side == Direction.NORTH) {
                for (int l = 0; l < 16; l++) {
                    this.checkLightAt(l, 0);
                }
            }
        }
    }

    private boolean checkLightAt(int localX, int localZ) {
        int i = this.getHighestSectionOffset();
        boolean bl = false;
        boolean bl2 = false;
        BlockPos.Mutable mutable = new BlockPos.Mutable((this.chunkX << 4) + localX, 0, (this.chunkZ << 4) + localZ);

        for (int j = i + 16 - 1; j > this.world.getSeaLevel() || j > 0 && !bl2; j--) {
            mutable.set(mutable.getX(), j, mutable.getZ());
            int k = this.getOpacity(mutable);
            if (k == 255 && mutable.getY() < this.world.getSeaLevel()) {
                bl2 = true;
            }

            if (!bl && k > 0) {
                bl = true;
            } else if (bl && k == 0 && !this.world.checkLight(mutable)) {
                return false;
            }
        }

        for (int l = mutable.getY(); l > 0; l--) {
            mutable.set(mutable.getX(), l, mutable.getZ());
            if (this.getBlock(mutable).getLight() > 0) {
                this.world.checkLight(mutable);
            }
        }

        return true;
    }

    public boolean isLoaded() {
        return this.loaded;
    }

    public void setLoaded(boolean loaded) {
        this.loaded = loaded;
    }

    public World getWorld() {
        return this.world;
    }

    public int[] getHeightMap() {
        return this.heightMap;
    }

    public void setHeightMap(int[] heightMap) {
        if (this.heightMap.length != heightMap.length) {
            LOGGER.warn("Could not set level chunk heightmap, array length is " + heightMap.length + " instead of " + this.heightMap.length);
        } else {
            for (int i = 0; i < this.heightMap.length; i++) {
                this.heightMap[i] = heightMap[i];
            }
        }
    }

    public Map<BlockPos, BlockEntity> getBlockEntities() {
        return this.blockEntities;
    }

    public TypeInstanceMultiMap<Entity>[] getEntities() {
        return this.entities;
    }

    public boolean isTerrainPopulated() {
        return this.terrainPopulated;
    }

    public void setTerrainPopulated(boolean populated) {
        this.terrainPopulated = populated;
    }

    public boolean isLightPopulated() {
        return this.lightPopulated;
    }

    public void setLightPopulated(boolean populated) {
        this.lightPopulated = populated;
    }

    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    public void setHasEntities(boolean hasEntities) {
        this.lastSaveHadEntities = hasEntities;
    }

    public void setLastSaveTime(long lastSaveTime) {
        this.lastSaveTime = lastSaveTime;
    }

    public int getLowestHeight() {
        return this.lowestHeight;
    }

    public long getInhabitedTime() {
        return this.inhabitedTime;
    }

    public void setInhabitedTime(long time) {
        this.inhabitedTime = time;
    }

    public enum BlockEntityCreationType {
        IMMEDIATE,
        QUEUED,
        CHECK;
    }
}
