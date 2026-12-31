package net.minecraft.stat;

import com.google.common.collect.Maps;
import java.util.Map;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.stat.achievement.AchievementStat;

public class PlayerStats {
    protected final Map<Stat, StatCounter> counters = Maps.newConcurrentMap();

    public boolean hasAchievement(AchievementStat achievement) {
        return this.get((Stat)achievement) > 0;
    }

    public boolean hasParentAchievement(AchievementStat achievement) {
        return achievement.parent == null || this.hasAchievement(achievement.parent);
    }

    public int get(AchievementStat achievement) {
        if (this.hasAchievement(achievement)) {
            return 0;
        }

        int i = 0;

        for (AchievementStat achievementStat = achievement.parent; achievementStat != null && !this.hasAchievement(achievementStat); i++) {
            achievementStat = achievementStat.parent;
        }

        return i;
    }

    public void increment(PlayerEntity player, Stat stat, int amount) {
        if (!stat.isAchievement() || this.hasParentAchievement((AchievementStat)stat)) {
            this.set(player, stat, this.get(stat) + amount);
        }
    }

    public void set(PlayerEntity player, Stat stat, int value) {
        StatCounter statCounter = this.counters.get(stat);
        if (statCounter == null) {
            statCounter = new StatCounter();
            this.counters.put(stat, statCounter);
        }

        statCounter.setValue(value);
    }

    public int get(Stat stat) {
        StatCounter statCounter = this.counters.get(stat);
        return statCounter == null ? 0 : statCounter.getValue();
    }

    public <T extends StatProgress> T getProgress(Stat stat) {
        StatCounter statCounter = this.counters.get(stat);
        return statCounter != null ? statCounter.getProgress() : null;
    }

    public <T extends StatProgress> T setProgress(Stat stat, T progress) {
        StatCounter statCounter = this.counters.get(stat);
        if (statCounter == null) {
            statCounter = new StatCounter();
            this.counters.put(stat, statCounter);
        }

        statCounter.setProgress(progress);
        return progress;
    }
}
