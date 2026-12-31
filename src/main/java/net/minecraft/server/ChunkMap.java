package net.minecraft.server;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.BlocksUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.WorldChunkS2CPacket;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Long2ObjectHashMap;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.dimension.Dimension;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ChunkMap {
    private static final Logger LOGGER = LogManager.getLogger();
    private final ServerWorld world;
    private final List<ServerPlayerEntity> players = Lists.newArrayList();
    private final Long2ObjectHashMap<ChunkMap.ChunkHolder> chunksByPos = new Long2ObjectHashMap<>();
    private final List<ChunkMap.ChunkHolder> dirty = Lists.newArrayList();
    private final List<ChunkMap.ChunkHolder> chunks = Lists.newArrayList();
    private int chunkViewDistance;
    private long lastUpdateTime;
    private final int[][] adjacentChunkCoords = new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

    public ChunkMap(ServerWorld world) {
        this.world = world;
        this.updateViewDistance(world.getServer().getPlayerManager().getChunkViewDistance());
    }

    public ServerWorld getWorld() {
        return this.world;
    }

    public void tick() {
        long l = this.world.getTime();
        if (l - this.lastUpdateTime > 8000L) {
            this.lastUpdateTime = l;

            for (int i = 0; i < this.chunks.size(); i++) {
                ChunkMap.ChunkHolder chunkHolder = this.chunks.get(i);
                chunkHolder.sendChanges();
                chunkHolder.updateInhabitedTime();
            }
        } else {
            for (int j = 0; j < this.dirty.size(); j++) {
                ChunkMap.ChunkHolder chunkHolder2 = this.dirty.get(j);
                chunkHolder2.sendChanges();
            }
        }

        this.dirty.clear();
        if (this.players.isEmpty()) {
            Dimension dimension = this.world.dimension;
            if (!dimension.hasSpawnPoint()) {
                this.world.chunkCache.unloadAllChunks();
            }
        }
    }

    public boolean hasChunk(int chunkX, int chunkZ) {
        long l = chunkX + 2147483647L | chunkZ + 2147483647L << 32;
        return this.chunksByPos.get(l) != null;
    }

    private ChunkMap.ChunkHolder getChunk(int chunkX, int chunkZ, boolean add) {
        long l = chunkX + 2147483647L | chunkZ + 2147483647L << 32;
        ChunkMap.ChunkHolder chunkHolder = this.chunksByPos.get(l);
        if (chunkHolder == null && add) {
            chunkHolder = new ChunkMap.ChunkHolder(chunkX, chunkZ);
            this.chunksByPos.put(l, chunkHolder);
            this.chunks.add(chunkHolder);
        }

        return chunkHolder;
    }

    public void onBlockChanged(BlockPos pos) {
        int i = pos.getX() >> 4;
        int j = pos.getZ() >> 4;
        ChunkMap.ChunkHolder chunkHolder = this.getChunk(i, j, false);
        if (chunkHolder != null) {
            chunkHolder.onBlockChanged(pos.getX() & 15, pos.getY(), pos.getZ() & 15);
        }
    }

    public void addPlayer(ServerPlayerEntity player) {
        int i = (int)player.x >> 4;
        int j = (int)player.z >> 4;
        player.trackedX = player.x;
        player.trackedZ = player.z;

        for (int k = i - this.chunkViewDistance; k <= i + this.chunkViewDistance; k++) {
            for (int l = j - this.chunkViewDistance; l <= j + this.chunkViewDistance; l++) {
                this.getChunk(k, l, true).addPlayer(player);
            }
        }

        this.players.add(player);
        this.trackNewLoadedChunks(player);
    }

    public void trackNewLoadedChunks(ServerPlayerEntity player) {
        List<ChunkPos> list = Lists.newArrayList(player.pendingChunks);
        int i = 0;
        int j = this.chunkViewDistance;
        int k = (int)player.x >> 4;
        int l = (int)player.z >> 4;
        int m = 0;
        int n = 0;
        ChunkPos chunkPos = this.getChunk(k, l, true).pos;
        player.pendingChunks.clear();
        if (list.contains(chunkPos)) {
            player.pendingChunks.add(chunkPos);
        }

        for (int o = 1; o <= j * 2; o++) {
            for (int p = 0; p < 2; p++) {
                int[] is = this.adjacentChunkCoords[i++ % 4];

                for (int q = 0; q < o; q++) {
                    m += is[0];
                    n += is[1];
                    chunkPos = this.getChunk(k + m, l + n, true).pos;
                    if (list.contains(chunkPos)) {
                        player.pendingChunks.add(chunkPos);
                    }
                }
            }
        }

        i %= 4;

        for (int r = 0; r < j * 2; r++) {
            m += this.adjacentChunkCoords[i][0];
            n += this.adjacentChunkCoords[i][1];
            chunkPos = this.getChunk(k + m, l + n, true).pos;
            if (list.contains(chunkPos)) {
                player.pendingChunks.add(chunkPos);
            }
        }
    }

    public void removePlayer(ServerPlayerEntity player) {
        int i = (int)player.trackedX >> 4;
        int j = (int)player.trackedZ >> 4;

        for (int k = i - this.chunkViewDistance; k <= i + this.chunkViewDistance; k++) {
            for (int l = j - this.chunkViewDistance; l <= j + this.chunkViewDistance; l++) {
                ChunkMap.ChunkHolder chunkHolder = this.getChunk(k, l, false);
                if (chunkHolder != null) {
                    chunkHolder.removePlayer(player);
                }
            }
        }

        this.players.remove(player);
    }

    private boolean isChunkWithinView(int chunkX, int chunkZ, int playerChunkX, int playerChunkZ, int chunkViewDistance) {
        int i = chunkX - playerChunkX;
        int j = chunkZ - playerChunkZ;
        return i < -chunkViewDistance || i > chunkViewDistance ? false : j >= -chunkViewDistance && j <= chunkViewDistance;
    }

    public void movePlayer(ServerPlayerEntity player) {
        int i = (int)player.x >> 4;
        int j = (int)player.z >> 4;
        double d = player.trackedX - player.x;
        double e = player.trackedZ - player.z;
        double f = d * d + e * e;
        if (!(f < 64.0)) {
            int k = (int)player.trackedX >> 4;
            int l = (int)player.trackedZ >> 4;
            int m = this.chunkViewDistance;
            int n = i - k;
            int o = j - l;
            if (n != 0 || o != 0) {
                for (int p = i - m; p <= i + m; p++) {
                    for (int q = j - m; q <= j + m; q++) {
                        if (!this.isChunkWithinView(p, q, k, l, m)) {
                            this.getChunk(p, q, true).addPlayer(player);
                        }

                        if (!this.isChunkWithinView(p - n, q - o, i, j, m)) {
                            ChunkMap.ChunkHolder chunkHolder = this.getChunk(p - n, q - o, false);
                            if (chunkHolder != null) {
                                chunkHolder.removePlayer(player);
                            }
                        }
                    }
                }

                this.trackNewLoadedChunks(player);
                player.trackedX = player.x;
                player.trackedZ = player.z;
            }
        }
    }

    public boolean isChunkWithinView(ServerPlayerEntity player, int chunkX, int chunkZ) {
        ChunkMap.ChunkHolder chunkHolder = this.getChunk(chunkX, chunkZ, false);
        return chunkHolder != null && chunkHolder.players.contains(player) && !player.pendingChunks.contains(chunkHolder.pos);
    }

    public void updateViewDistance(int chunkViewDistance) {
        chunkViewDistance = MathHelper.clamp(chunkViewDistance, 3, 32);
        if (chunkViewDistance != this.chunkViewDistance) {
            int i = chunkViewDistance - this.chunkViewDistance;

            for (ServerPlayerEntity serverPlayerEntity : Lists.newArrayList(this.players)) {
                int j = (int)serverPlayerEntity.x >> 4;
                int k = (int)serverPlayerEntity.z >> 4;
                if (i > 0) {
                    for (int l = j - chunkViewDistance; l <= j + chunkViewDistance; l++) {
                        for (int m = k - chunkViewDistance; m <= k + chunkViewDistance; m++) {
                            ChunkMap.ChunkHolder chunkHolder = this.getChunk(l, m, true);
                            if (!chunkHolder.players.contains(serverPlayerEntity)) {
                                chunkHolder.addPlayer(serverPlayerEntity);
                            }
                        }
                    }
                } else {
                    for (int n = j - this.chunkViewDistance; n <= j + this.chunkViewDistance; n++) {
                        for (int o = k - this.chunkViewDistance; o <= k + this.chunkViewDistance; o++) {
                            if (!this.isChunkWithinView(n, o, j, k, chunkViewDistance)) {
                                this.getChunk(n, o, true).removePlayer(serverPlayerEntity);
                            }
                        }
                    }
                }
            }

            this.chunkViewDistance = chunkViewDistance;
        }
    }

    public static int getViewDistance(int chunkViewDistance) {
        return chunkViewDistance * 16 - 16;
    }

    class ChunkHolder {
        private final List<ServerPlayerEntity> players = Lists.newArrayList();
        private final ChunkPos pos;
        private short[] dirtyBlocks = new short[64];
        private int blocksChanged;
        private int dirtySections;
        private long lastUpdateTime;

        public ChunkHolder(int chunkX, int chunkZ) {
            this.pos = new ChunkPos(chunkX, chunkZ);
            ChunkMap.this.getWorld().chunkCache.loadChunk(chunkX, chunkZ);
        }

        public void addPlayer(ServerPlayerEntity player) {
            if (this.players.contains(player)) {
                ChunkMap.LOGGER.debug("Failed to add player. {} already is in chunk {}, {}", player, this.pos.x, this.pos.z);
            } else {
                if (this.players.isEmpty()) {
                    this.lastUpdateTime = ChunkMap.this.world.getTime();
                }

                this.players.add(player);
                player.pendingChunks.add(this.pos);
            }
        }

        public void removePlayer(ServerPlayerEntity player) {
            if (this.players.contains(player)) {
                WorldChunk worldChunk = ChunkMap.this.world.getChunkAt(this.pos.x, this.pos.z);
                if (worldChunk.isPopulated()) {
                    player.networkHandler.sendPacket(new WorldChunkS2CPacket(worldChunk, true, 0));
                }

                this.players.remove(player);
                player.pendingChunks.remove(this.pos);
                if (this.players.isEmpty()) {
                    long l = this.pos.x + 2147483647L | this.pos.z + 2147483647L << 32;
                    this.updateInhabitedTime(worldChunk);
                    ChunkMap.this.chunksByPos.remove(l);
                    ChunkMap.this.chunks.remove(this);
                    if (this.blocksChanged > 0) {
                        ChunkMap.this.dirty.remove(this);
                    }

                    ChunkMap.this.getWorld().chunkCache.unloadChunk(this.pos.x, this.pos.z);
                }
            }
        }

        public void updateInhabitedTime() {
            this.updateInhabitedTime(ChunkMap.this.world.getChunkAt(this.pos.x, this.pos.z));
        }

        private void updateInhabitedTime(WorldChunk chunk) {
            chunk.setInhabitedTime(chunk.getInhabitedTime() + ChunkMap.this.world.getTime() - this.lastUpdateTime);
            this.lastUpdateTime = ChunkMap.this.world.getTime();
        }

        public void onBlockChanged(int localX, int y, int localZ) {
            if (this.blocksChanged == 0) {
                ChunkMap.this.dirty.add(this);
            }

            this.dirtySections |= 1 << (y >> 4);
            if (this.blocksChanged < 64) {
                short s = (short)(localX << 12 | localZ << 8 | y);

                for (int i = 0; i < this.blocksChanged; i++) {
                    if (this.dirtyBlocks[i] == s) {
                        return;
                    }
                }

                this.dirtyBlocks[this.blocksChanged++] = s;
            }
        }

        public void sendPacket(Packet packet) {
            for (int i = 0; i < this.players.size(); i++) {
                ServerPlayerEntity serverPlayerEntity = this.players.get(i);
                if (!serverPlayerEntity.pendingChunks.contains(this.pos)) {
                    serverPlayerEntity.networkHandler.sendPacket(packet);
                }
            }
        }

        public void sendChanges() {
            if (this.blocksChanged != 0) {
                if (this.blocksChanged == 1) {
                    int i = (this.dirtyBlocks[0] >> 12 & 15) + this.pos.x * 16;
                    int j = this.dirtyBlocks[0] & 255;
                    int k = (this.dirtyBlocks[0] >> 8 & 15) + this.pos.z * 16;
                    BlockPos blockPos = new BlockPos(i, j, k);
                    this.sendPacket(new BlockUpdateS2CPacket(ChunkMap.this.world, blockPos));
                    if (ChunkMap.this.world.getBlockState(blockPos).getBlock().hasBlockEntity()) {
                        this.sendBlockEntityUpdate(ChunkMap.this.world.getBlockEntity(blockPos));
                    }
                } else if (this.blocksChanged == 64) {
                    int l = this.pos.x * 16;
                    int m = this.pos.z * 16;
                    this.sendPacket(new WorldChunkS2CPacket(ChunkMap.this.world.getChunkAt(this.pos.x, this.pos.z), false, this.dirtySections));

                    for (int n = 0; n < 16; n++) {
                        if ((this.dirtySections & 1 << n) != 0) {
                            int o = n << 4;
                            List<BlockEntity> list = ChunkMap.this.world.getBlockEntities(l, o, m, l + 16, o + 16, m + 16);

                            for (int p = 0; p < list.size(); p++) {
                                this.sendBlockEntityUpdate(list.get(p));
                            }
                        }
                    }
                } else {
                    this.sendPacket(new BlocksUpdateS2CPacket(this.blocksChanged, this.dirtyBlocks, ChunkMap.this.world.getChunkAt(this.pos.x, this.pos.z)));

                    for (int q = 0; q < this.blocksChanged; q++) {
                        int r = (this.dirtyBlocks[q] >> 12 & 15) + this.pos.x * 16;
                        int s = this.dirtyBlocks[q] & 255;
                        int t = (this.dirtyBlocks[q] >> 8 & 15) + this.pos.z * 16;
                        BlockPos blockPos2 = new BlockPos(r, s, t);
                        if (ChunkMap.this.world.getBlockState(blockPos2).getBlock().hasBlockEntity()) {
                            this.sendBlockEntityUpdate(ChunkMap.this.world.getBlockEntity(blockPos2));
                        }
                    }
                }

                this.blocksChanged = 0;
                this.dirtySections = 0;
            }
        }

        private void sendBlockEntityUpdate(BlockEntity blockEntity) {
            if (blockEntity != null) {
                Packet packet = blockEntity.createUpdatePacket();
                if (packet != null) {
                    this.sendPacket(packet);
                }
            }
        }
    }
}
