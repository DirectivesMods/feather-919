package net.minecraft.world.gen;

import java.util.Random;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.gen.chunk.ProtoChunk;

public class Generator {
    protected int range = 8;
    protected Random random = new Random();
    protected World world;

    public void place(ChunkSource source, World world, int chunkX, int chunkZ, ProtoChunk blocks) {
        int i = this.range;
        this.world = world;
        this.random.setSeed(world.getSeed());
        long l = this.random.nextLong();
        long m = this.random.nextLong();

        for (int j = chunkX - i; j <= chunkX + i; j++) {
            for (int k = chunkZ - i; k <= chunkZ + i; k++) {
                long n = j * l;
                long o = k * m;
                this.random.setSeed(n ^ o ^ world.getSeed());
                this.place(world, j, k, chunkX, chunkZ, blocks);
            }
        }
    }

    protected void place(World world, int startChunkX, int startChunkZ, int chunkX, int chunkZ, ProtoChunk blocks) {
    }
}
