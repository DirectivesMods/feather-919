package net.minecraft.world.gen.structure;

import com.google.common.collect.Maps;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Callable;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.util.crash.CrashException;
import net.minecraft.util.crash.CrashReport;
import net.minecraft.util.crash.CrashReportCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.Generator;
import net.minecraft.world.gen.chunk.ProtoChunk;
import net.minecraft.world.gen.feature.SavedFeatureData;
import net.ornithemc.feather.constants.NbtTypes;

public abstract class StructureFeature extends Generator {
    private SavedFeatureData savedData;
    protected Map<Long, StructureStart> structures = Maps.newHashMap();

    public abstract String getName();

    @Override
    protected final void place(World world, int startChunkX, int startChunkZ, int chunkX, int chunkZ, ProtoChunk blocks) {
        this.loadSavedData(world);
        if (!this.structures.containsKey(ChunkPos.toLong(startChunkX, startChunkZ))) {
            this.random.nextInt();

            try {
                if (this.isFeatureChunk(startChunkX, startChunkZ)) {
                    StructureStart structureStart = this.createStructure(startChunkX, startChunkZ);
                    this.structures.put(ChunkPos.toLong(startChunkX, startChunkZ), structureStart);
                    this.saveStructure(startChunkX, startChunkZ, structureStart);
                }
            } catch (Throwable throwable) {
                CrashReport crashReport = CrashReport.of(throwable, "Exception preparing structure feature");
                CrashReportCategory crashReportCategory = crashReport.addCategory("Feature being prepared");
                crashReportCategory.add("Is feature chunk", new Callable<String>() {
                    public String call() throws Exception {
                        return StructureFeature.this.isFeatureChunk(startChunkX, startChunkZ) ? "True" : "False";
                    }
                });
                crashReportCategory.add("Chunk location", String.format("%d,%d", startChunkX, startChunkZ));
                crashReportCategory.add("Chunk pos hash", new Callable<String>() {
                    public String call() throws Exception {
                        return String.valueOf(ChunkPos.toLong(startChunkX, startChunkZ));
                    }
                });
                crashReportCategory.add("Structure type", new Callable<String>() {
                    public String call() throws Exception {
                        return StructureFeature.this.getClass().getCanonicalName();
                    }
                });
                throw new CrashException(crashReport);
            }
        }
    }

    public boolean place(World world, Random random, ChunkPos pos) {
        this.loadSavedData(world);
        int i = (pos.x << 4) + 8;
        int j = (pos.z << 4) + 8;
        boolean bl = false;

        for (StructureStart structureStart : this.structures.values()) {
            if (structureStart.isValid() && structureStart.isValid(pos) && structureStart.getBounds().intersects(i, j, i + 15, j + 15)) {
                structureStart.postProcess(world, random, new StructureBox(i, j, i + 15, j + 15));
                structureStart.postPlacement(pos);
                bl = true;
                this.saveStructure(structureStart.getChunkX(), structureStart.getChunkZ(), structureStart);
            }
        }

        return bl;
    }

    public boolean isInside(BlockPos pos) {
        this.loadSavedData(this.world);
        return this.findStructure(pos) != null;
    }

    protected StructureStart findStructure(BlockPos pos) {
        for (StructureStart structureStart : this.structures.values()) {
            if (structureStart.isValid() && structureStart.getBounds().contains(pos)) {
                for (StructurePiece structurePiece : structureStart.getPieces()) {
                    if (structurePiece.getBounds().contains(pos)) {
                        return structureStart;
                    }
                }
            }
        }

        return null;
    }

    public boolean isInsideBounds(World world, BlockPos pos) {
        this.loadSavedData(world);

        for (StructureStart structureStart : this.structures.values()) {
            if (structureStart.isValid() && structureStart.getBounds().contains(pos)) {
                return true;
            }
        }

        return false;
    }

    public BlockPos findNearestPosition(World world, BlockPos pos) {
        this.world = world;
        this.loadSavedData(world);
        this.random.setSeed(world.getSeed());
        long l = this.random.nextLong();
        long m = this.random.nextLong();
        long n = (pos.getX() >> 4) * l;
        long o = (pos.getZ() >> 4) * m;
        this.random.setSeed(n ^ o ^ world.getSeed());
        this.place(world, pos.getX() >> 4, pos.getZ() >> 4, 0, 0, null);
        double d = Double.MAX_VALUE;
        BlockPos blockPos = null;

        for (StructureStart structureStart : this.structures.values()) {
            if (structureStart.isValid()) {
                StructurePiece structurePiece = structureStart.getPieces().get(0);
                BlockPos blockPos2 = structurePiece.getCenterPos();
                double e = blockPos2.squaredDistanceTo(pos);
                if (e < d) {
                    d = e;
                    blockPos = blockPos2;
                }
            }
        }

        if (blockPos != null) {
            return blockPos;
        }

        List<BlockPos> list = this.getPotentialPositions();
        if (list != null) {
            BlockPos blockPos3 = null;

            for (BlockPos blockPos4 : list) {
                double f = blockPos4.squaredDistanceTo(pos);
                if (f < d) {
                    d = f;
                    blockPos3 = blockPos4;
                }
            }

            return blockPos3;
        } else {
            return null;
        }
    }

    protected List<BlockPos> getPotentialPositions() {
        return null;
    }

    private void loadSavedData(World world) {
        if (this.savedData == null) {
            this.savedData = (SavedFeatureData)world.loadSavedData(SavedFeatureData.class, this.getName());
            if (this.savedData == null) {
                this.savedData = new SavedFeatureData(this.getName());
                world.setSavedData(this.getName(), this.savedData);
            } else {
                NbtCompound nbtCompound = this.savedData.getFeatures();

                for (String string : nbtCompound.getKeys()) {
                    NbtElement nbtElement = nbtCompound.get(string);
                    if (nbtElement.getType() == NbtTypes.COMPOUND) {
                        NbtCompound nbtCompound2 = (NbtCompound)nbtElement;
                        if (nbtCompound2.contains("ChunkX") && nbtCompound2.contains("ChunkZ")) {
                            int i = nbtCompound2.getInt("ChunkX");
                            int j = nbtCompound2.getInt("ChunkZ");
                            StructureStart structureStart = StructureRegistry.getStartFromNbt(nbtCompound2, world);
                            if (structureStart != null) {
                                this.structures.put(ChunkPos.toLong(i, j), structureStart);
                            }
                        }
                    }
                }
            }
        }
    }

    private void saveStructure(int chunkX, int chunkZ, StructureStart structure) {
        this.savedData.put(structure.toNbt(chunkX, chunkZ), chunkX, chunkZ);
        this.savedData.markDirty();
    }

    protected abstract boolean isFeatureChunk(int chunkX, int chunkZ);

    protected abstract StructureStart createStructure(int x, int z);
}
