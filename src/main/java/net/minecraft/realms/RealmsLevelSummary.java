package net.minecraft.realms;

import net.minecraft.world.storage.WorldSaveInfo;

public class RealmsLevelSummary implements Comparable<RealmsLevelSummary> {
    private WorldSaveInfo info;

    public RealmsLevelSummary(WorldSaveInfo worldSaveInfo) {
        this.info = worldSaveInfo;
    }

    public int getGamemodeId() {
        return this.info.getGameMode().getId();
    }

    public String getSaveName() {
        return this.info.getSaveName();
    }

    public boolean areCheatsEnabled() {
        return this.info.areCheatsEnabled();
    }

    public boolean isHardcore() {
        return this.info.isHardcore();
    }

    public boolean isSameVersion() {
        return this.info.isSameVersion();
    }

    public String getName() {
        return this.info.getName();
    }

    public long getLastPlayed() {
        return this.info.getLastPlayed();
    }

    public int compareTo(WorldSaveInfo other) {
        return this.info.compareTo(other);
    }

    public long getSize() {
        return this.info.getSize();
    }

    public int compareTo(RealmsLevelSummary other) {
        if (this.info.getLastPlayed() < other.getLastPlayed()) {
            return 1;
        } else {
            return this.info.getLastPlayed() > other.getLastPlayed() ? -1 : this.info.getSaveName().compareTo(other.getSaveName());
        }
    }
}
