package net.minecraft.client.sound;

import com.google.common.collect.Maps;
import java.util.Map;

public enum SoundCategory {
    MASTER("master", 0),
    MUSIC("music", 1),
    RECORDS("record", 2),
    WEATHER("weather", 3),
    BLOCKS("block", 4),
    MOBS("hostile", 5),
    ANIMALS("neutral", 6),
    PLAYERS("player", 7),
    AMBIENT("ambient", 8);

    private static final Map<String, SoundCategory> BY_NAME = Maps.newHashMap();
    private static final Map<Integer, SoundCategory> BY_ID = Maps.newHashMap();
    private final String name;
    private final int id;

    SoundCategory(String name, int id) {
        this.name = name;
        this.id = id;
    }

    public String getName() {
        return this.name;
    }

    public int getId() {
        return this.id;
    }

    public static SoundCategory byName(String name) {
        return BY_NAME.get(name);
    }

    static {
        for (SoundCategory soundCategory : values()) {
            if (BY_NAME.containsKey(soundCategory.getName()) || BY_ID.containsKey(soundCategory.getId())) {
                throw new Error("Clash in Sound Category ID & Name pools! Cannot insert " + soundCategory);
            }

            BY_NAME.put(soundCategory.getName(), soundCategory);
            BY_ID.put(soundCategory.getId(), soundCategory);
        }
    }
}
