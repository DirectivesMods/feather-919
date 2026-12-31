package net.minecraft.world.chunk.storage;

import com.google.common.collect.Maps;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Map;

public class RegionIo {
    private static final Map<File, RegionFile> REGION_FILES = Maps.newHashMap();

    public static synchronized RegionFile getRegionFile(File worldDir, int chunkX, int chunkZ) {
        File file = new File(worldDir, "region");
        File file2 = new File(file, "r." + (chunkX >> 5) + "." + (chunkZ >> 5) + ".mca");
        RegionFile regionFile = REGION_FILES.get(file2);
        if (regionFile != null) {
            return regionFile;
        }

        if (!file.exists()) {
            file.mkdirs();
        }

        if (REGION_FILES.size() >= 256) {
            flush();
        }

        RegionFile regionFile2 = new RegionFile(file2);
        REGION_FILES.put(file2, regionFile2);
        return regionFile2;
    }

    public static synchronized void flush() {
        for (RegionFile regionFile : REGION_FILES.values()) {
            try {
                if (regionFile != null) {
                    regionFile.close();
                }
            } catch (IOException iOException) {
                iOException.printStackTrace();
            }
        }

        REGION_FILES.clear();
    }

    public static DataInputStream getChunkInputStream(File worldDir, int chunkX, int chunkZ) {
        RegionFile regionFile = getRegionFile(worldDir, chunkX, chunkZ);
        return regionFile.getChunkInputStream(chunkX & 31, chunkZ & 31);
    }

    public static DataOutputStream getChunkOutputStream(File worldDir, int chunkX, int chunkZ) {
        RegionFile regionFile = getRegionFile(worldDir, chunkX, chunkZ);
        return regionFile.getChunkOutputStream(chunkX & 31, chunkZ & 31);
    }
}
