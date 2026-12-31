package net.minecraft.client.render.world;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class RenderChunkStorage {
    protected final WorldRenderer renderer;
    protected final World world;
    protected int sizeY;
    protected int sizeX;
    protected int sizeZ;
    public RenderChunk[] chunks;

    public RenderChunkStorage(World world, int viewDistance, WorldRenderer renderer, RenderChunkFactory factory) {
        this.renderer = renderer;
        this.world = world;
        this.setViewDistance(viewDistance);
        this.setFactory(factory);
    }

    protected void setFactory(RenderChunkFactory factory) {
        int i = this.sizeX * this.sizeY * this.sizeZ;
        this.chunks = new RenderChunk[i];
        int j = 0;

        for (int k = 0; k < this.sizeX; k++) {
            for (int l = 0; l < this.sizeY; l++) {
                for (int m = 0; m < this.sizeZ; m++) {
                    int n = (m * this.sizeY + l) * this.sizeX + k;
                    BlockPos blockPos = new BlockPos(k * 16, l * 16, m * 16);
                    this.chunks[n] = factory.createChunk(this.world, this.renderer, blockPos, j++);
                }
            }
        }
    }

    public void releaseBuffers() {
        for (RenderChunk renderChunk : this.chunks) {
            renderChunk.delete();
        }
    }

    protected void setViewDistance(int viewDistance) {
        int i = viewDistance * 2 + 1;
        this.sizeX = i;
        this.sizeY = 16;
        this.sizeZ = i;
    }

    public void updateCameraPos(double x, double z) {
        int i = MathHelper.floor(x) - 8;
        int j = MathHelper.floor(z) - 8;
        int k = this.sizeX * 16;

        for (int l = 0; l < this.sizeX; l++) {
            int m = this.coordinate(i, k, l);

            for (int n = 0; n < this.sizeZ; n++) {
                int o = this.coordinate(j, k, n);

                for (int p = 0; p < this.sizeY; p++) {
                    int q = p * 16;
                    RenderChunk renderChunk = this.chunks[(n * this.sizeY + p) * this.sizeX + l];
                    BlockPos blockPos = new BlockPos(m, q, o);
                    if (!blockPos.equals(renderChunk.getOrigin())) {
                        renderChunk.setOrigin(blockPos);
                    }
                }
            }
        }
    }

    private int coordinate(int origin, int chunk, int size) {
        int i = size * 16;
        int j = i - origin + chunk / 2;
        if (j < 0) {
            j -= chunk - 1;
        }

        return i - j / chunk * chunk;
    }

    public void markDirty(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        int i = MathHelper.floorDiv(minX, 16);
        int j = MathHelper.floorDiv(minY, 16);
        int k = MathHelper.floorDiv(minZ, 16);
        int l = MathHelper.floorDiv(maxX, 16);
        int m = MathHelper.floorDiv(maxY, 16);
        int n = MathHelper.floorDiv(maxZ, 16);

        for (int o = i; o <= l; o++) {
            int p = o % this.sizeX;
            if (p < 0) {
                p += this.sizeX;
            }

            for (int q = j; q <= m; q++) {
                int r = q % this.sizeY;
                if (r < 0) {
                    r += this.sizeY;
                }

                for (int s = k; s <= n; s++) {
                    int t = s % this.sizeZ;
                    if (t < 0) {
                        t += this.sizeZ;
                    }

                    int u = (t * this.sizeY + r) * this.sizeX + p;
                    RenderChunk renderChunk = this.chunks[u];
                    renderChunk.setDirty(true);
                }
            }
        }
    }

    protected RenderChunk getChunk(BlockPos pos) {
        int i = MathHelper.floorDiv(pos.getX(), 16);
        int j = MathHelper.floorDiv(pos.getY(), 16);
        int k = MathHelper.floorDiv(pos.getZ(), 16);
        if (j >= 0 && j < this.sizeY) {
            i %= this.sizeX;
            if (i < 0) {
                i += this.sizeX;
            }

            k %= this.sizeZ;
            if (k < 0) {
                k += this.sizeZ;
            }

            int l = (k * this.sizeY + j) * this.sizeX + i;
            return this.chunks[l];
        } else {
            return null;
        }
    }
}
