package net.minecraft.world.storage;

import com.google.common.collect.Lists;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FilenameFilter;
import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.util.ProgressListener;
import net.minecraft.world.WorldData;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.FixedBiomeSource;
import net.minecraft.world.chunk.storage.RegionChunkConverter;
import net.minecraft.world.chunk.storage.RegionFile;
import net.minecraft.world.chunk.storage.RegionIo;
import net.minecraft.world.gen.WorldGeneratorType;
import net.minecraft.world.storage.exception.WorldStorageException;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class AnvilWorldStorageSource extends AlphaWorldStorageSource {
    private static final Logger LOGGER = LogManager.getLogger();

    public AnvilWorldStorageSource(File file) {
        super(file);
    }

    @Override
    public String getName() {
        return "Anvil";
    }

    @Override
    public List<WorldSaveInfo> getAll() throws WorldStorageException {
        if (this.dir != null && this.dir.exists() && this.dir.isDirectory()) {
            List<WorldSaveInfo> list = Lists.newArrayList();
            File[] files = this.dir.listFiles();

            for (File file : files) {
                if (file.isDirectory()) {
                    String string = file.getName();
                    WorldData worldData = this.getData(string);
                    if (worldData != null && (worldData.getVersion() == 19132 || worldData.getVersion() == 19133)) {
                        boolean bl = worldData.getVersion() != this.getVersion();
                        String string2 = worldData.getName();
                        if (StringUtils.isEmpty(string2)) {
                            string2 = string;
                        }

                        long l = 0L;
                        list.add(
                            new WorldSaveInfo(
                                string,
                                string2,
                                worldData.getLastPlayed(),
                                l,
                                worldData.getDefaultGamemode(),
                                bl,
                                worldData.isHardcore(),
                                worldData.allowCommands()
                            )
                        );
                    }
                }
            }

            return list;
        } else {
            throw new WorldStorageException("Unable to read or access folder where game worlds are saved!");
        }
    }

    protected int getVersion() {
        return 19133;
    }

    @Override
    public void flush() {
        RegionIo.flush();
    }

    @Override
    public WorldStorage get(String saveName, boolean createPlayerDataDir) {
        return new AnvilWorldStorage(this.dir, saveName, createPlayerDataDir);
    }

    @Override
    public boolean isConvertible(String saveName) {
        WorldData worldData = this.getData(saveName);
        return worldData != null && worldData.getVersion() == 19132;
    }

    @Override
    public boolean needsConversion(String saveName) {
        WorldData worldData = this.getData(saveName);
        return worldData != null && worldData.getVersion() != this.getVersion();
    }

    @Override
    public boolean convert(String saveName, ProgressListener listener) {
        listener.progressStagePercentage(0);
        List<File> list = Lists.newArrayList();
        List<File> list2 = Lists.newArrayList();
        List<File> list3 = Lists.newArrayList();
        File file = new File(this.dir, saveName);
        File file2 = new File(file, "DIM-1");
        File file3 = new File(file, "DIM1");
        LOGGER.info("Scanning folders...");
        this.collectRegionFiles(file, list);
        if (file2.exists()) {
            this.collectRegionFiles(file2, list2);
        }

        if (file3.exists()) {
            this.collectRegionFiles(file3, list3);
        }

        int i = list.size() + list2.size() + list3.size();
        LOGGER.info("Total conversion count is " + i);
        WorldData worldData = this.getData(saveName);
        BiomeSource biomeSource = null;
        if (worldData.getGeneratorType() == WorldGeneratorType.FLAT) {
            biomeSource = new FixedBiomeSource(Biome.PLAINS, 0.5F);
        } else {
            biomeSource = new BiomeSource(worldData.getSeed(), worldData.getGeneratorType(), worldData.getGeneratorOptions());
        }

        this.convertRegionsToAnvil(new File(file, "region"), list, biomeSource, 0, i, listener);
        this.convertRegionsToAnvil(new File(file2, "region"), list2, new FixedBiomeSource(Biome.HELL, 0.0F), list.size(), i, listener);
        this.convertRegionsToAnvil(new File(file3, "region"), list3, new FixedBiomeSource(Biome.THE_END, 0.0F), list.size() + list2.size(), i, listener);
        worldData.setVersion(19133);
        if (worldData.getGeneratorType() == WorldGeneratorType.DEFAULT_1_1) {
            worldData.setGeneratorType(WorldGeneratorType.DEFAULT);
        }

        this.createRegionDataBackup(saveName);
        WorldStorage worldStorage = this.get(saveName, false);
        worldStorage.saveData(worldData);
        return true;
    }

    private void createRegionDataBackup(String saveName) {
        File file = new File(this.dir, saveName);
        if (!file.exists()) {
            LOGGER.warn("Unable to create level.dat_mcr backup");
        } else {
            File file2 = new File(file, "level.dat");
            if (!file2.exists()) {
                LOGGER.warn("Unable to create level.dat_mcr backup");
            } else {
                File file3 = new File(file, "level.dat_mcr");
                if (!file2.renameTo(file3)) {
                    LOGGER.warn("Unable to create level.dat_mcr backup");
                }
            }
        }
    }

    private void convertRegionsToAnvil(File dir, Iterable<File> regionFiles, BiomeSource biomeSource, int index, int total, ProgressListener listener) {
        for (File file : regionFiles) {
            this.convertRegionToAnvil(dir, file, biomeSource, index, total, listener);
            index++;
            int i = (int)Math.round(100.0 * index / total);
            listener.progressStagePercentage(i);
        }
    }

    private void convertRegionToAnvil(File dir, File regionFile, BiomeSource biomeSource, int index, int total, ProgressListener listener) {
        try {
            String string = regionFile.getName();
            RegionFile regionFile2 = new RegionFile(regionFile);
            RegionFile regionFile3 = new RegionFile(new File(dir, string.substring(0, string.length() - ".mcr".length()) + ".mca"));

            for (int i = 0; i < 32; i++) {
                for (int j = 0; j < 32; j++) {
                    if (regionFile2.hasChunkData(i, j) && !regionFile3.hasChunkData(i, j)) {
                        DataInputStream dataInputStream = regionFile2.getChunkInputStream(i, j);
                        if (dataInputStream == null) {
                            LOGGER.warn("Failed to fetch input stream");
                        } else {
                            NbtCompound nbtCompound = NbtIo.read(dataInputStream);
                            dataInputStream.close();
                            NbtCompound nbtCompound2 = nbtCompound.getCompound("Level");
                            RegionChunkConverter.RegionChunk regionChunk = RegionChunkConverter.loadChunk(nbtCompound2);
                            NbtCompound nbtCompound3 = new NbtCompound();
                            NbtCompound nbtCompound4 = new NbtCompound();
                            nbtCompound3.put("Level", nbtCompound4);
                            RegionChunkConverter.convertChunkToAnvil(regionChunk, nbtCompound4, biomeSource);
                            DataOutputStream dataOutputStream = regionFile3.getChunkOutputStream(i, j);
                            NbtIo.write(nbtCompound3, dataOutputStream);
                            dataOutputStream.close();
                        }
                    }
                }

                int k = (int)Math.round(100.0 * (index * 1024) / (total * 1024));
                int l = (int)Math.round(100.0 * ((i + 1) * 32 + index * 1024) / (total * 1024));
                if (l > k) {
                    listener.progressStagePercentage(l);
                }
            }

            regionFile2.close();
            regionFile3.close();
        } catch (IOException iOException) {
            iOException.printStackTrace();
        }
    }

    private void collectRegionFiles(File dir, Collection<File> regionFiles) {
        File file = new File(dir, "region");
        File[] files = file.listFiles(new FilenameFilter() {
            @Override
            public boolean accept(File file, String string) {
                return string.endsWith(".mcr");
            }
        });
        if (files != null) {
            Collections.addAll(regionFiles, files);
        }
    }
}
