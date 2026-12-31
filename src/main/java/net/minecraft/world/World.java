package net.minecraft.world;

import com.google.common.base.Predicate;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.util.Calendar;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.HopperBlock;
import net.minecraft.block.LiquidBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.SnowLayerBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityFilter;
import net.minecraft.entity.living.mob.MobEntity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.entity.particle.ParticleType;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ScheduledTick;
import net.minecraft.util.Int2ObjectHashMap;
import net.minecraft.util.Tickable;
import net.minecraft.util.crash.CrashException;
import net.minecraft.util.crash.CrashReport;
import net.minecraft.util.crash.CrashReportCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.profiler.Profiler;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.border.WorldBorder;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.dimension.Dimension;
import net.minecraft.world.explosion.Explosion;
import net.minecraft.world.gen.WorldGeneratorType;
import net.minecraft.world.gen.structure.StructureBox;
import net.minecraft.world.saveddata.SavedData;
import net.minecraft.world.storage.SavedDataStorage;
import net.minecraft.world.storage.WorldStorage;
import net.minecraft.world.storage.exception.SessionLockException;
import net.minecraft.world.village.SavedVillageData;
import net.ornithemc.feather.constants.SetBlockFlags;

public abstract class World implements WorldView {
    private int seaLevel = 63;
    protected boolean doTicksImmediately;
    public final List<Entity> entities = Lists.newArrayList();
    protected final List<Entity> entitiesToRemove = Lists.newArrayList();
    public final List<BlockEntity> blockEntities = Lists.newArrayList();
    public final List<BlockEntity> tickingBlockEntities = Lists.newArrayList();
    private final List<BlockEntity> pendingBlockEntities = Lists.newArrayList();
    private final List<BlockEntity> removedBlockEntities = Lists.newArrayList();
    public final List<PlayerEntity> players = Lists.newArrayList();
    public final List<Entity> globalEntities = Lists.newArrayList();
    protected final Int2ObjectHashMap<Entity> entitiesById = new Int2ObjectHashMap<>();
    private long cloudColor = 16777215L;
    private int ambientDarkness;
    protected int randomTickLCG = new Random().nextInt();
    protected final int randomTickLCGIncrement = 1013904223;
    protected float prevRain;
    protected float rain;
    protected float prevThunder;
    protected float thunder;
    private int lightningCooldown;
    public final Random random = new Random();
    public final Dimension dimension;
    protected List<WorldEventListener> eventListeners = Lists.newArrayList();
    protected ChunkSource chunkSource;
    protected final WorldStorage storage;
    protected WorldData data;
    protected boolean findingSpawnPoint;
    protected SavedDataStorage savedDataStorage;
    protected SavedVillageData villages;
    public final Profiler profiler;
    private final Calendar calendar = Calendar.getInstance();
    protected Scoreboard scoreboard = new Scoreboard();
    public final boolean isClient;
    protected Set<ChunkPos> tickingChunks = Sets.newHashSet();
    private int ambientSoundCooldown = this.random.nextInt(12000);
    protected boolean spawnMonsters = true;
    protected boolean spawnAnimals = true;
    private boolean isTickingBlockEntities;
    private final WorldBorder worldBorder;
    int[] lightPropagation = new int[32768];

    protected World(WorldStorage storage, WorldData data, Dimension dimension, Profiler profiler, boolean isClient) {
        this.storage = storage;
        this.profiler = profiler;
        this.data = data;
        this.dimension = dimension;
        this.isClient = isClient;
        this.worldBorder = dimension.createWorldBorder();
    }

    public World load() {
        return this;
    }

    @Override
    public Biome getBiome(BlockPos pos) {
        if (this.isChunkLoaded(pos)) {
            WorldChunk worldChunk = this.getChunk(pos);

            try {
                return worldChunk.getBiome(pos, this.dimension.getBiomeSource());
            } catch (Throwable throwable) {
                CrashReport crashReport = CrashReport.of(throwable, "Getting biome");
                CrashReportCategory crashReportCategory = crashReport.addCategory("Coordinates of biome request");
                crashReportCategory.add("Location", new Callable<String>() {
                    public String call() throws Exception {
                        return CrashReportCategory.formatPosition(pos);
                    }
                });
                throw new CrashException(crashReport);
            }
        } else {
            return this.dimension.getBiomeSource().getBiome(pos, Biome.PLAINS);
        }
    }

    public BiomeSource getBiomeSource() {
        return this.dimension.getBiomeSource();
    }

    protected abstract ChunkSource createChunkCache();

    public void init(WorldSettings settings) {
        this.data.setInitialized(true);
    }

    public void resetSpawnPoint() {
        this.setSpawnPoint(new BlockPos(8, 64, 8));
    }

    public Block getSurfaceBlock(BlockPos pos) {
        BlockPos blockPos = new BlockPos(pos.getX(), this.getSeaLevel(), pos.getZ());

        while (!this.isAir(blockPos.up())) {
            blockPos = blockPos.up();
        }

        return this.getBlockState(blockPos).getBlock();
    }

    private boolean contains(BlockPos pos) {
        return pos.getX() >= -30000000 && pos.getZ() >= -30000000 && pos.getX() < 30000000 && pos.getZ() < 30000000 && pos.getY() >= 0 && pos.getY() < 256;
    }

    @Override
    public boolean isAir(BlockPos pos) {
        return this.getBlockState(pos).getBlock().getMaterial() == Material.AIR;
    }

    public boolean isChunkLoaded(BlockPos pos) {
        return this.isChunkLoaded(pos, true);
    }

    public boolean isChunkLoaded(BlockPos pos, boolean allowEmpty) {
        return !this.contains(pos) ? false : this.isChunkLoadedAt(pos.getX() >> 4, pos.getZ() >> 4, allowEmpty);
    }

    public boolean isAreaLoaded(BlockPos pos, int range) {
        return this.isAreaLoaded(pos, range, true);
    }

    public boolean isAreaLoaded(BlockPos pos, int range, boolean allowEmpty) {
        return this.isAreaLoaded(
            pos.getX() - range, pos.getY() - range, pos.getZ() - range, pos.getX() + range, pos.getY() + range, pos.getZ() + range, allowEmpty
        );
    }

    public boolean isAreaLoaded(BlockPos min, BlockPos max) {
        return this.isAreaLoaded(min, max, true);
    }

    public boolean isAreaLoaded(BlockPos min, BlockPos max, boolean allowEmpty) {
        return this.isAreaLoaded(min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(), max.getZ(), allowEmpty);
    }

    public boolean isAreaLoaded(StructureBox bounds) {
        return this.isAreaLoaded(bounds, true);
    }

    public boolean isAreaLoaded(StructureBox bounds, boolean allowEmpty) {
        return this.isAreaLoaded(bounds.minX, bounds.minY, bounds.minZ, bounds.maxX, bounds.maxY, bounds.maxZ, allowEmpty);
    }

    private boolean isAreaLoaded(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, boolean allowEmpty) {
        if (maxY >= 0 && minY < 256) {
            minX >>= 4;
            minZ >>= 4;
            maxX >>= 4;
            maxZ >>= 4;

            for (int i = minX; i <= maxX; i++) {
                for (int j = minZ; j <= maxZ; j++) {
                    if (!this.isChunkLoadedAt(i, j, allowEmpty)) {
                        return false;
                    }
                }
            }

            return true;
        } else {
            return false;
        }
    }

    protected boolean isChunkLoadedAt(int chunkX, int chunkZ, boolean allowEmpty) {
        return this.chunkSource.hasChunk(chunkX, chunkZ) && (allowEmpty || !this.chunkSource.getChunk(chunkX, chunkZ).isEmpty());
    }

    public WorldChunk getChunk(BlockPos pos) {
        return this.getChunkAt(pos.getX() >> 4, pos.getZ() >> 4);
    }

    public WorldChunk getChunkAt(int chunkX, int chunkZ) {
        return this.chunkSource.getChunk(chunkX, chunkZ);
    }

    public boolean setBlockState(BlockPos pos, BlockState state, int flags) {
        if (!this.contains(pos)) {
            return false;
        }

        if (!this.isClient && this.data.getGeneratorType() == WorldGeneratorType.DEBUG_ALL_BLOCK_STATES) {
            return false;
        }

        WorldChunk worldChunk = this.getChunk(pos);
        Block block = state.getBlock();
        BlockState blockState = worldChunk.setBlockState(pos, state);
        if (blockState == null) {
            return false;
        }

        Block block2 = blockState.getBlock();
        if (block.getOpacity() != block2.getOpacity() || block.getLight() != block2.getLight()) {
            this.profiler.push("checkLight");
            this.checkLight(pos);
            this.profiler.pop();
        }

        if ((flags & SetBlockFlags.NOTIFY_LISTENERS) != 0 && (!this.isClient || (flags & SetBlockFlags.NO_REDRAW) == 0) && worldChunk.isPopulated()) {
            this.notifyBlockChanged(pos);
        }

        if (!this.isClient && (flags & SetBlockFlags.NOTIFY_NEIGHBORS) != 0) {
            this.onBlockChanged(pos, blockState.getBlock());
            if (block.isAnalogSignalSource()) {
                this.updateNeighborComparators(pos, block);
            }
        }

        return true;
    }

    public boolean removeBlock(BlockPos pos) {
        return this.setBlockState(pos, Blocks.AIR.defaultState(), SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS);
    }

    public boolean breakBlock(BlockPos pos, boolean dropItems) {
        BlockState blockState = this.getBlockState(pos);
        Block block = blockState.getBlock();
        if (block.getMaterial() == Material.AIR) {
            return false;
        }

        this.doEvent(2001, pos, Block.serialize(blockState));
        if (dropItems) {
            block.dropItems(this, pos, blockState, 0);
        }

        return this.setBlockState(pos, Blocks.AIR.defaultState(), SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS);
    }

    public boolean setBlockState(BlockPos pos, BlockState state) {
        return this.setBlockState(pos, state, SetBlockFlags.NOTIFY_NEIGHBORS | SetBlockFlags.NOTIFY_LISTENERS);
    }

    public void notifyBlockChanged(BlockPos pos) {
        for (int i = 0; i < this.eventListeners.size(); i++) {
            this.eventListeners.get(i).notifyBlockChanged(pos);
        }
    }

    public void onBlockChanged(BlockPos pos, Block block) {
        if (this.data.getGeneratorType() != WorldGeneratorType.DEBUG_ALL_BLOCK_STATES) {
            this.updateNeighbors(pos, block);
        }
    }

    public void onHeightMapChanged(int x, int z, int newHeight, int oldHeight) {
        if (newHeight > oldHeight) {
            int i = oldHeight;
            oldHeight = newHeight;
            newHeight = i;
        }

        if (!this.dimension.hasNoSky()) {
            for (int j = newHeight; j <= oldHeight; j++) {
                this.updateLight(LightType.SKY, new BlockPos(x, j, z));
            }
        }

        this.notifyRegionChanged(x, newHeight, z, x, oldHeight, z);
    }

    public void notifyRegionChanged(BlockPos minPos, BlockPos maxPos) {
        this.notifyRegionChanged(minPos.getX(), minPos.getY(), minPos.getZ(), maxPos.getX(), maxPos.getY(), maxPos.getZ());
    }

    public void notifyRegionChanged(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        for (int i = 0; i < this.eventListeners.size(); i++) {
            this.eventListeners.get(i).notifyRegionChanged(minX, minY, minZ, maxX, maxY, maxZ);
        }
    }

    public void updateNeighbors(BlockPos pos, Block block) {
        this.neighborChanged(pos.west(), block);
        this.neighborChanged(pos.east(), block);
        this.neighborChanged(pos.down(), block);
        this.neighborChanged(pos.up(), block);
        this.neighborChanged(pos.north(), block);
        this.neighborChanged(pos.south(), block);
    }

    public void updateNeighborsExcept(BlockPos pos, Block block, Direction dir) {
        if (dir != Direction.WEST) {
            this.neighborChanged(pos.west(), block);
        }

        if (dir != Direction.EAST) {
            this.neighborChanged(pos.east(), block);
        }

        if (dir != Direction.DOWN) {
            this.neighborChanged(pos.down(), block);
        }

        if (dir != Direction.UP) {
            this.neighborChanged(pos.up(), block);
        }

        if (dir != Direction.NORTH) {
            this.neighborChanged(pos.north(), block);
        }

        if (dir != Direction.SOUTH) {
            this.neighborChanged(pos.south(), block);
        }
    }

    public void neighborChanged(BlockPos pos, Block neighborBlock) {
        if (!this.isClient) {
            BlockState blockState = this.getBlockState(pos);

            try {
                blockState.getBlock().neighborChanged(this, pos, blockState, neighborBlock);
            } catch (Throwable throwable) {
                CrashReport crashReport = CrashReport.of(throwable, "Exception while updating neighbours");
                CrashReportCategory crashReportCategory = crashReport.addCategory("Block being updated");
                crashReportCategory.add(
                    "Source block type",
                    new Callable<String>() {
                        public String call() throws Exception {
                            try {
                                return String.format(
                                    "ID #%d (%s // %s)",
                                    Block.getId(neighborBlock),
                                    neighborBlock.getTranslationKey(),
                                    neighborBlock.getClass().getCanonicalName()
                                );
                            } catch (Throwable throwablex) {
                                return "ID #" + Block.getId(neighborBlock);
                            }
                        }
                    }
                );
                CrashReportCategory.addBlockDetails(crashReportCategory, pos, blockState);
                throw new CrashException(crashReport);
            }
        }
    }

    public boolean willTickThisTick(BlockPos pos, Block block) {
        return false;
    }

    public boolean hasSkyAccess(BlockPos pos) {
        return this.getChunk(pos).hasSkyAccess(pos);
    }

    public boolean hasSkyAccessIgnoreLiquids(BlockPos pos) {
        if (pos.getY() >= this.getSeaLevel()) {
            return this.hasSkyAccess(pos);
        }

        BlockPos blockPos = new BlockPos(pos.getX(), this.getSeaLevel(), pos.getZ());
        if (!this.hasSkyAccess(blockPos)) {
            return false;
        }

        for (BlockPos var4 = blockPos.down(); var4.getY() > pos.getY(); var4 = var4.down()) {
            Block block = this.getBlockState(var4).getBlock();
            if (block.getOpacity() > 0 && !block.getMaterial().isLiquid()) {
                return false;
            }
        }

        return true;
    }

    public int getActualLight(BlockPos pos) {
        if (pos.getY() < 0) {
            return 0;
        }

        if (pos.getY() >= 256) {
            pos = new BlockPos(pos.getX(), 255, pos.getZ());
        }

        return this.getChunk(pos).getLight(pos, 0);
    }

    public int getRawBrightness(BlockPos pos) {
        return this.getRawBrightness(pos, true);
    }

    public int getRawBrightness(BlockPos pos, boolean useNeighborLight) {
        if (pos.getX() < -30000000 || pos.getZ() < -30000000 || pos.getX() >= 30000000 || pos.getZ() >= 30000000) {
            return 15;
        }

        if (useNeighborLight && this.getBlockState(pos).getBlock().usesNeighborLight()) {
            int i = this.getRawBrightness(pos.up(), false);
            int j = this.getRawBrightness(pos.east(), false);
            int k = this.getRawBrightness(pos.west(), false);
            int l = this.getRawBrightness(pos.south(), false);
            int m = this.getRawBrightness(pos.north(), false);
            if (j > i) {
                i = j;
            }

            if (k > i) {
                i = k;
            }

            if (l > i) {
                i = l;
            }

            if (m > i) {
                i = m;
            }

            return i;
        } else {
            if (pos.getY() < 0) {
                return 0;
            }

            if (pos.getY() >= 256) {
                pos = new BlockPos(pos.getX(), 255, pos.getZ());
            }

            WorldChunk worldChunk = this.getChunk(pos);
            return worldChunk.getLight(pos, this.ambientDarkness);
        }
    }

    public BlockPos getHeight(BlockPos pos) {
        int j;
        if (pos.getX() >= -30000000 && pos.getZ() >= -30000000 && pos.getX() < 30000000 && pos.getZ() < 30000000) {
            if (this.isChunkLoadedAt(pos.getX() >> 4, pos.getZ() >> 4, true)) {
                j = this.getChunkAt(pos.getX() >> 4, pos.getZ() >> 4).getHeight(pos.getX() & 15, pos.getZ() & 15);
            } else {
                j = 0;
            }
        } else {
            j = this.getSeaLevel() + 1;
        }

        return new BlockPos(pos.getX(), j, pos.getZ());
    }

    public int getLowestHeight(int x, int z) {
        if (x >= -30000000 && z >= -30000000 && x < 30000000 && z < 30000000) {
            if (!this.isChunkLoadedAt(x >> 4, z >> 4, true)) {
                return 0;
            }

            WorldChunk worldChunk = this.getChunkAt(x >> 4, z >> 4);
            return worldChunk.getLowestHeight();
        } else {
            return this.getSeaLevel() + 1;
        }
    }

    public int getBrightness(LightType type, BlockPos pos) {
        if (this.dimension.hasNoSky() && type == LightType.SKY) {
            return 0;
        }

        if (pos.getY() < 0) {
            pos = new BlockPos(pos.getX(), 0, pos.getZ());
        }

        if (!this.contains(pos)) {
            return type.defaultValue;
        }

        if (!this.isChunkLoaded(pos)) {
            return type.defaultValue;
        }

        if (this.getBlockState(pos).getBlock().usesNeighborLight()) {
            int i = this.getLight(type, pos.up());
            int j = this.getLight(type, pos.east());
            int k = this.getLight(type, pos.west());
            int l = this.getLight(type, pos.south());
            int m = this.getLight(type, pos.north());
            if (j > i) {
                i = j;
            }

            if (k > i) {
                i = k;
            }

            if (l > i) {
                i = l;
            }

            if (m > i) {
                i = m;
            }

            return i;
        } else {
            WorldChunk worldChunk = this.getChunk(pos);
            return worldChunk.getLight(type, pos);
        }
    }

    public int getLight(LightType type, BlockPos pos) {
        if (pos.getY() < 0) {
            pos = new BlockPos(pos.getX(), 0, pos.getZ());
        }

        if (!this.contains(pos)) {
            return type.defaultValue;
        }

        if (!this.isChunkLoaded(pos)) {
            return type.defaultValue;
        }

        WorldChunk worldChunk = this.getChunk(pos);
        return worldChunk.getLight(type, pos);
    }

    public void setLight(LightType type, BlockPos pos, int light) {
        if (this.contains(pos)) {
            if (this.isChunkLoaded(pos)) {
                WorldChunk worldChunk = this.getChunk(pos);
                worldChunk.setLight(type, pos, light);
                this.notifyLightChanged(pos);
            }
        }
    }

    public void notifyLightChanged(BlockPos pos) {
        for (int i = 0; i < this.eventListeners.size(); i++) {
            this.eventListeners.get(i).notifyLightChanged(pos);
        }
    }

    @Override
    public int getLightColor(BlockPos pos, int blockLight) {
        int i = this.getBrightness(LightType.SKY, pos);
        int j = this.getBrightness(LightType.BLOCK, pos);
        if (j < blockLight) {
            j = blockLight;
        }

        return i << 20 | j << 4;
    }

    public float getBrightness(BlockPos pos) {
        return this.dimension.getBrightnessTable()[this.getRawBrightness(pos)];
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        if (!this.contains(pos)) {
            return Blocks.AIR.defaultState();
        }

        WorldChunk worldChunk = this.getChunk(pos);
        return worldChunk.getBlockState(pos);
    }

    public boolean isSunny() {
        return this.ambientDarkness < 4;
    }

    public HitResult rayTrace(Vec3d from, Vec3d to) {
        return this.rayTrace(from, to, false, false, false);
    }

    public HitResult rayTrace(Vec3d from, Vec3d to, boolean allowLiquids) {
        return this.rayTrace(from, to, allowLiquids, false, false);
    }

    public HitResult rayTrace(Vec3d from, Vec3d to, boolean allowLiquids, boolean ignoreBlocksWithoutCollision, boolean allowHitInStartPosition) {
        if (Double.isNaN(from.x) || Double.isNaN(from.y) || Double.isNaN(from.z)) {
            return null;
        }

        if (!Double.isNaN(to.x) && !Double.isNaN(to.y) && !Double.isNaN(to.z)) {
            int i = MathHelper.floor(to.x);
            int j = MathHelper.floor(to.y);
            int k = MathHelper.floor(to.z);
            int l = MathHelper.floor(from.x);
            int m = MathHelper.floor(from.y);
            int n = MathHelper.floor(from.z);
            BlockPos blockPos = new BlockPos(l, m, n);
            BlockState blockState = this.getBlockState(blockPos);
            Block block = blockState.getBlock();
            if ((!ignoreBlocksWithoutCollision || block.getCollisionShape(this, blockPos, blockState) != null) && block.canRayTrace(blockState, allowLiquids)) {
                HitResult hitResult = block.rayTrace(this, blockPos, from, to);
                if (hitResult != null) {
                    return hitResult;
                }
            }

            HitResult hitResult2 = null;
            int o = 200;

            while (o-- >= 0) {
                if (Double.isNaN(from.x) || Double.isNaN(from.y) || Double.isNaN(from.z)) {
                    return null;
                }

                if (l == i && m == j && n == k) {
                    return allowHitInStartPosition ? hitResult2 : null;
                }

                boolean bl = true;
                boolean bl2 = true;
                boolean bl3 = true;
                double d = 999.0;
                double e = 999.0;
                double f = 999.0;
                if (i > l) {
                    d = l + 1.0;
                } else if (i < l) {
                    d = l + 0.0;
                } else {
                    bl = false;
                }

                if (j > m) {
                    e = m + 1.0;
                } else if (j < m) {
                    e = m + 0.0;
                } else {
                    bl2 = false;
                }

                if (k > n) {
                    f = n + 1.0;
                } else if (k < n) {
                    f = n + 0.0;
                } else {
                    bl3 = false;
                }

                double g = 999.0;
                double h = 999.0;
                double p = 999.0;
                double q = to.x - from.x;
                double r = to.y - from.y;
                double s = to.z - from.z;
                if (bl) {
                    g = (d - from.x) / q;
                }

                if (bl2) {
                    h = (e - from.y) / r;
                }

                if (bl3) {
                    p = (f - from.z) / s;
                }

                if (g == -0.0) {
                    g = -1.0E-4;
                }

                if (h == -0.0) {
                    h = -1.0E-4;
                }

                if (p == -0.0) {
                    p = -1.0E-4;
                }

                Direction direction;
                if (g < h && g < p) {
                    direction = i > l ? Direction.WEST : Direction.EAST;
                    from = new Vec3d(d, from.y + r * g, from.z + s * g);
                } else if (h < p) {
                    direction = j > m ? Direction.DOWN : Direction.UP;
                    from = new Vec3d(from.x + q * h, e, from.z + s * h);
                } else {
                    direction = k > n ? Direction.NORTH : Direction.SOUTH;
                    from = new Vec3d(from.x + q * p, from.y + r * p, f);
                }

                l = MathHelper.floor(from.x) - (direction == Direction.EAST ? 1 : 0);
                m = MathHelper.floor(from.y) - (direction == Direction.UP ? 1 : 0);
                n = MathHelper.floor(from.z) - (direction == Direction.SOUTH ? 1 : 0);
                blockPos = new BlockPos(l, m, n);
                BlockState blockState2 = this.getBlockState(blockPos);
                Block block2 = blockState2.getBlock();
                if (!ignoreBlocksWithoutCollision || block2.getCollisionShape(this, blockPos, blockState2) != null) {
                    if (block2.canRayTrace(blockState2, allowLiquids)) {
                        HitResult hitResult3 = block2.rayTrace(this, blockPos, from, to);
                        if (hitResult3 != null) {
                            return hitResult3;
                        }
                    } else {
                        hitResult2 = new HitResult(HitResult.Type.MISS, from, direction, blockPos);
                    }
                }
            }

            return allowHitInStartPosition ? hitResult2 : null;
        } else {
            return null;
        }
    }

    public void playSound(Entity source, String sound, float volume, float pitch) {
        for (int i = 0; i < this.eventListeners.size(); i++) {
            this.eventListeners.get(i).playSound(sound, source.x, source.y, source.z, volume, pitch);
        }
    }

    public void playSound(PlayerEntity source, String sound, float volume, float pitch) {
        for (int i = 0; i < this.eventListeners.size(); i++) {
            this.eventListeners.get(i).playSound(source, sound, source.x, source.y, source.z, volume, pitch);
        }
    }

    public void playSound(double x, double y, double z, String sound, float volume, float pitch) {
        for (int i = 0; i < this.eventListeners.size(); i++) {
            this.eventListeners.get(i).playSound(sound, x, y, z, volume, pitch);
        }
    }

    public void playSound(double x, double y, double z, String sound, float volume, float pitch, boolean ignoreDistance) {
    }

    public void playRecordMusic(BlockPos pos, String record) {
        for (int i = 0; i < this.eventListeners.size(); i++) {
            this.eventListeners.get(i).playRecordMusic(record, pos);
        }
    }

    public void addParticle(ParticleType type, double x, double y, double z, double velocityX, double velocityY, double velocityZ, int... parameters) {
        this.addParticle(type.getId(), type.ignoreDistance(), x, y, z, velocityX, velocityY, velocityZ, parameters);
    }

    public void addParticle(
        ParticleType type, boolean ignoreDistance, double x, double y, double z, double velocityX, double velocityY, double velocityZ, int... parameters
    ) {
        this.addParticle(type.getId(), type.ignoreDistance() | ignoreDistance, x, y, z, velocityX, velocityY, velocityZ, parameters);
    }

    private void addParticle(
        int type, boolean ignoreDistance, double x, double y, double z, double velocityX, double velocityY, double velocityZ, int... parameters
    ) {
        for (int i = 0; i < this.eventListeners.size(); i++) {
            this.eventListeners.get(i).addParticle(type, ignoreDistance, x, y, z, velocityX, velocityY, velocityZ, parameters);
        }
    }

    public boolean addGlobalEntity(Entity entity) {
        this.globalEntities.add(entity);
        return true;
    }

    public boolean addEntity(Entity entity) {
        int i = MathHelper.floor(entity.x / 16.0);
        int j = MathHelper.floor(entity.z / 16.0);
        boolean bl = entity.teleporting;
        if (entity instanceof PlayerEntity) {
            bl = true;
        }

        if (!bl && !this.isChunkLoadedAt(i, j, true)) {
            return false;
        }

        if (entity instanceof PlayerEntity) {
            PlayerEntity playerEntity = (PlayerEntity)entity;
            this.players.add(playerEntity);
            this.updatePlayersSleepingStatus();
        }

        this.getChunkAt(i, j).addEntity(entity);
        this.entities.add(entity);
        this.notifyEntityAdded(entity);
        return true;
    }

    protected void notifyEntityAdded(Entity entity) {
        for (int i = 0; i < this.eventListeners.size(); i++) {
            this.eventListeners.get(i).notifyEntityAdded(entity);
        }
    }

    protected void notifyEntityRemoved(Entity entity) {
        for (int i = 0; i < this.eventListeners.size(); i++) {
            this.eventListeners.get(i).notifyEntityRemoved(entity);
        }
    }

    public void removeEntity(Entity entity) {
        if (entity.rider != null) {
            entity.rider.startRiding(null);
        }

        if (entity.vehicle != null) {
            entity.startRiding(null);
        }

        entity.remove();
        if (entity instanceof PlayerEntity) {
            this.players.remove(entity);
            this.updatePlayersSleepingStatus();
            this.notifyEntityRemoved(entity);
        }
    }

    public void removeEntityNow(Entity entity) {
        entity.remove();
        if (entity instanceof PlayerEntity) {
            this.players.remove(entity);
            this.updatePlayersSleepingStatus();
        }

        int i = entity.chunkX;
        int j = entity.chunkZ;
        if (entity.inChunk && this.isChunkLoadedAt(i, j, true)) {
            this.getChunkAt(i, j).removeEntity(entity);
        }

        this.entities.remove(entity);
        this.notifyEntityRemoved(entity);
    }

    public void addEventListener(WorldEventListener listener) {
        this.eventListeners.add(listener);
    }

    public void removeEventListener(WorldEventListener listener) {
        this.eventListeners.remove(listener);
    }

    public List<Box> getCollisions(Entity entity, Box shape) {
        List<Box> list = Lists.newArrayList();
        int i = MathHelper.floor(shape.minX);
        int j = MathHelper.floor(shape.maxX + 1.0);
        int k = MathHelper.floor(shape.minY);
        int l = MathHelper.floor(shape.maxY + 1.0);
        int m = MathHelper.floor(shape.minZ);
        int n = MathHelper.floor(shape.maxZ + 1.0);
        WorldBorder worldBorder = this.getWorldBorder();
        boolean bl = entity.isOutsideWorldBorder();
        boolean bl2 = this.isWithinBorder(worldBorder, entity);
        BlockState blockState = Blocks.STONE.defaultState();
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (int o = i; o < j; o++) {
            for (int p = m; p < n; p++) {
                if (this.isChunkLoaded(mutable.set(o, 64, p))) {
                    for (int q = k - 1; q < l; q++) {
                        mutable.set(o, q, p);
                        if (bl && bl2) {
                            entity.setOutsideWorldBorder(false);
                        } else if (!bl && !bl2) {
                            entity.setOutsideWorldBorder(true);
                        }

                        BlockState blockState2 = blockState;
                        if (worldBorder.contains(mutable) || !bl2) {
                            blockState2 = this.getBlockState(mutable);
                        }

                        blockState2.getBlock().addCollisions(this, mutable, blockState2, shape, list, entity);
                    }
                }
            }
        }

        double d = 0.25;
        List<Entity> list2 = this.getEntities(entity, shape.grown(d, d, d));

        for (int r = 0; r < list2.size(); r++) {
            if (entity.rider != list2 && entity.vehicle != list2) {
                Box box = list2.get(r).getCollisionShape();
                if (box != null && box.intersects(shape)) {
                    list.add(box);
                }

                box = entity.getCollisionAgainstShape(list2.get(r));
                if (box != null && box.intersects(shape)) {
                    list.add(box);
                }
            }
        }

        return list;
    }

    public boolean isWithinBorder(WorldBorder border, Entity entity) {
        double d = border.getMinX();
        double e = border.getMinZ();
        double f = border.getMaxX();
        double g = border.getMaxZ();
        if (entity.isOutsideWorldBorder()) {
            d++;
            e++;
            f--;
            g--;
        } else {
            d--;
            e--;
            f++;
            g++;
        }

        return entity.x > d && entity.x < f && entity.z > e && entity.z < g;
    }

    public List<Box> getBlockCollisions(Box shape) {
        List<Box> list = Lists.newArrayList();
        int i = MathHelper.floor(shape.minX);
        int j = MathHelper.floor(shape.maxX + 1.0);
        int k = MathHelper.floor(shape.minY);
        int l = MathHelper.floor(shape.maxY + 1.0);
        int m = MathHelper.floor(shape.minZ);
        int n = MathHelper.floor(shape.maxZ + 1.0);
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (int o = i; o < j; o++) {
            for (int p = m; p < n; p++) {
                if (this.isChunkLoaded(mutable.set(o, 64, p))) {
                    for (int q = k - 1; q < l; q++) {
                        mutable.set(o, q, p);
                        BlockState blockState2;
                        if (o >= -30000000 && o < 30000000 && p >= -30000000 && p < 30000000) {
                            blockState2 = this.getBlockState(mutable);
                        } else {
                            blockState2 = Blocks.BEDROCK.defaultState();
                        }

                        blockState2.getBlock().addCollisions(this, mutable, blockState2, shape, list, null);
                    }
                }
            }
        }

        return list;
    }

    public int calculateAmbientDarkness(float tickDelta) {
        float f = this.getTimeOfDay(tickDelta);
        float g = 1.0F - (MathHelper.cos(f * (float) Math.PI * 2.0F) * 2.0F + 0.5F);
        g = MathHelper.clamp(g, 0.0F, 1.0F);
        g = 1.0F - g;
        g = (float)(g * (1.0 - this.getRain(tickDelta) * 5.0F / 16.0));
        g = (float)(g * (1.0 - this.getThunder(tickDelta) * 5.0F / 16.0));
        g = 1.0F - g;
        return (int)(g * 11.0F);
    }

    public float calculateAmbientLight(float tickDelta) {
        float f = this.getTimeOfDay(tickDelta);
        float g = 1.0F - (MathHelper.cos(f * (float) Math.PI * 2.0F) * 2.0F + 0.2F);
        g = MathHelper.clamp(g, 0.0F, 1.0F);
        g = 1.0F - g;
        g = (float)(g * (1.0 - this.getRain(tickDelta) * 5.0F / 16.0));
        g = (float)(g * (1.0 - this.getThunder(tickDelta) * 5.0F / 16.0));
        return g * 0.8F + 0.2F;
    }

    public Vec3d getSkyColor(Entity entity, float tickDelta) {
        float f = this.getTimeOfDay(tickDelta);
        float g = MathHelper.cos(f * (float) Math.PI * 2.0F) * 2.0F + 0.5F;
        g = MathHelper.clamp(g, 0.0F, 1.0F);
        int i = MathHelper.floor(entity.x);
        int j = MathHelper.floor(entity.y);
        int k = MathHelper.floor(entity.z);
        BlockPos blockPos = new BlockPos(i, j, k);
        Biome biome = this.getBiome(blockPos);
        float h = biome.getTemperature(blockPos);
        int l = biome.getSkyColor(h);
        float m = (l >> 16 & 0xFF) / 255.0F;
        float n = (l >> 8 & 0xFF) / 255.0F;
        float o = (l & 0xFF) / 255.0F;
        m *= g;
        n *= g;
        o *= g;
        float p = this.getRain(tickDelta);
        if (p > 0.0F) {
            float q = (m * 0.3F + n * 0.59F + o * 0.11F) * 0.6F;
            float r = 1.0F - p * 0.75F;
            m = m * r + q * (1.0F - r);
            n = n * r + q * (1.0F - r);
            o = o * r + q * (1.0F - r);
        }

        float s = this.getThunder(tickDelta);
        if (s > 0.0F) {
            float t = (m * 0.3F + n * 0.59F + o * 0.11F) * 0.2F;
            float u = 1.0F - s * 0.75F;
            m = m * u + t * (1.0F - u);
            n = n * u + t * (1.0F - u);
            o = o * u + t * (1.0F - u);
        }

        if (this.lightningCooldown > 0) {
            float v = this.lightningCooldown - tickDelta;
            if (v > 1.0F) {
                v = 1.0F;
            }

            v *= 0.45F;
            m = m * (1.0F - v) + 0.8F * v;
            n = n * (1.0F - v) + 0.8F * v;
            o = o * (1.0F - v) + 1.0F * v;
        }

        return new Vec3d(m, n, o);
    }

    public float getTimeOfDay(float tickDelta) {
        return this.dimension.getTimeOfDay(this.data.getTimeOfDay(), tickDelta);
    }

    public int getMoonPhase() {
        return this.dimension.getMoonPhase(this.data.getTimeOfDay());
    }

    public float getMoonSize() {
        return Dimension.MOON_PHASE_TO_SIZE[this.dimension.getMoonPhase(this.data.getTimeOfDay())];
    }

    public float getSunAngle(float tickDelta) {
        float f = this.getTimeOfDay(tickDelta);
        return f * (float) Math.PI * 2.0F;
    }

    public Vec3d getCloudColor(float tickDelta) {
        float f = this.getTimeOfDay(tickDelta);
        float g = MathHelper.cos(f * (float) Math.PI * 2.0F) * 2.0F + 0.5F;
        g = MathHelper.clamp(g, 0.0F, 1.0F);
        float h = (float)(this.cloudColor >> 16 & 255L) / 255.0F;
        float i = (float)(this.cloudColor >> 8 & 255L) / 255.0F;
        float j = (float)(this.cloudColor & 255L) / 255.0F;
        float k = this.getRain(tickDelta);
        if (k > 0.0F) {
            float l = (h * 0.3F + i * 0.59F + j * 0.11F) * 0.6F;
            float m = 1.0F - k * 0.95F;
            h = h * m + l * (1.0F - m);
            i = i * m + l * (1.0F - m);
            j = j * m + l * (1.0F - m);
        }

        h *= g * 0.9F + 0.1F;
        i *= g * 0.9F + 0.1F;
        j *= g * 0.85F + 0.15F;
        float n = this.getThunder(tickDelta);
        if (n > 0.0F) {
            float o = (h * 0.3F + i * 0.59F + j * 0.11F) * 0.2F;
            float p = 1.0F - n * 0.95F;
            h = h * p + o * (1.0F - p);
            i = i * p + o * (1.0F - p);
            j = j * p + o * (1.0F - p);
        }

        return new Vec3d(h, i, j);
    }

    public Vec3d getFogColor(float tickDelta) {
        float f = this.getTimeOfDay(tickDelta);
        return this.dimension.getFogColor(f, tickDelta);
    }

    public BlockPos getPrecipitationHeight(BlockPos pos) {
        return this.getChunk(pos).getPrecipitationHeight(pos);
    }

    public BlockPos getSurfaceHeight(BlockPos pos) {
        WorldChunk worldChunk = this.getChunk(pos);
        BlockPos blockPos = new BlockPos(pos.getX(), worldChunk.getHighestSectionOffset() + 16, pos.getZ());

        while (blockPos.getY() >= 0) {
            BlockPos blockPos2 = blockPos.down();
            Material material = worldChunk.getBlock(blockPos2).getMaterial();
            if (material.blocksMovement() && material != Material.LEAVES) {
                break;
            }

            blockPos = blockPos2;
        }

        return blockPos;
    }

    public float getStarBrightness(float tickDelta) {
        float f = this.getTimeOfDay(tickDelta);
        float g = 1.0F - (MathHelper.cos(f * (float) Math.PI * 2.0F) * 2.0F + 0.25F);
        g = MathHelper.clamp(g, 0.0F, 1.0F);
        return g * g * 0.5F;
    }

    public void scheduleTick(BlockPos pos, Block block, int delay) {
    }

    public void scheduleTick(BlockPos pos, Block block, int delay, int priority) {
    }

    public void loadScheduledTick(BlockPos pos, Block block, int delay, int priority) {
    }

    public void tickEntities() {
        this.profiler.push("entities");
        this.profiler.push("global");

        for (int i = 0; i < this.globalEntities.size(); i++) {
            Entity entity = this.globalEntities.get(i);

            try {
                entity.ticks++;
                entity.tick();
            } catch (Throwable throwable) {
                CrashReport crashReport = CrashReport.of(throwable, "Ticking entity");
                CrashReportCategory crashReportCategory = crashReport.addCategory("Entity being ticked");
                if (entity == null) {
                    crashReportCategory.add("Entity", "~~NULL~~");
                } else {
                    entity.populateCrashReport(crashReportCategory);
                }

                throw new CrashException(crashReport);
            }

            if (entity.removed) {
                this.globalEntities.remove(i--);
            }
        }

        this.profiler.swap("remove");
        this.entities.removeAll(this.entitiesToRemove);

        for (int j = 0; j < this.entitiesToRemove.size(); j++) {
            Entity entity2 = this.entitiesToRemove.get(j);
            int k = entity2.chunkX;
            int l = entity2.chunkZ;
            if (entity2.inChunk && this.isChunkLoadedAt(k, l, true)) {
                this.getChunkAt(k, l).removeEntity(entity2);
            }
        }

        for (int m = 0; m < this.entitiesToRemove.size(); m++) {
            this.notifyEntityRemoved(this.entitiesToRemove.get(m));
        }

        this.entitiesToRemove.clear();
        this.profiler.swap("regular");

        for (int n = 0; n < this.entities.size(); n++) {
            Entity entity3 = this.entities.get(n);
            if (entity3.vehicle != null) {
                if (!entity3.vehicle.removed && entity3.vehicle.rider == entity3) {
                    continue;
                }

                entity3.vehicle.rider = null;
                entity3.vehicle = null;
            }

            this.profiler.push("tick");
            if (!entity3.removed) {
                try {
                    this.tickEntity(entity3);
                } catch (Throwable throwable2) {
                    CrashReport crashReport2 = CrashReport.of(throwable2, "Ticking entity");
                    CrashReportCategory crashReportCategory2 = crashReport2.addCategory("Entity being ticked");
                    entity3.populateCrashReport(crashReportCategory2);
                    throw new CrashException(crashReport2);
                }
            }

            this.profiler.pop();
            this.profiler.push("remove");
            if (entity3.removed) {
                int o = entity3.chunkX;
                int p = entity3.chunkZ;
                if (entity3.inChunk && this.isChunkLoadedAt(o, p, true)) {
                    this.getChunkAt(o, p).removeEntity(entity3);
                }

                this.entities.remove(n--);
                this.notifyEntityRemoved(entity3);
            }

            this.profiler.pop();
        }

        this.profiler.swap("blockEntities");
        this.isTickingBlockEntities = true;
        Iterator<BlockEntity> iterator = this.tickingBlockEntities.iterator();

        while (iterator.hasNext()) {
            BlockEntity blockEntity = iterator.next();
            if (!blockEntity.isRemoved() && blockEntity.hasWorld()) {
                BlockPos blockPos = blockEntity.getPos();
                if (this.isChunkLoaded(blockPos) && this.worldBorder.contains(blockPos)) {
                    try {
                        ((Tickable)blockEntity).tick();
                    } catch (Throwable throwable3) {
                        CrashReport crashReport3 = CrashReport.of(throwable3, "Ticking block entity");
                        CrashReportCategory crashReportCategory3 = crashReport3.addCategory("Block entity being ticked");
                        blockEntity.populateCrashReport(crashReportCategory3);
                        throw new CrashException(crashReport3);
                    }
                }
            }

            if (blockEntity.isRemoved()) {
                iterator.remove();
                this.blockEntities.remove(blockEntity);
                if (this.isChunkLoaded(blockEntity.getPos())) {
                    this.getChunk(blockEntity.getPos()).removeBlockEntity(blockEntity.getPos());
                }
            }
        }

        this.isTickingBlockEntities = false;
        if (!this.removedBlockEntities.isEmpty()) {
            this.tickingBlockEntities.removeAll(this.removedBlockEntities);
            this.blockEntities.removeAll(this.removedBlockEntities);
            this.removedBlockEntities.clear();
        }

        this.profiler.swap("pendingBlockEntities");
        if (!this.pendingBlockEntities.isEmpty()) {
            for (int q = 0; q < this.pendingBlockEntities.size(); q++) {
                BlockEntity blockEntity2 = this.pendingBlockEntities.get(q);
                if (!blockEntity2.isRemoved()) {
                    if (!this.blockEntities.contains(blockEntity2)) {
                        this.addBlockEntity(blockEntity2);
                    }

                    if (this.isChunkLoaded(blockEntity2.getPos())) {
                        this.getChunk(blockEntity2.getPos()).setBlockEntity(blockEntity2.getPos(), blockEntity2);
                    }

                    this.notifyBlockChanged(blockEntity2.getPos());
                }
            }

            this.pendingBlockEntities.clear();
        }

        this.profiler.pop();
        this.profiler.pop();
    }

    public boolean addBlockEntity(BlockEntity blockEntity) {
        boolean bl = this.blockEntities.add(blockEntity);
        if (bl && blockEntity instanceof Tickable) {
            this.tickingBlockEntities.add(blockEntity);
        }

        return bl;
    }

    public void loadBlockEntities(Collection<BlockEntity> blockEntities) {
        if (this.isTickingBlockEntities) {
            this.pendingBlockEntities.addAll(blockEntities);
        } else {
            for (BlockEntity blockEntity : blockEntities) {
                this.blockEntities.add(blockEntity);
                if (blockEntity instanceof Tickable) {
                    this.tickingBlockEntities.add(blockEntity);
                }
            }
        }
    }

    public void tickEntity(Entity entity) {
        this.tickEntity(entity, true);
    }

    public void tickEntity(Entity entity, boolean requireLoaded) {
        int i = MathHelper.floor(entity.x);
        int j = MathHelper.floor(entity.z);
        int k = 32;
        if (!requireLoaded || this.isAreaLoaded(i - k, 0, j - k, i + k, 0, j + k, true)) {
            entity.prevX = entity.x;
            entity.prevY = entity.y;
            entity.prevZ = entity.z;
            entity.lastYaw = entity.yaw;
            entity.lastPitch = entity.pitch;
            if (requireLoaded && entity.inChunk) {
                entity.ticks++;
                if (entity.vehicle != null) {
                    entity.rideTick();
                } else {
                    entity.tick();
                }
            }

            this.profiler.push("chunkCheck");
            if (Double.isNaN(entity.x) || Double.isInfinite(entity.x)) {
                entity.x = entity.prevX;
            }

            if (Double.isNaN(entity.y) || Double.isInfinite(entity.y)) {
                entity.y = entity.prevY;
            }

            if (Double.isNaN(entity.z) || Double.isInfinite(entity.z)) {
                entity.z = entity.prevZ;
            }

            if (Double.isNaN(entity.pitch) || Double.isInfinite(entity.pitch)) {
                entity.pitch = entity.lastPitch;
            }

            if (Double.isNaN(entity.yaw) || Double.isInfinite(entity.yaw)) {
                entity.yaw = entity.lastYaw;
            }

            int l = MathHelper.floor(entity.x / 16.0);
            int m = MathHelper.floor(entity.y / 16.0);
            int n = MathHelper.floor(entity.z / 16.0);
            if (!entity.inChunk || entity.chunkX != l || entity.chunkY != m || entity.chunkZ != n) {
                if (entity.inChunk && this.isChunkLoadedAt(entity.chunkX, entity.chunkZ, true)) {
                    this.getChunkAt(entity.chunkX, entity.chunkZ).removeEntity(entity, entity.chunkY);
                }

                if (this.isChunkLoadedAt(l, n, true)) {
                    entity.inChunk = true;
                    this.getChunkAt(l, n).addEntity(entity);
                } else {
                    entity.inChunk = false;
                }
            }

            this.profiler.pop();
            if (requireLoaded && entity.inChunk && entity.rider != null) {
                if (!entity.rider.removed && entity.rider.vehicle == entity) {
                    this.tickEntity(entity.rider);
                } else {
                    entity.rider.vehicle = null;
                    entity.rider = null;
                }
            }
        }
    }

    public boolean isUnobstructed(Box bounds) {
        return this.isUnobstructed(bounds, null);
    }

    public boolean isUnobstructed(Box bounds, Entity ignore) {
        List<Entity> list = this.getEntities(null, bounds);

        for (int i = 0; i < list.size(); i++) {
            Entity entity = list.get(i);
            if (!entity.removed && entity.blocksBuilding && entity != ignore && (ignore == null || ignore.vehicle != entity && ignore.rider != entity)) {
                return false;
            }
        }

        return true;
    }

    public boolean containsNonAir(Box bounds) {
        int i = MathHelper.floor(bounds.minX);
        int j = MathHelper.floor(bounds.maxX);
        int k = MathHelper.floor(bounds.minY);
        int l = MathHelper.floor(bounds.maxY);
        int m = MathHelper.floor(bounds.minZ);
        int n = MathHelper.floor(bounds.maxZ);
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (int o = i; o <= j; o++) {
            for (int p = k; p <= l; p++) {
                for (int q = m; q <= n; q++) {
                    Block block = this.getBlockState(mutable.set(o, p, q)).getBlock();
                    if (block.getMaterial() != Material.AIR) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public boolean containsLiquid(Box bounds) {
        int i = MathHelper.floor(bounds.minX);
        int j = MathHelper.floor(bounds.maxX);
        int k = MathHelper.floor(bounds.minY);
        int l = MathHelper.floor(bounds.maxY);
        int m = MathHelper.floor(bounds.minZ);
        int n = MathHelper.floor(bounds.maxZ);
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (int o = i; o <= j; o++) {
            for (int p = k; p <= l; p++) {
                for (int q = m; q <= n; q++) {
                    Block block = this.getBlockState(mutable.set(o, p, q)).getBlock();
                    if (block.getMaterial().isLiquid()) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public boolean containsFireSource(Box bounds) {
        int i = MathHelper.floor(bounds.minX);
        int j = MathHelper.floor(bounds.maxX + 1.0);
        int k = MathHelper.floor(bounds.minY);
        int l = MathHelper.floor(bounds.maxY + 1.0);
        int m = MathHelper.floor(bounds.minZ);
        int n = MathHelper.floor(bounds.maxZ + 1.0);
        if (this.isAreaLoaded(i, k, m, j, l, n, true)) {
            BlockPos.Mutable mutable = new BlockPos.Mutable();

            for (int o = i; o < j; o++) {
                for (int p = k; p < l; p++) {
                    for (int q = m; q < n; q++) {
                        Block block = this.getBlockState(mutable.set(o, p, q)).getBlock();
                        if (block == Blocks.FIRE || block == Blocks.FLOWING_LAVA || block == Blocks.LAVA) {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }

    public boolean applyLiquidDrag(Box bounds, Material material, Entity entity) {
        int i = MathHelper.floor(bounds.minX);
        int j = MathHelper.floor(bounds.maxX + 1.0);
        int k = MathHelper.floor(bounds.minY);
        int l = MathHelper.floor(bounds.maxY + 1.0);
        int m = MathHelper.floor(bounds.minZ);
        int n = MathHelper.floor(bounds.maxZ + 1.0);
        if (!this.isAreaLoaded(i, k, m, j, l, n, true)) {
            return false;
        }

        boolean bl = false;
        Vec3d vec3d = new Vec3d(0.0, 0.0, 0.0);
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (int o = i; o < j; o++) {
            for (int p = k; p < l; p++) {
                for (int q = m; q < n; q++) {
                    mutable.set(o, p, q);
                    BlockState blockState = this.getBlockState(mutable);
                    Block block = blockState.getBlock();
                    if (block.getMaterial() == material) {
                        double d = p + 1 - LiquidBlock.getHeightLoss(blockState.get(LiquidBlock.LEVEL));
                        if (l >= d) {
                            bl = true;
                            vec3d = block.applyMaterialDrag(this, mutable, entity, vec3d);
                        }
                    }
                }
            }
        }

        if (vec3d.length() > 0.0 && entity.hasLiquidCollision()) {
            vec3d = vec3d.normalize();
            double e = 0.014;
            entity.velocityX = entity.velocityX + vec3d.x * e;
            entity.velocityY = entity.velocityY + vec3d.y * e;
            entity.velocityZ = entity.velocityZ + vec3d.z * e;
        }

        return bl;
    }

    public boolean containsMaterial(Box bounds, Material material) {
        int i = MathHelper.floor(bounds.minX);
        int j = MathHelper.floor(bounds.maxX + 1.0);
        int k = MathHelper.floor(bounds.minY);
        int l = MathHelper.floor(bounds.maxY + 1.0);
        int m = MathHelper.floor(bounds.minZ);
        int n = MathHelper.floor(bounds.maxZ + 1.0);
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (int o = i; o < j; o++) {
            for (int p = k; p < l; p++) {
                for (int q = m; q < n; q++) {
                    if (this.getBlockState(mutable.set(o, p, q)).getBlock().getMaterial() == material) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public boolean containsLiquid(Box bounds, Material material) {
        int i = MathHelper.floor(bounds.minX);
        int j = MathHelper.floor(bounds.maxX + 1.0);
        int k = MathHelper.floor(bounds.minY);
        int l = MathHelper.floor(bounds.maxY + 1.0);
        int m = MathHelper.floor(bounds.minZ);
        int n = MathHelper.floor(bounds.maxZ + 1.0);
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (int o = i; o < j; o++) {
            for (int p = k; p < l; p++) {
                for (int q = m; q < n; q++) {
                    BlockState blockState = this.getBlockState(mutable.set(o, p, q));
                    Block block = blockState.getBlock();
                    if (block.getMaterial() == material) {
                        int r = blockState.get(LiquidBlock.LEVEL);
                        double d = p + 1;
                        if (r < 8) {
                            d = p + 1 - r / 8.0;
                        }

                        if (d >= bounds.minY) {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }

    public Explosion explode(Entity source, double x, double y, double z, float power, boolean destructive) {
        return this.explode(source, x, y, z, power, false, destructive);
    }

    public Explosion explode(Entity source, double x, double y, double z, float power, boolean createFire, boolean destructive) {
        Explosion explosion = new Explosion(this, source, x, y, z, power, createFire, destructive);
        explosion.damageEntities();
        explosion.damageBlocks(true);
        return explosion;
    }

    public float getBlockDensity(Vec3d pos, Box bounds) {
        double d = 1.0 / ((bounds.maxX - bounds.minX) * 2.0 + 1.0);
        double e = 1.0 / ((bounds.maxY - bounds.minY) * 2.0 + 1.0);
        double f = 1.0 / ((bounds.maxZ - bounds.minZ) * 2.0 + 1.0);
        double g = (1.0 - Math.floor(1.0 / d) * d) / 2.0;
        double h = (1.0 - Math.floor(1.0 / f) * f) / 2.0;
        if (!(d < 0.0) && !(e < 0.0) && !(f < 0.0)) {
            int i = 0;
            int j = 0;

            for (float k = 0.0F; k <= 1.0F; k = (float)(k + d)) {
                for (float l = 0.0F; l <= 1.0F; l = (float)(l + e)) {
                    for (float m = 0.0F; m <= 1.0F; m = (float)(m + f)) {
                        double n = bounds.minX + (bounds.maxX - bounds.minX) * k;
                        double o = bounds.minY + (bounds.maxY - bounds.minY) * l;
                        double p = bounds.minZ + (bounds.maxZ - bounds.minZ) * m;
                        if (this.rayTrace(new Vec3d(n + g, o, p + h), pos) == null) {
                            i++;
                        }

                        j++;
                    }
                }
            }

            return (float)i / j;
        } else {
            return 0.0F;
        }
    }

    public boolean extinguishFire(PlayerEntity player, BlockPos pos, Direction face) {
        pos = pos.offset(face);
        if (this.getBlockState(pos).getBlock() == Blocks.FIRE) {
            this.doEvent(player, 1004, pos, 0);
            this.removeBlock(pos);
            return true;
        } else {
            return false;
        }
    }

    public String getDebugInfo() {
        return "All: " + this.entities.size();
    }

    public String getChunkSourceDebugInfo() {
        return this.chunkSource.getDebugInfo();
    }

    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        if (!this.contains(pos)) {
            return null;
        }

        BlockEntity blockEntity = null;
        if (this.isTickingBlockEntities) {
            for (int i = 0; i < this.pendingBlockEntities.size(); i++) {
                BlockEntity blockEntity2 = this.pendingBlockEntities.get(i);
                if (!blockEntity2.isRemoved() && blockEntity2.getPos().equals(pos)) {
                    blockEntity = blockEntity2;
                    break;
                }
            }
        }

        if (blockEntity == null) {
            blockEntity = this.getChunk(pos).getBlockEntity(pos, WorldChunk.BlockEntityCreationType.IMMEDIATE);
        }

        if (blockEntity == null) {
            for (int j = 0; j < this.pendingBlockEntities.size(); j++) {
                BlockEntity blockEntity3 = this.pendingBlockEntities.get(j);
                if (!blockEntity3.isRemoved() && blockEntity3.getPos().equals(pos)) {
                    blockEntity = blockEntity3;
                    break;
                }
            }
        }

        return blockEntity;
    }

    public void setBlockEntity(BlockPos pos, BlockEntity blockEntity) {
        if (blockEntity != null && !blockEntity.isRemoved()) {
            if (this.isTickingBlockEntities) {
                blockEntity.setPos(pos);
                Iterator<BlockEntity> iterator = this.pendingBlockEntities.iterator();

                while (iterator.hasNext()) {
                    BlockEntity blockEntity2 = iterator.next();
                    if (blockEntity2.getPos().equals(pos)) {
                        blockEntity2.markRemoved();
                        iterator.remove();
                    }
                }

                this.pendingBlockEntities.add(blockEntity);
            } else {
                this.addBlockEntity(blockEntity);
                this.getChunk(pos).setBlockEntity(pos, blockEntity);
            }
        }
    }

    public void removeBlockEntity(BlockPos pos) {
        BlockEntity blockEntity = this.getBlockEntity(pos);
        if (blockEntity != null && this.isTickingBlockEntities) {
            blockEntity.markRemoved();
            this.pendingBlockEntities.remove(blockEntity);
        } else {
            if (blockEntity != null) {
                this.pendingBlockEntities.remove(blockEntity);
                this.blockEntities.remove(blockEntity);
                this.tickingBlockEntities.remove(blockEntity);
            }

            this.getChunk(pos).removeBlockEntity(pos);
        }
    }

    public void unloadBlockEntity(BlockEntity blockEntity) {
        this.removedBlockEntities.add(blockEntity);
    }

    public boolean isFullCube(BlockPos pos) {
        BlockState blockState = this.getBlockState(pos);
        Box box = blockState.getBlock().getCollisionShape(this, pos, blockState);
        return box != null && box.getAverageSideLength() >= 1.0;
    }

    public static boolean hasSolidTop(WorldView world, BlockPos pos) {
        BlockState blockState = world.getBlockState(pos);
        Block block = blockState.getBlock();
        if (block.getMaterial().isSolidBlocking() && block.isCube()) {
            return true;
        } else if (block instanceof StairsBlock) {
            return blockState.get(StairsBlock.HALF) == StairsBlock.Half.TOP;
        } else if (block instanceof SlabBlock) {
            return blockState.get(SlabBlock.HALF) == SlabBlock.Half.TOP;
        } else if (block instanceof HopperBlock) {
            return true;
        } else {
            return block instanceof SnowLayerBlock ? blockState.get(SnowLayerBlock.LAYERS) == 7 : false;
        }
    }

    public boolean isSolidBlockingCube(BlockPos pos, boolean defaultValue) {
        if (!this.contains(pos)) {
            return defaultValue;
        }

        WorldChunk worldChunk = this.chunkSource.getChunk(pos);
        if (worldChunk.isEmpty()) {
            return defaultValue;
        }

        Block block = this.getBlockState(pos).getBlock();
        return block.getMaterial().isSolidBlocking() && block.isCube();
    }

    public void initAmbientDarkness() {
        int i = this.calculateAmbientDarkness(1.0F);
        if (i != this.ambientDarkness) {
            this.ambientDarkness = i;
        }
    }

    public void setAllowedMobSpawns(boolean spawnMonsters, boolean spawnAnimals) {
        this.spawnMonsters = spawnMonsters;
        this.spawnAnimals = spawnAnimals;
    }

    public void tick() {
        this.tickWeather();
    }

    protected void initWeather() {
        if (this.data.isRaining()) {
            this.rain = 1.0F;
            if (this.data.isThundering()) {
                this.thunder = 1.0F;
            }
        }
    }

    protected void tickWeather() {
        if (!this.dimension.hasNoSky()) {
            if (!this.isClient) {
                int i = this.data.getClearWeatherTime();
                if (i > 0) {
                    this.data.setClearWeatherTime(--i);
                    this.data.setThunderTime(this.data.isThundering() ? 1 : 2);
                    this.data.setRainTime(this.data.isRaining() ? 1 : 2);
                }

                int j = this.data.getThunderTime();
                if (j <= 0) {
                    if (this.data.isThundering()) {
                        this.data.setThunderTime(this.random.nextInt(12000) + 3600);
                    } else {
                        this.data.setThunderTime(this.random.nextInt(168000) + 12000);
                    }
                } else {
                    this.data.setThunderTime(--j);
                    if (j <= 0) {
                        this.data.setThundering(!this.data.isThundering());
                    }
                }

                this.prevThunder = this.thunder;
                if (this.data.isThundering()) {
                    this.thunder = (float)(this.thunder + 0.01);
                } else {
                    this.thunder = (float)(this.thunder - 0.01);
                }

                this.thunder = MathHelper.clamp(this.thunder, 0.0F, 1.0F);
                int k = this.data.getRainTime();
                if (k <= 0) {
                    if (this.data.isRaining()) {
                        this.data.setRainTime(this.random.nextInt(12000) + 12000);
                    } else {
                        this.data.setRainTime(this.random.nextInt(168000) + 12000);
                    }
                } else {
                    this.data.setRainTime(--k);
                    if (k <= 0) {
                        this.data.setRaining(!this.data.isRaining());
                    }
                }

                this.prevRain = this.rain;
                if (this.data.isRaining()) {
                    this.rain = (float)(this.rain + 0.01);
                } else {
                    this.rain = (float)(this.rain - 0.01);
                }

                this.rain = MathHelper.clamp(this.rain, 0.0F, 1.0F);
            }
        }
    }

    protected void purgeTickingChunks() {
        this.tickingChunks.clear();
        this.profiler.push("buildList");

        for (int i = 0; i < this.players.size(); i++) {
            PlayerEntity playerEntity = this.players.get(i);
            int j = MathHelper.floor(playerEntity.x / 16.0);
            int k = MathHelper.floor(playerEntity.z / 16.0);
            int l = this.getChunkViewDistance();

            for (int m = -l; m <= l; m++) {
                for (int n = -l; n <= l; n++) {
                    this.tickingChunks.add(new ChunkPos(m + j, n + k));
                }
            }
        }

        this.profiler.pop();
        if (this.ambientSoundCooldown > 0) {
            this.ambientSoundCooldown--;
        }

        this.profiler.push("playerCheckLight");
        if (!this.players.isEmpty()) {
            int o = this.random.nextInt(this.players.size());
            PlayerEntity playerEntity2 = this.players.get(o);
            int p = MathHelper.floor(playerEntity2.x) + this.random.nextInt(11) - 5;
            int q = MathHelper.floor(playerEntity2.y) + this.random.nextInt(11) - 5;
            int r = MathHelper.floor(playerEntity2.z) + this.random.nextInt(11) - 5;
            this.checkLight(new BlockPos(p, q, r));
        }

        this.profiler.pop();
    }

    protected abstract int getChunkViewDistance();

    protected void tickAmbienceAndLight(int x, int z, WorldChunk chunk) {
        this.profiler.swap("moodSound");
        if (this.ambientSoundCooldown == 0 && !this.isClient) {
            this.randomTickLCG = this.randomTickLCG * 3 + 1013904223;
            int i = this.randomTickLCG >> 2;
            int j = i & 15;
            int k = i >> 8 & 15;
            int l = i >> 16 & 0xFF;
            BlockPos blockPos = new BlockPos(j, l, k);
            Block block = chunk.getBlock(blockPos);
            j += x;
            k += z;
            if (block.getMaterial() == Material.AIR && this.getActualLight(blockPos) <= this.random.nextInt(8) && this.getLight(LightType.SKY, blockPos) <= 0) {
                PlayerEntity playerEntity = this.getNearestPlayer(j + 0.5, l + 0.5, k + 0.5, 8.0);
                if (playerEntity != null && playerEntity.squaredDistanceTo(j + 0.5, l + 0.5, k + 0.5) > 4.0) {
                    this.playSound(j + 0.5, l + 0.5, k + 0.5, "ambient.cave.cave", 0.7F, 0.8F + this.random.nextFloat() * 0.2F);
                    this.ambientSoundCooldown = this.random.nextInt(12000) + 6000;
                }
            }
        }

        this.profiler.swap("checkLight");
        chunk.checkBorderLight();
    }

    protected void tickChunks() {
        this.purgeTickingChunks();
    }

    public void tickBlockNow(Block block, BlockPos pos, Random random) {
        this.doTicksImmediately = true;
        block.tick(this, pos, this.getBlockState(pos), random);
        this.doTicksImmediately = false;
    }

    public boolean canFreeze(BlockPos pos) {
        return this.canFreeze(pos, false);
    }

    public boolean canFreezeNaturally(BlockPos pos) {
        return this.canFreeze(pos, true);
    }

    public boolean canFreeze(BlockPos pos, boolean needsAdjacentNonWaterBlock) {
        Biome biome = this.getBiome(pos);
        float f = biome.getTemperature(pos);
        if (f > 0.15F) {
            return false;
        }

        if (pos.getY() >= 0 && pos.getY() < 256 && this.getLight(LightType.BLOCK, pos) < 10) {
            BlockState blockState = this.getBlockState(pos);
            Block block = blockState.getBlock();
            if ((block == Blocks.WATER || block == Blocks.FLOWING_WATER) && blockState.get(LiquidBlock.LEVEL) == 0) {
                if (!needsAdjacentNonWaterBlock) {
                    return true;
                }

                boolean bl = this.isWater(pos.west()) && this.isWater(pos.east()) && this.isWater(pos.north()) && this.isWater(pos.south());
                if (!bl) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean isWater(BlockPos pos) {
        return this.getBlockState(pos).getBlock().getMaterial() == Material.WATER;
    }

    public boolean canSnowFall(BlockPos pos, boolean checkLight) {
        Biome biome = this.getBiome(pos);
        float f = biome.getTemperature(pos);
        if (f > 0.15F) {
            return false;
        }

        if (!checkLight) {
            return true;
        }

        if (pos.getY() >= 0 && pos.getY() < 256 && this.getLight(LightType.BLOCK, pos) < 10) {
            Block block = this.getBlockState(pos).getBlock();
            if (block.getMaterial() == Material.AIR && Blocks.SNOW_LAYER.canBePlaced(this, pos)) {
                return true;
            }
        }

        return false;
    }

    public boolean checkLight(BlockPos pos) {
        boolean bl = false;
        if (!this.dimension.hasNoSky()) {
            bl |= this.updateLight(LightType.SKY, pos);
        }

        return bl | this.updateLight(LightType.BLOCK, pos);
    }

    private int findLight(BlockPos pos, LightType type) {
        if (type == LightType.SKY && this.hasSkyAccess(pos)) {
            return 15;
        }

        Block block = this.getBlockState(pos).getBlock();
        int i = type == LightType.SKY ? 0 : block.getLight();
        int j = block.getOpacity();
        if (j >= 15 && block.getLight() > 0) {
            j = 1;
        }

        if (j < 1) {
            j = 1;
        }

        if (j >= 15) {
            return 0;
        }

        if (i >= 14) {
            return i;
        }

        for (Direction direction : Direction.values()) {
            BlockPos blockPos = pos.offset(direction);
            int m = this.getLight(type, blockPos) - j;
            if (m > i) {
                i = m;
            }

            if (i >= 14) {
                return i;
            }
        }

        return i;
    }

    public boolean updateLight(LightType type, BlockPos pos) {
        if (!this.isAreaLoaded(pos, 17, false)) {
            return false;
        }

        int i = 0;
        int j = 0;
        this.profiler.push("getBrightness");
        int k = this.getLight(type, pos);
        int l = this.findLight(pos, type);
        int m = pos.getX();
        int n = pos.getY();
        int o = pos.getZ();
        if (l > k) {
            this.lightPropagation[j++] = 133152;
        } else if (l < k) {
            this.lightPropagation[j++] = 133152 | k << 18;

            while (i < j) {
                int p = this.lightPropagation[i++];
                int q = (p & 63) - 32 + m;
                int r = (p >> 6 & 63) - 32 + n;
                int s = (p >> 12 & 63) - 32 + o;
                int t = p >> 18 & 15;
                BlockPos blockPos = new BlockPos(q, r, s);
                int u = this.getLight(type, blockPos);
                if (u == t) {
                    this.setLight(type, blockPos, 0);
                    if (t > 0) {
                        int v = MathHelper.abs(q - m);
                        int w = MathHelper.abs(r - n);
                        int x = MathHelper.abs(s - o);
                        if (v + w + x < 17) {
                            BlockPos.Mutable mutable = new BlockPos.Mutable();

                            for (Direction direction : Direction.values()) {
                                int aa = q + direction.getOffsetX();
                                int ab = r + direction.getOffsetY();
                                int ac = s + direction.getOffsetZ();
                                mutable.set(aa, ab, ac);
                                int ad = Math.max(1, this.getBlockState(mutable).getBlock().getOpacity());
                                u = this.getLight(type, mutable);
                                if (u == t - ad && j < this.lightPropagation.length) {
                                    this.lightPropagation[j++] = aa - m + 32 | ab - n + 32 << 6 | ac - o + 32 << 12 | t - ad << 18;
                                }
                            }
                        }
                    }
                }
            }

            i = 0;
        }

        this.profiler.pop();
        this.profiler.push("checkedPosition < toCheckCount");

        while (i < j) {
            int ae = this.lightPropagation[i++];
            int af = (ae & 63) - 32 + m;
            int ag = (ae >> 6 & 63) - 32 + n;
            int ah = (ae >> 12 & 63) - 32 + o;
            BlockPos blockPos2 = new BlockPos(af, ag, ah);
            int ai = this.getLight(type, blockPos2);
            int aj = this.findLight(blockPos2, type);
            if (aj != ai) {
                this.setLight(type, blockPos2, aj);
                if (aj > ai) {
                    int ak = Math.abs(af - m);
                    int al = Math.abs(ag - n);
                    int am = Math.abs(ah - o);
                    boolean bl = j < this.lightPropagation.length - 6;
                    if (ak + al + am < 17 && bl) {
                        if (this.getLight(type, blockPos2.west()) < aj) {
                            this.lightPropagation[j++] = af - 1 - m + 32 + (ag - n + 32 << 6) + (ah - o + 32 << 12);
                        }

                        if (this.getLight(type, blockPos2.east()) < aj) {
                            this.lightPropagation[j++] = af + 1 - m + 32 + (ag - n + 32 << 6) + (ah - o + 32 << 12);
                        }

                        if (this.getLight(type, blockPos2.down()) < aj) {
                            this.lightPropagation[j++] = af - m + 32 + (ag - 1 - n + 32 << 6) + (ah - o + 32 << 12);
                        }

                        if (this.getLight(type, blockPos2.up()) < aj) {
                            this.lightPropagation[j++] = af - m + 32 + (ag + 1 - n + 32 << 6) + (ah - o + 32 << 12);
                        }

                        if (this.getLight(type, blockPos2.north()) < aj) {
                            this.lightPropagation[j++] = af - m + 32 + (ag - n + 32 << 6) + (ah - 1 - o + 32 << 12);
                        }

                        if (this.getLight(type, blockPos2.south()) < aj) {
                            this.lightPropagation[j++] = af - m + 32 + (ag - n + 32 << 6) + (ah + 1 - o + 32 << 12);
                        }
                    }
                }
            }
        }

        this.profiler.pop();
        return true;
    }

    public boolean doScheduledTicks(boolean flush) {
        return false;
    }

    public List<ScheduledTick> getScheduledTicks(WorldChunk chunk, boolean remove) {
        return null;
    }

    public List<ScheduledTick> getScheduledTicks(StructureBox bounds, boolean remove) {
        return null;
    }

    public List<Entity> getEntities(Entity exclude, Box bounds) {
        return this.getEntities(exclude, bounds, EntityFilter.NOT_SPECTATOR);
    }

    public List<Entity> getEntities(Entity exclude, Box bounds, Predicate<? super Entity> filter) {
        List<Entity> list = Lists.newArrayList();
        int i = MathHelper.floor((bounds.minX - 2.0) / 16.0);
        int j = MathHelper.floor((bounds.maxX + 2.0) / 16.0);
        int k = MathHelper.floor((bounds.minZ - 2.0) / 16.0);
        int l = MathHelper.floor((bounds.maxZ + 2.0) / 16.0);

        for (int m = i; m <= j; m++) {
            for (int n = k; n <= l; n++) {
                if (this.isChunkLoadedAt(m, n, true)) {
                    this.getChunkAt(m, n).getEntities(exclude, bounds, list, filter);
                }
            }
        }

        return list;
    }

    public <T extends Entity> List<T> getEntities(Class<? extends T> type, Predicate<? super T> filter) {
        List<T> list = Lists.newArrayList();

        for (Entity entity : this.entities) {
            if (type.isAssignableFrom(entity.getClass()) && filter.apply((T)entity)) {
                list.add((T)entity);
            }
        }

        return list;
    }

    public <T extends Entity> List<T> getPlayers(Class<? extends T> type, Predicate<? super T> filter) {
        List<T> list = Lists.newArrayList();

        for (Entity entity : this.players) {
            if (type.isAssignableFrom(entity.getClass()) && filter.apply((T)entity)) {
                list.add((T)entity);
            }
        }

        return list;
    }

    public <T extends Entity> List<T> getEntitiesOfType(Class<? extends T> type, Box bounds) {
        return this.getEntitiesOfType(type, bounds, EntityFilter.NOT_SPECTATOR);
    }

    public <T extends Entity> List<T> getEntitiesOfType(Class<? extends T> type, Box box, Predicate<? super T> filter) {
        int i = MathHelper.floor((box.minX - 2.0) / 16.0);
        int j = MathHelper.floor((box.maxX + 2.0) / 16.0);
        int k = MathHelper.floor((box.minZ - 2.0) / 16.0);
        int l = MathHelper.floor((box.maxZ + 2.0) / 16.0);
        List<T> list = Lists.newArrayList();

        for (int m = i; m <= j; m++) {
            for (int n = k; n <= l; n++) {
                if (this.isChunkLoadedAt(m, n, true)) {
                    this.getChunkAt(m, n).getEntitiesOfType(type, box, list, filter);
                }
            }
        }

        return list;
    }

    public <T extends Entity> T getNearestEntity(Class<? extends T> type, Box bounds, T entity) {
        List<T> list = this.getEntitiesOfType(type, bounds);
        T entity2 = null;
        double d = Double.MAX_VALUE;

        for (int i = 0; i < list.size(); i++) {
            T entity3 = (T)list.get(i);
            if (entity3 != entity && EntityFilter.NOT_SPECTATOR.apply(entity3)) {
                double e = entity.squaredDistanceTo(entity3);
                if (!(e > d)) {
                    entity2 = entity3;
                    d = e;
                }
            }
        }

        return entity2;
    }

    public Entity getEntity(int networkId) {
        return this.entitiesById.get(networkId);
    }

    public List<Entity> getEntities() {
        return this.entities;
    }

    public void notifyBlockEntityChanged(BlockPos pos, BlockEntity blockEntity) {
        if (this.isChunkLoaded(pos)) {
            this.getChunk(pos).markDirty();
        }
    }

    public int getEntityCount(Class<?> type) {
        int i = 0;

        for (Entity entity : this.entities) {
            if ((!(entity instanceof MobEntity) || !((MobEntity)entity).isPersistent()) && type.isAssignableFrom(entity.getClass())) {
                i++;
            }
        }

        return i;
    }

    public void loadEntities(Collection<Entity> entities) {
        this.entities.addAll(entities);

        for (Entity entity : entities) {
            this.notifyEntityAdded(entity);
        }
    }

    public void unloadEntities(Collection<Entity> entities) {
        this.entitiesToRemove.addAll(entities);
    }

    public boolean canPlace(Block block, BlockPos pos, boolean skipCollisionChecks, Direction face, Entity entity, ItemStack item) {
        Block block2 = this.getBlockState(pos).getBlock();
        Box box = skipCollisionChecks ? null : block.getCollisionShape(this, pos, block.defaultState());
        if (box != null && !this.isUnobstructed(box, entity)) {
            return false;
        } else {
            return block2.getMaterial() == Material.DECORATION && block == Blocks.ANVIL
                ? true
                : block2.getMaterial().isReplaceable() && block.canBePlaced(this, pos, face, item);
        }
    }

    public int getSeaLevel() {
        return this.seaLevel;
    }

    public void setSeaLevel(int seaLevel) {
        this.seaLevel = seaLevel;
    }

    @Override
    public int getDirectSignal(BlockPos pos, Direction dir) {
        BlockState blockState = this.getBlockState(pos);
        return blockState.getBlock().getDirectSignal(this, pos, blockState, dir);
    }

    @Override
    public WorldGeneratorType getGeneratorType() {
        return this.data.getGeneratorType();
    }

    public int getDirectNeighborSignal(BlockPos pos) {
        int i = 0;
        i = Math.max(i, this.getDirectSignal(pos.down(), Direction.DOWN));
        if (i >= 15) {
            return i;
        }

        i = Math.max(i, this.getDirectSignal(pos.up(), Direction.UP));
        if (i >= 15) {
            return i;
        }

        i = Math.max(i, this.getDirectSignal(pos.north(), Direction.NORTH));
        if (i >= 15) {
            return i;
        }

        i = Math.max(i, this.getDirectSignal(pos.south(), Direction.SOUTH));
        if (i >= 15) {
            return i;
        }

        i = Math.max(i, this.getDirectSignal(pos.west(), Direction.WEST));
        if (i >= 15) {
            return i;
        }

        i = Math.max(i, this.getDirectSignal(pos.east(), Direction.EAST));
        return i >= 15 ? i : i;
    }

    public boolean hasSignal(BlockPos pos, Direction dir) {
        return this.getSignal(pos, dir) > 0;
    }

    public int getSignal(BlockPos pos, Direction dir) {
        BlockState blockState = this.getBlockState(pos);
        Block block = blockState.getBlock();
        return block.isSolid() ? this.getDirectNeighborSignal(pos) : block.getSignal(this, pos, blockState, dir);
    }

    public boolean hasNeighborSignal(BlockPos pos) {
        if (this.getSignal(pos.down(), Direction.DOWN) > 0) {
            return true;
        } else if (this.getSignal(pos.up(), Direction.UP) > 0) {
            return true;
        } else if (this.getSignal(pos.north(), Direction.NORTH) > 0) {
            return true;
        } else if (this.getSignal(pos.south(), Direction.SOUTH) > 0) {
            return true;
        } else {
            return this.getSignal(pos.west(), Direction.WEST) > 0 ? true : this.getSignal(pos.east(), Direction.EAST) > 0;
        }
    }

    public int getNeighborSignal(BlockPos pos) {
        int i = 0;

        for (Direction direction : Direction.values()) {
            int l = this.getSignal(pos.offset(direction), direction);
            if (l >= 15) {
                return 15;
            }

            if (l > i) {
                i = l;
            }
        }

        return i;
    }

    public PlayerEntity getNearestPlayer(Entity entity, double range) {
        return this.getNearestPlayer(entity.x, entity.y, entity.z, range);
    }

    public PlayerEntity getNearestPlayer(double x, double y, double z, double range) {
        double d = -1.0;
        PlayerEntity playerEntity = null;

        for (int i = 0; i < this.players.size(); i++) {
            PlayerEntity playerEntity2 = this.players.get(i);
            if (EntityFilter.NOT_SPECTATOR.apply(playerEntity2)) {
                double e = playerEntity2.squaredDistanceTo(x, y, z);
                if ((range < 0.0 || e < range * range) && (d == -1.0 || e < d)) {
                    d = e;
                    playerEntity = playerEntity2;
                }
            }
        }

        return playerEntity;
    }

    public boolean isPlayerWithinRange(double x, double y, double z, double range) {
        for (int i = 0; i < this.players.size(); i++) {
            PlayerEntity playerEntity = this.players.get(i);
            if (EntityFilter.NOT_SPECTATOR.apply(playerEntity)) {
                double d = playerEntity.squaredDistanceTo(x, y, z);
                if (range < 0.0 || d < range * range) {
                    return true;
                }
            }
        }

        return false;
    }

    public PlayerEntity getPlayer(String name) {
        for (int i = 0; i < this.players.size(); i++) {
            PlayerEntity playerEntity = this.players.get(i);
            if (name.equals(playerEntity.getName())) {
                return playerEntity;
            }
        }

        return null;
    }

    public PlayerEntity getPlayer(UUID uuid) {
        for (int i = 0; i < this.players.size(); i++) {
            PlayerEntity playerEntity = this.players.get(i);
            if (uuid.equals(playerEntity.getUuid())) {
                return playerEntity;
            }
        }

        return null;
    }

    public void disconnect() {
    }

    public void checkSessionLock() throws SessionLockException {
        this.storage.checkSessionLock();
    }

    public void setTime(long time) {
        this.data.setTime(time);
    }

    public long getSeed() {
        return this.data.getSeed();
    }

    public long getTime() {
        return this.data.getTime();
    }

    public long getTimeOfDay() {
        return this.data.getTimeOfDay();
    }

    public void setTimeOfDay(long time) {
        this.data.setTimeOfDay(time);
    }

    public BlockPos getSpawnPoint() {
        BlockPos blockPos = new BlockPos(this.data.getSpawnX(), this.data.getSpawnY(), this.data.getSpawnZ());
        if (!this.getWorldBorder().contains(blockPos)) {
            blockPos = this.getHeight(new BlockPos(this.getWorldBorder().getCenterX(), 0.0, this.getWorldBorder().getCenterZ()));
        }

        return blockPos;
    }

    public void setSpawnPoint(BlockPos pos) {
        this.data.setSpawnPoint(pos);
    }

    public void addEntityAlways(Entity entity) {
        int i = MathHelper.floor(entity.x / 16.0);
        int j = MathHelper.floor(entity.z / 16.0);
        int k = 2;

        for (int l = i - k; l <= i + k; l++) {
            for (int m = j - k; m <= j + k; m++) {
                this.getChunkAt(l, m);
            }
        }

        if (!this.entities.contains(entity)) {
            this.entities.add(entity);
        }
    }

    public boolean canModify(PlayerEntity player, BlockPos pos) {
        return true;
    }

    public void doEntityEvent(Entity entity, byte event) {
    }

    public ChunkSource getChunkSource() {
        return this.chunkSource;
    }

    public void addBlockEvent(BlockPos pos, Block block, int type, int data) {
        block.doEvent(this, pos, this.getBlockState(pos), type, data);
    }

    public WorldStorage getStorage() {
        return this.storage;
    }

    public WorldData getData() {
        return this.data;
    }

    public GameRules getGameRules() {
        return this.data.getGameRules();
    }

    public void updatePlayersSleepingStatus() {
    }

    public float getThunder(float tickDelta) {
        return (this.prevThunder + (this.thunder - this.prevThunder) * tickDelta) * this.getRain(tickDelta);
    }

    public void setThunder(float thunder) {
        this.prevThunder = thunder;
        this.thunder = thunder;
    }

    public float getRain(float tickDelta) {
        return this.prevRain + (this.rain - this.prevRain) * tickDelta;
    }

    public void setRain(float rain) {
        this.prevRain = rain;
        this.rain = rain;
    }

    public boolean isThundering() {
        return this.getThunder(1.0F) > 0.9;
    }

    public boolean isRaining() {
        return this.getRain(1.0F) > 0.2;
    }

    public boolean isRaining(BlockPos pos) {
        if (!this.isRaining()) {
            return false;
        } else if (!this.hasSkyAccess(pos)) {
            return false;
        } else if (this.getPrecipitationHeight(pos).getY() > pos.getY()) {
            return false;
        } else {
            Biome biome = this.getBiome(pos);
            if (biome.isSnowy()) {
                return false;
            } else {
                return this.canSnowFall(pos, false) ? false : biome.isRainy();
            }
        }
    }

    public boolean isHumid(BlockPos pos) {
        Biome biome = this.getBiome(pos);
        return biome.isHumid();
    }

    public SavedDataStorage getSavedDataStorage() {
        return this.savedDataStorage;
    }

    public void setSavedData(String id, SavedData data) {
        this.savedDataStorage.set(id, data);
    }

    public SavedData loadSavedData(Class<? extends SavedData> type, String id) {
        return this.savedDataStorage.load(type, id);
    }

    public int getSavedDataCount(String id) {
        return this.savedDataStorage.getNextCount(id);
    }

    public void doGlobalEvent(int type, BlockPos pos, int data) {
        for (int i = 0; i < this.eventListeners.size(); i++) {
            this.eventListeners.get(i).doGlobalEvent(type, pos, data);
        }
    }

    public void doEvent(int type, BlockPos pos, int data) {
        this.doEvent(null, type, pos, data);
    }

    public void doEvent(PlayerEntity source, int type, BlockPos pos, int data) {
        try {
            for (int i = 0; i < this.eventListeners.size(); i++) {
                this.eventListeners.get(i).doEvent(source, type, pos, data);
            }
        } catch (Throwable throwable) {
            CrashReport crashReport = CrashReport.of(throwable, "Playing level event");
            CrashReportCategory crashReportCategory = crashReport.addCategory("Level event being played");
            crashReportCategory.add("Block coordinates", CrashReportCategory.formatPosition(pos));
            crashReportCategory.add("Event source", source);
            crashReportCategory.add("Event type", type);
            crashReportCategory.add("Event data", data);
            throw new CrashException(crashReport);
        }
    }

    public int getHeight() {
        return 256;
    }

    public int getDimensionHeight() {
        return this.dimension.hasNoSky() ? 128 : 256;
    }

    public Random setRandomSeed(int x, int z, int seed) {
        long l = x * 341873128712L + z * 132897987541L + this.getData().getSeed() + seed;
        this.random.setSeed(l);
        return this.random;
    }

    public BlockPos findNearestStructure(String type, BlockPos pos) {
        return this.getChunkSource().findNearestStructure(this, type, pos);
    }

    @Override
    public boolean isEmpty() {
        return false;
    }

    public double getHorizonHeight() {
        return this.data.getGeneratorType() == WorldGeneratorType.FLAT ? 0.0 : 63.0;
    }

    public CrashReportCategory populateCrashReport(CrashReport report) {
        CrashReportCategory crashReportCategory = report.addCategory("Affected level", 1);
        crashReportCategory.add("Level name", this.data == null ? "????" : this.data.getName());
        crashReportCategory.add("All players", new Callable<String>() {
            public String call() {
                return World.this.players.size() + " total; " + World.this.players.toString();
            }
        });
        crashReportCategory.add("Chunk stats", new Callable<String>() {
            public String call() {
                return World.this.chunkSource.getDebugInfo();
            }
        });

        try {
            this.data.populateCrashReport(crashReportCategory);
        } catch (Throwable throwable) {
            crashReportCategory.add("Level Data Unobtainable", throwable);
        }

        return crashReportCategory;
    }

    public void updateBlockMiningProgress(int id, BlockPos pos, int progress) {
        for (int i = 0; i < this.eventListeners.size(); i++) {
            WorldEventListener worldEventListener = this.eventListeners.get(i);
            worldEventListener.updateBlockMiningProgress(id, pos, progress);
        }
    }

    public Calendar getCalendar() {
        if (this.getTime() % 600L == 0L) {
            this.calendar.setTimeInMillis(MinecraftServer.getTimeMillis());
        }

        return this.calendar;
    }

    public void addFireworksParticle(double x, double y, double z, double velocityX, double velocityY, double velocityZ, NbtCompound nbt) {
    }

    public Scoreboard getScoreboard() {
        return this.scoreboard;
    }

    public void updateNeighborComparators(BlockPos pos, Block block) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos blockPos = pos.offset(direction);
            if (this.isChunkLoaded(blockPos)) {
                BlockState blockState = this.getBlockState(blockPos);
                if (Blocks.COMPARATOR.isSameDiode(blockState.getBlock())) {
                    blockState.getBlock().neighborChanged(this, blockPos, blockState, block);
                } else if (blockState.getBlock().isSolid()) {
                    blockPos = blockPos.offset(direction);
                    blockState = this.getBlockState(blockPos);
                    if (Blocks.COMPARATOR.isSameDiode(blockState.getBlock())) {
                        blockState.getBlock().neighborChanged(this, blockPos, blockState, block);
                    }
                }
            }
        }
    }

    public LocalDifficulty getLocalDifficulty(BlockPos pos) {
        long l = 0L;
        float f = 0.0F;
        if (this.isChunkLoaded(pos)) {
            f = this.getMoonSize();
            l = this.getChunk(pos).getInhabitedTime();
        }

        return new LocalDifficulty(this.getDifficulty(), this.getTimeOfDay(), l, f);
    }

    public Difficulty getDifficulty() {
        return this.getData().getDifficulty();
    }

    public int getAmbientDarkness() {
        return this.ambientDarkness;
    }

    public void setAmbientDarkness(int ambientDarkness) {
        this.ambientDarkness = ambientDarkness;
    }

    public int getLightningCooldown() {
        return this.lightningCooldown;
    }

    public void setLightningCooldown(int ticks) {
        this.lightningCooldown = ticks;
    }

    public boolean isSearchingSpawnPoint() {
        return this.findingSpawnPoint;
    }

    public SavedVillageData getVillages() {
        return this.villages;
    }

    public WorldBorder getWorldBorder() {
        return this.worldBorder;
    }

    public boolean isSpawnChunk(int chunkX, int chunkZ) {
        BlockPos blockPos = this.getSpawnPoint();
        int i = chunkX * 16 + 8 - blockPos.getX();
        int j = chunkZ * 16 + 8 - blockPos.getZ();
        int k = 128;
        return i >= -k && i <= k && j >= -k && j <= k;
    }
}
