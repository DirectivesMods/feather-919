package net.minecraft.world;

import com.google.common.collect.Sets;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.living.mob.MobCategory;
import net.minecraft.entity.living.mob.MobEntity;
import net.minecraft.entity.living.mob.SpawnPlacement;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.WeightedPicker;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.WorldChunk;

public final class NaturalSpawner {
    private static final int MOB_CAPACITY_CHUNK_AREA = (int)Math.pow(17.0, 2.0);
    private final Set<ChunkPos> mobSpawningChunks = Sets.newHashSet();

    public int tick(ServerWorld world, boolean spawnMonsters, boolean spawnAnimals, boolean spawnRareMobs) {
        if (!spawnMonsters && !spawnAnimals) {
            return 0;
        }

        this.mobSpawningChunks.clear();
        int i = 0;

        for (PlayerEntity playerEntity : world.players) {
            if (!playerEntity.isSpectator()) {
                int j = MathHelper.floor(playerEntity.x / 16.0);
                int k = MathHelper.floor(playerEntity.z / 16.0);
                int l = 8;

                for (int m = -l; m <= l; m++) {
                    for (int n = -l; n <= l; n++) {
                        boolean bl = m == -l || m == l || n == -l || n == l;
                        ChunkPos chunkPos = new ChunkPos(m + j, n + k);
                        if (!this.mobSpawningChunks.contains(chunkPos)) {
                            i++;
                            if (!bl && world.getWorldBorder().contains(chunkPos)) {
                                this.mobSpawningChunks.add(chunkPos);
                            }
                        }
                    }
                }
            }
        }

        int o = 0;
        BlockPos blockPos = world.getSpawnPoint();

        for (MobCategory mobCategory : MobCategory.values()) {
            if ((!mobCategory.isPeaceful() || spawnAnimals) && (mobCategory.isPeaceful() || spawnMonsters) && (!mobCategory.isRare() || spawnRareMobs)) {
                int r = world.getEntityCount(mobCategory.getType());
                int s = mobCategory.getCap() * i / MOB_CAPACITY_CHUNK_AREA;
                if (r <= s) {
                    label129:
                    for (ChunkPos chunkPos2 : this.mobSpawningChunks) {
                        BlockPos blockPos2 = getRandomPosInChunk(world, chunkPos2.x, chunkPos2.z);
                        int t = blockPos2.getX();
                        int u = blockPos2.getY();
                        int v = blockPos2.getZ();
                        Block block = world.getBlockState(blockPos2).getBlock();
                        if (!block.isSolid()) {
                            int w = 0;

                            for (int x = 0; x < 3; x++) {
                                int y = t;
                                int z = u;
                                int aa = v;
                                int ab = 6;
                                Biome.SpawnEntry spawnEntry = null;
                                EntityData entityData = null;

                                for (int ac = 0; ac < 4; ac++) {
                                    y += world.random.nextInt(ab) - world.random.nextInt(ab);
                                    z += world.random.nextInt(1) - world.random.nextInt(1);
                                    aa += world.random.nextInt(ab) - world.random.nextInt(ab);
                                    BlockPos blockPos3 = new BlockPos(y, z, aa);
                                    float f = y + 0.5F;
                                    float g = aa + 0.5F;
                                    if (!world.isPlayerWithinRange(f, z, g, 24.0) && !(blockPos.squaredDistanceTo(f, z, g) < 576.0)) {
                                        if (spawnEntry == null) {
                                            spawnEntry = world.pickSpawnEntry(mobCategory, blockPos3);
                                            if (spawnEntry == null) {
                                                break;
                                            }
                                        }

                                        if (world.isValidSpawnEntry(mobCategory, spawnEntry, blockPos3)
                                            && isValidSpawnPos(SpawnPlacement.getEnvironment(spawnEntry.type), world, blockPos3)) {
                                            MobEntity mobEntity;
                                            try {
                                                mobEntity = spawnEntry.type.getConstructor(World.class).newInstance(world);
                                            } catch (Exception exception) {
                                                exception.printStackTrace();
                                                return o;
                                            }

                                            mobEntity.setPositionAndAngles(f, z, g, world.random.nextFloat() * 360.0F, 0.0F);
                                            if (mobEntity.canSpawn() && mobEntity.isUnobstructed()) {
                                                entityData = mobEntity.initialize(world.getLocalDifficulty(new BlockPos(mobEntity)), entityData);
                                                if (mobEntity.isUnobstructed()) {
                                                    w++;
                                                    world.addEntity(mobEntity);
                                                }

                                                if (w >= mobEntity.getLimitPerChunk()) {
                                                    continue label129;
                                                }
                                            }

                                            o += w;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return o;
    }

    protected static BlockPos getRandomPosInChunk(World world, int chunkX, int chunkZ) {
        WorldChunk worldChunk = world.getChunkAt(chunkX, chunkZ);
        int i = chunkX * 16 + world.random.nextInt(16);
        int j = chunkZ * 16 + world.random.nextInt(16);
        int k = MathHelper.roundUp(worldChunk.getHeight(new BlockPos(i, 0, j)) + 1, 16);
        int l = world.random.nextInt(k > 0 ? k : worldChunk.getHighestSectionOffset() + 16 - 1);
        return new BlockPos(i, l, j);
    }

    public static boolean isValidSpawnPos(MobEntity.SpawnEnvironment environment, World world, BlockPos pos) {
        if (!world.getWorldBorder().contains(pos)) {
            return false;
        }

        Block block = world.getBlockState(pos).getBlock();
        if (environment == MobEntity.SpawnEnvironment.IN_WATER) {
            return block.getMaterial().isLiquid()
                && world.getBlockState(pos.down()).getBlock().getMaterial().isLiquid()
                && !world.getBlockState(pos.up()).getBlock().isSolid();
        }

        BlockPos blockPos = pos.down();
        if (!World.hasSolidTop(world, blockPos)) {
            return false;
        }

        Block block2 = world.getBlockState(blockPos).getBlock();
        boolean bl = block2 != Blocks.BEDROCK && block2 != Blocks.BARRIER;
        return bl && !block.isSolid() && !block.getMaterial().isLiquid() && !world.getBlockState(pos.up()).getBlock().isSolid();
    }

    public static void populateChunk(World world, Biome biome, int chunkCenterX, int chunkCenterZ, int rangeX, int rangeZ, Random random) {
        List<Biome.SpawnEntry> list = biome.getSpawnEntries(MobCategory.CREATURE);
        if (!list.isEmpty()) {
            while (random.nextFloat() < biome.getAnimalSpawnChance()) {
                Biome.SpawnEntry spawnEntry = WeightedPicker.pick(world.random, list);
                int i = spawnEntry.minGroupSize + random.nextInt(1 + spawnEntry.maxGroupSize - spawnEntry.minGroupSize);
                EntityData entityData = null;
                int j = chunkCenterX + random.nextInt(rangeX);
                int k = chunkCenterZ + random.nextInt(rangeZ);
                int l = j;
                int m = k;

                for (int n = 0; n < i; n++) {
                    boolean bl = false;

                    for (int o = 0; !bl && o < 4; o++) {
                        BlockPos blockPos = world.getSurfaceHeight(new BlockPos(j, 0, k));
                        if (isValidSpawnPos(MobEntity.SpawnEnvironment.ON_GROUND, world, blockPos)) {
                            MobEntity mobEntity;
                            try {
                                mobEntity = spawnEntry.type.getConstructor(World.class).newInstance(world);
                            } catch (Exception exception) {
                                exception.printStackTrace();
                                continue;
                            }

                            mobEntity.setPositionAndAngles(j + 0.5F, blockPos.getY(), k + 0.5F, random.nextFloat() * 360.0F, 0.0F);
                            world.addEntity(mobEntity);
                            entityData = mobEntity.initialize(world.getLocalDifficulty(new BlockPos(mobEntity)), entityData);
                            bl = true;
                        }

                        j += random.nextInt(5) - random.nextInt(5);

                        for (k += random.nextInt(5) - random.nextInt(5);
                            j < chunkCenterX || j >= chunkCenterX + rangeX || k < chunkCenterZ || k >= chunkCenterZ + rangeX;
                            k = m + random.nextInt(5) - random.nextInt(5)
                        ) {
                            j = l + random.nextInt(5) - random.nextInt(5);
                        }
                    }
                }
            }
        }
    }
}
