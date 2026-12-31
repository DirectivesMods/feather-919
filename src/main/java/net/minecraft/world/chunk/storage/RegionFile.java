package net.minecraft.world.chunk.storage;

import com.google.common.collect.Lists;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.List;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;
import net.minecraft.server.MinecraftServer;

public class RegionFile {
    private static final byte[] BLOCK_BUFFER = new byte[4096];
    private final File file;
    private RandomAccessFile randomAccessFile;
    private final int[] chunkBlockInfo = new int[1024];
    private final int[] chunkSaveTimes = new int[1024];
    private List<Boolean> blockEmptyFlags;
    private int bytesWritten;
    private long lastModifiedTime;

    public RegionFile(File file) {
        this.file = file;
        this.bytesWritten = 0;

        try {
            if (file.exists()) {
                this.lastModifiedTime = file.lastModified();
            }

            this.randomAccessFile = new RandomAccessFile(file, "rw");
            if (this.randomAccessFile.length() < 4096L) {
                for (int i = 0; i < 1024; i++) {
                    this.randomAccessFile.writeInt(0);
                }

                for (int j = 0; j < 1024; j++) {
                    this.randomAccessFile.writeInt(0);
                }

                this.bytesWritten += 8192;
            }

            if ((this.randomAccessFile.length() & 4095L) != 0L) {
                for (int k = 0; k < (this.randomAccessFile.length() & 4095L); k++) {
                    this.randomAccessFile.write(0);
                }
            }

            int l = (int)this.randomAccessFile.length() / 4096;
            this.blockEmptyFlags = Lists.newArrayListWithCapacity(l);

            for (int m = 0; m < l; m++) {
                this.blockEmptyFlags.add(true);
            }

            this.blockEmptyFlags.set(0, false);
            this.blockEmptyFlags.set(1, false);
            this.randomAccessFile.seek(0L);

            for (int n = 0; n < 1024; n++) {
                int o = this.randomAccessFile.readInt();
                this.chunkBlockInfo[n] = o;
                if (o != 0 && (o >> 8) + (o & 0xFF) <= this.blockEmptyFlags.size()) {
                    for (int p = 0; p < (o & 0xFF); p++) {
                        this.blockEmptyFlags.set((o >> 8) + p, false);
                    }
                }
            }

            for (int q = 0; q < 1024; q++) {
                int r = this.randomAccessFile.readInt();
                this.chunkSaveTimes[q] = r;
            }
        } catch (IOException iOException) {
            iOException.printStackTrace();
        }
    }

    public synchronized DataInputStream getChunkInputStream(int chunkX, int chunkZ) {
        if (this.isOutsideRegion(chunkX, chunkZ)) {
            return null;
        }

        try {
            int i = this.getChunkBlockInfo(chunkX, chunkZ);
            if (i == 0) {
                return null;
            } else {
                int j = i >> 8;
                int k = i & 0xFF;
                if (j + k > this.blockEmptyFlags.size()) {
                    return null;
                } else {
                    this.randomAccessFile.seek(j * 4096);
                    int l = this.randomAccessFile.readInt();
                    if (l > 4096 * k) {
                        return null;
                    } else if (l <= 0) {
                        return null;
                    } else {
                        byte b = this.randomAccessFile.readByte();
                        if (b == 1) {
                            byte[] bs = new byte[l - 1];
                            this.randomAccessFile.read(bs);
                            return new DataInputStream(new BufferedInputStream(new GZIPInputStream(new ByteArrayInputStream(bs))));
                        } else if (b == 2) {
                            byte[] cs = new byte[l - 1];
                            this.randomAccessFile.read(cs);
                            return new DataInputStream(new BufferedInputStream(new InflaterInputStream(new ByteArrayInputStream(cs))));
                        } else {
                            return null;
                        }
                    }
                }
            }
        } catch (IOException iOException) {
            return null;
        }
    }

    public DataOutputStream getChunkOutputStream(int chunkX, int chunkZ) {
        return this.isOutsideRegion(chunkX, chunkZ) ? null : new DataOutputStream(new DeflaterOutputStream(new RegionFile.ChunkOutputStream(chunkX, chunkZ)));
    }

    protected synchronized void writeChunkData(int chunkX, int chunkZ, byte[] data, int size) {
        try {
            int i = this.getChunkBlockInfo(chunkX, chunkZ);
            int j = i >> 8;
            int k = i & 0xFF;
            int l = (size + 5) / 4096 + 1;
            if (l >= 256) {
                return;
            }

            if (j != 0 && k == l) {
                this.writeChunkData(j, data, size);
            } else {
                for (int m = 0; m < k; m++) {
                    this.blockEmptyFlags.set(j + m, true);
                }

                int n = this.blockEmptyFlags.indexOf(true);
                int o = 0;
                if (n != -1) {
                    for (int p = n; p < this.blockEmptyFlags.size(); p++) {
                        if (o != 0) {
                            if (this.blockEmptyFlags.get(p)) {
                                o++;
                            } else {
                                o = 0;
                            }
                        } else if (this.blockEmptyFlags.get(p)) {
                            n = p;
                            o = 1;
                        }

                        if (o >= l) {
                            break;
                        }
                    }
                }

                if (o >= l) {
                    j = n;
                    this.writeChunkBlockInfo(chunkX, chunkZ, j << 8 | l);

                    for (int q = 0; q < l; q++) {
                        this.blockEmptyFlags.set(j + q, false);
                    }

                    this.writeChunkData(j, data, size);
                } else {
                    this.randomAccessFile.seek(this.randomAccessFile.length());
                    j = this.blockEmptyFlags.size();

                    for (int r = 0; r < l; r++) {
                        this.randomAccessFile.write(BLOCK_BUFFER);
                        this.blockEmptyFlags.add(false);
                    }

                    this.bytesWritten += 4096 * l;
                    this.writeChunkData(j, data, size);
                    this.writeChunkBlockInfo(chunkX, chunkZ, j << 8 | l);
                }
            }

            this.writeChunkSaveTime(chunkX, chunkZ, (int)(MinecraftServer.getTimeMillis() / 1000L));
        } catch (IOException iOException) {
            iOException.printStackTrace();
        }
    }

    private void writeChunkData(int blockOffset, byte[] data, int size) throws IOException {
        this.randomAccessFile.seek(blockOffset * 4096);
        this.randomAccessFile.writeInt(size + 1);
        this.randomAccessFile.writeByte(2);
        this.randomAccessFile.write(data, 0, size);
    }

    private boolean isOutsideRegion(int chunkX, int chunkZ) {
        return chunkX < 0 || chunkX >= 32 || chunkZ < 0 || chunkZ >= 32;
    }

    private int getChunkBlockInfo(int chunkX, int chunkZ) {
        return this.chunkBlockInfo[chunkX + chunkZ * 32];
    }

    public boolean hasChunkData(int chunkX, int chunkZ) {
        return this.getChunkBlockInfo(chunkX, chunkZ) != 0;
    }

    private void writeChunkBlockInfo(int chunkX, int chunkZ, int blockInfo) throws IOException {
        this.chunkBlockInfo[chunkX + chunkZ * 32] = blockInfo;
        this.randomAccessFile.seek((chunkX + chunkZ * 32) * 4);
        this.randomAccessFile.writeInt(blockInfo);
    }

    private void writeChunkSaveTime(int chunkX, int chunkZ, int timeSeconds) throws IOException {
        this.chunkSaveTimes[chunkX + chunkZ * 32] = timeSeconds;
        this.randomAccessFile.seek(4096 + (chunkX + chunkZ * 32) * 4);
        this.randomAccessFile.writeInt(timeSeconds);
    }

    public void close() throws IOException {
        if (this.randomAccessFile != null) {
            this.randomAccessFile.close();
        }
    }

    class ChunkOutputStream extends ByteArrayOutputStream {
        private int chunkX;
        private int chunkZ;

        public ChunkOutputStream(int chunkX, int chunkZ) {
            super(8096);
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
        }

        @Override
        public void close() {
            RegionFile.this.writeChunkData(this.chunkX, this.chunkZ, this.buf, this.count);
        }
    }
}
