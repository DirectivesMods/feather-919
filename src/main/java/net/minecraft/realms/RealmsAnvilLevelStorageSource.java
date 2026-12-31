package net.minecraft.realms;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.util.ProgressListener;
import net.minecraft.world.storage.WorldSaveInfo;
import net.minecraft.world.storage.WorldStorageSource;
import net.minecraft.world.storage.exception.WorldStorageException;

public class RealmsAnvilLevelStorageSource {
    private WorldStorageSource storageSource;

    public RealmsAnvilLevelStorageSource(WorldStorageSource storageSource) {
        this.storageSource = storageSource;
    }

    public String getName() {
        return this.storageSource.getName();
    }

    public boolean exists(String saveName) {
        return this.storageSource.exists(saveName);
    }

    public boolean convert(String saveName, ProgressListener listener) {
        return this.storageSource.convert(saveName, listener);
    }

    public boolean needsConversion(String saveName) {
        return this.storageSource.needsConversion(saveName);
    }

    public boolean canCreate(String saveName) {
        return this.storageSource.canCreate(saveName);
    }

    public boolean delete(String saveName) {
        return this.storageSource.delete(saveName);
    }

    public boolean isCOnvertible(String saveName) {
        return this.storageSource.isConvertible(saveName);
    }

    public void rename(String saveName, String newName) {
        this.storageSource.rename(saveName, newName);
    }

    public void flush() {
        this.storageSource.flush();
    }

    public List<RealmsLevelSummary> getAll() throws WorldStorageException {
        List<RealmsLevelSummary> list = Lists.newArrayList();

        for (WorldSaveInfo worldSaveInfo : this.storageSource.getAll()) {
            list.add(new RealmsLevelSummary(worldSaveInfo));
        }

        return list;
    }
}
